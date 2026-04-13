# Manual de prueba - Partidas con bot (autoinicio)

Este guion valida el nuevo comportamiento de partidas con bot:

- La partida con bot se inicia automaticamente al crearla.
- No hace falta un jugador humano en cada bando para comenzar.
- No se puede unir nadie al equipo del bot.
- El creador controla el movimiento del bot cuando es su turno.

## 1. Precondiciones

- Proyecto Firebase: `voteteamchess`.
- App Android con los ultimos cambios de bot/autoinicio.
- Una cuenta principal `U1` (creador).
- Una cuenta secundaria `U2` para pruebas de union (opcional).
- Duracion recomendada de ronda para QA: 10-20 segundos.

## 2. Caso A - Crear partida con bot inicia de inmediato

1. `U1` entra en `Crear Partida`.
2. Activa modo bot y elige su color (por ejemplo, `white`).
3. Crea la partida.

Resultado esperado:

- La pantalla abre la partida sin estado de ronda 0.
- Se muestra ronda activa (`onlineVoteRound >= 1`).
- El temporizador aparece en marcha inmediatamente.
- No es necesario pulsar `Iniciar partida`.

## 3. Caso B - No se exige un humano en ambos equipos

1. Mantener solo `U1` en la partida (sin que entre `U2`).
2. Esperar al menos una ronda completa.

Resultado esperado:

- La ronda funciona normal con un solo humano + bot.
- No aparece bloqueo de "faltan jugadores en ambos equipos" para arrancar.
- La partida continua con cierres automáticos por tiempo.

## 4. Caso C - No existe union al equipo del bot

1. Desde otro movil/cuenta (`U2`), entrar por codigo de partida.
2. Intentar unirse al color que corresponde al bot.

Resultado esperado:

- El backend rechaza la union al equipo del bot.
- La app muestra mensaje de error de union para ese equipo.
- `U2` solo puede unirse al equipo humano (o entrar como espectador, segun flujo).

## 5. Caso D - Turno del bot lo controla el creador

1. En la partida bot, avanzar hasta que sea turno del bot.
2. Con `U1`, seleccionar pieza del color del bot y votar movimiento.

Resultado esperado:

- `U1` puede votar en turno del bot.
- Se muestra feedback de voto enviado correctamente.
- En esa ronda no puede votar dos veces para el bot.

## 6. Caso E - Comportamiento de fin de ronda se mantiene

1. Dejar expirar una ronda sin votos validos del equipo en turno.
2. Repetir en otra partida para verificar consistencia.

Resultado esperado:

- La ronda cierra automaticamente al llegar a 0.
- Si no hay movimiento valido, pierde el equipo en turno (forfeit).
- Se muestra aviso de fin de partida con ganador/resultado correspondiente.

## 7. Evidencias recomendadas

- Captura 1: pantalla tras crear partida bot (ronda activa + timer visible).
- Captura 2: intento fallido de `U2` de unirse al equipo bot.
- Captura 3: turno del bot controlado por `U1`.
- Captura 4: cierre automatico de ronda y resultado.

## 8. Checklist rapido

- [ ] Al crear partida con bot, inicia automaticamente (sin ronda 0 manual).
- [ ] No se requiere jugador humano en ambos bandos para empezar.
- [ ] No se puede unir nadie al equipo del bot.
- [ ] El creador puede mover/votar por el bot en su turno.
- [ ] Siguen funcionando cierre automatico, forfeit y fin de partida.

