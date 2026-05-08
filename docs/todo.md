# TODO
## Pendiente
- [ ] **16 Kb**: Convertir el nativo de stockfish a 16K y que siga funcionando.
- [ ] **Número de votos**: En el historico que ponga el número de votos y un botón que puedas ver los que votaron eso en orden alfabético.

## Hecho
- [x] **Gestión de usuarios (isCreator)**: Nueva pantalla para administradores que permite listar usuarios, ver sus detalles y gestionar las propiedades `knowQuestions`, `isPremium` (solo activación) y visualización de la fecha de última conexión.
- [x] **Flujo de unión a equipos privados**: Implementación completa de solicitudes de unión para equipos privados, incluyendo la gestión de solicitudes (aprobar/rechazar) por parte del creador con transacciones atómicas en Firestore.
- [x] **Evaluación Stockfish en Guess Mode**: Integración de evaluación para movimientos incorrectos y caché de evaluaciones durante la navegación por el historial.
- [x] **Stockfish**: Meter a stockfish y que se pueda jugar contra stockfish.
- [x] **Resetear contraseña**: Cuando las credenciales son incorrectas se muestra un diálogo "Credenciales incorrectas" con botones "Restaurar contraseña" (envía email de recuperación a Firebase Auth) y "Cancelar".
- [x] **Aviso sin rivales al iniciar partida**: Mostrar un aviso o mensaje de error claro cuando el creador intenta iniciar una partida en línea y no hay suficientes jugadores en uno o ambos equipos (sin rivales).
- [x] **Historial en partida**: Se hace un lio la aplicación al revisar el historial en medio de la partida.