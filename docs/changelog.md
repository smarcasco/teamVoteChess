# Changelog

## v0.1.1 — 2026-05-05 (Closed Testing)

### Backend / Cloud Functions
- **Filtro de partidas abiertas por antigüedad:** `searchOpenGames` ahora solo devuelve partidas creadas hace menos de 1 hora, evitando que aparezcan lobbies abandonados.

### Android App
- **Promoción en modo adivinar + bot:** al pasar al modo "jugar contra Stockfish" dentro del modo adivinar, la promoción de peón ahora muestra correctamente el panel de selección de pieza (igual que en el modo jugar normal).
- **Movimientos en SAN:** los movimientos en el modo "jugar contra bot" desde el modo adivinar se muestran correctamente en notación SAN, incluyendo desambiguación y en passant.

---

## v0.1.0 — 2026-05-04 (Closed Testing)

### Android App
- **Cierre automático de ronda corregido:** el temporizador ahora reintenta cerrar la ronda cada segundo mientras el tiempo es 0, en lugar de hacerlo solo la primera vez que cambia. Esto resuelve el bloqueo cuando el primer intento fallaba por diferencia de reloj entre cliente y servidor.
- **Forfeit sin votos funcional:** al expirar el tiempo sin votos, el backend ya terminaba la partida correctamente; ahora el cliente llama al cierre de forma fiable en todos los casos.
- **Ganador mostrado correctamente:** el campo `winnerTeam` escrito por el backend ya se lee correctamente en la app (antes se leía `winner`, que siempre era nulo). El diálogo de fin de partida ahora muestra el equipo ganador real.
- **Errores de cierre silenciosos:** los reintentos automáticos de cierre de ronda ya no muestran mensajes de error transitorios ("Voting still open") al usuario.
- **Pista de siguiente movimiento (Next Hint):** nuevo botón en la pantalla de adivinanza que muestra la pista del siguiente movimiento esperado.
- **Niveles de bot en texto:** el nombre del nivel del bot (Fácil / Medio / Difícil) ahora se muestra en el selector de dificultad.

### Backend / Cloud Functions
- Sin cambios en esta versión.

---

## v0.0.2 — 2026-04-13 (Closed Testing)

### Backend / Cloud Functions
- Nueva función callable `searchOpenGames`: devuelve hasta 30 partidas activas con `voteRound=0` (creadas pero no iniciadas), ordenadas por fecha de creación descendente.
- Nueva función callable `leaveGame`: elimina al jugador de la partida; si su equipo queda sin jugadores, ese equipo pierde automáticamente (`finishReason=abandoned`).
- Nuevo índice compuesto en Firestore: `status ASC + voteRound ASC + createdAt DESC` sobre la colección `games`.

### Android App
- **Buscar partidas abiertas:** el icono de lupa 🔍 en el diálogo "Buscar Partida" ahora muestra un listado de partidas creadas pero aún no iniciadas (lobby). Al pulsar una fila se rellena automáticamente el código de partida.
  - Columnas: Nombre y Código. Las partidas sin nombre muestran "SIN NOMBRE". Las partidas con bot muestran 🤖.
- **Nombre de partida:** al crear una partida, el creador puede asignarle un nombre opcional (máx. 50 caracteres). El nombre aparece en la lista de partidas activas, historial de partidas y dentro de la partida.
  - Las partidas sin nombre muestran "SIN NOMBRE" / "NO NAME".
- **Auto-cierre de ronda:** la ronda se cierra automáticamente cuando todos los miembros del equipo han votado, sin esperar al temporizador.
- **Cierre de ronda independiente del creador:** cualquier jugador puede cerrar la ronda una vez expirado el temporizador (ya no es exclusivo del creador).

---

## v0.0.1 — 2026-04-13 (Closed Testing)

### Android App
- Primera versión publicada en Google Play (closed testing).
- Soporte para partidas online multijugador con votación por equipo.
- Chat de equipo en tiempo real (blancas/negras) — solo visible para los miembros del equipo.
- Historial de movimientos con notación de ajedrez (ej: "1 Blancas", "1 Negras", "2 Blancas"…).
- Actualizado runtime de Cloud Functions a Node.js 22 (Gen2, europe-west1).

---

## 2026-04-13

### Backend / Cloud Functions
- `createGame` ya no inicia automáticamente la partida cuando hay bot. Todas las partidas (con y sin bot) arrancan con `voteRound=0` y `voteDeadline=null`, esperando que el creador pulse "Iniciar partida".
  - Esto permite que otros jugadores se unan al equipo del creador antes de iniciar.
  - El robot ocupa el equipo contrario; nadie puede unirse al equipo del robot.
- `closeVoteRound` con `voteRound=0` ya omitía la comprobación "ambos equipos necesitan jugadores" cuando `botTeam` está definido — el creador puede iniciar con 1 solo jugador humano (+ el bot como equipo rival).

### Android App
- `MessagesActivity` rediseñada con tabla de cabeceras siempre visibles:
  - Columnas: Seleccionar (checkbox), Emisor, Asunto.
  - Checkbox de cabecera actúa como "seleccionar todo / deseleccionar todo".
  - Clic en una fila abre el detalle del mensaje.
- Barra de acciones encima de la tabla con tres botones:
  - `+` — abre diálogo para redactar y enviar un mensaje nuevo via `sendInboxMessage`.
  - Eliminar (🗑) — habilitado con ≥1 seleccionado; ejecuta borrado real en Firestore via `WriteBatch`; muestra error si falla.
  - Responder (↩) — habilitado solo con exactamente 1 seleccionado; abre el diálogo de composición con el asunto pre-rellenado como `Re: {asunto original}`.
- Añadidas traducciones ES/EN para: `messages_new`, `messages_delete`, `messages_reply`, `messages_delete_confirm`, `messages_compose_to`, `messages_compose_body`, `messages_compose_send`, `messages_compose_sending`, `messages_send_error`.

### Backend / Cloud Functions
- Nueva funcion callable `sendInboxMessage` para escribir mensajes en `inbox/{userId}/messages/{messageId}`.
- Estructura de mensaje recibida:
  - `receivedAt` (timestamp)
  - `emisor` (string)
  - `asunto` (string)
  - `mensaje` (string)

### Android App
- `MessagesActivity` ahora lee desde `inbox/{uid}/messages` ordenado por `receivedAt`.
- Mapeo de campos actualizado a `emisor`, `asunto` y `mensaje`.

### Seguridad Firestore
- Eliminada la regla legacy de `/messages/{messageId}`.
- Nueva regla para inbox por usuario:
  - `match /inbox/{userId}/messages/{messageId}`
  - `allow read: if isSelf(userId)`
  - `allow delete: if isSelf(userId)` ← el propietario puede borrar sus mensajes desde el cliente
  - `allow create, update: if false` ← escritura solo desde backend (Cloud Functions)

## 2026-04-12

### Backend / Cloud Functions
- `joinGameByCode` ahora permite abrir partidas finalizadas por codigo en modo solo lectura (`spectator`).
- `closeVoteRound` ahora guarda `votesByUid` en `games/{gameId}/moves/{round}` para conservar que voto cada jugador en cada ronda.

### Android App
- Al unirse por codigo, la app usa `playerTeam` devuelto por backend (evita intentar jugar en partidas ya finalizadas).
- En `ChessActivity`, cuando la partida esta finalizada, se puede abrir un modal de historial de votos por ronda.
- El historial muestra por movimiento:
  - ronda,
  - equipo que jugo,
  - movimiento seleccionado,
  - voto de cada jugador (incluyendo el propio).

### Documentacion
- Actualizado `docs/online-game-flow.md` con:
  - join de partidas finalizadas en solo lectura,
  - campo `votesByUid` en el historial de movimientos.

## 2026-04-10

### Backend / Cloud Functions
- Añadidas funciones callable Gen2 en `europe-west1`:
  - `createGame`
  - `joinGameByCode`
  - `submitVote`
  - `closeVoteRound`
- Integrado `chess.js` en `functions` para validar y aplicar movimientos reales sobre FEN.
- Inicializacion de partidas con `START_FEN` en vez de `null`.
- `closeVoteRound` ahora:
  - cuenta votos legales sobre el FEN actual,
  - resuelve empates aleatoriamente entre movimientos mas votados,
  - guarda `fenAfter`, `lastMove`, `turn` y `voteRound` actualizados.
- `submitVote` ahora bloquea el voto si no existe al menos un jugador en el equipo contrario.
- Configuradas identidades de servicio necesarias para Cloud Functions Gen2 en el proyecto `voteteamchess`.
- Deploy de functions completado correctamente en Firebase.

### Android App
- Añadida integracion online en `ChessActivity`:
  - escucha en tiempo real de `games/{gameId}`,
  - carga del tablero desde `fen`,
  - envio de votos mediante `submitVote`,
  - cierre de ronda para creador mediante `closeVoteRound`.
- Al crear partida, el creador puede elegir equipo inicial (`white` o `black`).
- Nuevo boton `Miembros` junto a `Ajustes` en partida online:
  - abre modal con dos columnas (`Blancas` y `Negras`),
  - muestra jugadores apuntados por equipo en tiempo real.
- Mejorado diagnostico de errores en `createGame` y `submitVote`:
  - logging estructurado en Logcat con tag `VoteChess`,
  - mensajes de debug visibles en build depurable.
- Añadido selector de equipo al unirse a partida (`white`, `black`, `spectator`).
- Añadidas traducciones EN/ES para flujo online y mensajes de rondas.

### Perfil de usuario
- Nuevo flujo de perfil de usuario documentado en `docs/user-profile-flow.md`.
- Persistencia de perfil en Firestore (`users/{uid}`):
  - `email`
  - `name`
  - `lastName`
  - `language`
  - `updatedAt`
- Al registrarse:
  - se guarda el perfil en Firestore,
  - se actualiza `displayName` en Firebase Auth.
- Al iniciar sesion:
  - se recupera perfil desde Firestore,
  - se restaura idioma y nombre mostrado.
- Nuevo boton de `Modificar usuario` en Home:
  - email solo lectura,
  - edicion de nombre,
  - edicion de apellidos,
  - cambio de idioma.
- Cambio de contrasena movido a pantalla dedicada:
  - contrasena actual,
  - nueva contrasena,
  - confirmacion,
  - reautenticacion con `EmailAuthProvider` antes de `updatePassword`.

### Documentacion
- Creado `docs/user-profile-flow.md` con:
  - objetivo,
  - estructura de datos,
  - flujo de registro/login/edicion,
  - reglas de negocio,
  - checklist de QA.
- Creado este archivo `docs/changelog.md` para llevar historico de cambios.

## Plantilla para nuevas entradas

### YYYY-MM-DD

#### Backend / Cloud Functions
- ...

#### Android App
- ...

#### Perfil de usuario
- ...

#### Documentacion
- ...

