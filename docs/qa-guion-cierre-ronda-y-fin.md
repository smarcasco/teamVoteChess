# Manual de prueba - Rondas automaticas (sin boton cerrar ronda)

Este manual valida el comportamiento actual de la partida online:

- Inicio manual solo en ronda 0 por el creador.
- Sin boton de cerrar ronda durante rondas activas.
- Al acabar el tiempo, la ronda se cierra automaticamente (controlado por el creador).
- Avance a nueva ronda aunque no haya votos.

## 1. Precondiciones

- Proyecto Firebase: `voteteamchess`.
- App Android actualizada con los ultimos cambios.
- Dos cuentas:
  - `U1` (creador)
  - `U2` (jugador invitado)
- Duracion de ronda recomendada para QA: 10 segundos.

## 2. Caso A - Inicio de partida en ronda 0

1. `U1` crea partida (elige color y duracion).
2. Verificar que se muestra estado de partida no iniciada (ronda 0).
3. Verificar que en ronda 0 solo aparece boton de `Iniciar partida` para `U1`.
4. `U2` entra a la partida en el color contrario.
5. `U1` pulsa `Iniciar partida`.

Resultado esperado:

- La partida pasa a ronda 1.
- Empieza el temporizador.
- `U2` no tiene boton de iniciar/cerrar, solo puede refrescar si sigue en ronda 0.

## 3. Caso B - No existe boton cerrar ronda en rondas activas

1. Con partida ya iniciada (ronda >= 1), mirar la zona de controles.
2. Esperar mientras baja el temporizador.

Resultado esperado:

- No aparece boton `Cerrar ronda` en ronda activa.
- Solo queda la informacion de ronda/tiempo y controles normales de pantalla.

## 4. Caso C - Cierre automatico al terminar tiempo

1. En una ronda activa, no votar con ningun jugador.
2. Esperar a que el temporizador llegue a `0`.
3. Observar el estado durante los siguientes segundos.

Resultado esperado:

- La ronda se cierra automaticamente.
- Se crea la siguiente ronda (`voteRound` incrementa).
- Cambia el turno (`white` <-> `black`).
- Se reinicia el temporizador con la duracion configurada.

## 5. Caso D - Avance de ronda sin votos

1. Repetir 2 rondas consecutivas sin votos.
2. Verificar cambios de turno y ronda en cada ciclo.

Resultado esperado:

- La partida no se bloquea aunque no haya votos.
- Las rondas siguen avanzando automaticamente.

## 6. Evidencias recomendadas

- Captura 1: ronda 0 antes de iniciar.
- Captura 2: ronda 1 sin boton cerrar ronda.
- Captura 3: timer en 0.
- Captura 4: siguiente ronda creada automaticamente.

## 7. Checklist rapido

- [ ] Ronda 0 se inicia manualmente por creador.
- [ ] No hay boton `Cerrar ronda` en rondas activas.
- [ ] Al llegar a 0, la ronda avanza sola.
- [ ] Sin votos tambien avanza a siguiente ronda.

