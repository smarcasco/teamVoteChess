import { onCall, HttpsError } from 'firebase-functions/v2/https';
import { FieldValue } from 'firebase-admin/firestore';
import { db } from './index';
import {
  normalizeTeam,
  normalizeVoteDurationSec,
  normalizeBotTeam,
  normalizeGameName,
  normalizeMoveSelectionMode,
  normalizeMaxMovesPerPlayer,
  generateGameCode,
  getUserInfo,
} from './utils';
import { GameDoc, MemberDoc, UserGameIndexDoc } from './types';

export const createGame = onCall(async (request) => {
  const uid = request.auth?.uid;
  if (!uid)
    throw new HttpsError('unauthenticated', 'User must be authenticated.');

  const requestedTeam = normalizeTeam(request.data?.team ?? 'white');
  const noTimeLimit = request.data?.noTimeLimit === true;
  const voteDurationSec = noTimeLimit
    ? 30
    : normalizeVoteDurationSec(request.data?.voteDurationSec);
  const botTeam = normalizeBotTeam(request.data?.botTeam);
  const botLevel =
    typeof request.data?.botLevel === 'number' ? request.data.botLevel : null;
  const gameName = normalizeGameName(request.data?.gameName);
  const moveSelectionMode = normalizeMoveSelectionMode(
    request.data?.moveSelectionMode,
  );
  const maxMovesPerPlayer = normalizeMaxMovesPerPlayer(
    request.data?.maxMovesPerPlayer,
  );
  const restrictedTeamId =
    typeof request.data?.restrictedTeamId === 'string'
      ? request.data.restrictedTeamId
      : null;
  const blindMode = request.data?.blindMode === true;

  if (requestedTeam === 'spectator')
    throw new HttpsError('invalid-argument', 'Creator cannot be spectator.');
  if (botTeam !== null && botTeam === requestedTeam)
    throw new HttpsError(
      'invalid-argument',
      'botTeam cannot be the same as creator team.',
    );

  let gameCode = '';
  let attempts = 0;
  do {
    attempts++;
    gameCode = generateGameCode(6);
    const existing = await db
      .collection('games')
      .where('gameCode', '==', gameCode)
      .limit(1)
      .get();
    if (existing.empty) break;
  } while (attempts < 5);

  if (!gameCode)
    throw new HttpsError('internal', 'Could not generate gameCode.');

  const ref = db.collection('games').doc();
  const gameId = ref.id;
  const { userName, email } = await getUserInfo(uid);
  const { START_FEN } = await import('./utils');

  const game: GameDoc = {
    gameCode,
    gameName,
    status: 'active',
    turn: 'white',
    voteRound: 0,
    voteDurationSec,
    voteDeadline: null,
    noTimeLimit,
    whiteCloserUid: requestedTeam === 'white' ? uid : null,
    blackCloserUid: requestedTeam === 'black' ? uid : null,
    winnerTeam: null,
    drawReason: null,
    finishReason: null,
    createdBy: uid,
    createdAt: FieldValue.serverTimestamp(),
    updatedAt: FieldValue.serverTimestamp(),
    lastMove: null,
    fen: START_FEN,
    pgnMoves: [],
    botTeam,
    botLevel,
    restrictedTeamId,
    blindMode,
    moveSelectionMode,
    maxMovesPerPlayer,
  };

  const batch = db.batch();
  batch.set(ref, game);
  batch.set(ref.collection('members').doc(uid), {
    team: requestedTeam,
    joinedAt: FieldValue.serverTimestamp(),
    userName,
    email,
  } as MemberDoc);
  batch.set(db.collection('users').doc(uid).collection('games').doc(gameId), {
    gameCode,
    team: requestedTeam,
    joinedAt: FieldValue.serverTimestamp(),
    leftAt: null,
  } as UserGameIndexDoc);
  await batch.commit();

  return { ok: true, gameId, gameCode };
});
