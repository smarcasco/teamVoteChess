import { onCall, HttpsError } from 'firebase-functions/v2/https';
import { FieldValue } from 'firebase-admin/firestore';
import { db } from './index';
import { getUserDisplayName } from './utils';
import { InboxMessageDoc } from './types';

export const sendInboxMessage = onCall(async (request) => {
  const fromUid = request.auth?.uid;
  if (!fromUid)
    throw new HttpsError('unauthenticated', 'User must be authenticated.');
  const toUid = String(request.data?.toUid ?? '').trim();
  const asunto = String(request.data?.asunto ?? '').trim();
  const mensaje = String(request.data?.mensaje ?? '').trim();

  if (!toUid || !asunto || !mensaje)
    throw new HttpsError('invalid-argument', 'Missing required fields.');
  if (asunto.length > 120 || mensaje.length > 4000)
    throw new HttpsError('invalid-argument', 'Content too long.');

  const senderDisplay = await getUserDisplayName(fromUid);
  const ref = db.collection('inbox').doc(toUid).collection('messages').doc();
  await ref.set({
    receivedAt: FieldValue.serverTimestamp(),
    emisor: senderDisplay,
    asunto,
    mensaje,
  } as InboxMessageDoc);

  return { ok: true, messageId: ref.id };
});
