# Flujo de partida online

Este documento describe el flujo de partida online de VoteChess usando Android + Firebase.

## Alcance

Incluye:

- Crear partida
- Unirse por codigo
- Seleccion de equipo al crear partida
- Votacion por turnos
- Cierre de ronda por creador
- Sincronizacion de tablero desde FEN
- Listado de miembros por equipo

## Arquitectura

- Cliente Android:
  - `MainActivity` (crear/unirse)
  - `ChessActivity` (partida online, voto, miembros, tablero)
- Backend:
  - Cloud Functions Gen2 (`europe-west1`)
    - `createGame`
    - `joinGameByCode`
    - `submitVote`
    - `closeVoteRound`
- Datos:
  - Firestore (`games`, `members`, `votes`, `moves`, `users`)

## Modelo de datos principal

### `games/{gameId}`

Campos relevantes:

- `gameCode`
- `status` (`active`/`finished`)
- `turn` (`white`/`black`)
- `voteRound`
- `voteDurationSec`
- `voteDeadline`
- `createdBy`
- `lastMove`
- `fen`

### `games/{gameId}/members/{uid}`

- `team` (`white`/`black`/`spectator`)
- `joinedAt`

### `games/{gameId}/votes/{uid}`

- `round`
- `team`
- `move`
- `createdAt`

### `games/{gameId}/moves/{round}`

- `round`
- `team`
- `move`
- `votesByUid` (map `uid -> move` de los votos emitidos en la ronda)
- `fenAfter`
- `maxVotes`
- `tieSize`
- `appliedAt`

## Flujo funcional

### 1) Crear partida

Desde Home:

1. Usuario pulsa `Crear partida`.
2. Se abre selector de equipo inicial (`white` o `black`).
3. Creador define `voteDurationSec` en el mismo modal de seleccion de color.
4. App llama callable `createGame` con `team` y `voteDurationSec`.
5. Backend crea `games/{gameId}` con:
   - `turn = white`
   - `voteRound = 0` (esperando inicio manual del creador)
   - `voteDurationSec` fijo para toda la partida
   - `fen = START_FEN`
6. Backend crea `members/{uid}` del creador con el equipo elegido.
7. App abre `ChessActivity` con `gameId`, `gameCode`, `playerTeam`.

### 2) Unirse por codigo

1. Usuario introduce `gameCode` y equipo (`white`/`black`/`spectator`).
2. App llama `joinGameByCode`.
3. Si la partida esta activa, backend guarda `members/{uid}`.
4. Si la partida esta finalizada, backend permite abrirla en modo solo lectura (`spectator`) sin modificar miembros.
5. App entra en `ChessActivity`.

### 3) Sincronizacion de estado en `ChessActivity`

Con listeners en Firestore:

- `games/{gameId}`:
  - turno actual, ronda, estado, tiempo restante, duracion fija de ronda, ultimo movimiento, FEN.
- `members/{currentUid}`:
  - equipo del jugador en vivo.
- `members/*`:
  - lista de miembros para modal de equipos.

Cuando llega `fen`, cliente reconstruye tablero y resetea seleccion local.

### 4) Votacion

Validaciones cliente (UI):

- partida activa
- no spectator
- debe ser turno de su equipo

Validaciones backend (`submitVote`):

- usuario autenticado
- partida activa
- ronda aun abierta (`voteDeadline`)
- usuario miembro
- equipo valido (`white`/`black`)
- coincide con `turn`
- existe al menos un jugador en el equipo contrario

Si todo ok, se guarda/actualiza voto en `votes/{uid}`.

### 5) Cierre de ronda

Solo creador, cuando vence tiempo:

1. App llama `closeVoteRound`.
2. Backend toma votos de ronda/equipo actual.
3. Valida cada movimiento sobre `fen` actual con `chess.js`.
4. Cuenta votos validos, resuelve empates aleatoriamente.
5. Aplica movimiento ganador y calcula:
   - `fenAfter`
   - `nextTurn`
6. Guarda en `moves/{round}` y actualiza `games/{gameId}`.
7. Limpia votos de la ronda.

Ademas, en cada `moves/{round}` se guarda `votesByUid` para poder revisar a posteriori que voto cada jugador en cada movimiento.

La duracion de ronda se mantiene fija usando `voteDurationSec` definido al crear partida; no se modifica en rondas siguientes.

Si no hay votos del equipo en turno (o todos los votos son invalidos y no se puede aplicar ningun movimiento), la partida termina en ese cierre: pierde el equipo que debia mover y gana el equipo contrario.

## Vista de miembros

En partida online hay boton `Miembros` (junto a `Ajustes`):

- modal con dos columnas:
  - `Blancas`
  - `Negras`
- muestra miembros por equipo en tiempo real.
- nombre mostrado:
  1. `name + lastName` de `users/{uid}`
  2. `email` si no hay nombre
  3. `uid` corto como fallback

## Mensajeria de errores (resumen)

- `NOT_FOUND` -> partida no encontrada
- `UNAUTHENTICATED`/`PERMISSION_DENIED` -> requiere login/permisos
- `FAILED_PRECONDITION` en voto:
  - spectator
  - no es turno
  - faltan jugadores en equipo contrario

## QA manual rapido

1. Crear partida eligiendo blancas.
2. Verificar que no permite votar si no hay negras.
3. Unir segundo usuario en negras.
4. Verificar que ahora si permite votar.
5. Abrir modal `Miembros` y comprobar columnas/usuarios.
6. Cerrar ronda como creador al acabar tiempo.
7. Confirmar actualizacion de `lastMove`, `turn`, `voteRound`, `fen` en UI.

## Notas

- Region de Functions usada por la app: `europe-west1`.
- El tablero online se considera fuente-de-verdad del FEN backend.

