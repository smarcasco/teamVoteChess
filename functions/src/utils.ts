import { getFirestore, type DocumentReference } from 'firebase-admin/firestore';
import { HttpsError } from 'firebase-functions/v2/https';
import { randomInt } from 'node:crypto';
import { Chess } from 'chess.js';
import { Team, MoveSelectionMode, AppliedMove } from './types';

const db = getFirestore();

export const START_FEN = new Chess().fen();

export function normalizeTeam(value: unknown): Team {
  if (value === 'white' || value === 'black' || value === 'spectator')
    return value;
  throw new HttpsError(
    'invalid-argument',
    'team must be white, black or spectator.',
  );
}

export function normalizeMove(value: unknown): string {
  if (typeof value !== 'string') {
    throw new HttpsError('invalid-argument', 'move must be string.');
  }
  const move = value.trim();
  if (move.length < 2 || move.length > 12) {
    throw new HttpsError('invalid-argument', 'move length is invalid.');
  }
  return move;
}

export function normalizeGameCode(value: unknown): string {
  if (typeof value !== 'string') {
    throw new HttpsError('invalid-argument', 'gameCode must be string.');
  }
  const code = value.trim().toUpperCase();
  if (!/^[A-Z2-9]{4,10}$/.test(code)) {
    throw new HttpsError('invalid-argument', 'gameCode format is invalid.');
  }
  return code;
}

export function normalizeVoteDurationSec(value: unknown): number {
  if (value == null) return 30;
  const n = Number(value);
  if (!Number.isFinite(n) || (n !== 0 && (n < 10 || n > 604800))) {
    throw new HttpsError(
      'invalid-argument',
      'voteDurationSec must be between 10 and 604800.',
    );
  }
  return Math.floor(n);
}

export function resolveStoredVoteDurationSec(value: unknown): number {
  const n = Number(value);
  if (!Number.isFinite(n) || (n !== 0 && (n < 10 || n > 604800))) return 30;
  return Math.floor(n);
}

export function normalizeBotTeam(value: unknown): 'white' | 'black' | null {
  if (value === 'white' || value === 'black') return value;
  return null;
}

export function normalizeGameName(value: unknown): string {
  if (typeof value !== 'string') return '';
  return value.trim().slice(0, 50);
}

export function generateGameCode(length = 6): string {
  const alphabet = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';
  let out = '';
  for (let i = 0; i < length; i++) {
    out += alphabet[randomInt(0, alphabet.length)];
  }
  return out;
}

export async function getUserInfo(
  uid: string,
): Promise<{ userName: string; email: string }> {
  const profile = await db.collection('users').doc(uid).get();
  const name = profile.get('name');
  const lastName = profile.get('lastName');
  const email = profile.get('email') || '';
  const display = [name, lastName]
    .filter((part) => typeof part === 'string' && part.trim().length > 0)
    .join(' ')
    .trim();
  return {
    userName: display,
    email: email,
  };
}

export async function getUserDisplayName(uid: string): Promise<string> {
  const { userName } = await getUserInfo(uid);
  return userName || uid;
}

export function requireAuthUid(uid?: string): string {
  if (!uid) {
    throw new HttpsError('unauthenticated', 'User must be authenticated.');
  }
  return uid;
}

export function gameRef(gameId: string): DocumentReference {
  return db.collection('games').doc(gameId);
}

export function applyMoveOnFen(
  fen: string,
  rawMove: string,
): AppliedMove | null {
  const trimmed = rawMove.trim();
  if (!trimmed) return null;

  const chess = new Chess(fen);
  let moveResult: ReturnType<Chess['move']> | null = null;

  const lan = /^([a-h][1-8])([a-h][1-8])([qrbn])?$/i.exec(trimmed);
  if (lan) {
    moveResult = chess.move({
      from: lan[1].toLowerCase(),
      to: lan[2].toLowerCase(),
      promotion: lan[3]?.toLowerCase() as 'q' | 'r' | 'b' | 'n' | undefined,
    });
  }

  if (!moveResult) {
    try {
      moveResult = chess.move(trimmed as Parameters<Chess['move']>[0]);
    } catch {
      moveResult = null;
    }
  }

  if (!moveResult) return null;

  return {
    normalizedMove: `${moveResult.from}${moveResult.to}${moveResult.promotion ?? ''}`,
    san: moveResult.san,
    fenAfter: chess.fen(),
    nextTurn: chess.turn() === 'w' ? 'white' : 'black',
  };
}

export function winnerTeamFromCheckmateFen(
  fen: string,
): 'white' | 'black' | null {
  const chess = new Chess(fen);
  if (!chess.isCheckmate()) return null;
  return chess.turn() === 'w' ? 'black' : 'white';
}

export function resolveDrawReasonFromFen(fen: string) {
  const chess = new Chess(fen);
  if (!chess.isDraw()) return null;
  if (chess.isStalemate()) return 'stalemate';
  if (chess.isThreefoldRepetition()) return 'threefold_repetition';
  if (chess.isInsufficientMaterial()) return 'insufficient_material';
  if (chess.isDrawByFiftyMoves()) return 'fifty_move';
  return 'draw';
}

export function normalizeMoveSelectionMode(value: unknown): MoveSelectionMode {
  if (value === 'opponent_select') return 'opponent_select';
  return 'random';
}

export function normalizeMaxMovesPerPlayer(value: unknown): number | null {
  if (value === 1 || value === 2 || value === 3) return value;
  return null;
}
