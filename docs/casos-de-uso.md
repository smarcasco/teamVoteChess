# Casos de uso - VoteChess

Este documento describe los casos de uso principales de la aplicación VoteChess.

## Actores

| Actor | Descripcion |
|---|---|
| **Usuario anonimo** | Accede sin cuenta registrada. Solo puede unirse como espectador. |
| **Usuario registrado** | Tiene cuenta con email/password. Puede crear partidas y votar. |
| **Creador de partida** | Usuario registrado que creo la partida actual. Tiene control de inicio y cierre de rondas. |
| **Jugador** | Miembro activo de un equipo (`white` o `black`). Puede votar movimientos. |
| **Espectador** | Miembro en modo observacion. No puede votar. |
| **Backend (Cloud Functions)** | Actor de sistema. Valida, aplica movimientos y actualiza el estado de la partida. |

---

## CU-01: Registrar usuario

**Actor principal:** Usuario anonimo

**Precondicion:**
- No existe sesion activa en Firebase Auth.

**Flujo principal:**
1. El usuario abre la pantalla de login.
2. Pulsa el boton "Crear usuario".
3. Rellena el formulario: email, contrasena (>=6 caracteres), nombre, apellidos e idioma.
4. Pulsa "Crear usuario" en el dialogo de registro.
5. El sistema crea la cuenta en Firebase Auth.
6. El sistema guarda el perfil en `users/{uid}` (email, nombre, apellidos, idioma, timestamp).
7. El sistema actualiza `displayName` en Firebase Auth.
8. El sistema navega a la pantalla Home.

**Flujos alternativos:**
- **A1 - Email invalido:** El sistema muestra error de validacion en el campo de email.
- **A2 - Contrasena corta:** El sistema muestra error de validacion en el campo de contrasena.
- **A3 - Email ya en uso:** Firebase devuelve `ERROR_EMAIL_ALREADY_IN_USE` y se muestra mensaje de error.
- **A4 - Fallo al guardar perfil:** Se registra un warning en log, el usuario entra igualmente a Home.

**Postcondicion:**
- Existe cuenta activa en Firebase Auth.
- Existe documento `users/{uid}` en Firestore.
- El usuario esta en pantalla Home.

---

## CU-02: Iniciar sesion con email y contrasena

**Actor principal:** Usuario registrado

**Precondicion:**
- No existe sesion activa.
- El usuario tiene cuenta registrada.

**Flujo principal:**
1. El usuario abre la pantalla de login.
2. Introduce email y contrasena.
3. Pulsa "Login".
4. Firebase Auth verifica las credenciales.
5. El sistema carga el perfil desde `users/{uid}`.
6. El sistema restaura idioma, nombre y apellidos.
7. El sistema navega a Home.

**Flujos alternativos:**
- **A1 - Campos vacios:** Se muestra error "Introduce email y contrasena".
- **A2 - Credenciales incorrectas:** Se muestra mensaje de error; si el email tiene formato valido, se ofrece dialogo de recuperacion de contrasena.
- **A3 - Fallo de red:** Se muestra mensaje de error de red.
- **A4 - Demasiados intentos:** Firebase devuelve `ERROR_TOO_MANY_REQUESTS` y se muestra mensaje de espera.
- **A5 - Cuenta deshabilitada:** Se muestra mensaje de cuenta deshabilitada.

**Postcondicion:**
- Sesion activa en Firebase Auth.
- El usuario esta en pantalla Home con perfil cargado.

---

## CU-03: Acceso anonimo

**Actor principal:** Usuario anonimo

**Precondicion:**
- No existe sesion activa.
- El acceso anonimo esta habilitado en Firebase Auth.

**Flujo principal:**
1. El usuario pulsa "Acceso anonimo".
2. Firebase Auth crea una sesion anonima.
3. El sistema navega a Home mostrando "Acceso anonimo" como nombre de usuario.

**Flujos alternativos:**
- **A1 - Acceso anonimo deshabilitado:** Se muestra mensaje de error.

**Postcondicion:**
- Sesion anonima activa.
- El usuario esta en Home.
- No tiene perfil en Firestore.

---

## CU-04: Recuperar contrasena

**Actor principal:** Usuario registrado

**Precondicion:**
- El usuario ha fallado el login con contrasena incorrecta.
- El email tiene formato valido.

**Flujo principal:**
1. El sistema muestra dialogo de recuperacion de contrasena con el email prerellenado.
2. El usuario confirma.
3. Firebase Auth envia email de recuperacion.
4. Se muestra mensaje de confirmacion en snackbar.

**Flujos alternativos:**
- **A1 - El usuario cancela:** El dialogo se cierra sin enviar email.

---

## CU-05: Modificar perfil de usuario

**Actor principal:** Usuario registrado

**Precondicion:**
- El usuario esta autenticado con email/password (no anonimo).
- Tiene cuenta activa.

**Flujo principal:**
1. Desde Home, el usuario pulsa "Modificar usuario".
2. Se abre el dialogo con email (solo lectura), nombre, apellidos e idioma.
3. El usuario edita los campos deseados.
4. Pulsa "Guardar cambios".
5. El sistema guarda el perfil actualizado en `users/{uid}`.
6. El sistema actualiza `displayName` en Firebase Auth.
7. El sistema actualiza el idioma de la UI en tiempo real.
8. Se muestra mensaje de exito en snackbar.

**Flujos alternativos:**
- **A1 - Fallo al guardar en Firestore:** Se muestra mensaje de error.
- **A2 - Fallo al actualizar displayName:** Se muestra mensaje de error.

**Postcondicion:**
- `users/{uid}` actualizado en Firestore.
- `displayName` en Firebase Auth actualizado.
- Nombre e idioma en la UI reflejan los nuevos valores.

---

## CU-06: Cambiar contrasena

**Actor principal:** Usuario registrado

**Precondicion:**
- El usuario esta autenticado con email/password.
- El dialogo "Modificar usuario" esta abierto.

**Flujo principal:**
1. El usuario pulsa "Cambiar contrasena".
2. Se abre el dialogo con: contrasena actual, nueva contrasena, confirmacion.
3. El usuario rellena los campos y pulsa "Cambiar contrasena".
4. El sistema valida:
   - Ningún campo vacio.
   - Nueva contrasena y confirmacion coinciden.
   - Nueva contrasena tiene >=6 caracteres.
5. El sistema reautentica con `EmailAuthProvider` usando la contrasena actual.
6. El sistema ejecuta `updatePassword(nuevaContrasena)`.
7. Se muestra mensaje de exito en snackbar.

**Flujos alternativos:**
- **A1 - Campo vacio:** Se muestra "Rellena todos los campos de contrasena".
- **A2 - Confirmacion incorrecta:** Se muestra "Nueva contrasena y confirmacion no coinciden".
- **A3 - Contrasena demasiado corta:** Se muestra error de longitud minima.
- **A4 - Contrasena actual incorrecta:** Se muestra "La contrasena actual es incorrecta".
- **A5 - Usuario anonimo:** Se muestra "Cambio de contrasena no disponible para este tipo de cuenta".

---

## CU-07: Cerrar sesion

**Actor principal:** Usuario autenticado

**Precondicion:**
- El usuario esta en pantalla Home.

**Flujo principal:**
1. El usuario pulsa "Cerrar sesion".
2. Se muestra dialogo de confirmacion.
3. El usuario confirma.
4. Firebase Auth cierra la sesion.
5. El sistema limpia el estado local (nombre, email, perfil).
6. El sistema navega a pantalla de Login.

**Flujos alternativos:**
- **A1 - El usuario cancela:** El dialogo se cierra sin cerrar sesion.

---

## CU-08: Crear partida online

**Actor principal:** Usuario registrado

**Precondicion:**
- El usuario esta en Home con sesion activa.

**Flujo principal:**
1. El usuario pulsa "Crear partida".
2. Se abre dialogo con selector de equipo (`white`/`black`) y slider de duracion de ronda (10-120 s).
3. El usuario elige configuracion y pulsa "Crear partida".
4. La app llama a la Cloud Function `createGame` con `team` y `voteDurationSec`.
5. El backend crea el documento `games/{gameId}` con estado inicial:
   - `status = active`, `voteRound = 0`, `turn = white`, `fen = START_FEN`, `voteDeadline = null`.
6. El backend crea `members/{uid}` del creador con el equipo elegido.
7. La app abre `ChessActivity` con `gameId`, `gameCode` y `playerTeam`.

**Flujos alternativos:**
- **A1 - Fallo de la Cloud Function:** Se muestra mensaje de error; en build debug se incluye info de diagnostico.

**Postcondicion:**
- Partida creada en Firestore.
- El creador esta en `ChessActivity` como miembro del equipo elegido.

---

## CU-09: Unirse a partida por codigo

**Actor principal:** Usuario autenticado (registrado o anonimo)

**Precondicion:**
- El usuario conoce el codigo de la partida.
- La partida existe y esta activa.

**Flujo principal:**
1. Desde Home, el usuario pulsa "Buscar partida".
2. Introduce el codigo de partida (se normaliza a mayusculas) y elige equipo (`white`/`black`/`espectador`).
3. La app llama a `joinGameByCode` con `gameCode` y `team`.
4. El backend busca la partida activa por codigo.
5. El backend guarda `members/{uid}` con el equipo elegido.
6. La app abre `ChessActivity`.

**Flujos alternativos:**
- **A1 - Codigo vacio:** La app muestra error de validacion sin llamar al backend.
- **A2 - Formato de codigo invalido:** El backend devuelve `INVALID_ARGUMENT`.
- **A3 - Partida no encontrada:** El backend devuelve `NOT_FOUND`.
- **A4 - Partida cerrada:** El backend devuelve `FAILED_PRECONDITION`.
- **A5 - No autenticado:** El backend devuelve `UNAUTHENTICATED`.

**Postcondicion:**
- `members/{uid}` existe en la partida con el equipo elegido.
- El usuario esta en `ChessActivity`.

---

## CU-10: Iniciar partida (ronda 0 -> ronda 1)

**Actor principal:** Creador de partida

**Precondicion:**
- La partida esta en `voteRound = 0`.
- Hay al menos un jugador en el equipo blanco y uno en el negro.

**Flujo principal:**
1. En `ChessActivity`, el creador ve el boton "Iniciar partida" (solo visible en ronda 0).
2. Pulsa el boton.
3. La app llama a `closeVoteRound` con `gameId`.
4. El backend valida que hay jugadores en ambos equipos.
5. El backend actualiza `games/{gameId}`:
   - `voteRound = 1`, `turn = white`, `voteDeadline = now + voteDurationSec`.
6. Todos los clientes reciben la actualizacion en tiempo real via Firestore listener.
7. Se muestra snackbar "Partida iniciada. La ronda 1 esta abierta.".

**Flujos alternativos:**
- **A1 - Falta jugador en algun equipo:** El backend devuelve `FAILED_PRECONDITION` con "Both teams need at least one player". La UI muestra el mensaje y deshabilita el boton.
- **A2 - No es el creador:** El backend devuelve `PERMISSION_DENIED`.

**Postcondicion:**
- `voteRound = 1` en Firestore.
- El temporizador de ronda esta activo.

---

## CU-11: Votar movimiento

**Actor principal:** Jugador (equipo activo en el turno actual)

**Precondicion:**
- La partida esta activa (`status = active`).
- `voteRound >= 1` y `voteDeadline` no ha vencido.
- Es el turno del equipo del jugador.
- El jugador no ha votado en esta ronda.

**Flujo principal:**
1. El jugador pulsa una pieza de su equipo en el tablero.
2. La app resalta los movimientos legales.
3. El jugador pulsa el casille de destino.
4. La app codifica el movimiento en formato LAN (ej. `e2e4`).
5. La app llama a `submitVote` con `gameId` y `move`.
6. El backend valida:
   - Partida activa.
   - Ronda abierta (deadline no vencida).
   - El jugador es miembro del equipo activo.
   - Existe al menos un jugador en el equipo contrario.
   - Es el turno del equipo del jugador.
   - El jugador no ha votado ya en esta ronda.
7. El backend guarda/actualiza `votes/{uid}`.
8. La UI muestra snackbar "Voto enviado: e2e4".

**Flujos alternativos:**
- **A1 - Partida no iniciada:** La UI muestra "La partida no ha comenzado todavia".
- **A2 - Espectador:** La UI muestra "Los espectadores no pueden votar".
- **A3 - No es turno del equipo:** La UI muestra "No es el turno de tu equipo".
- **A4 - Ya ha votado:** La UI muestra "Ya has votado en esta ronda".
- **A5 - Equipo contrario vacio:** El backend devuelve `FAILED_PRECONDITION`. La UI muestra el mensaje correspondiente.

**Postcondicion:**
- `votes/{uid}` actualizado en Firestore con el movimiento y la ronda.

---

## CU-12: Ver votos del equipo

**Actor principal:** Jugador (que ya ha votado en la ronda actual)

**Precondicion:**
- El jugador ha votado en la ronda actual.
- La partida esta activa.

**Flujo principal:**
1. El jugador pulsa el icono de votos (solo habilitado tras votar).
2. Se abre el modal de votos del equipo.
3. Se muestran los movimientos votados por los compañeros de equipo (excluyendo el propio).

**Flujos alternativos:**
- **A1 - Sin voto propio:** La UI muestra "Puedes ver los votos del equipo despues de votar".
- **A2 - Sin otros votos:** El modal muestra "No hay votos de otros compañeros todavia".

---

## CU-13: Cierre automatico de ronda

**Actor principal:** Creador de partida (automatico via LaunchedEffect)

**Precondicion:**
- La partida esta en ronda >= 1.
- El temporizador de ronda ha llegado a 0.
- El creador esta en `ChessActivity`.

**Flujo principal:**
1. El countdown llega a 0 (`secondsRemaining == 0`).
2. La app del creador llama automaticamente a `closeVoteRound`.
3. El backend toma los votos validos de la ronda/equipo actual.
4. Para cada voto, valida el movimiento sobre el FEN actual con `chess.js`.
5. Cuenta votos validos; si hay empate, elige aleatoriamente entre los mas votados.
6. Aplica el movimiento ganador y calcula `fenAfter`, `nextTurn`.
7. Guarda en `moves/{round}` y actualiza `games/{gameId}`:
   - `lastMove`, `fen`, `turn`, `voteRound`, `voteDeadline` nueva.
8. Elimina los votos de la ronda cerrada.
9. Todos los clientes reciben la actualizacion via Firestore listener y el tablero se sincroniza con el nuevo FEN.

**Flujos alternativos:**
- **A1 - Sin votos:** El backend avanza ronda y turno sin mover pieza.
- **A2 - Todos los votos son ilegales:** Igual que A1.
- **A3 - Creador no esta en la app:** La ronda no se cierra hasta que el creador abra la app y se dispare el LaunchedEffect.

**Postcondicion:**
- `voteRound` incrementado.
- `turn` cambiado al equipo contrario.
- `fen` actualizado con el movimiento aplicado.
- `lastMove` actualizado.
- Votos de la ronda eliminados.

---

## CU-14: Sincronizacion en tiempo real del tablero

**Actor principal:** Todos los participantes (jugadores y espectadores)

**Precondicion:**
- El usuario esta en `ChessActivity` con `gameId` valido.

**Flujo principal:**
1. Al entrar en `ChessActivity`, se registran tres listeners en Firestore:
   - `games/{gameId}` → turno, ronda, estado, FEN, deadline, duracion, ultimo movimiento.
   - `members/{currentUid}` → equipo del jugador actual.
   - `members/*` → lista de miembros para el modal de equipos.
2. Cualquier cambio en Firestore se refleja en la UI en tiempo real.
3. Cuando llega un nuevo `fen`, el tablero se reconstruye y se resetea la seleccion local.
4. Al salir de `ChessActivity`, todos los listeners se desregistran.

**Flujos alternativos:**
- **A1 - Error de sincronizacion:** Se muestra snackbar "No se pudo sincronizar el estado de la partida".
- **A2 - Partida no encontrada:** Se muestra snackbar "Partida no encontrada".

---

## CU-15: Ver miembros de la partida

**Actor principal:** Cualquier participante en partida online

**Precondicion:**
- El usuario esta en `ChessActivity` en modo online.

**Flujo principal:**
1. El usuario pulsa el icono de miembros.
2. Se abre el modal con dos columnas: "Blancas" y "Negras".
3. Se muestran los nombres de los jugadores por equipo.
4. El nombre mostrado usa la siguiente prioridad:
   1. `name + lastName` de `users/{uid}`.
   2. `email` si no hay nombre.
   3. Primeros 8 caracteres del UID como fallback.

**Postcondicion:** Ninguna (solo lectura).

---

## CU-16: Fin de partida

**Actor principal:** Backend (Cloud Functions)

**Precondicion:**
- `chess.js` detecta jaque mate al aplicar un movimiento.

**Flujo principal:**
1. Al cerrar una ronda, `chess.js` detecta jaque mate tras aplicar el movimiento ganador.
2. El backend actualiza `games/{gameId}`:
   - `status = finished`
   - `winnerTeam = white | black`
3. Todos los clientes reciben la actualizacion via listener.
4. La UI muestra el dialogo "FIN DE PARTIDA" con el equipo ganador y los miembros del equipo.

**Postcondicion:**
- `status = finished` en Firestore.
- Ninguna ronda mas puede abrirse.
- El tablero queda en modo solo lectura.

---

## CU-17: Configurar tablero

**Actor principal:** Cualquier usuario en `ChessActivity`

**Precondicion:**
- El usuario esta en `ChessActivity`.

**Flujo principal:**
1. El usuario pulsa el icono de ajustes.
2. Se abre el dialogo de configuracion del tablero.
3. El usuario ajusta:
   - Tamaño de piezas (slider 16-32 sp).
   - Color de piezas blancas (4 opciones).
   - Color de piezas negras (4 opciones).
   - Color de casillas claras (4 opciones).
   - Color de casillas oscuras (4 opciones).
4. Cada cambio se persiste en `SharedPreferences` inmediatamente.
5. El tablero se actualiza en tiempo real.

**Postcondicion:**
- Preferencias guardadas; se recuperan en la proxima apertura de `ChessActivity`.

---

## Resumen de casos de uso

| ID    | Nombre                        | Actor                   |
|-------|-------------------------------|-------------------------|
| CU-01 | Registrar usuario             | Usuario anonimo         |
| CU-02 | Iniciar sesion                | Usuario registrado      |
| CU-03 | Acceso anonimo                | Usuario anonimo         |
| CU-04 | Recuperar contrasena          | Usuario registrado      |
| CU-05 | Modificar perfil              | Usuario registrado      |
| CU-06 | Cambiar contrasena            | Usuario registrado      |
| CU-07 | Cerrar sesion                 | Usuario autenticado     |
| CU-08 | Crear partida online          | Usuario registrado      |
| CU-09 | Unirse a partida por codigo   | Usuario autenticado     |
| CU-10 | Iniciar partida (ronda 0)     | Creador de partida      |
| CU-11 | Votar movimiento              | Jugador                 |
| CU-12 | Ver votos del equipo          | Jugador (ya votado)     |
| CU-13 | Cierre automatico de ronda    | Creador (automatico)    |
| CU-14 | Sincronizacion en tiempo real | Todos los participantes |
| CU-15 | Ver miembros de la partida    | Todos los participantes |
| CU-16 | Fin de partida                | Backend                 |
| CU-17 | Configurar tablero            | Cualquier usuario       |

