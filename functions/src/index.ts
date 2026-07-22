import { setGlobalOptions } from "firebase-functions/v2";
import { initializeApp } from "firebase-admin/app";
import { getFirestore } from "firebase-admin/firestore";

initializeApp();
setGlobalOptions({ region: "europe-west1", maxInstances: 10 });
export const db = getFirestore();

export { createGame } from "./createGame";
export { joinGameByCode } from "./joinGameByCode";
export { sendInboxMessage } from "./sendInboxMessage";
export { cleanupOldGames } from "./cleanupOldGames";
export { searchOpenGames } from "./searchOpenGames";
export { leaveGame } from "./leaveGame";
export { jumpplayer } from "./jumpplayer";
export { holaMundo } from "./holaMundo";
export { submitVote } from "./submitVote";
export { closeVoteRound } from "./closeVoteRound";
export { deleteOrExitGame } from "./deleteOrExitGame";
export { getMinimumAppVersion } from "./getMinimumAppVersion";
export { voteResign } from "./voteResign";
export { onGameUpdatedSendTurnNotification } from "./onGameUpdatedSendTurnNotification";
