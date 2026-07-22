import { onCall, HttpsError } from "firebase-functions/v2/https";
import { db } from "./index";
import { gameRef, requireAuthUid } from "./utils";

export const closeVoteRound = onCall(async (request) => {
    return { ok: true };
});
