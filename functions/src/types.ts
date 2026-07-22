import { Timestamp, type DocumentReference } from 'firebase-admin/firestore';
import { HttpsError } from 'firebase-functions/v2/https';

export type Team = 'white' | 'black' | 'spectator';
export type GameStatus = 'active' | 'finished';
export type DrawReason =
  | 'stalemate'
  | 'threefold_repetition'
  | 'insufficient_material'
  | 'fifty_move'
  | 'draw';
export type FinishReason =
  'no_move_forfeit' | 'checkmate' | 'draw' | 'abandoned' | 'resign' | null;

export interface RoundVoteHistoryItem {
  round: number;
  team: string;
  selectedMove: string;
  votesByUid: Record<string, string>;
}

export type MoveSelectionMode = 'random' | 'opponent_select';

export interface GameDoc {
  gameCode: string;
  gameName: string;
  status: GameStatus | 'selection';
  turn: 'white' | 'black';
  voteRound: number;
  voteDurationSec: number;
  voteDeadline: Timestamp | null;
  noTimeLimit?: boolean;
  whiteCloserUid: string | null;
  blackCloserUid: string | null;
  winnerTeam: 'white' | 'black' | null;
  drawReason: DrawReason | null;
  finishReason: FinishReason;
  createdBy: string;
  createdAt: any;
  updatedAt: any;
  lastMove: string | null;
  fen: string | null;
  pgnMoves: string[];
  botTeam: 'white' | 'black' | null;
  botLevel: number | null;
  restrictedTeamId: string | null;
  blindMode?: boolean;
  skippedPlayers?: string[];
  roundVotesHistory?: RoundVoteHistoryItem[];
  moveSelectionMode?: MoveSelectionMode;
  selectionCandidates?: string[];
  maxMovesPerPlayer?: number | null;
  resignVotesWhite?: string[];
  resignVotesBlack?: string[];
}

export interface MemberDoc {
  team: Team;
  joinedAt: any;
  userName: string;
  email?: string;
}

export interface UserGameIndexDoc {
  gameCode: string;
  team: Team;
  joinedAt: any;
  leftAt: Timestamp | null;
}

export interface VoteDoc {
  round: number;
  uid: string;
  team: 'white' | 'black';
  move: string;
  userName: string;
  createdAt: any;
}

export interface InboxMessageDoc {
  receivedAt: any;
  emisor: string;
  asunto: string;
  mensaje: string;
}

export interface AppliedMove {
  normalizedMove: string;
  san: string;
  fenAfter: string;
  nextTurn: 'white' | 'black';
}

export interface VoteInfo {
  uid: string;
  move: string;
  userName: string;
  ref?: DocumentReference;
}

export function requireAuthUid(uid?: string): string {
  if (!uid) {
    throw new HttpsError('unauthenticated', 'User must be authenticated.');
  }
  return uid;
}
