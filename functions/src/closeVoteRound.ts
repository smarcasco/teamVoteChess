import { onCall, HttpsError } from "firebase-functions/v2/https";
import { FieldValue, Timestamp } from "firebase-admin/firestore";
import { db } from "./index";
import { gameRef, resolveStoredVoteDurationSec, requireAuthUid, START_FEN } from "./utils";
import { GameDoc, VoteInfo } from "./types";
import { executeRoundClose, applySelectedMove } from "./executeRoundClose";
import { randomInt } from "node:crypto";

export const closeVoteRound = onCall(async (request) => {
    const uid = requireAuthUid(request.auth?.uid);
    const gameId = String(request.data?.gameId ?? "").trim();
    if (!gameId) throw new HttpsError("invalid-argument", "gameId is required.");
    const ref = gameRef(gameId);

    return await db.runTransaction(async (tx) => {
        const gSnap = await tx.get(ref);
        if (!gSnap.exists) throw new HttpsError("not-found", "Game not found.");
        const game = gSnap.data() as GameDoc;
        const voteDurationSec = resolveStoredVoteDurationSec(game.voteDurationSec);
        const now = Date.now();

        if (game.status !== "active" && game.status !== "selection") throw new HttpsError("failed-precondition", "Game is not active.");

        if (game.voteRound === 0) {
            if (game.createdBy !== uid) throw new HttpsError("permission-denied", "Only creator can start.");
            tx.update(ref, { voteRound: 1, turn: "white", voteDeadline: game.noTimeLimit ? null : Timestamp.fromMillis(now + voteDurationSec * 1000), updatedAt: FieldValue.serverTimestamp() });
            return { started: true };
        }

        if (game.noTimeLimit) {
            if (game.createdBy !== uid) throw new HttpsError("permission-denied", "Only creator can close.");
            const votesInRoundSnap = await tx.get(ref.collection("votes").where("round", "==", game.voteRound).where("team", "==", game.turn));
            if (votesInRoundSnap.empty) throw new HttpsError("failed-precondition", "At least one vote required.");
            const votes: VoteInfo[] = votesInRoundSnap.docs.map((d) => ({ uid: d.get("uid") || d.id, move: d.get("move"), userName: d.get("userName"), ref: d.ref }));
            return await executeRoundClose(tx, ref, game, now, votes);
        }

        if (!game.voteDeadline || now < game.voteDeadline.toMillis()) throw new HttpsError("failed-precondition", "Voting still open.");

        if (game.status === "selection") {
            const candidates = game.selectionCandidates || [];
            const opponentTeam = game.turn === "white" ? "black" : "white";
            const selectionVotesSnap = await tx.get(ref.collection("votes").where("round", "==", game.voteRound).where("team", "==", opponentTeam));
            let finalSelectedMove = selectionVotesSnap.empty ? candidates[randomInt(0, candidates.length)] : selectionVotesSnap.docs.map(d => d.get("move")).reduce((a, b) => (a === b ? a : b)); // Simple mode

            const originalVotesSnap = await tx.get(ref.collection("votes").where("round", "==", game.voteRound).where("team", "==", game.turn));
            const originalVotes: VoteInfo[] = originalVotesSnap.docs.map(d => ({ uid: d.get("uid") || d.id, move: d.get("move"), userName: d.get("userName"), ref: d.ref }));

            selectionVotesSnap.docs.forEach(d => tx.delete(d.ref));
            return await applySelectedMove(tx, ref, game, now, originalVotes, finalSelectedMove, candidates.length, 1, {}, game.fen?.trim() || START_FEN);
        } else {
            const votesInRoundSnap = await tx.get(ref.collection("votes").where("round", "==", game.voteRound).where("team", "==", game.turn));
            const votes: VoteInfo[] = votesInRoundSnap.docs.map((d) => ({ uid: d.get("uid") || d.id, move: d.get("move"), userName: d.get("userName"), ref: d.ref }));
            return await executeRoundClose(tx, ref, game, now, votes);
        }
    });
});
