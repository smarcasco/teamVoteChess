import { onCall, HttpsError } from "firebase-functions/v2/https";
import { FieldValue } from "firebase-admin/firestore";
import { db } from "./index";
import { gameRef, requireAuthUid } from "./utils";

export const voteResign = onCall(async (request) => {
    return { ok: true };
});
