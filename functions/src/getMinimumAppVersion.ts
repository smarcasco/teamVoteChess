import { onCall } from "firebase-functions/v2/https";

export const getMinimumAppVersion = onCall(async () => {
    return { ok: true, minimumVersion: "0.2.8" };
});
