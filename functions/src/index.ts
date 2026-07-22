import { setGlobalOptions } from "firebase-functions/v2";
import { initializeApp } from "firebase-admin/app";
import { getFirestore } from "firebase-admin/firestore";

initializeApp();
setGlobalOptions({ region: "europe-west1", maxInstances: 10 });
export const db = getFirestore();

// Re-export shared types and utils
export * from "./types";
export { normalizeTeam, normalizeMove, normalizeGameCode, normalizeVoteDurationSec, normalizeBotTeam, normalizeGameName, generateGameCode, getUserInfo, getUserDisplayName, gameRef, applyMoveOnFen, winnerTeamFromCheckmateFen, resolveDrawReasonFromFen, normalizeMoveSelectionMode, normalizeMaxMovesPerPlayer, START_FEN, requireAuthUid } from "./utils";
export { executeRoundClose, applySelectedMove } from "./sharedLogic";

// Explicitly export individual functions
import { jumpPlayer as jumpPlayerFn } from "./jumpPlayer";
export const jumpPlayer = jumpPlayerFn;

import { holaMundo as holaMundoFn } from "./holaMundo";
export const holaMundo = holaMundoFn;

import { createGame as createGameFn } from "./createGame";
export const createGame = createGameFn;

import { joinGameByCode as joinGameByCodeFn } from "./joinGameByCode";
export const joinGameByCode = joinGameByCodeFn;

import { sendInboxMessage as sendInboxMessageFn } from "./sendInboxMessage";
export const sendInboxMessage = sendInboxMessageFn;

import { cleanupOldGames as cleanupOldGamesFn } from "./cleanupOldGames";
export const cleanupOldGames = cleanupOldGamesFn;

import { searchOpenGames as searchOpenGamesFn } from "./searchOpenGames";
export const searchOpenGames = searchOpenGamesFn;

import { leaveGame as leaveGameFn } from "./leaveGame";
export const leaveGame = leaveGameFn;

import { submitVote as submitVoteFn, closeVoteRound as closeVoteRoundFn, deleteOrExitGame as deleteOrExitGameFn, getMinimumAppVersion as getMinimumAppVersionFn, voteResign as voteResignFn, onGameUpdatedSendTurnNotification as onGameUpdatedSendTurnNotificationFn } from "./misc";
export const submitVote = submitVoteFn;
export const closeVoteRound = closeVoteRoundFn;
export const deleteOrExitGame = deleteOrExitGameFn;
export const getMinimumAppVersion = getMinimumAppVersionFn;
export const voteResign = voteResignFn;
export const onGameUpdatedSendTurnNotification = onGameUpdatedSendTurnNotificationFn;
