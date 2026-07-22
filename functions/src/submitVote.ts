import { onCall, HttpsError } from "firebase-functions/v2/https";
import { FieldValue } from "firebase-admin/firestore";
import { db } from "./index";
import { normalizeMove, gameRef, requireAuthUid, START_FEN } from "./utils";
import { GameDoc, MemberDoc, VoteDoc, VoteInfo } from "./types";
import { executeRoundClose, applySelectedMove } from "./executeRoundClose";
import { randomInt } from "node:crypto";

export const submitVote = onCall(async (request) => {
    const uid = requireAuthUid(request.auth?.uid);
    const gameId = String(request.data?.gameId ?? "").trim();
    const move = normalizeMove(request.data?.move);
    if (!gameId) throw new HttpsError("invalid-argument", "gameId is required.");
    const ref = gameRef(gameId);

    return await db.runTransaction(async (tx) => {
        const gSnap = await tx.get(ref);
        if (!gSnap.exists) throw new HttpsError("not-found", "Game not found.");
        const game = gSnap.data() as GameDoc;
        const mSnap = await tx.get(ref.collection("members").doc(uid));
        const userVotesInRoundSnap = await tx.get(ref.collection("votes").where("round", "==", game.voteRound).where("uid", "==", uid));

        if (game.status !== "active" && game.status !== "selection") throw new HttpsError("failed-precondition", "Game is not active.");
        if (game.voteRound < 1 || (!game.noTimeLimit && !game.voteDeadline)) throw new HttpsError("failed-precondition", "Game not started.");
        if (!game.noTimeLimit && Date.now() > game.voteDeadline!.toMillis()) throw new HttpsError("failed-precondition", "Voting closed.");
        if (!mSnap.exists) throw new HttpsError("permission-denied", "Not a member.");

        const member = mSnap.data() as MemberDoc;
        let team = member.team;
        let userName = member.userName;
        const isBotGame = game.botTeam != null;

        if (game.status === "selection") {
            if (team !== (game.turn === "white" ? "black" : "white")) throw new HttpsError("failed-precondition", "Not your turn to select.");
            if (!game.selectionCandidates?.includes(move)) throw new HttpsError("invalid-argument", "Invalid candidate.");
        } else {
            if (team !== game.turn) throw new HttpsError("failed-precondition", "Not your team turn.");
            if (userVotesInRoundSnap.size >= (game.maxMovesPerPlayer || 1)) throw new HttpsError("failed-precondition", "Max votes reached.");
        }

        const currentTeamVotesSnap = await tx.get(ref.collection("votes").where("round", "==", game.voteRound).where("team", "==", team));
        const teamMembersSnap = await tx.get(ref.collection("members").where("team", "==", team));
        const activeSkippedCount = (game.skippedPlayers || []).filter((id: string) => teamMembersSnap.docs.some(d => d.id === id)).length;
        const totalPossibleVotes = Math.max(0, (teamMembersSnap.size - activeSkippedCount) * (game.maxMovesPerPlayer || 1));
        const isLastVote = currentTeamVotesSnap.size + 1 >= totalPossibleVotes;

        if (isLastVote) {
            const votes: VoteInfo[] = currentTeamVotesSnap.docs.map((d) => ({ uid: d.get("uid") || d.id, move: d.get("move"), userName: d.get("userName"), ref: d.ref }));
            votes.push({ uid, move, userName });
            if (game.status === "selection") {
                const countByMove = new Map<string, number>();
                votes.forEach(v => countByMove.set(v.move, (countByMove.get(v.move) ?? 0) + 1));
                const topMoves = Array.from(countByMove.entries()).filter(([, c]) => c === Math.max(...Array.from(countByMove.values()))).map(([m]) => m);
                const finalSelectedMove = topMoves[randomInt(0, topMoves.length)];

                const originalVotes = (await tx.get(ref.collection("votes").where("round", "==", game.voteRound).where("team", "==", game.turn))).docs.map(d => ({ uid: d.get("uid") || d.id, move: d.get("move"), userName: d.get("userName"), ref: d.ref } as VoteInfo));
                const originalVotesByUid: Record<string, string> = {};
                originalVotes.forEach((v, i) => originalVotesByUid[`${v.uid}_${i}`] = v.move);
                votes.forEach(v => { if (v.ref) tx.delete(v.ref); });
                return await applySelectedMove(tx, ref, game, Date.now(), originalVotes, finalSelectedMove, game.selectionCandidates?.length || 0, 1, originalVotesByUid, game.fen?.trim() || START_FEN);
            }
            return await executeRoundClose(tx, ref, game, Date.now(), votes);
        } else {
            tx.set(ref.collection("votes").doc(), { round: game.voteRound, uid, team, move, userName, createdAt: FieldValue.serverTimestamp() } as VoteDoc);
            return { ok: true, voteIndex: userVotesInRoundSnap.size + 1, maxVotes: game.maxMovesPerPlayer };
        }
    });
});
