import { onCall, HttpsError } from "firebase-functions/v2/https";
import { getFirestore, type DocumentReference } from "firebase-admin/firestore";
import * as index from "./index";

const db = getFirestore();

function requireAuthUid(uid?: string): string {
  if (!uid) {
    throw new HttpsError("unauthenticated", "User must be authenticated.");
  }
  return uid;
}

function gameRef(gameId: string): DocumentReference {
  return db.collection("games").doc(gameId);
}

// ---------------------------------------------------------------------------
// jumpPlayer: Allows the creator to skip a player's turn (reduces total needed votes).
// ---------------------------------------------------------------------------
export const jumpPlayer = onCall(async (request) => {
  const uid = requireAuthUid(request.auth?.uid);
  const gameId = String(request.data?.gameId ?? "").trim();
  const userIdToSkip = String(request.data?.userId ?? "").trim();

  if (!gameId || !userIdToSkip) {
    throw new HttpsError("invalid-argument", "gameId and userId are required.");
  }

  const ref = gameRef(gameId);

  const result = await db.runTransaction(async (tx) => {
    const gSnap = await tx.get(ref);
    if (!gSnap.exists) throw new HttpsError("not-found", "Game not found.");

    const game = gSnap.data() as any;

    if (game.createdBy !== uid) {
      throw new HttpsError("permission-denied", "Only game creator can skip players.");
    }

    if (game.status !== "active" && game.status !== "selection") {
      throw new HttpsError("failed-precondition", "Game is not active.");
    }
    if (game.voteRound < 1) {
      throw new HttpsError("failed-precondition", "Game has not started.");
    }

    const skippedPlayers = game.skippedPlayers || [];
    if (!skippedPlayers.includes(userIdToSkip)) {
      skippedPlayers.push(userIdToSkip);
      tx.update(ref, { skippedPlayers });
      game.skippedPlayers = skippedPlayers;
    }

    const teamMembersSnap = await tx.get(ref.collection("members").where("team", "==", game.turn));
    const activeTeamMembers = teamMembersSnap.docs.map(d => d.id);
    const activeSkippedCount = skippedPlayers.filter((id: string) => activeTeamMembers.includes(id)).length;

    const maxMovesPerPlayer = game.maxMovesPerPlayer || 1;
    const activeTeamSize = teamMembersSnap.size - activeSkippedCount;
    const totalPossibleVotes = Math.max(0, activeTeamSize * maxMovesPerPlayer);

    const currentTeamVotesSnap = await tx.get(
      ref.collection("votes").where("round", "==", game.voteRound).where("team", "==", game.turn)
    );

    const isLastVote = currentTeamVotesSnap.size >= totalPossibleVotes;

    if (isLastVote && currentTeamVotesSnap.size > 0 && !game.noTimeLimit) {
      const now = Date.now();
      const votes: any[] = currentTeamVotesSnap.docs.map((d) => ({
        uid: d.get("uid") || d.id,
        move: d.get("move"),
        userName: d.get("userName"),
        ref: d.ref,
      }));

      if (game.status === "selection") {
        return { ok: true, skipped: true, autoClosed: false };
      } else {
        return await index.executeRoundClose(tx, ref, game, now, votes);
      }
    }

    return { ok: true, skipped: true, autoClosed: false };
  });

  return { ok: true, ...result };
});
