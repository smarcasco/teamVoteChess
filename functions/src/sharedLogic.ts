import {
  getFirestore,
  type DocumentReference,
  FieldValue,
  Timestamp,
} from 'firebase-admin/firestore';
import { HttpsError } from 'firebase-functions/v2/https';
import { randomInt } from 'node:crypto';
import {
  applyMoveOnFen,
  resolveStoredVoteDurationSec,
  winnerTeamFromCheckmateFen,
  resolveDrawReasonFromFen,
  START_FEN,
} from './utils';
import { VoteInfo, MoveSelectionMode, RoundVoteHistoryItem } from './types';

const db = getFirestore();

export async function executeRoundClose(
  tx: FirebaseFirestore.Transaction,
  ref: DocumentReference,
  game: {
    turn: 'white' | 'black';
    voteRound: number;
    fen: string | null;
    voteDurationSec?: number;
    moveSelectionMode?: MoveSelectionMode;
    noTimeLimit?: boolean;
  },
  now: number,
  votes: VoteInfo[],
) {
  const voteDurationSec = resolveStoredVoteDurationSec(game.voteDurationSec);
  const teamToPlay = game.turn;
  const currentFen = game.fen?.trim() || START_FEN;

  if (votes.length === 0) {
    const winnerTeam: 'white' | 'black' =
      teamToPlay === 'white' ? 'black' : 'white';
    const loserTeam: 'white' | 'black' = teamToPlay;
    tx.update(ref, {
      status: 'finished',
      winnerTeam,
      drawReason: null,
      finishReason: 'no_move_forfeit',
      voteDeadline: null,
      updatedAt: FieldValue.serverTimestamp(),
    });
    return {
      selectedMove: null,
      tieSize: 0,
      voteCount: 0,
      maxVotes: 0,
      gameFinished: true,
      gameDraw: false,
      drawReason: null,
      finishReason: 'no_move_forfeit',
      winnerTeam,
      loserTeam,
    };
  }

  const countByMove = new Map<string, number>();
  const votesByUid: Record<string, string> = {};
  const userVoteCount: Record<string, number> = {};

  for (const v of votes) {
    const trimmedMove = v.move.trim();
    if (trimmedMove) {
      const count = userVoteCount[v.uid] || 0;
      const key = count === 0 ? v.uid : `${v.uid}_${count}`;
      votesByUid[key] = trimmedMove;
      userVoteCount[v.uid] = count + 1;
    }
    const applied = applyMoveOnFen(currentFen, v.move);
    if (!applied) continue;
    countByMove.set(
      applied.normalizedMove,
      (countByMove.get(applied.normalizedMove) ?? 0) + 1,
    );
  }

  if (countByMove.size === 0) {
    const winnerTeam: 'white' | 'black' =
      teamToPlay === 'white' ? 'black' : 'white';
    const loserTeam: 'white' | 'black' = teamToPlay;
    tx.update(ref, {
      status: 'finished',
      winnerTeam,
      drawReason: null,
      finishReason: 'no_move_forfeit',
      voteDeadline: null,
      updatedAt: FieldValue.serverTimestamp(),
    });
    for (const v of votes) {
      if (v.ref) tx.delete(v.ref);
    }
    return {
      selectedMove: null,
      tieSize: 0,
      voteCount: votes.length,
      maxVotes: 0,
      gameFinished: true,
      gameDraw: false,
      drawReason: null,
      finishReason: 'no_move_forfeit',
      winnerTeam,
      loserTeam,
    };
  }

  const maxVotes = Math.max(...Array.from(countByMove.values()));
  const topMoves = Array.from(countByMove.entries())
    .filter(([, c]) => c === maxVotes)
    .map(([m]) => m);

  if (game.moveSelectionMode === 'opponent_select' && topMoves.length > 1) {
    tx.update(ref, {
      status: 'selection',
      selectionCandidates: topMoves,
      voteDeadline: game.noTimeLimit
        ? null
        : Timestamp.fromMillis(now + voteDurationSec * 1000),
      updatedAt: FieldValue.serverTimestamp(),
    });
    return { status: 'selection', candidates: topMoves };
  }

  const selectedMove = topMoves[randomInt(0, topMoves.length)];
  return await applySelectedMove(
    tx,
    ref,
    game,
    now,
    votes,
    selectedMove,
    topMoves.length,
    maxVotes,
    votesByUid,
    currentFen,
  );
}

export async function applySelectedMove(
  tx: FirebaseFirestore.Transaction,
  ref: DocumentReference,
  game: {
    turn: 'white' | 'black';
    voteRound: number;
    fen: string | null;
    voteDurationSec?: number;
    noTimeLimit?: boolean;
  },
  now: number,
  votes: VoteInfo[],
  selectedMove: string,
  tieSize: number,
  maxVotes: number,
  votesByUid: Record<string, string>,
  currentFen: string,
) {
  const voteDurationSec = resolveStoredVoteDurationSec(game.voteDurationSec);
  const round = game.voteRound;
  const teamToPlay = game.turn;

  const appliedForSelected = applyMoveOnFen(currentFen, selectedMove);
  if (!appliedForSelected)
    throw new HttpsError('internal', 'Selected move is invalid.');

  const fenAfter = appliedForSelected.fenAfter;
  const nextTurn = appliedForSelected.nextTurn;
  const selectedSan = appliedForSelected.san;

  const votesByUidSan: Record<string, string> = {};
  const userVoteCount: Record<string, number> = {};
  for (const v of votes) {
    const applied = applyMoveOnFen(currentFen, v.move);
    if (applied) {
      const count = userVoteCount[v.uid] || 0;
      const key = count === 0 ? v.uid : `${v.uid}_${count}`;
      votesByUidSan[key] = applied.san;
      userVoteCount[v.uid] = count + 1;
    }
  }

  const winnerTeam = winnerTeamFromCheckmateFen(fenAfter);
  const drawReason =
    winnerTeam == null ? resolveDrawReasonFromFen(fenAfter) : null;
  const gameDraw = drawReason != null;

  const moveRef = ref.collection('moves').doc(String(round));
  tx.set(moveRef, {
    round,
    team: teamToPlay,
    move: selectedMove,
    votesByUid,
    appliedAt: FieldValue.serverTimestamp(),
    fenAfter,
    maxVotes,
    tieSize,
  });

  const historyItem: RoundVoteHistoryItem = {
    round,
    team: teamToPlay,
    selectedMove: selectedSan,
    votesByUid: votesByUidSan,
  };

  tx.update(
    ref,
    winnerTeam == null && !gameDraw
      ? {
          status: 'active',
          lastMove: selectedMove,
          fen: fenAfter,
          turn: nextTurn,
          voteRound: round + 1,
          voteDeadline: game.noTimeLimit
            ? null
            : Timestamp.fromMillis(now + voteDurationSec * 1000),
          pgnMoves: FieldValue.arrayUnion(selectedSan),
          roundVotesHistory: FieldValue.arrayUnion(historyItem),
          drawReason: null,
          finishReason: null,
          updatedAt: FieldValue.serverTimestamp(),
          selectionCandidates: null,
        }
      : {
          lastMove: selectedMove,
          fen: fenAfter,
          turn: nextTurn,
          status: 'finished',
          winnerTeam,
          pgnMoves: FieldValue.arrayUnion(selectedSan),
          roundVotesHistory: FieldValue.arrayUnion(historyItem),
          drawReason,
          finishReason: winnerTeam != null ? 'checkmate' : 'draw',
          voteDeadline: null,
          updatedAt: FieldValue.serverTimestamp(),
          selectionCandidates: null,
        },
  );

  for (const v of votes) {
    if (v.ref) tx.delete(v.ref);
  }

  return {
    selectedMove,
    tieSize,
    voteCount: votes.length,
    maxVotes,
    gameFinished: winnerTeam != null || gameDraw,
    gameDraw,
    drawReason,
    finishReason: winnerTeam != null ? 'checkmate' : gameDraw ? 'draw' : null,
    winnerTeam,
    loserTeam:
      winnerTeam == null ? null : winnerTeam === 'white' ? 'black' : 'white',
  };
}
