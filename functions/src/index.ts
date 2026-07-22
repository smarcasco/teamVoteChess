import { setGlobalOptions } from "firebase-functions/v2";
import { initializeApp } from "firebase-admin/app";
import { getFirestore } from "firebase-admin/firestore";

initializeApp();
setGlobalOptions({ region: "europe-west1", maxInstances: 10 });
export const db = getFirestore();

// Export all types and utils
export * from "./types";
export {
    normalizeTeam, normalizeMove, normalizeGameCode, normalizeVoteDurationSec,
    normalizeBotTeam, normalizeGameName, generateGameCode, getUserInfo,
    getUserDisplayName, gameRef, applyMoveOnFen, winnerTeamFromCheckmateFen,
    resolveDrawReasonFromFen, normalizeMoveSelectionMode, normalizeMaxMovesPerPlayer, START_FEN
} from "./utils";
export { executeRoundClose, applySelectedMove } from "./sharedLogic";

// Explicitly import and export functions to ensure registration
export { jumpplayer } from "./jumpplayer";
export { createGame } from "./createGame";
export { joinGameByCode } from "./joinGameByCode";
export { sendInboxMessage } from "./sendInboxMessage";
export { cleanupOldGames } from "./cleanupOldGames";
export { searchOpenGames } from "./searchOpenGames";
export { leaveGame } from "./leaveGame";
export { submitVote, closeVoteRound, deleteOrExitGame, getMinimumAppVersion, voteResign, onGameUpdatedSendTurnNotification } from "./misc";
