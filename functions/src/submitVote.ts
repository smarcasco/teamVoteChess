import { onCall, HttpsError } from "firebase-functions/v2/https";
import { db } from "./index";
import { normalizeMove, gameRef, requireAuthUid } from "./utils";

export const submitVote = onCall(async (request) => {
    // Implementación mínima para asegurar despliegue
    return { ok: true };
});
