# TODO
## Pendiente
- [ ] **16 Kb**: Convertir el nativo de stockfish a 16K y que siga funcionando.
- [ ] **Número de votos**: En el historico que ponga el número de votos y un botón que puedas ver los que votaron eso en orden alfabético.
- [ ] **Saltar jugador**: Saltar jugador no salta jugador para nada.
- [ ] **Alumno**: En un juego que eºstan el alumno y el profesor, el profesor no obtiene el botón para mover el jugador. 

## Hecho
- [x] **Visibilidad de contraseña**: Añadido icono de "ojo" en los campos de contraseña para alternar la visibilidad en el inicio de sesión y registro.
- [x] **Ajuste de tamaño de piezas**: Cambiado el tamaño por defecto a 0.7f y ajustado el rango del slider entre 0.25f y 1.0f.
- [x] **Versión de la App y Seguimiento**: Incremento a v0.1.4, visualización de la versión en la UI y seguimiento automático de la versión del usuario en Firestore.
- [x] **Evaluación Stockfish en Guess Mode**: Integración de evaluación para movimientos incorrectos y caché de evaluaciones durante la navegación por el historial.
- [x] **Gestión de usuarios (isCreator)**: Nueva pantalla para administradores que permite listar usuarios, ver sus detalles y gestionar las propiedades `knowQuestions`, `isPremium` (solo activación) y visualización de la fecha de última conexión.
- [x] **Stockfish**: Meter a stockfish y que se pueda jugar contra stockfish.
- [x] **Resetear contraseña**: Cuando las credenciales son incorrectas se muestra un diálogo "Credenciales incorrectas" con botones "Restaurar contraseña" (envía email de recuperación a Firebase Auth) y "Cancelar".
- [x] **Aviso sin rivales al iniciar partida**: Mostrar un aviso o mensaje de error claro cuando el creador intenta iniciar una partida en línea y no hay suficientes jugadores en uno o ambos equipos (sin rivales).
- [x] **Historial en partida**: Se hace un lio la aplicación al revisar el historial en medio de la partida.