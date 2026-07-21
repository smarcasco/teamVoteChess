// Version 1.0.2 - Updated minimumAppVersion to 0.2.6
import { onCall, HttpsError } from "firebase-functions/v2/https";
import { onSchedule } from "firebase-functions/v2/scheduler";
import { onDocumentUpdated } from "firebase-functions/v2/firestore";
import { setGlobalOptions } from "firebase-functions/v2";
import { initializeApp } from "firebase-admin/app";
import { getMessaging } from "firebase-admin/messaging";
import {
  getFirestore,
  FieldValue,
  Timestamp,
  type DocumentReference,
} from "firebase-admin/firestore";
import { randomInt } from "node:crypto";
import { Chess } from "chess.js";

initializeApp();
setGlobalOptions({ region: "europe-west1", maxInstances: 10 });

const db = getFirestore();
const START_FEN = new Chess().fen();

type Team = "white" | "black" | "spectator";
type GameStatus = "active" | "finished";
type DrawReason = "stalemate" | "threefold_repetition" | "insufficient_material" | "fifty_move" | "draw";
type FinishReason = "no_move_forfeit" | "checkmate" | "draw" | "abandoned" | "resign" | null;

interface RoundVoteHistoryItem {
  round: number;
  team: string;
  selectedMove: string;
  votesByUid: Record<string, string>;
}

type MoveSelectionMode = "random" | "opponent_select";

interface GameDoc {
  gameCode: string;
  gameName: string;
  status: GameStatus | "selection";
  turn: "white" | "black";
  voteRound: number;
  voteDurationSec: number;
  voteDeadline: Timestamp | null;
  noTimeLimit?: boolean;
  whiteCloserUid: string | null;
  blackCloserUid: string | null;
  winnerTeam: "white" | "black" | null;
  drawReason: DrawReason | null;
  finishReason: FinishReason;
  createdBy: string;
  createdAt: FirebaseFirestore.FieldValue;
  updatedAt: FirebaseFirestore.FieldValue;
  lastMove: string | null;
  fen: string | null;
  pgnMoves: string[];
  botTeam: "white" | "black" | null;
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

interface MemberDoc {
  team: Team;
  joinedAt: FirebaseFirestore.FieldValue;
  userName: string;
  email?: string;
}

interface UserGameIndexDoc {
  gameCode: string;
  team: Team;
  joinedAt: FirebaseFirestore.FieldValue;
  leftAt: FirebaseFirestore.Timestamp | null;
}

interface VoteDoc {
  round: number;
  uid: string;
  team: "white" | "black";
  move: string;
  userName: string;
  createdAt: FirebaseFirestore.FieldValue;
}

interface InboxMessageDoc {
  receivedAt: FirebaseFirestore.FieldValue;
  emisor: string;
  asunto: string;
  mensaje: string;
}

interface AppliedMove {
  normalizedMove: string;
  san: string;
  fenAfter: string;
  nextTurn: "white" | "black";
}

interface VoteInfo {
  uid: string;
  move: string;
  userName: string;
  ref?: DocumentReference;
}

function requireAuthUid(uid?: string): string {
  if (!uid) {
    throw new HttpsError("unauthenticated", "User must be authenticated.");
  }
  return uid;
}

function normalizeTeam(value: unknown): Team {
  if (value === "white" || value === "black" || value === "spectator") return value;
  throw new HttpsError("invalid-argument", "team must be white, black or spectator.");
}

function normalizeMove(value: unknown): string {
  if (typeof value !== "string") {
    throw new HttpsError("invalid-argument", "move must be string.");
  }
  const move = value.trim();
  if (move.length < 2 || move.length > 12) {
    throw new HttpsError("invalid-argument", "move length is invalid.");
  }
  return move;
}

function normalizeGameCode(value: unknown): string {
  if (typeof value !== "string") {
    throw new HttpsError("invalid-argument", "gameCode must be string.");
  }
  const code = value.trim().toUpperCase();
  if (!/^[A-Z2-9]{4,10}$/.test(code)) {
    throw new HttpsError("invalid-argument", "gameCode format is invalid.");
  }
  return code;
}

function normalizeVoteDurationSec(value: unknown): number {
  if (value == null) return 30;
  const n = Number(value);
  // Allowed up to 1 week (604800 seconds)
  if (!Number.isFinite(n) || (n !== 0 && (n < 10 || n > 604800))) {
    throw new HttpsError("invalid-argument", "voteDurationSec must be between 10 and 604800.");
  }
  return Math.floor(n);
}

function resolveStoredVoteDurationSec(value: unknown): number {
  const n = Number(value);
  // Allowed up to 1 week (604800 seconds)
  if (!Number.isFinite(n) || (n !== 0 && (n < 10 || n > 604800))) return 30;
  return Math.floor(n);
}

function normalizeBotTeam(value: unknown): "white" | "black" | null {
  if (value === "white" || value === "black") return value;
  return null;
}

function normalizeGameName(value: unknown): string {
  if (typeof value !== "string") return "";
  return value.trim().slice(0, 50);
}

function generateGameCode(length = 6): string {
  const alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
  let out = "";
  for (let i = 0; i < length; i++) {
    out += alphabet[randomInt(0, alphabet.length)];
  }
  return out;
}

async function getUserInfo(uid: string): Promise<{ userName: string; email: string }> {
  const profile = await db.collection("users").doc(uid).get();
  const name = profile.get("name");
  const lastName = profile.get("lastName");
  const email = profile.get("email") || "";
  const display = [name, lastName]
    .filter((part) => typeof part === "string" && part.trim().length > 0)
    .join(" ")
    .trim();
  return {
    userName: display, // Can be empty if no name set
    email: email,
  };
}

async function getUserDisplayName(uid: string): Promise<string> {
  const { userName } = await getUserInfo(uid);
  return userName || uid;
}

function gameRef(gameId: string): DocumentReference {
  return db.collection("games").doc(gameId);
}

function applyMoveOnFen(fen: string, rawMove: string): AppliedMove | null {
  const trimmed = rawMove.trim();
  if (!trimmed) return null;

  const chess = new Chess(fen);
  let moveResult: ReturnType<Chess["move"]> | null = null;

  const lan = /^([a-h][1-8])([a-h][1-8])([qrbn])?$/i.exec(trimmed);
  if (lan) {
    moveResult = chess.move({
      from: lan[1].toLowerCase(),
      to: lan[2].toLowerCase(),
      promotion: (lan[3]?.toLowerCase() as "q" | "r" | "b" | "n" | undefined),
    });
  }

  if (!moveResult) {
    try {
      moveResult = chess.move(trimmed as Parameters<Chess["move"]>[0]);
    } catch {
      moveResult = null;
    }
  }

  if (!moveResult) {
    return null;
  }

  return {
    normalizedMove: `${moveResult.from}${moveResult.to}${moveResult.promotion ?? ""}`,
    san: moveResult.san,
    fenAfter: chess.fen(),
    nextTurn: chess.turn() === "w" ? "white" : "black",
  };
}

function winnerTeamFromCheckmateFen(fen: string): "white" | "black" | null {
  const chess = new Chess(fen);
  if (!chess.isCheckmate()) {
    return null;
  }
  // If side-to-move is checkmated, the winner is the opposite color.
  return chess.turn() === "w" ? "black" : "white";
}

function resolveDrawReasonFromFen(fen: string): DrawReason | null {
  const chess = new Chess(fen);
  if (!chess.isDraw()) {
    return null;
  }
  if (chess.isStalemate()) {
    return "stalemate";
  }
  if (chess.isThreefoldRepetition()) {
    return "threefold_repetition";
  }
  if (chess.isInsufficientMaterial()) {
    return "insufficient_material";
  }
  if (chess.isDrawByFiftyMoves()) {
    return "fifty_move";
  }
  return "draw";
}

function normalizeMoveSelectionMode(value: unknown): MoveSelectionMode {
  if (value === "opponent_select") return "opponent_select";
  return "random";
}

function normalizeMaxMovesPerPlayer(value: unknown): number | null {
  if (value === 1 || value === 2 || value === 3) return value;
  return null;
}

export const createGame = onCall(async (request) => {
  const uid = requireAuthUid(request.auth?.uid);
  const requestedTeam = normalizeTeam(request.data?.team ?? "white");
  const noTimeLimit = request.data?.noTimeLimit === true;
  const voteDurationSec = noTimeLimit ? 30 : normalizeVoteDurationSec(request.data?.voteDurationSec);
  const botTeam = normalizeBotTeam(request.data?.botTeam);
  const botLevel = typeof request.data?.botLevel === "number" ? request.data.botLevel : null;
  const gameName = normalizeGameName(request.data?.gameName);
  const moveSelectionMode = normalizeMoveSelectionMode(request.data?.moveSelectionMode);
  const maxMovesPerPlayer = normalizeMaxMovesPerPlayer(request.data?.maxMovesPerPlayer);
  const restrictedTeamId = typeof request.data?.restrictedTeamId === "string" ? request.data.restrictedTeamId : null;
  const blindMode = request.data?.blindMode === true;

  if (requestedTeam === "spectator") {
    throw new HttpsError("invalid-argument", "Creator cannot be spectator.");
  }

  if (botTeam !== null && botTeam === requestedTeam) {
    throw new HttpsError("invalid-argument", "botTeam cannot be the same as creator team.");
  }

  let gameCode = "";
  let attempts = 0;
  do {
    attempts++;
    gameCode = generateGameCode(6);
    const existing = await db.collection("games")
      .where("gameCode", "==", gameCode)
      .limit(1)
      .get();
    if (existing.empty) break;
  } while (attempts < 5);

  if (!gameCode) {
    throw new HttpsError("internal", "Could not generate gameCode.");
  }

  const ref = db.collection("games").doc();
  const gameId = ref.id;

  const { userName, email } = await getUserInfo(uid);

  const game: GameDoc = {
    gameCode,
    gameName,
    status: "active",
    turn: "white",
    voteRound: 0,
    voteDurationSec,
    voteDeadline: null,
    noTimeLimit,
    whiteCloserUid: requestedTeam === "white" ? uid : null,
    blackCloserUid: requestedTeam === "black" ? uid : null,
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

  const member: MemberDoc = {
    team: requestedTeam,
    joinedAt: FieldValue.serverTimestamp(),
    userName,
    email,
  };

  const batch = db.batch();
  batch.set(ref, game);
  batch.set(ref.collection("members").doc(uid), member);
  batch.set(db.collection("users").doc(uid).collection("games").doc(gameId), {
    gameCode,
    team: requestedTeam,
    joinedAt: FieldValue.serverTimestamp(),
    // leftAt explicitly null for easier querying (leftAt == null means still present)
    leftAt: null,
  } satisfies UserGameIndexDoc);
  await batch.commit();

  return { ok: true, gameId, gameCode };
});

export const joinGameByCode = onCall(async (request) => {
  const uid = requireAuthUid(request.auth?.uid);
  const gameCode = normalizeGameCode(request.data?.gameCode);
  const team = normalizeTeam(request.data?.team ?? "spectator");

  const snap = await db.collection("games")
    .where("gameCode", "==", gameCode)
    .limit(1)
    .get();

  if (snap.empty) {
    throw new HttpsError("not-found", "Game not found.");
  }

  const gameDoc = snap.docs[0];
  const gameId = gameDoc.id;
  const ref = gameRef(gameId);

  const { userName, email } = await getUserInfo(uid);

  const joinedTeam = await db.runTransaction(async (tx) => {
    const g = await tx.get(ref);
    if (!g.exists) throw new HttpsError("not-found", "Game not found.");
    const game = g.data() as {
      status: GameStatus;
      whiteCloserUid?: string | null;
      blackCloserUid?: string | null;
      botTeam?: "white" | "black" | null;
      voteRound: number;
    };

    // Finished games can still be opened by code in read-only spectator mode.
    if (game.status === "finished") {
      return "spectator" as Team;
    }

    if (game.status !== "active") {
      throw new HttpsError("failed-precondition", "Game is not joinable.");
    }

    // Restriction: Cannot join as a player if the game has already started.
    if (game.voteRound > 0 && (team === "white" || team === "black")) {
      throw new HttpsError("failed-precondition", "Cannot join as a player once the game has started.");
    }

    // Block joining as the bot team.
    if (game.botTeam && team === game.botTeam) {
      throw new HttpsError("failed-precondition", "Cannot join as the bot team.");
    }

    const mRef = ref.collection("members").doc(uid);
    tx.set(mRef, {
      team,
      joinedAt: FieldValue.serverTimestamp(),
      userName,
      email,
    } satisfies MemberDoc);

    tx.set(db.collection("users").doc(uid).collection("games").doc(gameId), {
      gameCode,
      team,
      joinedAt: FieldValue.serverTimestamp(),
      // leftAt explicitly null for easier querying (leftAt == null means still present)
      leftAt: null,
    } satisfies UserGameIndexDoc);

    if (team === "white" && !game.whiteCloserUid) {
      tx.update(ref, { whiteCloserUid: uid, updatedAt: FieldValue.serverTimestamp() });
    }
    if (team === "black" && !game.blackCloserUid) {
      tx.update(ref, { blackCloserUid: uid, updatedAt: FieldValue.serverTimestamp() });
    }

    return team;
  });

  return { ok: true, gameId, playerTeam: joinedTeam };
});

export const sendInboxMessage = onCall(async (request) => {
  const fromUid = requireAuthUid(request.auth?.uid);
  const toUid = String(request.data?.toUid ?? "").trim();
  const asunto = String(request.data?.asunto ?? "").trim();
  const mensaje = String(request.data?.mensaje ?? "").trim();

  if (!toUid) {
    throw new HttpsError("invalid-argument", "toUid is required.");
  }
  if (!asunto) {
    throw new HttpsError("invalid-argument", "asunto is required.");
  }
  if (!mensaje) {
    throw new HttpsError("invalid-argument", "mensaje is required.");
  }
  if (asunto.length > 120) {
    throw new HttpsError("invalid-argument", "asunto is too long.");
  }
  if (mensaje.length > 4000) {
    throw new HttpsError("invalid-argument", "mensaje is too long.");
  }

  const senderDisplay = await getUserDisplayName(fromUid);

  const data: InboxMessageDoc = {
    receivedAt: FieldValue.serverTimestamp(),
    emisor: senderDisplay,
    asunto,
    mensaje,
  };

  const ref = db.collection("inbox").doc(toUid).collection("messages").doc();
  await ref.set(data);

  return { ok: true, messageId: ref.id };
});

// ---------------------------------------------------------------------------
// Shared helper: tallies votes, applies the winning move and updates the game.
// Refactored to accept votes directly to ensure "reads before writes" in transactions.
// ---------------------------------------------------------------------------
async function executeRoundClose(
  tx: FirebaseFirestore.Transaction,
  ref: DocumentReference,
  game: {
    turn: "white" | "black";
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
  const round = game.voteRound;
  const teamToPlay = game.turn;
  const currentFen = game.fen?.trim() || START_FEN;

  if (votes.length === 0) {
    const winnerTeam: "white" | "black" = teamToPlay === "white" ? "black" : "white";
    const loserTeam: "white" | "black" = teamToPlay;
    tx.update(ref, {
      status: "finished",
      winnerTeam,
      drawReason: null,
      finishReason: "no_move_forfeit",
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
      finishReason: "no_move_forfeit",
      winnerTeam,
      loserTeam,
    };
  }

  const countByMove = new Map<string, number>();
  const fenByMove = new Map<string, string>();
  const nextTurnByMove = new Map<string, "white" | "black">();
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
    if (!applied) {
      continue;
    }
    countByMove.set(applied.normalizedMove, (countByMove.get(applied.normalizedMove) ?? 0) + 1);
    fenByMove.set(applied.normalizedMove, applied.fenAfter);
    nextTurnByMove.set(applied.normalizedMove, applied.nextTurn);
  }

  if (countByMove.size === 0) {
    const winnerTeam: "white" | "black" = teamToPlay === "white" ? "black" : "white";
    const loserTeam: "white" | "black" = teamToPlay;
    tx.update(ref, {
      status: "finished",
      winnerTeam,
      drawReason: null,
      finishReason: "no_move_forfeit",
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
      finishReason: "no_move_forfeit",
      winnerTeam,
      loserTeam,
    };
  }

  const maxVotes = Math.max(...Array.from(countByMove.values()));
  const topMoves = Array.from(countByMove.entries())
    .filter(([, c]) => c === maxVotes)
    .map(([m]) => m);

  // --- NEW LOGIC FOR OPPONENT SELECT ---
  if (game.moveSelectionMode === "opponent_select" && topMoves.length > 1) {
    // Change status to selection so the opponent team can vote which move to play.
    tx.update(ref, {
      status: "selection",
      selectionCandidates: topMoves,
      voteDeadline: game.noTimeLimit ? null : Timestamp.fromMillis(now + voteDurationSec * 1000),
      updatedAt: FieldValue.serverTimestamp(),
    });
    // We don't delete votes yet, they are needed to show what was voted.
    // Actually, we might want to keep them or move them to a round history.
    return {
      status: "selection",
      candidates: topMoves,
    };
  }

  const selectedMove = topMoves[randomInt(0, topMoves.length)];
  return await applySelectedMove(tx, ref, game, now, votes, selectedMove, topMoves.length, maxVotes, votesByUid, currentFen);
}

async function applySelectedMove(
  tx: FirebaseFirestore.Transaction,
  ref: DocumentReference,
  game: {
    turn: "white" | "black";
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
  currentFen: string
) {
  const voteDurationSec = resolveStoredVoteDurationSec(game.voteDurationSec);
  const round = game.voteRound;
  const teamToPlay = game.turn;

  const appliedForSelected = applyMoveOnFen(currentFen, selectedMove);
  if (!appliedForSelected) throw new HttpsError("internal", "Selected move is invalid.");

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
  const drawReason = winnerTeam == null ? resolveDrawReasonFromFen(fenAfter) : null;
  const gameDraw = drawReason != null;

  const moveRef = ref.collection("moves").doc(String(round));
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

  tx.update(ref, winnerTeam == null && !gameDraw
    ? {
        status: "active",
        lastMove: selectedMove,
        fen: fenAfter,
        turn: nextTurn,
        voteRound: round + 1,
        voteDeadline: game.noTimeLimit ? null : Timestamp.fromMillis(now + voteDurationSec * 1000),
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
        status: "finished",
        winnerTeam,
        pgnMoves: FieldValue.arrayUnion(selectedSan),
        roundVotesHistory: FieldValue.arrayUnion(historyItem),
        drawReason,
        finishReason: winnerTeam != null ? "checkmate" : "draw",
        voteDeadline: null,
        updatedAt: FieldValue.serverTimestamp(),
        selectionCandidates: null,
      });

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
    finishReason: winnerTeam != null ? "checkmate" : (gameDraw ? "draw" : null),
    winnerTeam,
    loserTeam: winnerTeam == null ? null : (winnerTeam === "white" ? "black" : "white"),
  };
}

export const submitVote = onCall(async (request) => {
  const uid = requireAuthUid(request.auth?.uid);
  const gameId = String(request.data?.gameId ?? "").trim();
  const move = normalizeMove(request.data?.move);

  if (!gameId) {
    throw new HttpsError("invalid-argument", "gameId is required.");
  }

  const ref = gameRef(gameId);

  const result = await db.runTransaction(async (tx) => {
    // ── READS ─────────────────────────────────────────────────────────────
    const gSnap = await tx.get(ref);
    if (!gSnap.exists) throw new HttpsError("not-found", "Game not found.");

    const game = gSnap.data() as GameDoc;

    const mRef = ref.collection("members").doc(uid);
    const mSnap = await tx.get(mRef);

    // Query existing votes by this user in this round
    const userVotesInRoundSnap = await tx.get(
      ref.collection("votes")
        .where("round", "==", game.voteRound)
        .where("uid", "==", uid)
    );

    // ── VALIDATION & LOGIC ────────────────────────────────────────────────
    if (game.status !== "active" && game.status !== "selection") {
      throw new HttpsError("failed-precondition", "Game is not active.");
    }

    if (game.voteRound < 1 || (!game.noTimeLimit && !game.voteDeadline)) {
      throw new HttpsError("failed-precondition", "Game has not started.");
    }

    const now = Date.now();
    if (!game.noTimeLimit) {
      const deadlineMs = game.voteDeadline!.toMillis();
      if (now > deadlineMs) {
        throw new HttpsError("failed-precondition", "Voting round already closed.");
      }
    }

    if (!mSnap.exists) {
      throw new HttpsError("permission-denied", "You are not a member of this game.");
    }

    const member = mSnap.data() as MemberDoc;
    let team = member.team;
    let userName = member.userName;

    const botTeam = game.botTeam ?? null;
    const isBotGame = botTeam != null;
    const isCreator = uid === game.createdBy;

    if (game.status === "selection") {
      // In selection mode, the OPPONENT team votes which move to play
      const teamToPlay = game.turn;
      const opponentTeam: "white" | "black" = teamToPlay === "white" ? "black" : "white";

      if (team !== opponentTeam) {
        throw new HttpsError("failed-precondition", "It is the opponent team's turn to select the move.");
      }

      if (!game.selectionCandidates?.includes(move)) {
        throw new HttpsError("invalid-argument", "Selected move is not among candidates.");
      }
    } else {
      // Normal voting mode
      // In a bot game, when it is the bot's turn, allow the creator to vote for the bot.
      if (isBotGame && botTeam === game.turn && isCreator) {
        team = botTeam;
        userName = "Stockfish";
      }

      if (team !== "white" && team !== "black") {
        throw new HttpsError("failed-precondition", "Spectators cannot vote.");
      }

      // Skip the opposite-team check for bot games (bot team has no human members).
      if (!isBotGame) {
        const oppositeTeam: "white" | "black" = team === "white" ? "black" : "white";
        const oppositeMembersSnap = await tx.get(
          ref.collection("members").where("team", "==", oppositeTeam).limit(1)
        );
        if (oppositeMembersSnap.empty) {
          throw new HttpsError("failed-precondition", "No players in opposite team.");
        }
      }

      if (team !== game.turn) {
        throw new HttpsError("failed-precondition", "It is not your team turn.");
      }

      // Check maxMovesPerPlayer limit
      const maxMoves = game.maxMovesPerPlayer || 1;
      if (userVotesInRoundSnap.size >= maxMoves) {
        throw new HttpsError("failed-precondition", `You already cast your maximum of ${maxMoves} votes this round.`);
      }
    }

    // ── WRITES OR AUTO-CLOSE ─────────────────────────────────────────────
    const currentTeamVotesSnap = await tx.get(
      ref.collection("votes").where("round", "==", game.voteRound).where("team", "==", team)
    );
    const teamMembersSnap = await tx.get(
      ref.collection("members").where("team", "==", team)
    );

    const maxMovesPerPlayer = game.maxMovesPerPlayer || 1;
    const activeSkippedCount = (game.skippedPlayers || []).filter((id: string) =>
      teamMembersSnap.docs.some(d => d.id === id)
    ).length;
    const activeTeamSize = teamMembersSnap.size - activeSkippedCount;
    const totalPossibleVotes = Math.max(0, activeTeamSize * maxMovesPerPlayer);
    const isLastVote = currentTeamVotesSnap.size + 1 >= totalPossibleVotes;

    if (isLastVote) {
      const votes: VoteInfo[] = currentTeamVotesSnap.docs.map((d) => ({
        uid: d.get("uid") || d.id,
        move: d.get("move"),
        userName: d.get("userName"),
        ref: d.ref,
      }));
      votes.push({ uid, move, userName }); // Add the current vote

      if (game.status === "selection") {
        // Find winner of selection
        const countByMove = new Map<string, number>();
        for (const v of votes) {
          countByMove.set(v.move, (countByMove.get(v.move) ?? 0) + 1);
        }
        const maxVotes = Math.max(...Array.from(countByMove.values()));
        const topMoves = Array.from(countByMove.entries())
          .filter(([, c]) => c === maxVotes)
          .map(([m]) => m);
        const finalSelectedMove = topMoves[randomInt(0, topMoves.length)];

        // We need the original votes (from teamToPlay) to record history properly
        // This is a bit tricky because we've been using 'votes' which now contains opponent's selection votes.
        // Let's get the original votes from the DB (stored in a subcollection or field?)
        // In my logic, I didn't delete the original votes yet.
        const originalVotesSnap = await tx.get(
          ref.collection("votes").where("round", "==", game.voteRound).where("team", "==", game.turn)
        );
        const originalVotes: VoteInfo[] = originalVotesSnap.docs.map(d => ({
          uid: d.get("uid") || d.id,
          move: d.get("move"),
          userName: d.get("userName"),
          ref: d.ref
        }));

        const originalCountByMove = new Map<string, number>();
        const originalVotesByUid: Record<string, string> = {};
        const userVoteCountOriginal: Record<string, number> = {};
        for (const v of originalVotes) {
          originalCountByMove.set(v.move, (originalCountByMove.get(v.move) ?? 0) + 1);
          const count = userVoteCountOriginal[v.uid] || 0;
          const key = count === 0 ? v.uid : `${v.uid}_${count}`;
          originalVotesByUid[key] = v.move;
          userVoteCountOriginal[v.uid] = count + 1;
        }

        const currentFen = game.fen?.trim() || START_FEN;
        // Selection votes are also in 'votes'. Let's clean up all votes for this round.
        for (const v of votes) { if (v.ref) tx.delete(v.ref); }

        return await applySelectedMove(tx, ref, game, now, originalVotes, finalSelectedMove, game.selectionCandidates?.length || 0, originalCountByMove.get(finalSelectedMove) || 0, originalVotesByUid, currentFen);
      } else {
        return await executeRoundClose(tx, ref, game, now, votes);
      }
    } else {
      const vRef = ref.collection("votes").doc(); // Use auto-id to allow multiple votes
      tx.set(vRef, {
        round: game.voteRound,
        uid,
        team: team,
        move,
        userName,
        createdAt: FieldValue.serverTimestamp(),
      } satisfies VoteDoc);
      return { ok: true, voteIndex: userVotesInRoundSnap.size + 1, maxVotes: maxMovesPerPlayer };
    }
  });

  return { ok: true, ...result };
});

export const cleanupOldGames = onSchedule("every 24 hours", async () => {
  const oneDayAgo = Timestamp.fromMillis(Date.now() - 24 * 60 * 60 * 1000);
  const snap = await db.collection("games")
    .where("finishReason", "==", null)
    .where("createdAt", "<", oneDayAgo)
    .get();

  if (snap.empty) return;

  const docs = snap.docs;
  for (let i = 0; i < docs.length; i += 500) {
    const batch = db.batch();
    docs.slice(i, i + 500).forEach(doc => batch.delete(doc.ref));
    await batch.commit();
  }
});

export const closeVoteRound = onCall(async (request) => {
  const uid = requireAuthUid(request.auth?.uid);
  const gameId = String(request.data?.gameId ?? "").trim();

  if (!gameId) throw new HttpsError("invalid-argument", "gameId is required.");

  const ref = gameRef(gameId);

  const result = await db.runTransaction(async (tx) => {
    const gSnap = await tx.get(ref);
    if (!gSnap.exists) throw new HttpsError("not-found", "Game not found.");
    const game = gSnap.data() as GameDoc;
    const voteDurationSec = resolveStoredVoteDurationSec(game.voteDurationSec);

    if (game.status !== "active" && game.status !== "selection") {
      throw new HttpsError("failed-precondition", "Game is not active.");
    }

    const now = Date.now();

    if (game.voteRound === 0) {
      // ... same start logic ...
      if (game.createdBy !== uid) {
        throw new HttpsError("permission-denied", "Only game creator can start the game.");
      }
      const botTeam = game.botTeam ?? null;
      if (!botTeam) {
        const whiteMembersSnap = await tx.get(ref.collection("members").where("team", "==", "white").limit(1));
        const blackMembersSnap = await tx.get(ref.collection("members").where("team", "==", "black").limit(1));
        if (whiteMembersSnap.empty || blackMembersSnap.empty) {
          throw new HttpsError("failed-precondition", "Both teams need at least one player.");
        }
      }
      tx.update(ref, {
        voteRound: 1,
        turn: "white",
        voteDeadline: game.noTimeLimit ? null : Timestamp.fromMillis(now + voteDurationSec * 1000),
        updatedAt: FieldValue.serverTimestamp(),
      });
      return { started: true, selectedMove: null, tieSize: 0, voteCount: 0, maxVotes: 0 };
    }

    // --- No-time-limit mode: creator manually closes current round ---
    if (game.noTimeLimit) {
      if (game.createdBy !== uid) {
        throw new HttpsError("permission-denied", "Only the game creator can close the round.");
      }

      const votesInRoundSnap = await tx.get(
        ref.collection("votes").where("round", "==", game.voteRound).where("team", "==", game.turn)
      );

      if (votesInRoundSnap.empty) {
        throw new HttpsError("failed-precondition", "At least one vote is required to close the round.");
      }

      const votes: VoteInfo[] = votesInRoundSnap.docs.map((d) => ({
        uid: d.get("uid") || d.id, move: d.get("move"), userName: d.get("userName"), ref: d.ref
      }));
      return await executeRoundClose(tx, ref, game, now, votes);
    }

    if (!game.voteDeadline) throw new HttpsError("failed-precondition", "Round timer is not active.");
    const deadlineMs = game.voteDeadline.toMillis();
    if (now < deadlineMs) throw new HttpsError("failed-precondition", "Voting still open.");

    if (game.status === "selection") {
      // Selection round expired. Choose randomly from candidates.
      const candidates = game.selectionCandidates || [];
      const teamToPlay = game.turn;
      const opponentTeam: "white" | "black" = teamToPlay === "white" ? "black" : "white";

      const selectionVotesSnap = await tx.get(
        ref.collection("votes").where("round", "==", game.voteRound).where("team", "==", opponentTeam)
      );

      let finalSelectedMove: string;
      if (selectionVotesSnap.empty) {
        finalSelectedMove = candidates[randomInt(0, candidates.length)];
      } else {
        const countByMove = new Map<string, number>();
        for (const d of selectionVotesSnap.docs) {
          const m = d.get("move");
          countByMove.set(m, (countByMove.get(m) ?? 0) + 1);
        }
        const maxVotes = Math.max(...Array.from(countByMove.values()));
        const topMoves = Array.from(countByMove.entries()).filter(([, c]) => c === maxVotes).map(([m]) => m);
        finalSelectedMove = topMoves[randomInt(0, topMoves.length)];
      }

      const originalVotesSnap = await tx.get(
        ref.collection("votes").where("round", "==", game.voteRound).where("team", "==", game.turn)
      );
      const originalVotes: VoteInfo[] = originalVotesSnap.docs.map(d => ({
        uid: d.get("uid") || d.id, move: d.get("move"), userName: d.get("userName"), ref: d.ref
      }));
      const originalVotesByUid: Record<string, string> = {};
      const originalCountByMove = new Map<string, number>();
      const userVoteCountOriginal: Record<string, number> = {};
      for (const v of originalVotes) {
        const count = userVoteCountOriginal[v.uid] || 0;
        const key = count === 0 ? v.uid : `${v.uid}_${count}`;
        originalVotesByUid[key] = v.move;
        userVoteCountOriginal[v.uid] = count + 1;
        originalCountByMove.set(v.move, (originalCountByMove.get(v.move) ?? 0) + 1);
      }

      // Cleanup selection votes
      for (const d of selectionVotesSnap.docs) tx.delete(d.ref);

      const currentFen = game.fen?.trim() || START_FEN;
      return await applySelectedMove(tx, ref, game, now, originalVotes, finalSelectedMove, candidates.length, originalCountByMove.get(finalSelectedMove) || 0, originalVotesByUid, currentFen);

    } else {
      const votesInRoundSnap = await tx.get(
        ref.collection("votes").where("round", "==", game.voteRound).where("team", "==", game.turn)
      );
      const votes: VoteInfo[] = votesInRoundSnap.docs.map((d) => ({
        uid: d.get("uid") || d.id, move: d.get("move"), userName: d.get("userName"), ref: d.ref
      }));
      return await executeRoundClose(tx, ref, game, now, votes);
    }
  });

  return { ok: true, ...result };
});

// ---------------------------------------------------------------------------
// searchOpenGames: returns the most recent games that are created but not
// yet started (status=active, voteRound=0), so players can discover and join.
// ---------------------------------------------------------------------------
export const searchOpenGames = onCall(async (request) => {
  requireAuthUid(request.auth?.uid);

  const oneHourAgo = Timestamp.fromMillis(Date.now() - 60 * 60 * 1000);

  const snap = await db.collection("games")
    .where("status", "==", "active")
    .where("voteRound", "==", 0)
    .where("createdAt", ">=", oneHourAgo)
    .orderBy("createdAt", "desc")
    .limit(30)
    .get();

  const games = snap.docs.map((doc) => {
    const data = doc.data() as Partial<GameDoc>;
    return {
      gameId: doc.id,
      gameCode: data.gameCode ?? "",
      gameName: data.gameName ?? "",
      botTeam: data.botTeam ?? null,
      createdAtMs: (data.createdAt as unknown as Timestamp)?.toMillis?.() ?? 0,
    };
  });

  return { ok: true, games };
});

// ---------------------------------------------------------------------------
// leaveGame: removes the calling user from the game.
// If the game is left with no players at all, it is deleted.
// If the user's team is left with no players, that team forfeits and the game
// is marked as finished with finishReason = "abandoned".
// Spectators can leave without any effect on the game outcome.
// ---------------------------------------------------------------------------
export const leaveGame = onCall(async (request) => {
  const uid = requireAuthUid(request.auth?.uid);
  const gameId = String(request.data?.gameId ?? "").trim();

  if (!gameId) throw new HttpsError("invalid-argument", "gameId is required.");

  const ref = gameRef(gameId);

  const result = await db.runTransaction(async (tx) => {
    const gSnap = await tx.get(ref);
    if (!gSnap.exists) throw new HttpsError("not-found", "Game not found.");

    const game = gSnap.data() as {
      status: GameStatus;
      botTeam?: "white" | "black" | null;
      gameCode: string;
    };

    const mRef = ref.collection("members").doc(uid);
    const mSnap = await tx.get(mRef);
    if (!mSnap.exists) {
      throw new HttpsError("not-found", "You are not a member of this game.");
    }

    const member = mSnap.data() as { team: Team };
    const leavingTeam = member.team;

    // Mark in the user's game index that the user left by setting `leftAt`.
    // We keep the members/game documents intact; removal/deletion must be
    // performed explicitly from the "My Games" UI.
    const userGameRef = db.collection("users").doc(uid).collection("games").doc(gameId);
    tx.set(userGameRef, { leftAt: FieldValue.serverTimestamp() }, { merge: true });
    // Also mark the member document with leftAt for auditing when the user left
    // without removing the member document from the game.
    tx.set(mRef, { leftAt: FieldValue.serverTimestamp() }, { merge: true });

    // If the game was already finished, report that. Otherwise just return
    // that the user left; do not change game state or members.
    if (game.status !== "active") {
      return { left: true, gameFinished: true };
    }

    return { left: true, gameFinished: false, winnerTeam: null };
  });

  return { ok: true, ...result };
});

// ---------------------------------------------------------------------------
// deleteOrExitGame: Called from "My Games" when user taps delete.
// - If the caller is the game creator, delete the entire game and all
//   related documents (members, votes, moves) and remove the user's game
//   index entries for all members.
// - Otherwise, behave like leaving the game: mark leftAt on user's index and
//   on the member doc for auditing (do NOT remove the member or change game state).
// ---------------------------------------------------------------------------
export const deleteOrExitGame = onCall(async (request) => {
  const uid = requireAuthUid(request.auth?.uid);
  const gameId = String(request.data?.gameId ?? "").trim();
  if (!gameId) throw new HttpsError("invalid-argument", "gameId is required.");

  const ref = gameRef(gameId);

  const gSnap = await ref.get();
  if (!gSnap.exists) throw new HttpsError("not-found", "Game not found.");
  const game = gSnap.data() as any;

  // If caller is creator -> require the game code to confirm deletion, then
  // delete whole game
  if (game.createdBy === uid) {
    const providedCode = String(request.data?.confirmCode ?? "").trim();
    if (!providedCode) {
      throw new HttpsError("invalid-argument", "confirmCode is required to delete the game.");
    }
    if (providedCode !== (game.gameCode ?? "")) {
      throw new HttpsError("permission-denied", "Invalid game code provided.");
    }
    // Collect members to clean up their user index entries
    const membersSnap = await ref.collection("members").get();
    const batch = db.batch();

    for (const mDoc of membersSnap.docs) {
      const memberUid = mDoc.id;
      const userGameRef = db.collection("users").doc(memberUid).collection("games").doc(gameId);
      batch.delete(userGameRef);
      batch.delete(mDoc.ref);
    }

    // Delete votes
    const votesSnap = await ref.collection("votes").get();
    for (const d of votesSnap.docs) batch.delete(d.ref);

    // Delete moves
    const movesSnap = await ref.collection("moves").get().catch(() => ({ docs: [] } as any));
    for (const d of (movesSnap.docs || [])) batch.delete(d.ref);

    // Finally delete the game doc
    batch.delete(ref);

    await batch.commit();
    return { ok: true, deleted: true };
  }

  // Not creator -> mark leftAt similar to leaveGame
  const userGameRef = db.collection("users").doc(uid).collection("games").doc(gameId);
  const mRef = ref.collection("members").doc(uid);
  await db.runTransaction(async (tx) => {
    const mSnap = await tx.get(mRef);
    if (!mSnap.exists) throw new HttpsError("not-found", "You are not a member of this game.");
    tx.set(userGameRef, { leftAt: FieldValue.serverTimestamp() }, { merge: true });
    tx.set(mRef, { leftAt: FieldValue.serverTimestamp() }, { merge: true });
  });

  return { ok: true, left: true };
});

// ---------------------------------------------------------------------------
// getMinimumAppVersion: returns the minimum required app version.
// If user's version is less than this, they must update from Play Store.
// ---------------------------------------------------------------------------
export const getMinimumAppVersion = onCall(async (request) => {
  // Returns the minimum required app version
  // Format: "0.1.5" (major.minor.patch)
  // Update this value when you need to force users to update
  return {
    ok: true,
    // Enforced minimum app version. Keep in sync with lib/index.js and build artifacts.
    minimumVersion: "0.2.7"
  };
});

// ---------------------------------------------------------------------------
// skipPlayer: Allows the creator to skip a player's turn (reduces total needed votes).
// ---------------------------------------------------------------------------
export const skipPlayer = onCall(async (request) => {
  const uid = requireAuthUid(request.auth?.uid);
  const gameId = String(request.data?.gameId ?? "").trim();
  const userIdToSkip = String(request.data?.userId ?? "").trim();

  if (!gameId || !userIdToSkip) {
    throw new HttpsError("invalid-argument", "gameId and userId are required.");
  }

  const ref = gameRef(gameId);

  const result = await db.runTransaction(async (tx) => {
    const gSnap = await tx.get(ref);
    if (!gSnap.exists) throw new HttpsError("not-found", "Game not found.");

    const game = gSnap.data() as GameDoc;

    if (game.createdBy !== uid) {
      throw new HttpsError("permission-denied", "Only game creator can skip players.");
    }

    if (game.status !== "active" && game.status !== "selection") {
      throw new HttpsError("failed-precondition", "Game is not active.");
    }
    if (game.voteRound < 1) {
      throw new HttpsError("failed-precondition", "Game has not started.");
    }

    const skippedPlayers = game.skippedPlayers || [];
    if (!skippedPlayers.includes(userIdToSkip)) {
      skippedPlayers.push(userIdToSkip);
      tx.update(ref, { skippedPlayers });
      game.skippedPlayers = skippedPlayers; // For logic below
    }

    // Now check if this completes the voting for the current team.
    const teamMembersSnap = await tx.get(ref.collection("members").where("team", "==", game.turn));
    const activeTeamMembers = teamMembersSnap.docs.map(d => d.id);
    const activeSkippedCount = skippedPlayers.filter((id: string) => activeTeamMembers.includes(id)).length;

    const maxMovesPerPlayer = game.maxMovesPerPlayer || 1;
    const activeTeamSize = teamMembersSnap.size - activeSkippedCount;
    const totalPossibleVotes = Math.max(0, activeTeamSize * maxMovesPerPlayer);

    const currentTeamVotesSnap = await tx.get(
      ref.collection("votes").where("round", "==", game.voteRound).where("team", "==", game.turn)
    );

    const isLastVote = currentTeamVotesSnap.size >= totalPossibleVotes;

    if (isLastVote && currentTeamVotesSnap.size > 0 && !game.noTimeLimit) {
      const now = Date.now();
      const votes: VoteInfo[] = currentTeamVotesSnap.docs.map((d) => ({
        uid: d.get("uid") || d.id,
        move: d.get("move"),
        userName: d.get("userName"),
        ref: d.ref,
      }));

      if (game.status === "selection") {
        return { ok: true, skipped: true, autoClosed: false };
      } else {
        return await executeRoundClose(tx, ref, game, now, votes);
      }
    }

    return { ok: true, skipped: true, autoClosed: false };
  });

  return { ok: true, ...result };
});

// ---------------------------------------------------------------------------
// voteResign: allows a player to toggle their resign vote for their team.
// If a strict majority (>50%) of team members vote resign, the game ends.
// ---------------------------------------------------------------------------
export const voteResign = onCall(async (request) => {
  const uid = requireAuthUid(request.auth?.uid);
  const gameId = String(request.data?.gameId ?? "").trim();

  if (!gameId) throw new HttpsError("invalid-argument", "gameId is required.");

  const ref = gameRef(gameId);

  const result = await db.runTransaction(async (tx) => {
    const gSnap = await tx.get(ref);
    if (!gSnap.exists) throw new HttpsError("not-found", "Game not found.");

    const game = gSnap.data() as GameDoc;

    if (game.status !== "active") {
      throw new HttpsError("failed-precondition", "Game is not active.");
    }

    if (game.voteRound < 1) {
      throw new HttpsError("failed-precondition", "Game has not started.");
    }

    const mSnap = await tx.get(ref.collection("members").doc(uid));
    if (!mSnap.exists) {
      throw new HttpsError("permission-denied", "You are not a member of this game.");
    }

    const member = mSnap.data() as MemberDoc;
    const team = member.team;

    if (team !== "white" && team !== "black") {
      throw new HttpsError("failed-precondition", "Spectators cannot vote to resign.");
    }

    const teamMembersSnap = await tx.get(
      ref.collection("members").where("team", "==", team)
    );
    const teamSize = teamMembersSnap.size;

    const resignField = team === "white" ? "resignVotesWhite" : "resignVotesBlack";
    const currentResignVotes: string[] = (game as any)[resignField] ?? [];

    // Toggle vote
    let newResignVotes: string[];
    if (currentResignVotes.includes(uid)) {
      newResignVotes = currentResignVotes.filter((id) => id !== uid);
    } else {
      newResignVotes = [...currentResignVotes, uid];
    }

    const resignCount = newResignVotes.length;
    const majority = resignCount > teamSize / 2;

    if (majority) {
      const winnerTeam: "white" | "black" = team === "white" ? "black" : "white";
      tx.update(ref, {
        status: "finished",
        winnerTeam,
        drawReason: null,
        finishReason: "resign" as FinishReason,
        [resignField]: newResignVotes,
        voteDeadline: null,
        updatedAt: FieldValue.serverTimestamp(),
      });
      return { gameFinished: true, winnerTeam, myVote: true, resignCount, teamSize };
    } else {
      tx.update(ref, {
        [resignField]: newResignVotes,
        updatedAt: FieldValue.serverTimestamp(),
      });
      const myVote = newResignVotes.includes(uid);
      return { gameFinished: false, winnerTeam: null, myVote, resignCount, teamSize };
    }
  });

  return { ok: true, ...result };
});

// ---------------------------------------------------------------------------
// Firestore trigger: when a game document is updated we may need to notify the
// team that now has the turn. This targets "no-time-limit" games (noTimeLimit=true)
// and sends an FCM message to all enabled device tokens for members of the team
// that now must play. It runs as a Firestore onUpdate trigger (v1 API) to get
// convenient `change.before` / `change.after` semantics.
// ---------------------------------------------------------------------------
export const onGameUpdatedSendTurnNotification = onDocumentUpdated('games/{gameId}', async (event) => {
    try {
      if (!event.data) return null;
      const before = event.data.before.data() as GameDoc | undefined;
      const after = event.data.after.data() as GameDoc | undefined;
      if (!after) return null;

      // Only notify for no-time-limit games (the user asked for this use-case)
      if (!after.noTimeLimit) return null;

      // If no meaningful move change (lastMove / fen) then skip
      const moved = (!before) || (before.lastMove !== after.lastMove) || (before.fen !== after.fen);
      if (!moved) return null;

      // Only when game is active
      if (after.status !== 'active') return null;

      const targetTeam = after.turn; // team who now must play
      if (!targetTeam) return null;

      // Collect members of the target team
      const membersSnap = await db.collection('games').doc(event.params.gameId).collection('members').where('team', '==', targetTeam).get();
      if (membersSnap.empty) return null;

      // Collect tokens (token -> array of device doc refs)
      const tokenToDocRefs = new Map<string, FirebaseFirestore.DocumentReference[]>();
      for (const m of membersSnap.docs) {
        const uid = m.id;
        const devicesSnap = await db.collection('users').doc(uid).collection('devices').where('enabled', '==', true).get();
        for (const d of devicesSnap.docs) {
          const token = d.get('token');
          if (typeof token !== 'string' || !token) continue;
          const existing = tokenToDocRefs.get(token) || [];
          existing.push(d.ref);
          tokenToDocRefs.set(token, existing);
        }
      }

      const allTokens = Array.from(tokenToDocRefs.keys());
      if (allTokens.length === 0) return null;

      // Prepare notification payload
      const title = after.gameName && after.gameName.length > 0 ? `${after.gameName}` : 'Tu equipo tiene el turno';
      const body = `${after.gameName ? after.gameName + ': ' : ''}El equipo contrario ha movido. Es tu turno.`;

      // sendMulticast accepts at most 500 tokens per call; split into chunks
      const BATCH = 450;
      for (let i = 0; i < allTokens.length; i += BATCH) {
        const batchTokens = allTokens.slice(i, i + BATCH);
        const message: any = {
          tokens: batchTokens,
          notification: { title, body },
          data: { type: 'game_move', gameId: event.params.gameId },
        };

        const resp = await (getMessaging() as any).sendEachForMulticast(message);

        // Clean up invalid tokens
        resp.responses.forEach((r: any, idx: number) => {
          if (r.success) return;
          const error = r.error;
          const token = batchTokens[idx];
          // Common token errors: registration-token-not-registered, invalid-registration-token
          const shouldRemove = error && (
            (error as any).code === 'messaging/registration-token-not-registered' ||
            (error as any).code === 'messaging/invalid-registration-token' ||
            (error as any).code === 'messaging/invalid-argument'
          );
          if (!shouldRemove) return;
          const refs = tokenToDocRefs.get(token) || [];
          for (const rref of refs) {
            // Best-effort: delete the device doc so it won't be used again
            rref.delete().catch(() => { /* ignore */ });
          }
        });
      }

      return null;
    } catch (err) {
      console.error('onGameUpdatedSendTurnNotification error', err);
      return null;
    }
  });

