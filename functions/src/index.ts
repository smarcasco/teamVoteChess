import { setGlobalOptions } from "firebase-functions/v2";
import { initializeApp } from "firebase-admin/app";
import { getFirestore } from "firebase-admin/firestore";

initializeApp();
setGlobalOptions({ region: "europe-west1", maxInstances: 10 });
export const db = getFirestore();

export * from "./types";

import * as utils from "./utils";
export const {
    normalizeTeam, normalizeMove, normalizeGameCode, normalizeVoteDurationSec,
    normalizeBotTeam, normalizeGameName, generateGameCode, getUserInfo,
    getUserDisplayName, gameRef, applyMoveOnFen, winnerTeamFromCheckmateFen,
    resolveDrawReasonFromFen, normalizeMoveSelectionMode, normalizeMaxMovesPerPlayer, START_FEN, requireAuthUid
} = utils;

export * from "./sharedLogic";
export * from "./jumpPlayer";
export * from "./createGame";
export * from "./joinGameByCode";
export * from "./sendInboxMessage";
export * from "./cleanupOldGames";
export * from "./searchOpenGames";
export * from "./leaveGame";
export * from "./submitVote";
export * from "./closeVoteRound";
export * from "./misc";
