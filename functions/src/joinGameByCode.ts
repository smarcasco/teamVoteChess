import { onCall, HttpsError } from 'firebase-functions/v2/https';
import { FieldValue } from 'firebase-admin/firestore';
import { db } from './index';
import {
  normalizeTeam,
  normalizeGameCode,
  getUserInfo,
  gameRef,
} from './utils';
import { MemberDoc, UserGameIndexDoc } from './types';

export const joinGameByCode = onCall(async (request) => {
  const uid = request.auth?.uid;
  if (!uid)
    throw new HttpsError('unauthenticated', 'User must be authenticated.');
  const gameCode = normalizeGameCode(request.data?.gameCode);
  const team = normalizeTeam(request.data?.team ?? 'spectator');

  const snap = await db
    .collection('games')
    .where('gameCode', '==', gameCode)
    .limit(1)
    .get();
  if (snap.empty) throw new HttpsError('not-found', 'Game not found.');

  const gameDoc = snap.docs[0];
  const gameId = gameDoc.id;
  const ref = gameRef(gameId);
  const { userName, email } = await getUserInfo(uid);

  const joinedTeam = await db.runTransaction(async (tx) => {
    const g = await tx.get(ref);
    if (!g.exists) throw new HttpsError('not-found', 'Game not found.');
    const game = g.data() as any;

    if (game.status === 'finished') return 'spectator';
    if (game.status !== 'active')
      throw new HttpsError('failed-precondition', 'Game is not joinable.');
    if (game.voteRound > 0 && (team === 'white' || team === 'black'))
      throw new HttpsError(
        'failed-precondition',
        'Cannot join as a player once the game has started.',
      );
    if (game.botTeam && team === game.botTeam)
      throw new HttpsError(
        'failed-precondition',
        'Cannot join as the bot team.',
      );

    tx.set(ref.collection('members').doc(uid), {
      team,
      joinedAt: FieldValue.serverTimestamp(),
      userName,
      email,
    } as MemberDoc);
    tx.set(db.collection('users').doc(uid).collection('games').doc(gameId), {
      gameCode,
      team,
      joinedAt: FieldValue.serverTimestamp(),
      leftAt: null,
    } as UserGameIndexDoc);

    if (team === 'white' && !game.whiteCloserUid)
      tx.update(ref, {
        whiteCloserUid: uid,
        updatedAt: FieldValue.serverTimestamp(),
      });
    if (team === 'black' && !game.blackCloserUid)
      tx.update(ref, {
        blackCloserUid: uid,
        updatedAt: FieldValue.serverTimestamp(),
      });

    return team;
  });
  return { ok: true, gameId, playerTeam: joinedTeam };
});
