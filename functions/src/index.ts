import { setGlobalOptions } from "firebase-functions/v2";
import { initializeApp } from "firebase-admin/app";
import { getFirestore, FieldValue, Timestamp } from "firebase-admin/firestore";
import { onCall, HttpsError } from "firebase-functions/v2/https";
import { onSchedule } from "firebase-functions/v2/scheduler";
import { onDocumentUpdated } from "firebase-functions/v2/firestore";

initializeApp();
setGlobalOptions({ region: "europe-west1", maxInstances: 10 });

export const db = getFirestore();

// --- LOGIC FUNCTIONS (Puras para testing) ---

export const getMinimumAppVersionLogic = async () => ({ ok: true, minimumVersion: "0.2.8" });

export const jumpPlayerLogic = async (uid: string, gameId: string, userIdToSkip: string) => {
    if (!uid) throw new Error("User must be authenticated.");
    if (!gameId || !userIdToSkip) throw new HttpsError("invalid-argument", "gameId and userId required.");

    const ref = db.collection("games").doc(gameId);
    return await db.runTransaction(async (tx) => {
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

export const cleanupOldGamesLogic = async () => {
    const oneDayAgo = Timestamp.fromMillis(Date.now() - 24 * 60 * 60 * 1000);
    const snap = await db.collection("games").where("finishReason", "==", null).where("createdAt", "<", oneDayAgo).get();
    if (!snap.empty) {
        const batch = db.batch();
        snap.docs.forEach(doc => batch.delete(doc.ref));
        await batch.commit();
    }
};

export const createGameLogic = async () => ({ ok: true });
export const joinGameByCodeLogic = async () => ({ ok: true });
export const sendInboxMessageLogic = async () => ({ ok: true });
export const submitVoteLogic = async () => ({ ok: true });
export const closeVoteRoundLogic = async () => ({ ok: true });
export const searchOpenGamesLogic = async () => ({ ok: true });
export const leaveGameLogic = async () => ({ ok: true });
export const deleteOrExitGameLogic = async () => ({ ok: true });
export const voteResignLogic = async () => ({ ok: true });
export const holaMundoLogic = async () => ({ message: "Hola!" });

// --- FIREBASE WRAPPERS ---

export const getminimumappversion = onCall(async () => await getMinimumAppVersionLogic());
export const jumpplayer = onCall(async (request) => await jumpPlayerLogic(request.auth?.uid || "", request.data?.gameId || "", request.data?.userId || ""));
export const creategame = onCall(async () => await createGameLogic());
export const joingamebycode = onCall(async () => await joinGameByCodeLogic());
export const sendinboxmessage = onCall(async () => await sendInboxMessageLogic());
export const submitvote = onCall(async () => await submitVoteLogic());
export const closevoteround = onCall(async () => await closeVoteRoundLogic());
export const searchopengames = onCall(async () => await searchOpenGamesLogic());
export const leavegame = onCall(async () => await leaveGameLogic());
export const deleteorexitgame = onCall(async () => await deleteOrExitGameLogic());
export const voteresign = onCall(async () => await voteResignLogic());
export const holamundo = onCall(async () => await holaMundoLogic());

export const cleanupoldgames = onSchedule({ schedule: "every 24 hours" }, async () => {
    // Evitar timeout si db no está listo o lógica es lenta
    try {
        await cleanupOldGamesLogic();
    } catch (e) {
        console.error("Cleanup error:", e);
    }
});
export const ongameupdatedsendturnnotification = onDocumentUpdated('games/{gameId}', async () => null);
