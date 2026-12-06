import { setGlobalOptions } from "firebase-functions/v2";
import { initializeApp } from "firebase-admin/app";
import { getFirestore, FieldValue, Timestamp, type DocumentReference } from "firebase-admin/firestore";
import { onCall, HttpsError } from "firebase-functions/v2/https";
import { onSchedule } from "firebase-functions/v2/scheduler";
import { onTaskDispatched } from "firebase-functions/v2/tasks";
import { onDocumentUpdated } from "firebase-functions/v2/firestore";
import { getMessaging } from "firebase-admin/messaging";
import { getFunctions } from "firebase-admin/functions";
import { randomInt } from "node:crypto";
import { Chess } from "chess.js";

initializeApp();
setGlobalOptions({ region: "europe-west1", maxInstances: 10 });

export const db = getFirestore();
const START_FEN = new Chess().fen();

type Team = "white" | "black" | "spectator";
type GameStatus = "active" | "finished" | "pending";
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
  whiteName: string;
  blackName: string;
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
  roundVotesHistory?: RoundVoteHistoryItem[];
  moveSelectionMode?: MoveSelectionMode;
  selectionCandidates?: string[];
  maxMovesPerPlayer?: number | null;
  resignVotesWhite?: string[];
  resignVotesBlack?: string[];
  skippedPlayers?: string[];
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

  // Programar tarea para la siguiente ronda si no es fin de juego
  if (winnerTeam == null && !gameDraw && !game.noTimeLimit) {
    try {
      const queue = getFunctions().taskQueue("closevoteroundtask");
      await queue.enqueue({ gameId: ref.id, round: round + 1 }, { scheduleDelaySeconds: voteDurationSec });
    } catch (e) {
      console.error("Failed to enqueue task", e);
    }
  }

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

// --- LOGICA CENTRALIZADA DE CIERRE DE RONDA ---
export async function executeRoundClose(
  tx: FirebaseFirestore.Transaction,
  ref: DocumentReference,
  game: any,
  now: number,
  votes: VoteInfo[]
) {
  console.log(`DEBUG: executeRoundClose ejecutándose. Votos recibidos: ${votes.length}, teamToPlay=${game.turn}`);
  const teamToPlay = game.turn;
  const currentFen = game.fen?.trim() || START_FEN;

  if (votes.length === 0) {
    const winnerTeam = teamToPlay === "white" ? "black" : "white";
    tx.update(ref, {
      status: "finished",
      winnerTeam,
      finishReason: "no_move_forfeit",
      voteDeadline: null,
      updatedAt: FieldValue.serverTimestamp(),
    });
    return { ok: true, gameFinished: true, finishReason: "no_move_forfeit" };
  }

  const countByMove = new Map<string, number>();
  const votesByUid: Record<string, string> = {};
  votes.forEach((v) => {
    const move = v.move.trim();
    if (move) countByMove.set(move, (countByMove.get(move) ?? 0) + 1);
    votesByUid[v.uid] = move;
  });

  const maxVotes = Math.max(...Array.from(countByMove.values()));
  const topMoves = Array.from(countByMove.entries()).filter(([, c]) => c === maxVotes).map(([m]) => m);

  // Si es "opponent_select" y hay empate, pasar a estado "selection"
  if (game.moveSelectionMode === "opponent_select" && topMoves.length > 1) {
    tx.update(ref, {
      status: "selection",
      selectionCandidates: topMoves,
      voteDeadline: game.noTimeLimit ? null : Timestamp.fromMillis(now + (game.voteDurationSec || 30) * 1000),
      updatedAt: FieldValue.serverTimestamp(),
    });
    return { status: "selection", candidates: topMoves };
  }

  const selectedMove = topMoves[randomInt(0, topMoves.length)];

  return await applySelectedMove(
      tx,
      ref,
      game,
      now,
      votes,
      selectedMove,
      0, // tieSize: 0 para cierre normal
      maxVotes,
      votesByUid,
      currentFen
  );
}

// --- LOGIC FUNCTIONS (Puras para testing con inyección de db) ---

export const getMinimumAppVersionLogic = async () => ({ ok: true, minimumVersion: "0.2.8" });

export const jumpPlayerLogic = async (dbInstance: any, uid: string, gameId: string, userIdToSkip: string) => {
  if (!uid) throw new Error("User must be authenticated.");
  if (!gameId || !userIdToSkip) throw new HttpsError("invalid-argument", "gameId and userId required.");

  const ref = dbInstance.collection("games").doc(gameId);
  return await dbInstance.runTransaction(async (tx: any) => {
    const gSnap = await tx.get(ref);
    if (!gSnap.exists) throw new HttpsError("not-found", "Game not found.");
    const game = gSnap.data() as GameDoc;
    if (game.createdBy !== uid) throw new HttpsError("permission-denied", "Only creator.");

    // 1. LECTURAS PRIMERO
    const votesInRoundSnap = await tx.get(
      ref.collection("votes").where("round", "==", game.voteRound).where("team", "==", game.turn)
    );
    const votes: VoteInfo[] = votesInRoundSnap.docs.map((d: any) => ({
      uid: d.get("uid") || d.id,
      move: d.get("move"),
      userName: d.get("userName"),
      ref: d.ref,
    }));

    const teamMembersSnap = await tx.get(
      ref.collection("members").where("team", "==", game.turn)
    );

    // 2. LÓGICA DE ACTUALIZACIÓN
    const skippedPlayers = game.skippedPlayers || [];
    console.log("DEBUG: jumpPlayer - Skipped Players before:", skippedPlayers);
    console.log("DEBUG: jumpPlayer - Team members IDs:", teamMembersSnap.docs.map((m: any) => m.id));
    console.log("DEBUG: jumpPlayer - User to skip:", userIdToSkip);

    let shouldUpdateSkipped = false;
    if (!skippedPlayers.includes(userIdToSkip)) {
      skippedPlayers.push(userIdToSkip);
      shouldUpdateSkipped = true;
    }

    const activeMembers = teamMembersSnap.docs.filter((m: any) => !skippedPlayers.includes(m.id));
    console.log("DEBUG: jumpPlayer - Active members count:", activeMembers.length);
    const maxMovesPerPlayer = game.maxMovesPerPlayer || 1;

    // 3. ESCRITURAS AL FINAL
    if (shouldUpdateSkipped) {
      tx.update(ref, { skippedPlayers });
    }

    if (votes.length >= activeMembers.length * maxMovesPerPlayer) {
      return await executeRoundClose(tx, ref, game, Date.now(), votes);
    }

    return { ok: true, skipped: true, roundClosed: false };
  });
};

export const submitVoteLogic = async (dbInstance: any, uid: string, gameId: string, move: string) => {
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
      console.log(`Debug submitVote: Game is not active. gameId=${gameId}, status=${game.status}`);
      throw new HttpsError("failed-precondition", "ERR_GAME_NOT_ACTIVE");
    }

    if (game.voteRound < 1 || (!game.noTimeLimit && !game.voteDeadline)) {
      console.log(`Debug submitVote: Game has not started. gameId=${gameId}, voteRound=${game.voteRound}`);
      throw new HttpsError("failed-precondition", "ERR_GAME_NOT_STARTED");
    }

    const now = Date.now();
    if (!game.noTimeLimit) {
      const deadlineMs = game.voteDeadline!.toMillis();
      if (now > deadlineMs) {
        console.log(`Debug submitVote: Voting round already closed. gameId=${gameId}, now=${now}, deadline=${deadlineMs}`);
        throw new HttpsError("failed-precondition", "ERR_VOTE_ROUND_CLOSED");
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
        console.log(`Debug submitVote: Not opponent team turn. gameId=${gameId}, team=${team}, turn=${teamToPlay}`);
        throw new HttpsError("failed-precondition", "ERR_NOT_OPPONENT_TEAM");
      }

      if (!game.selectionCandidates?.includes(move)) {
        console.log(`Selected move is not among candidates.`);
        throw new HttpsError("invalid-argument", "Selected move is not among candidates.");
      }
    } else {
      // Normal voting mode
      // In a bot game, when it is the bot's turn, allow the creator to vote for the bot.
      if (isBotGame && botTeam === game.turn) {
        team = botTeam;
        userName = "Stockfish";
      }

      if (team !== "white" && team !== "black") {
        console.log(`Debug submitVote: Spectator cannot vote. gameId=${gameId}, uid=${uid}, team=${team}`);
        throw new HttpsError("failed-precondition", "ERR_SPECTATOR_CANNOT_VOTE");
      }

      // Skip the opposite-team check for bot games (bot team has no human members).
      if (!isBotGame) {
        const oppositeTeam: "white" | "black" = team === "white" ? "black" : "white";
        const oppositeMembersSnap = await tx.get(
          ref.collection("members").where("team", "==", oppositeTeam).limit(1)
        );
        if (oppositeMembersSnap.empty) {
          console.log(`Debug submitVote: No players in opposite team. gameId=${gameId}, oppositeTeam=${oppositeTeam}`);
          throw new HttpsError("failed-precondition", "ERR_NO_PLAYERS_IN_OPPOSITE_TEAM");
        }
      }

      if (team !== game.turn) {
        console.log(`Debug submitVote: Not your team turn. gameId=${gameId}, team=${team}, turn=${game.turn}`);
        throw new HttpsError("failed-precondition", "ERR_NOT_YOUR_TEAM_TURN");
      }

      // Check maxMovesPerPlayer limit
      const maxMoves = game.maxMovesPerPlayer || 1;
      if (userVotesInRoundSnap.size >= maxMoves) {
        console.log(`Debug submitVote: Max moves reached. gameId=${gameId}, uid=${uid}, userVotes=${userVotesInRoundSnap.size}, max=${maxMoves}`);
        throw new HttpsError("failed-precondition", "ERR_MAX_VOTES_REACHED");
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
    const totalPossibleVotes = teamMembersSnap.size * maxMovesPerPlayer;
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
};

export const voteResignLogic = async (dbInstance: any, uid: string, gameId: string) => {
  if (!gameId) throw new HttpsError("invalid-argument", "gameId is required.");

  const ref = gameRef(gameId);

  const result = await db.runTransaction(async (tx) => {
    const gSnap = await tx.get(ref);
    if (!gSnap.exists) throw new HttpsError("not-found", "Game not found.");

    const game = gSnap.data() as GameDoc;

    if (game.status !== "active") {
      console.log(`Debug voteResign: Game not active. gameId=${gameId}, status=${game.status}`);
      throw new HttpsError("failed-precondition", "ERR_GAME_NOT_ACTIVE");
    }

    if (game.voteRound < 1) {
      console.log(`Debug voteResign: Game not started. gameId=${gameId}, voteRound=${game.voteRound}`);
      throw new HttpsError("failed-precondition", "ERR_GAME_NOT_STARTED");
    }

    const mSnap = await tx.get(ref.collection("members").doc(uid));
    if (!mSnap.exists) {
      throw new HttpsError("permission-denied", "You are not a member of this game.");
    }

    const member = mSnap.data() as MemberDoc;
    const team = member.team;

    if (team !== "white" && team !== "black") {
      console.log(`Debug voteResign: Spectator cannot resign. gameId=${gameId}, team=${team}`);
      throw new HttpsError("failed-precondition", "ERR_SPECTATOR_CANNOT_RESIGN");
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
})
};

export const cleanupOldGamesLogic = async (dbInstance: any) => {
  const oneDayAgo = Timestamp.fromMillis(Date.now() - 24 * 60 * 60 * 1000);
  const snap = await dbInstance.collection("games").where("finishReason", "==", null).where("createdAt", "<", oneDayAgo).get();
  if (!snap.empty) {
    const batch = dbInstance.batch();
    snap.docs.forEach((doc: any) => batch.delete(doc.ref));
    await batch.commit();
  }
};

export const createGameLogic = async (uid: string, data: any) => {
  const requestedTeam = normalizeTeam(data?.team ?? "white");
  const noTimeLimit = data?.noTimeLimit === true;
  const voteDurationSec = noTimeLimit ? 30 : normalizeVoteDurationSec(data?.voteDurationSec);
  const botTeam = normalizeBotTeam(data?.botTeam);
  const botLevel = typeof data?.botLevel === "number" ? data.botLevel : null;
  const gameName = normalizeGameName(data?.gameName);
  const whiteName = (data?.whiteName && typeof data.whiteName === "string") ? data.whiteName.trim().toUpperCase() : "BLANCAS";
  const blackName = (data?.blackName && typeof data.blackName === "string") ? data.blackName.trim().toUpperCase() : "NEGRAS";
  const finalGameName = data?.gameName ? normalizeGameName(data.gameName) : `${whiteName} vs ${blackName}`;
  
  const moveSelectionMode = normalizeMoveSelectionMode(data?.moveSelectionMode);
  const maxMovesPerPlayer = normalizeMaxMovesPerPlayer(data?.maxMovesPerPlayer);
  const restrictedTeamId = typeof data?.restrictedTeamId === "string" ? data.restrictedTeamId : null;
  const blindMode = data?.blindMode === true;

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
    gameName: finalGameName,
    whiteName,
    blackName,
    status: "pending",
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
}
export const joinGameByCodeLogic = async (uid: string, data: any) => {
  const gameCode = normalizeGameCode(data?.gameCode);
  const team = normalizeTeam(data?.team ?? "spectator");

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

    if (game.status !== "pending") {
      console.log(`Debug joinGameByCode: Game not joinable. gameId=${gameId}, status=${game.status}`);
      throw new HttpsError("failed-precondition", "ERR_GAME_NOT_JOINABLE");
    }

    // Restriction: Cannot join as a player if the game has already started.
    if (game.voteRound > 0 && (team === "white" || team === "black")) {
      console.log(`Debug joinGameByCode: Game started. gameId=${gameId}, voteRound=${game.voteRound}, team=${team}`);
      throw new HttpsError("failed-precondition", "ERR_GAME_ALREADY_STARTED");
    }

    // Block joining as the bot team.
    if (game.botTeam && team === game.botTeam) {
      console.log(`Debug joinGameByCode: Cannot join bot team. gameId=${gameId}, team=${team}, botTeam=${game.botTeam}`);
      throw new HttpsError("failed-precondition", "ERR_CANNOT_JOIN_BOT_TEAM");
    }

    const mRef = ref.collection("members").doc(uid);
    const mSnap = await tx.get(mRef);

    // Si ya existe, simplemente devolvemos el equipo actual sin actualizar nada
    if (mSnap.exists) {
      return mSnap.data()!.team as Team;
    }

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
};
export const sendInboxMessageLogic = async (uid: string, inboxData: any) => {
  const toUid = String(inboxData?.toUid ?? "").trim();
  const asunto = String(inboxData?.asunto ?? "").trim();
  const mensaje = String(inboxData?.mensaje ?? "").trim();

  if (asunto.length > 120) {
    throw new HttpsError("invalid-argument", "asunto is too long.");
  }
  if (mensaje.length > 4000) {
    throw new HttpsError("invalid-argument", "mensaje is too long.");
  }

  const senderDisplay = await getUserDisplayName(uid);

  const inboxDoc: InboxMessageDoc = {
    receivedAt: FieldValue.serverTimestamp(),
    emisor: senderDisplay,
    asunto,
    mensaje,
  };

  const ref = db.collection("inbox").doc(toUid).collection("messages").doc();
  await ref.set(inboxDoc);

  return { ok: true, messageId: ref.id };
};

export const closeVoteRoundLogic = async (uid: string, data: any) => {
  const gameId = String(data?.gameId ?? "").trim();

  if (!gameId) throw new HttpsError("invalid-argument", "gameId is required.");

  const ref = gameRef(gameId);

  const result = await db.runTransaction(async (tx) => {
    const gSnap = await tx.get(ref);
    if (!gSnap.exists) throw new HttpsError("not-found", "Game not found.");
    const game = gSnap.data() as GameDoc;
    const voteDurationSec = resolveStoredVoteDurationSec(game.voteDurationSec);

    if (game.status !== "pending" && game.status !== "active" && game.status !== "selection") {
      throw new HttpsError("failed-precondition", "ERR_GAME_NOT_ACTIVE");
    }

    const now = Date.now();
    console.log(`DEBUG: closeVoteRoundLogic para gameId=${gameId}, round=${game.voteRound}, status=${game.status}, now=${now}, deadline=${game.voteDeadline?.toMillis()}`);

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
          console.log(`Debug closeVoteRound: Both teams need players. gameId=${gameId}, white=${whiteMembersSnap.size}, black=${blackMembersSnap.size}`);
          throw new HttpsError("failed-precondition", "ERR_NEED_PLAYERS_IN_BOTH_TEAMS");
        }
      }
      tx.update(ref, {
        status: "active",
        voteRound: 1,
        turn: "white",
        voteDeadline: game.noTimeLimit ? null : Timestamp.fromMillis(now + voteDurationSec * 1000),
        updatedAt: FieldValue.serverTimestamp(),
      });

      // Programar tarea si no es noTimeLimit
      if (!game.noTimeLimit) {
        try {
          const queue = getFunctions().taskQueue("closevoteroundtask");
          await queue.enqueue({ gameId, round: 1 }, { scheduleDelaySeconds: voteDurationSec });
        } catch (e) {
          console.error("Failed to enqueue task", e);
        }
      }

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
        console.log(`Debug closeVoteRound: No votes to close. gameId=${gameId}, round=${game.voteRound}`);
        throw new HttpsError("failed-precondition", "ERR_NO_VOTES_TO_CLOSE");
      }

      const votes: VoteInfo[] = votesInRoundSnap.docs.map((d) => ({
        uid: d.get("uid") || d.id, move: d.get("move"), userName: d.get("userName"), ref: d.ref
      }));
      return await executeRoundClose(tx, ref, game, now, votes);
    }

    if (!game.voteDeadline) {
      console.log(`Debug closeVoteRound: Timer not active. gameId=${gameId}`);
      throw new HttpsError("failed-precondition", "ERR_TIMER_NOT_ACTIVE");
    }
    const deadlineMs = game.voteDeadline.toMillis();
    if (now < deadlineMs) {
      console.log(`DEBUG: closeVoteRoundLogic - Voting still open. gameId=${gameId}, now=${now}, deadline=${deadlineMs}, diff=${deadlineMs - now}`);
      throw new HttpsError("failed-precondition", "ERR_VOTING_STILL_OPEN");
    }

    // --- Lógica de selección o cierre normal ---
    console.log(`DEBUG: closeVoteRoundLogic - Llegando al final del bloque. status=${game.status}, round=${game.voteRound}`);
    if (game.status === "selection") {
      console.log(`DEBUG: closeVoteRoundLogic - Entrando en lógica de selección.`);
      // Selection round expired. Choose randomly from candidates.
      const candidates = game.selectionCandidates || [];
      const teamToPlay = game.turn;
      const opponentTeam: "white" | "black" = teamToPlay === "white" ? "black" : "white";

      const selectionVotesSnap = await tx.get(
        ref.collection("votes").where("round", "==", game.voteRound).where("team", "==", opponentTeam)
      );
      console.log(`DEBUG: closeVoteRoundLogic - Selección, votos encontrados=${selectionVotesSnap.size}`);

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
      console.log(`DEBUG: closeVoteRoundLogic - Selección, votos originales para apply=${originalVotes.length}`);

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
      console.log(`DEBUG: closeVoteRoundLogic - Entrando en lógica de cierre normal.`);
      const votesInRoundSnap = await tx.get(
        ref.collection("votes").where("round", "==", game.voteRound).where("team", "==", game.turn)
      );
      console.log(`DEBUG: closeVoteRoundLogic - Cierre normal, votos encontrados=${votesInRoundSnap.size}`);
      const votes: VoteInfo[] = votesInRoundSnap.docs.map((d) => ({
        uid: d.get("uid") || d.id, move: d.get("move"), userName: d.get("userName"), ref: d.ref
      }));
      return await executeRoundClose(tx, ref, game, now, votes);
    }
  });
};
export const searchOpenGamesLogic = async (uid: string) => {

  const oneDayAgo = Timestamp.fromMillis(Date.now() - 60 * 60 * 1000 * 24);
  console.log("Searching games with createdAt >=", oneDayAgo.toDate());

  const snap = await db.collection("games")
    .where("status", "==", "pending")
    .where("createdAt", ">=", oneDayAgo)
    .orderBy("createdAt", "desc")
    .limit(30)
    .get();

  console.log("Found games:", snap.size);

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
};
export const cleanupGameMembersLogic = async (gameId: string) => {
  if (!gameId) throw new HttpsError("invalid-argument", "gameId is required.");
  const ref = gameRef(gameId);

  return await db.runTransaction(async (tx) => {
    const gSnap = await tx.get(ref);
    if (!gSnap.exists) throw new HttpsError("not-found", "Game not found.");
    const game = gSnap.data() as any;

    const membersSnap = await tx.get(ref.collection("members"));
    const validMembers: any[] = [];
    
    for (const d of membersSnap.docs) {
      const data = d.data();
      if (!data.userName && !data.email) {
        tx.delete(d.ref);
      } else {
        validMembers.push({ id: d.id, ...data, joinedAt: data.joinedAt?.toDate?.() });
      }
    }

    const sortedMembers = validMembers.sort((a, b) => (a.joinedAt || 0) - (b.joinedAt || 0));

    if (sortedMembers.length > 0 && (!game.createdBy || !sortedMembers.find(m => m.id === game.createdBy))) {
      const oldestWithEmail = sortedMembers.find(m => m.email);
      if (oldestWithEmail) {
        tx.update(ref, { createdBy: oldestWithEmail.id });
      }
    }
    
    return { ok: true };
  });
};

export const leaveGameLogic = async (uid: string, data: any) => {
  const gameId = String(data?.gameId ?? "").trim();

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
};

async function isCreator(uid: string): Promise<boolean> {
  const userSnap = await db.collection("users").doc(uid).get();
  return userSnap.get("isCreator") === true;
}

export const deleteOrExitGameLogic = async (uid: string, data: any) => {
  const gameId = String(data?.gameId ?? "").trim();
  if (!gameId) throw new HttpsError("invalid-argument", "gameId is required.");

  const ref = gameRef(gameId);

  const gSnap = await ref.get();
  if (!gSnap.exists) throw new HttpsError("not-found", "Game not found.");
  const game = gSnap.data() as any;

  // If caller is creator OR isCreator == true -> require the game code to confirm deletion, then
  // delete whole game
  const userIsCreator = await isCreator(uid);
  if (game.createdBy === uid || userIsCreator) {
    const providedCode = String(data?.confirmCode ?? "").trim();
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

    // Delete chats
    const chatWhiteSnap = await ref.collection("chat_white").get().catch(() => ({ docs: [] } as any));
    for (const d of (chatWhiteSnap.docs || [])) batch.delete(d.ref);

    const chatBlackSnap = await ref.collection("chat_black").get().catch(() => ({ docs: [] } as any));
    for (const d of (chatBlackSnap.docs || [])) batch.delete(d.ref);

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
};


function validateData(request: any, schema: Record<string, string>) {
  if (!request.auth?.uid) {
    throw new HttpsError("unauthenticated", "User must be authenticated.");
  }
  if (!request.data) {
    throw new HttpsError("invalid-argument", "Request data is missing.");
  }

  for (const [key, type] of Object.entries(schema)) {
    const value = request.data[key];
    if (value === undefined || value === null) {
      throw new HttpsError("invalid-argument", `Missing argument: ${key}`);
    }
    if (type === "string" && typeof value !== "string") {
      throw new HttpsError("invalid-argument", `Invalid argument type: ${key} must be a string`);
    }
    if (type === "number" && typeof value !== "number") {
      throw new HttpsError("invalid-argument", `Invalid argument type: ${key} must be a number`);
    }
  }
}

// --- FIREBASE WRAPPERS ---

export const getminimumappversion = onCall(async () => await getMinimumAppVersionLogic());
export const jumpplayer = onCall(async (request) => {
  validateData(request, { gameId: "string", userId: "string" });
  return await jumpPlayerLogic(db, request.auth?.uid || "", request.data.gameId, request.data.userId);
});
export const submitvote = onCall(async (request) => {
  validateData(request, { gameId: "string", move: "string" });
  return await submitVoteLogic(db, request.auth?.uid || "", request.data.gameId, request.data.move);
});
export const voteresign = onCall(async (request) => {
  validateData(request, { gameId: "string" });
  return await voteResignLogic(db, request.auth?.uid || "", request.data.gameId);
});
export const creategame = onCall(async (request) => {
  requireAuthUid(request.auth?.uid);
  return await createGameLogic(request.auth!.uid, request.data);
});
export const joingamebycode = onCall(async (request) => {
  validateData(request, { gameCode: "string" });
  return await joinGameByCodeLogic(request.auth!.uid, request.data);
});
export const sendinboxmessage = onCall(async (request) => {
  validateData(request, { toUid: "string", asunto: "string", mensaje: "string" });
  return await sendInboxMessageLogic(request.auth!.uid, request.data);
});
export const closevoteround = onCall(async (request) => {
  validateData(request, { gameId: "string" });
  return await closeVoteRoundLogic(request.auth!.uid, request.data);
});
export const searchopengames = onCall(async (request) => {
  return await searchOpenGamesLogic(request.auth!.uid);
});
export const leavegame = onCall(async (request) => {
  validateData(request, { gameId: "string" });
  return await leaveGameLogic(request.auth!.uid, request.data);
});
export const deleteorexitgame = onCall(async (request) => {
  validateData(request, { gameId: "string" });
  return await deleteOrExitGameLogic(request.auth!.uid, request.data);
});

export const cleanupgamemembers = onCall(async (request) => {
  validateData(request, { gameId: "string" });
  return await cleanupGameMembersLogic(request.data.gameId);
});

export const helloworld = onCall(() => ({ message: "Hello world!" }));

export const cleanupoldgames = onSchedule({ schedule: "every 1 hours" }, async () => await cleanupOldGamesLogic(db));
export const ongameupdatedsendturnnotification = onDocumentUpdated('games/{gameId}', async () => null);

export const closevoteroundtask = onTaskDispatched({
  retryConfig: { maxAttempts: 1, minBackoffSeconds: 60 },
  rateLimits: { maxConcurrentDispatches: 1000 },
}, async (request) => {
  const gameId = request.data.gameId;
  const round = request.data.round;
  if (!gameId || typeof round !== 'number') return;

  await db.runTransaction(async (tx) => {
    const ref = db.collection("games").doc(gameId);
    const snap = await tx.get(ref);
    if (!snap.exists) return;
    const game = snap.data() as GameDoc;

    // Solo cerrar si la ronda no ha cambiado
    if (game.voteRound === round && game.status === "active" && !game.noTimeLimit) {
      const now = Date.now();
      if (game.voteDeadline && game.voteDeadline.toMillis() <= now) {
        const votesInRoundSnap = await tx.get(ref.collection("votes").where("round", "==", round).where("team", "==", game.turn));
        const votes: VoteInfo[] = votesInRoundSnap.docs.map((d: any) => ({
          uid: d.get("uid") || d.id,
          move: d.get("move"),
          userName: d.get("userName"),
          ref: d.ref,
        }));
        await executeRoundClose(tx, ref, game, now, votes);
      }
    }
  });
});

