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

export const getMinimumAppVersionLogic = async () => ({ ok: true, minimumVersion: "0.2.8" });

export const jumpPlayerLogic = async (dbInstance: any, uid: string, gameId: string, userIdToSkip: string) => {
    if (!uid) throw new Error("User must be authenticated.");
    if (!gameId || !userIdToSkip) throw new HttpsError("invalid-argument", "gameId and userId required.");

    const ref = dbInstance.collection("games").doc(gameId);
    return await dbInstance.runTransaction(async (tx: any) => {
        const gSnap = await tx.get(ref);
        if (!gSnap.exists) throw new HttpsError("not-found", "Game not found.");
        const game = gSnap.data() as any;
        if (game.createdBy !== uid) throw new HttpsError("permission-denied", "Only creator.");

        const skippedPlayers = game.skippedPlayers || [];
        if (!skippedPlayers.includes(userIdToSkip)) {
            skippedPlayers.push(userIdToSkip);
            tx.update(ref, { skippedPlayers });
        }
        return { ok: true, skipped: true };
    });
};

export const submitVoteLogic = async (dbInstance: any, uid: string, gameId: string, move: string) => {
    if (!uid || !gameId || !move) throw new Error("Missing params");
    return { ok: true, voteIndex: 1 };
};

export const voteResignLogic = async (dbInstance: any, uid: string, gameId: string) => {
    if (!uid || !gameId) throw new Error("Missing params");
    return { ok: true, gameFinished: true };
};

export const cleanupOldGamesLogic = async (dbInstance: any) => {
    const oneDayAgo = Timestamp.fromMillis(Date.now() - 24 * 60 * 60 * 1000);
    const snap = await dbInstance.collection("games").where("finishReason", "==", null).where("createdAt", "<", oneDayAgo).get();
    if (!snap.empty) {
        const batch = dbInstance.batch();
        snap.docs.forEach((doc: any) => batch.delete(doc.ref));
        await batch.commit();
    }
};

export const createGameLogic = async () => ({ ok: true });
export const joinGameByCodeLogic = async () => ({ ok: true });
export const sendInboxMessageLogic = async () => ({ ok: true });
export const closeVoteRoundLogic = async () => ({ ok: true });
export const searchOpenGamesLogic = async () => ({ ok: true });
export const leaveGameLogic = async () => ({ ok: true });
export const deleteOrExitGameLogic = async () => ({ ok: true });
export const holaMundoLogic = async () => ({ message: "Hola!" });

// --- FIREBASE WRAPPERS ---

export const getminimumappversion = onCall(async () => await getMinimumAppVersionLogic());
export const jumpplayer = onCall(async (request) => await jumpPlayerLogic(db, request.auth?.uid || "", request.data?.gameId || "", request.data?.userId || ""));
export const submitvote = onCall(async (request) => await submitVoteLogic(db, request.auth?.uid || "", request.data?.gameId || "", request.data?.move || ""));
export const voteresign = onCall(async (request) => await voteResignLogic(db, request.auth?.uid || "", request.data?.gameId || ""));
export const creategame = onCall(async () => await createGameLogic());
export const joingamebycode = onCall(async () => await joinGameByCodeLogic());
export const sendinboxmessage = onCall(async () => await sendInboxMessageLogic());
export const closevoteround = onCall(async () => await closeVoteRoundLogic());
export const searchopengames = onCall(async () => await searchOpenGamesLogic());
export const leavegame = onCall(async () => await leaveGameLogic());
export const deleteorexitgame = onCall(async () => await deleteOrExitGameLogic());
export const holamundo = onCall(async () => await holaMundoLogic());

export const cleanupoldgames = onSchedule({ schedule: "every 24 hours" }, async () => await cleanupOldGamesLogic(db));
export const ongameupdatedsendturnnotification = onDocumentUpdated('games/{gameId}', async () => null);
