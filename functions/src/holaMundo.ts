import { onCall } from "firebase-functions/v2/https";

export const holaMundo = onCall(async (request) => {
    return { message: "Hola, Mundo!" };
});
