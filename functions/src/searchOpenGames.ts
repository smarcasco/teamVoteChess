import { onCall, HttpsError } from 'firebase-functions/v2/https';
import { Timestamp } from 'firebase-admin/firestore';
import { db } from './index';

export const searchOpenGames = onCall(async (request) => {
  const uid = request.auth?.uid;
  if (!uid)
    throw new HttpsError('unauthenticated', 'User must be authenticated.');
  const oneHourAgo = Timestamp.fromMillis(Date.now() - 60 * 60 * 1000);
  const snap = await db
    .collection('games')
    .where('status', '==', 'active')
    .where('voteRound', '==', 0)
    .where('createdAt', '>=', oneHourAgo)
    .orderBy('createdAt', 'desc')
    .limit(30)
    .get();
  const games = snap.docs.map((doc) => {
    const data = doc.data();
    return {
      gameId: doc.id,
      gameCode: data.gameCode,
      gameName: data.gameName,
      botTeam: data.botTeam,
      createdAtMs: data.createdAt?.toMillis?.() ?? 0,
    };
  });
  return { ok: true, games };
});
