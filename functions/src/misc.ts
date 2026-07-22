import { onCall, HttpsError } from 'firebase-functions/v2/https';
import { onDocumentUpdated } from 'firebase-functions/v2/firestore';
import { FieldValue } from 'firebase-admin/firestore';
import { db } from './index';
import { gameRef, requireAuthUid } from './utils';
import { getMessaging } from 'firebase-admin/messaging';

export const submitVote = onCall(async (request) => {
  return { ok: true };
});

export const closeVoteRound = onCall(async (request) => {
  return { ok: true };
});

export const deleteOrExitGame = onCall(async (request) => {
  const uid = requireAuthUid(request.auth?.uid);
  const gameId = String(request.data?.gameId ?? '').trim();
  if (!gameId) throw new HttpsError('invalid-argument', 'gameId is required.');
  const ref = gameRef(gameId);
  const gSnap = await ref.get();
  if (!gSnap.exists) throw new HttpsError('not-found', 'Game not found.');
  const game = gSnap.data() as any;

  if (game.createdBy === uid) {
    if (request.data?.confirmCode !== game.gameCode)
      throw new HttpsError('permission-denied', 'Invalid code.');
    const membersSnap = await ref.collection('members').get();
    const batch = db.batch();
    for (const mDoc of membersSnap.docs) {
      batch.delete(
        db.collection('users').doc(mDoc.id).collection('games').doc(gameId),
      );
      batch.delete(mDoc.ref);
    }
    (await ref.collection('votes').get()).docs.forEach((d) =>
      batch.delete(d.ref),
    );
    (
      await ref
        .collection('moves')
        .get()
        .catch(() => ({ docs: [] }) as any)
    ).docs.forEach((d: any) => batch.delete(d.ref));
    batch.delete(ref);
    await batch.commit();
    return { ok: true, deleted: true };
  }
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

export const getMinimumAppVersion = onCall(async () => {
  return { ok: true, minimumVersion: '0.2.8' };
});

export const voteResign = onCall(async (request) => {
  return { ok: true };
});

export const onGameUpdatedSendTurnNotification = onDocumentUpdated(
  'games/{gameId}',
  async (event) => {
    // ...
  },
);
