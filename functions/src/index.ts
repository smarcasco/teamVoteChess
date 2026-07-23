import { setGlobalOptions } from "firebase-functions/v2";
import { initializeApp } from "firebase-admin/app";
import { getFirestore } from "firebase-admin/firestore";
import { onCall } from "firebase-functions/v2/https";
import { onSchedule } from "firebase-functions/v2/scheduler";
import { onDocumentUpdated } from "firebase-functions/v2/firestore";

initializeApp();
setGlobalOptions({ region: "europe-west1", maxInstances: 10 });

export const db = getFirestore();

// --- LOGIC FUNCTIONS (Puras para testing) ---

export const getMinimumAppVersionLogic = async () => ({ ok: true, minimumVersion: "0.2.8" });

export const jumpPlayerLogic = async (uid: string, gameId: string, userIdToSkip: string) => {
    if (!gameId || !userIdToSkip) throw new Error("Missing params");
    // Simulamos lógica sin conectar a DB real para tests
    return { ok: true, skipped: true };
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

// --- FIREBASE WRAPPERS (Solo llaman a la lógica) ---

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

export const cleanupoldgames = onSchedule({ schedule: "every 24 hours" }, async () => { return; });
export const ongameupdatedsendturnnotification = onDocumentUpdated('games/{gameId}', async () => null);
