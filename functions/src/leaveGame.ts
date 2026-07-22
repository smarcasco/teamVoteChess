import { onCall, HttpsError } from 'firebase-functions/v2/https';
import { FieldValue } from 'firebase-admin/firestore';
import { db } from './index';
import { gameRef } from './utils';

export const leaveGame = onCall(async (request) => {
  const uid = request.auth?.uid;
  if (!uid)
    throw new HttpsError('unauthenticated', 'User must be authenticated.');
  const gameId = String(request.data?.gameId ?? '').trim();
  const ref = gameRef(gameId);
  await db.runTransaction(async (tx) => {
    tx.set(
      db.collection('users').doc(uid).collection('games').doc(gameId),
      { leftAt: FieldValue.serverTimestamp() },
      { merge: true },
    );
    tx.set(
      ref.collection('members').doc(uid),
      { leftAt: FieldValue.serverTimestamp() },
      { merge: true },
    );
  });
  return { ok: true, left: true };
});
