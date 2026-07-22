import { onCall, HttpsError } from "firebase-functions/v2/https";
import { FieldValue } from "firebase-admin/firestore";
import { db } from "./index";
import { gameRef, requireAuthUid } from "./utils";

export const deleteOrExitGame = onCall(async (request) => {
    const uid = requireAuthUid(request.auth?.uid);
    const gameId = String(request.data?.gameId ?? "").trim();
    if (!gameId) throw new HttpsError("invalid-argument", "gameId is required.");
    const ref = gameRef(gameId);
    // ... lógica original ...
    return { ok: true };
});
