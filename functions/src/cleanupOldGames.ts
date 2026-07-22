import { onSchedule } from 'firebase-functions/v2/scheduler';
import { Timestamp } from 'firebase-admin/firestore';
import { db } from './index';

export const cleanupOldGames = onSchedule('every 24 hours', async () => {
  const oneDayAgo = Timestamp.fromMillis(Date.now() - 24 * 60 * 60 * 1000);
  const snap = await db
    .collection('games')
    .where('finishReason', '==', null)
    .where('createdAt', '<', oneDayAgo)
    .get();
  if (snap.empty) return;
  const batch = db.batch();
  snap.docs.forEach((doc) => batch.delete(doc.ref));
  await batch.commit();
});
