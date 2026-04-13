# Manual de prueba - Rondas automaticas (sin boton cerrar ronda)

Este manual valida el comportamiento actual de la partida online:

- Inicio manual solo en ronda 0 por el creador.
- Sin boton de cerrar ronda durante rondas activas.
- Al acabar el tiempo, la ronda se cierra automaticamente (controlado por el creador).
- Si no hay votos del equipo en turno, ese equipo pierde la partida.
- Si un movimiento aplicado deja jaque mate, la partida termina y se muestra aviso de fin.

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
- Como no hubo movimiento/votos validos, la partida finaliza.
- Pierde el equipo en turno y gana el equipo contrario.
- Se muestra aviso de fin con ganador y miembros del equipo ganador.

## 5. Caso D - Forfeit por no mover en su turno

1. Iniciar una ronda activa donde sea turno de `white`.
2. No votar con ningun jugador de `white` y esperar a `0`.
3. Repetir en otra partida con turno de `black`.

Resultado esperado:

- En ambos casos, la partida finaliza automaticamente en ese mismo cierre de ronda.
- Gana el equipo contrario al que no movio en su turno.

## 6. Evidencias recomendadas

- Captura 1: ronda 0 antes de iniciar.
- Captura 2: ronda 1 sin boton cerrar ronda.
- Captura 3: timer en 0.
- Captura 4: siguiente ronda creada automaticamente.

## 7. Caso E - Fin de partida por jaque mate

1. Preparar una partida en una posicion cercana a mate (o jugar una secuencia rapida de mate).
2. En la ronda activa, votar el movimiento que produce jaque mate.
3. Esperar al cierre de ronda y aplicacion del movimiento ganador.

Resultado esperado:

- El backend marca la partida como `status = finished`.
- Se guarda `winnerTeam` con el equipo ganador.
- En clientes aparece el mismo aviso/modal de fin de partida usado en otros finales.
- El tablero queda en modo solo lectura (sin nuevas rondas).

## 8. Checklist rapido

- [ ] Ronda 0 se inicia manualmente por creador.
- [ ] No hay boton `Cerrar ronda` en rondas activas.
- [ ] Al llegar a 0 sin votos/movimiento, la partida termina por forfeit.
- [ ] Sin votos, pierde el equipo en turno y la partida termina.
- [ ] Si hay jaque mate, aparece el aviso de fin de partida y no se abre otra ronda.

## 9. Caso F - Fin de partida por tablas

1. Preparar una secuencia que termine en tablas (por ejemplo, ahogado o material insuficiente).
2. En la ronda activa, votar el movimiento que deja la posicion de tablas.
3. Esperar al cierre de ronda y aplicacion del movimiento ganador.

Resultado esperado:

- El backend marca `status = finished`.
- `winnerTeam` queda en `null`.
- La app muestra el aviso/modal de fin indicando tablas y la causa (ahogado, repeticion triple, material insuficiente o regla de 50 movimientos).
- No se abre una nueva ronda.

