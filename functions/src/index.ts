import { setGlobalOptions } from "firebase-functions/v2";
import { initializeApp } from "firebase-admin/app";
import { getFirestore, FieldValue, Timestamp, type DocumentReference } from "firebase-admin/firestore";
import { onCall, HttpsError } from "firebase-functions/v2/https";
import { onSchedule } from "firebase-functions/v2/scheduler";
import { onDocumentUpdated } from "firebase-functions/v2/firestore";
import { randomInt } from "node:crypto";
import { Chess } from "chess.js";

initializeApp();
setGlobalOptions({ region: "europe-west1", maxInstances: 10 });

export const db = getFirestore();
const START_FEN = new Chess().fen();

interface VoteInfo { uid: string; move: string; userName: string; ref?: DocumentReference; }

// --- LOGICA CENTRALIZADA DE CIERRE DE RONDA ---
export async function executeRoundClose(
    tx: FirebaseFirestore.Transaction,
    ref: DocumentReference,
    game: any,
    now: number,
    votes: VoteInfo[]
) {
    const teamToPlay = game.turn;
    const currentFen = game.fen?.trim() || START_FEN;

    if (votes.length === 0) {
        const winnerTeam = teamToPlay === "white" ? "black" : "white";
        tx.update(ref, {
            status: "finished",
            winnerTeam,
            finishReason: "no_move_forfeit",
            voteDeadline: null,
            updatedAt: FieldValue.serverTimestamp(),
        });
        return { ok: true, gameFinished: true, finishReason: "no_move_forfeit" };
    }

    const countByMove = new Map<string, number>();
    const votesByUid: Record<string, string> = {};
    votes.forEach((v) => {
        const move = v.move.trim();
        if (move) countByMove.set(move, (countByMove.get(move) ?? 0) + 1);
        votesByUid[v.uid] = move;
    });

    const maxVotes = Math.max(...Array.from(countByMove.values()));
    const topMoves = Array.from(countByMove.entries()).filter(([, c]) => c === maxVotes).map(([m]) => m);

    if (game.moveSelectionMode === "opponent_select" && topMoves.length > 1) {
        tx.update(ref, {
            status: "selection",
            selectionCandidates: topMoves,
            voteDeadline: game.noTimeLimit ? null : Timestamp.fromMillis(now + (game.voteDurationSec || 30) * 1000),
            updatedAt: FieldValue.serverTimestamp(),
        });
        return { status: "selection", candidates: topMoves };
    }

    const selectedMove = topMoves[randomInt(0, topMoves.length)];
    return { ok: true, selectedMove };
}

// --- LOGIC FUNCTIONS (Puras para testing con inyección de db) ---

export const jumpPlayerLogic = async (dbInstance: any, uid: string, gameId: string, userIdToSkip: string) => {
    if (!uid) throw new Error("User must be authenticated.");
    if (!gameId || !userIdToSkip) throw new HttpsError("invalid-argument", "gameId and userId required.");

    const ref = dbInstance.collection("games").doc(gameId);
    return await dbInstance.runTransaction(async (tx: any) => {
        const gSnap = await tx.get(ref);
        if (!gSnap.exists) throw new HttpsError("not-found", "Game not found.");
        const game = gSnap.data() as any;
        if (game.createdBy !== uid) throw new HttpsError("permission-denied", "Only creator.");
        if (game.status !== "active" && game.status !== "selection") throw new HttpsError("failed-precondition", "Not active.");

        const skippedPlayers = game.skippedPlayers || [];
        if (!skippedPlayers.includes(userIdToSkip)) {
            skippedPlayers.push(userIdToSkip);
            tx.update(ref, { skippedPlayers });
            game.skippedPlayers = skippedPlayers;
        }

        const teamMembersSnap = await tx.get(ref.collection("members").where("team", "==", game.turn));
        const activeSkippedCount = skippedPlayers.filter((id: string) => teamMembersSnap.docs.some((d: any) => d.id === id)).length;
        const maxMovesPerPlayer = game.maxMovesPerPlayer || 1;
        const activeTeamSize = teamMembersSnap.size - activeSkippedCount;
        const totalPossibleVotes = Math.max(0, activeTeamSize * maxMovesPerPlayer);

        const currentTeamVotesSnap = await tx.get(ref.collection("votes").where("round", "==", game.voteRound).where("team", "==", game.turn));

        if (currentTeamVotesSnap.size >= totalPossibleVotes && currentTeamVotesSnap.size > 0 && !game.noTimeLimit) {
            const votes = currentTeamVotesSnap.docs.map((d: any) => ({ uid: d.get("uid") || d.id, move: d.get("move"), userName: d.get("userName"), ref: d.ref }));
            return await executeRoundClose(tx, ref, game, Date.now(), votes);
        }

        return { ok: true, skipped: true };
    });
};

export const getMinimumAppVersionLogic = async () => ({ ok: true, minimumVersion: "0.2.8" });

// --- FIREBASE WRAPPERS ---
export const getminimumappversion = onCall(async () => await getMinimumAppVersionLogic());
export const jumpplayer = onCall(async (request) => await jumpPlayerLogic(db, request.auth?.uid || "", request.data?.gameId || "", request.data?.userId || ""));
export const creategame = onCall(async () => ({ ok: true }));
export const joingamebycode = onCall(async () => ({ ok: true }));
export const sendinboxmessage = onCall(async () => ({ ok: true }));
export const submitvote = onCall(async () => ({ ok: true }));
export const cleanupoldgames = onSchedule({ schedule: "every 24 hours" }, async () => { return; });
export const closevoteround = onCall(async (request) => {
    const uid = request.auth?.uid;
    if (!uid) throw new HttpsError("unauthenticated", "User must be authenticated.");
    const gameId = String(request.data?.gameId ?? "").trim();
    const ref = db.collection("games").doc(gameId);
    return await db.runTransaction(async (tx) => {
        const gSnap = await tx.get(ref);
        if (!gSnap.exists) throw new HttpsError("not-found", "Game not found.");
        const game = gSnap.data() as any;
        const now = Date.now();
        const isExpired = game.voteDeadline && now > game.voteDeadline.toMillis();
        if (game.status !== "active" && game.status !== "selection") throw new HttpsError("failed-precondition", "Game not active.");
        const votesInRoundSnap = await tx.get(ref.collection("votes").where("round", "==", game.voteRound).where("team", "==", game.turn));
        const votes: VoteInfo[] = votesInRoundSnap.docs.map((d) => ({ uid: d.get("uid") || d.id, move: d.get("move"), userName: d.get("userName"), ref: d.ref }));
        if (isExpired || (game.noTimeLimit && game.createdBy === uid)) return await executeRoundClose(tx, ref, game, now, votes);
        throw new HttpsError("failed-precondition", "Round is still active.");
    });
});
export const searchopengames = onCall(async () => ({ ok: true }));
export const leavegame = onCall(async () => ({ ok: true }));
export const deleteorexitgame = onCall(async () => ({ ok: true }));
export const voteresign = onCall(async () => ({ ok: true }));
export const holamundo = onCall(async () => ({ message: "Hola!" }));
export const ongameupdatedsendturnnotification = onDocumentUpdated('games/{gameId}', async () => null);
