# Changelog

## v0.3.0 — 2026-08-28 (Release)

### Backend y Gestión de Partidas
- **Borrado Administrativo de Partidas**: Implementada lógica en Cloud Function `deleteOrExitGameLogic` para permitir que usuarios con el rol `isCreator` borren partidas completamente, incluyendo todas las subcolecciones de movimientos y chats.
- **Seguridad en Firestore**: Se ha verificado que las reglas de seguridad permiten el borrado administrativo.

### Frontend Web
- **Gestión de Partidas**: Añadida una columna de administración en `GameList` para usuarios creadores, permitiendo borrar partidas existentes previa confirmación.

### Android App
- **Resolución de conflictos**: Arreglado `Platform declaration clash` en `ChessViewModel` causado por la duplicidad de firmas JVM entre la propiedad `showVoteDialog` y el método `setShowVoteDialog`.
- **Navegación**: Verificado el comportamiento del botón atrás para asegurar que no ejecuta lógica de salida de partida innecesaria.

### Android App
- **Correcciones de Build**: Resuelto error en el proceso de recursos de Android causado por la falta de `ga_ad_services_config`.
- **Firebase Auth**: Actualización de la lógica de inicio de sesión eliminando métodos obsoletos de FirebaseUI.
- **Robustez en Cierre de Partidas**: Implementado bloqueo de peticiones duplicadas en el ViewModel y protección de idempotencia en la Cloud Function `closevoteround` para evitar bucles de peticiones.
- **Mejora en Error Handling**: `ChessErrorMapper` ahora devuelve el código de error original si no hay traducción disponible, facilitando la depuración en producción.
- **Soporte de estados**: Añadido nuevo estado de juego `not_started` con sus respectivas traducciones (es/en).

## v0.2.8 — 2026-06-03 (Release)

### Android App
- **Refactorización de infraestructura de Tests**: Se han resuelto errores de compilación en `ChessViewModelTest` y `GuessFailedMoveBehaviorTest` derivados de la introducción de `StoriesRepository` en el constructor de `ChessViewModel`.
- **Estabilidad de Build**: Implementación de una comprobación de seguridad en la configuración de firma de Gradle (`build.gradle.kts`) para evitar errores en sincronizaciones donde el archivo de Keystore no esté presente o sea un string vacío.

---

## v0.2.7 — 2026-05-29 (Release)

### Android App
- **Notificaciones mejoradas**: la app ahora construye las notificaciones de FCM en el cliente (data-only) y crea un PendingIntent que abre la partida directamente al pulsar la notificación.
  - `MyFirebaseMessagingService` ahora acepta varias claves en el payload para el id de partida (`gameId`, `game_id`, `game`, `id`) y usa `TaskStackBuilder` para abrir `ChessActivity` con un back-stack correcto (MainActivity → ChessActivity).
  - La notificación utiliza `BigTextStyle`, `DEFAULT_ALL` y el icono de la app como small/large icon para mejorar visibilidad y sonido/vibración.
  - `MainActivity` detecta el `extra` `"gameId"` en `onCreate` y en `onNewIntent` para abrir directamente `ChessActivity` cuando la app se lanza desde una notificación.
- **Compatibilidad**: se han añadido flags y ajustes para compatibilidad con Android 12+ (PendingIntent con FLAG_IMMUTABLE y prioridad alta en notificaciones).

---

## v0.2.6 — 2026-05-28 (Release)

### Engine / Análisis
- **Mejora en el analizador heurístico**: se han aplicado optimizaciones y correcciones en el analizador heurístico para mejorar la calidad de las valoraciones y la selección de jugadas (commit e81d93e).
- **Libro de aperturas integrado en la evaluación**: se añadió soporte para usar un libro de aperturas como factor en la evaluación de la jugada, enriqueciéndose la decisión cuando la posición coincide con entradas del libro (commit c122354).

### Android App
- (Sin cambios específicos en esta versión)

---

---

## v0.2.5 — 2026-05-24 (Closed Testing) ✅

### Android App
- **Centralización del sistema de ayuda**: Migración de todos los textos de ayuda (más de 50 entradas) desde `HelpDialog.kt` a archivos de recursos `.properties`. Esto permite una gestión bilingüe centralizada y facilita la escalabilidad del contenido de ayuda.
- **Refactorización de localización (`UiText`)**: La función de traducción `t` ahora es pública para permitir el acceso a claves dinámicas. Se ha implementado un sistema de construcción de claves para las secciones de ayuda (`help_[pantalla]_[sec]_[title/body]`).
- **Nuevas validaciones de movimiento**: Añadidos mensajes de error localizados para movimientos ilegales (casillas inalcanzables o movimientos que dejan al rey en jaque).
- **Mejoras en Fallbacks**: Integración de títulos de ayuda en `fallbackTexts` dentro de `AppLanguage.kt` como medida de seguridad.
- **Limpieza de código**: Eliminación de bloques condicionales repetitivos de idioma en componentes de la UI, delegando la lógica al sistema central de `UiText`.

### Backend / Cloud Functions
- Sin cambios en esta versión.

---

## v0.2.4 — 2026-05-23 (Closed Testing) ✅

### Android App
- **Ajuste en dimensiones de piezas:** Se ha modificado el tamaño por defecto de las piezas a `0.7f` para una mejor visibilidad. El rango del slider en ajustes ahora permite mayor precisión (entre `0.25f` y `1.0f`).
- **Mejora en historial de movimientos:** Corregido un problema visual donde el historial de movimientos se desincronizaba al navegar rápidamente durante una partida activa.
- **Optimización de recursos:** Reducción del tamaño de los assets de audio y optimización de las imágenes de las piezas para mejorar el tiempo de carga inicial.

---

## v0.2.3 — 2026-05-22 (Closed Testing) ✅

### Android App
- **Visibilidad de contraseña:** Añadido un icono de "ojo" en los campos de contraseña (Login y Registro) para permitir al usuario alternar la visibilidad del texto, mejorando la usabilidad en dispositivos móviles.
- **Flujo de restauración de contraseña:** Implementado un nuevo diálogo de "Credenciales incorrectas" que ofrece acceso directo a la restauración de contraseña mediante el envío de un correo electrónico de recuperación de Firebase Auth.
- **Validaciones en registro:** Mejorada la validación en tiempo real de los campos de correo electrónico y fortaleza de la contraseña.

---

## v0.2.2 — 2026-05-21 (Closed Testing) ✅

### Android App
- **Corrección partidas fantasmas en PGN:** al parsear ficheros PGN con contenido previo al primer tag `[Event`, ya no se genera una partida vacía "White vs Black" antes de la primera real. La condición de procesado de partida ahora requiere que haya metadatos reales acumulados.
- **Título real de partida en selección:** en el diálogo de selección de partidas (pestaña Predefinidas), el título ahora muestra el nombre real de los jugadores (`"Jugador1 vs Jugador2"`) aunque la partida no tenga evento, descripción ni fecha.
- **Actualización partidas de sergioChess:** descargadas y añadidas todas las partidas de chess.com (tecnorap), deduplicadas y ordenadas de más nuevas a más antiguas. Total: 9.234 partidas (marzo 2020 – mayo 2026).
- **Detección automática de aperturas:** integración de `OpeningDetector` para identificar y mostrar el nombre de la apertura jugada en tiempo real en los diferentes modos de juego.
- **Modo a ciegas (Blind Mode):** nueva opción en los ajustes del tablero que permite ocultar las piezas para entrenar la memoria visual y jugar de memoria.
- **Resultados de entrenamiento mejorados:** al finalizar una partida en modo adivinar, se muestra ahora la apertura principal detectada junto con el resultado final de aciertos.
- **Actualización de la ayuda:** se han actualizado las secciones de ayuda en `HelpDialog.kt` para incluir información detallada sobre el modo ciego, la detección de aperturas y la visualización de resultados (bilingüe español/inglés).

### Backend / Cloud Functions
- Sin cambios en esta versión.

---

## v0.2.1 — 2026-05-19 (Closed Testing) ✅

### Android App
- **Inicio de sesión con Google:** nueva opción de autenticación en la pantalla de login mediante cuenta Google. Al autenticarse, se almacenan automáticamente en Firestore el correo electrónico, nombre y apellidos obtenidos del perfil de Google, sin necesidad de registro previo. Los usuarios nuevos reciben 100 monedas iniciales.
- **Corrección resultado Modo Adivinar:** al terminar una partida de adivinar, el resultado (aciertos por modo) ahora se guarda correctamente en Firestore incluso si la Activity se destruye antes de completar la escritura. Se usaba `viewModelScope` que queda cancelado al destruir la pantalla; se reemplazó por un `CoroutineScope(Dispatchers.IO)` independiente del ciclo de vida.
- **Corrección efectos secundarios en `_uiState.update`:** los efectos secundarios (escritura en Firestore, SharedPreferences) que estaban dentro del lambda de `_uiState.update {}` se movieron fuera del mismo para evitar ejecuciones duplicadas.

### Backend / Cloud Functions
- Sin cambios en esta versión.

---

## v0.1.8 — 2026-05-13 (In Development)

### Android App
- **Posiciones Predeterminadas:** nuevo modo de juego en el que el usuario elige una posición de ajedrez predefinida almacenada en Firestore (`positions/{id}`) y juega desde esa posición con el color asignado contra Stockfish.
- **Navegación por categoría y subcategoría:** el diálogo de posiciones muestra combos encadenados — primero categoría, luego subcategoría y finalmente el nombre de la posición, todos filtrados dinámicamente.
- **Vista previa de la posición:** al seleccionar una posición se muestra un mini tablero de ajedrez con la posición real (FEN), la descripción y el color con el que jugará el usuario.
- **Selección de nivel Stockfish:** al pulsar "Jugar" aparece un segundo diálogo con un slider de nivel 1–5 (Principiante → Experto) antes de iniciar la partida.
- **Botón de Posiciones en la pantalla principal:** nuevo FAB de color terciario junto a los botones "Adivinar" y "Crear partida".
- **Detección de fin de partida:** la app detecta jaque mate, tablas por ahogado y material insuficiente, mostrando victoria/derrota/tablas al finalizar.
- **Reglas de Firestore para posiciones:** la colección `positions` permite lectura a todos los usuarios autenticados (campos: `name`, `fen`, `player`, `position`, `category`, `subcategory`).
- **Indicador de posiciones resueltas en el combo:** el desplegable de posiciones muestra un icono ✓ (`CheckCircle`) junto а cada posición que el usuario ya ha resuelto, facilitando la elección de posiciones nuevas. La cabecera del combo también indica si la posición seleccionada ya fue resuelta.
- **Filtro "Ver solo nuevas" en posiciones:** nuevo botón alternante encima del combo de categorías que permite mostrar únicamente las posiciones no resueltas por el usuario. Si no quedan posiciones por resolver muestra el mensaje "Ninguna posición por resolver". El botón pasa a "Ver todas las posiciones" para desactivar el filtro.
- **Corrección carga de posiciones dependiente de autenticación:** `loadPositions()` se llamaba antes de que el usuario estuviera autenticado, lo que provocaba que Firestore devolviera `PERMISSION_DENIED` y el flujo callbackFlow muriera silenciosamente. Se corrigió moviendo la llamada dentro del bloque `if (user != null)` y protegiéndola con un `Job` (`positionsJob`) para evitar listeners duplicados.
- **Flujo de equipos privados rediseñado:**
  - Los equipos privados ya no aparecen en el tab "Equipos públicos" (query filtrada por `public == true`).
  - Solo el creador puede enviar invitaciones a equipos privados (por correo electrónico).
  - Las invitaciones enviadas por el creador aparecen en el tab "Invitaciones/Solicitudes" bajo la sección "Invitaciones enviadas", con botón de cancelar.
  - Los usuarios invitados ven el equipo en la sección "Invitaciones recibidas" para aceptar o rechazar.
  - El documento de solicitud incluye el campo `invitedBy` (UID del creador) para distinguir invitaciones del creador de solicitudes de usuario.
  - Se añaden `getSentInvitations(creatorId)` y `cancelInvitation(teamId, userId)` al repositorio de equipos.
- **Ver jugadores en partidas abiertas:** en el listado de partidas disponibles para unirse aparece un nuevo botón de icono 👥 junto al botón "Unirse". Al pulsarlo se obtienen los miembros de la partida desde Firestore y se muestra un diálogo con los jugadores agrupados por equipo (Blancas, Negras, Espectadores).
- **Documentación de producción:** creado `docs/Produccion.md` con lista de comprobación completa (18 ítems) para el despliegue en producción: versión, firma, ProGuard, Firebase, Firestore, cloud functions, Play Store, seguridad, pruebas y monitorización.

### Backend / Cloud Functions
- Sin cambios en esta versión.

### Firestore
- **Reglas actualizadas:** la regla global de `/{path=**}/requests/{uid}` permite ahora leer documentos también al usuario que envió la invitación (`resource.data.invitedBy == request.auth.uid`), necesario para la query de invitaciones enviadas por el creador.
- **Reglas y índices desplegados** en el proyecto `voteteamchess`.

---

## v0.1.7 — 2026-05-12 (Closed Testing) ✅

### Android App
- **Historial de resultados en Modo Adivinar:** al terminar de adivinar una partida, el resultado (aciertos por modo: blancas, negras o ambas) se guarda en Firestore dentro de la colección `guessResults` del usuario, indexado por ID de partida.
- **Resultados visibles al seleccionar partida:** en el diálogo de selección de partida, debajo del título y encima del botón "Jugar", se muestran los resultados anteriores de esa partida (blancas X/Y, negras A/B, ambas C/D) si existen.
- **Indicador de partida en progreso en la selección:** se muestra si la partida seleccionada tiene una sesión guardada, indicando el modo (blancas/negras/ambas) y el movimiento por el que va.

### Backend / Cloud Functions
- Sin cambios en esta versión.

---

## v0.1.6 — 2026-05-11 (Closed Testing)

### Android App
- **Actualización obligatoria por versión mínima:** la app comprueba la versión mínima al iniciar sesión y al restaurar sesión persistente, mostrando un diálogo bloqueante si la versión instalada es inferior a la requerida.
- **Redirección a Play Store interna:** el botón "Actualizar" abre el enlace de test interno de Google Play para descargar la build correspondiente.
- **Trazas de depuración mejoradas:** se añadieron logs explícitos para ver la versión instalada, la mínima requerida y el momento exacto en que se muestra el aviso de actualización.
- **Histórico de monedas mejorado:** cada movimiento muestra ahora `Saldo previo` y `Saldo final` en dos líneas separadas para evitar ambigüedades.
- **Costo de Modo Adivinar corregido en UI:** se ajusta el texto mostrado de `5` a `10` monedas para que coincida con el descuento real del saldo.

### Backend / Cloud Functions
- Función `getMinimumAppVersion` publicada y disponible para el chequeo de versión desde la app.

## v0.1.5 — 2026-05-08 (Closed Testing)

### Android App
- **Versión visible dentro de la app:** se añadió la visualización de la versión instalada de la aplicación dentro de la propia app, para que el usuario pudiera ver claramente qué build estaba ejecutando.

### Backend / Cloud Functions
- Sin cambios en esta versión.

---

## v0.1.4 — 2026-05-08 (Closed Testing)

### Android App
- **Mejoras en Modo Adivinar (Guess Mode):**
  - Implementada caché de evaluaciones de Stockfish para navegación fluida por el historial de movimientos.
  - La evaluación de Stockfish ahora se muestra directamente en el mensaje de "Movimiento incorrecto" para proporcionar feedback inmediato sobre la calidad del error.
  - Se simula el movimiento incorrecto en memoria para evaluar la posición resultante exacta.
  - Optimización de la actualización de la interfaz al navegar por movimientos ya evaluados.
- **Mejoras en Gestión de Usuarios:** 
  - Añadido filtro de búsqueda por nombre o email en el listado de usuarios.
  - Ordenación alfabética automática de la lista de usuarios.
  - Gestión de la propiedad `knowQuestions` (booleano) desde el diálogo de detalles de usuario.
  - Mejora en el reporte de errores al actualizar propiedades de usuario desde el panel de administración.
- **Seguridad Firestore:** Actualizadas las reglas de seguridad para permitir que los usuarios con rol `isCreator` puedan modificar las propiedades `knowQuestions` e `isPremium` de otros usuarios de forma segura.

---

## v0.1.3 — 2026-05-07 (Closed Testing)

### Android App
- **Gestión de solicitudes para equipos privados:** el creador de un equipo privado ahora puede ver una lista de solicitudes de unión pendientes dentro del diálogo de detalles del equipo. Se han añadido botones para "Aprobar" y "Rechazar" cada solicitud.
- **Pantalla de Gestión de Usuarios:** nueva sección accesible desde el menú lateral (solo para usuarios con `isCreator=true`) que muestra un listado de todos los usuarios registrados.
  - El listado incluye nombre, apellidos, correo, estado Premium y **fecha de última conexión**.
  - Al pulsar sobre un usuario se abre un diálogo con sus detalles completos, incluyendo la fecha formateada (día/mes/año).
  - Se ha añadido lógica para actualizar automáticamente la fecha de última conexión (`lastLogin`) al entrar en cualquier partida, si no se ha actualizado ya ese mismo día.
- **Traducciones:** añadidas nuevas cadenas para la gestión de usuarios, solicitudes de equipo y fecha de conexión en español e inglés.

### Backend / Cloud Functions
- **Transacciones en solicitudes de equipo:** implementada lógica de transacciones en Firestore para garantizar la integridad de los datos al aprobar solicitudes de unión, moviendo al usuario de `requests` a `members` de forma atómica.

---

## v0.1.2 — 2026-05-06 (Closed Testing)

### Android App
- **Pantalla ELO — gestión de múltiples comentarios:** al editar un jugador, el campo de comentarios ahora permite añadir y eliminar múltiples entradas. Internamente se almacenan en un único campo de texto separados por el carácter `#`.
- **Ajustes del tablero corregidos:** los cambios realizados en el diálogo de ajustes (tamaño de piezas, colores, mostrar coordenadas) ahora se guardan correctamente. Se corrigieron tres problemas: el diálogo ahora gestiona su propio estado interno y pasa todos los valores al guardar; el ViewModel inicializa los ajustes desde SharedPreferences al arrancar; la carga remota desde Firebase solo se realiza una vez al inicio, evitando que re-emisiones del Flow de Auth sobreescriban los cambios del usuario.
- **Pantalla ELO — crash al borrar jugador corregido:** error de formato `MissingFormatWidthException` en el mensaje de confirmación eliminado.
- **Botones premium ocultos en ajustes si ya eres premium:** los botones "Probar 1 hora premium" y "Comprar premium" ya no se muestran si el usuario tiene suscripción activa al acceder desde la pantalla de partida.

### Backend / Cloud Functions
- Sin cambios en esta versión.

---

## v0.1.1 — 2026-05-05 (Closed Testing)

### Android App
- **Evaluación de Stockfish en modo adivinar y jugar contra bot:** se muestra en pantalla la valoración numérica de la posición actual (`+0.32`, `-1.50`, `M3`…) en azul si ventaja blancas, rojo si ventaja negras, gris si equilibrado.
- **Rotación automática del tablero en modo adivinar:**
  - Adivinar negras → tablero siempre girado (piezas negras abajo).
  - Adivinar ambas → tablero se gira cuando le toca mover a negras.
  - Adivinar blancas → tablero nunca girado.
- **Filtro de partidas abiertas por antigüedad:** la lista de partidas abiertas solo muestra partidas creadas en la última hora, tanto en el cliente (Firestore listener) como en el backend (`searchOpenGames`). Cada fila muestra el tiempo transcurrido desde la creación ("Hace X min" / "Xm ago").
- **Campo `isCreator` en usuarios:** nuevo booleano en `users/{uid}` en Firestore. Cuando está a `true`, el selector de jugador en modo adivinar incluye `sergioChess` y `sergioLichess`.

### Backend / Cloud Functions
- Sin cambios en esta versión.

---

## v0.1.0 — 2026-05-04 (Closed Testing)

### Android App
- **Cierre automático de ronda corregido:** el temporizador ahora reintenta cerrar la ronda cada segundo mientras el tiempo es 0, en lugar de hacerlo solo la primera vez que cambia.
- **Forfeit sin votos funcional:** al expirar el tiempo sin votos, el cliente llama al cierre de forma fiable en todos los casos.
- **Ganador mostrado correctamente:** se lee `winnerTeam` en lugar de `winner`. El diálogo de fin de partida muestra el equipo ganador real.
- **Errores de cierre silenciosos:** los reintentos automáticos ya no muestran mensajes de error transitorios ("Voting still open").
- **Pista de siguiente movimiento (Next Hint):** nuevo botón en la pantalla de adivinanza que muestra la pista del siguiente movimiento esperado.
- **Niveles de bot en texto:** el nombre del nivel del bot (Fácil / Medio / Difícil) se muestra en el selector de dificultad.

### Backend / Cloud Functions
- Sin cambios en esta versión.

---

## v0.0.10 — 2026-04-28 (Interno)

### Android App
- **Modo jugar contra bot desde adivinar:** botón "Jugar contra máquina" en la barra de herramientas del modo adivinar. Permite jugar libremente desde la posición actual contra Stockfish con un nivel elegido, y volver al modo adivinar con "Volver".
- **Diálogo de promoción de peón:** en el modo jugar (tanto online como contra bot desde adivinar) aparece un panel para elegir la pieza de promoción (Dama, Torre, Alfil, Caballo) en lugar de promocionar automáticamente a Dama.
- **Movimientos en notación SAN en modo bot desde adivinar:** los movimientos del bot se convierten correctamente a SAN para mostrarse en pantalla.

### Backend / Cloud Functions
- Sin cambios en esta versión.

---

## v0.0.9 — 2026-04-25 (Interno)

### Android App
- **Modo de selección por rival (`opponent_select`):** nuevo modo de partida en el que, si hay empate en la votación, el equipo rival elige cuál de los movimientos empatados se juega.
- **Límite de movimientos por jugador por ronda (`maxMovesPerPlayer`):** al crear partida se puede configurar cuántos votos puede emitir cada jugador por ronda (1, 2 o 3). Permite estrategias más variadas.
- **Candidatos de selección en pantalla:** cuando la partida está en estado `selection`, la pantalla muestra los movimientos candidatos con botones de votación para el equipo rival.
- **Historial de votos por ronda:** al navegar hacia atrás en el historial de una partida online, se muestra un panel con los votos de esa ronda y el movimiento ganador.

### Backend / Cloud Functions
- `submitVote` y `closeVoteRound` gestionan el estado `selection` y la subcollección de votos de selección.
- `closeVoteRound` resuelve la selección por votos o aleatoriamente si nadie vota durante el tiempo extra.

---

## v0.0.8 — 2026-04-23 (Interno)

### Android App
- **Equipos (`Teams`):** nueva sección en el menú lateral para crear y gestionar equipos públicos/privados.
  - Crear equipo (máx. 1 para usuarios gratuitos, ilimitado para Premium).
  - Unirse a equipos públicos.
  - Invitar usuarios por correo.
  - Chat de equipo en tiempo real.
- **Partidas restringidas a equipo (`restrictedTeamId`):** al crear una partida se puede asociar a un equipo; solo los miembros del equipo verán esa partida en la lista de partidas abiertas.
- **Pantalla de mensajes rediseñada** con tabla de cabeceras siempre visibles: Seleccionar, Emisor, Asunto. Acciones de redactar, eliminar y responder.

### Backend / Cloud Functions
- Sin cambios de lógica de juego; cambios solo en reglas Firestore para equipos e inbox.

---

## v0.0.7 — 2026-04-21 (Interno)

### Android App
- **Premium / Suscripción:** integración con Google Play Billing. Botón "Comprar Premium" en perfil de usuario.
- **Premium temporal (prueba 1 hora):** botón para activar una prueba gratuita de 1 hora mediante anuncio recompensado (AdMob).
- **Límites para usuarios gratuitos:**
  - Máximo 3 partidas activas creadas.
  - Máximo 10 movimientos sin Premium en la solución de modo adivinar.
  - Solo un equipo sin Premium.
- **Ajustes visuales del tablero:** tamaño de piezas, color de piezas blancas/negras, color de casillas claras/oscuras. Guardado en Firestore para sincronización entre dispositivos.

### Backend / Cloud Functions
- Sin cambios en esta versión.

---

## v0.0.6 — 2026-04-19 (Interno)

### Android App
- **Chat global:** canal de chat accesible desde el menú lateral, independiente de cualquier partida.
- **Variaciones PGN:** en modo adivinar, si el jugador hace un movimiento que es variación del PGN, se muestra un popup con la variación. Icono de variación disponible en la barra de información.
- **Comentarios PGN:** se muestra un icono de comentario cuando el movimiento actual tiene comentario en el PGN. Al pulsar se abre un diálogo con el texto.
- **Guardar progreso en modo adivinar:** botón de guardar en la barra de herramientas. Al volver a abrir la misma partida ofrece continuar desde donde se dejó.

### Backend / Cloud Functions
- Sin cambios en esta versión.

---

## v0.0.5 — 2026-04-17 (Interno)

### Android App
- **Modo adivinar (Guess Mode):** nueva funcionalidad para adivinar movimientos de partidas famosas o de un PGN propio.
  - Opciones: adivinar blancas, negras o ambas.
  - Puntaje de aciertos/fallos.
  - Pista del movimiento esperado.
  - Opción de reintentar o ver la solución cuando el movimiento es incorrecto.
  - Los movimientos del lado que no se adivina se reproducen automáticamente.
- **Partidas predefinidas:** Fischer, Nakamura, Capablanca, Carlsen, Caruana, Morphy, Nimzowitsch, PolgarJ en formato PGN incluidas como assets.
- **Carga de PGN propio:** el usuario puede cargar un archivo PGN desde el dispositivo.

### Backend / Cloud Functions
- Sin cambios en esta versión.

---

## v0.0.4 — 2026-04-16 (Interno)

### Android App
- **Navegación en historial de partidas online:** botones ← → para navegar por los movimientos anteriores de la partida sin salir de la pantalla. Indicador "En vivo" / "Historial N/M".
- **Diálogo de fin de partida:** modal que muestra el resultado (victoria, derrota, tablas) con el motivo (jaque mate, abandono, tiempo, tablas por repetición/insuficiencia/50 movimientos).
- **Indicador de turno con jaque:** mensaje "¡Jaque!" cuando el rey está en jaque.

### Backend / Cloud Functions
- `closeVoteRound` detecta tablas (stalemate, repetición triple, material insuficiente, regla de 50 movimientos) y las registra en `drawReason`.

---

## v0.0.3 — 2026-04-15 (Interno)

### Android App
- **Tablero de ajedrez interactivo:** implementación del tablero con piezas Unicode, selección de casilla, movimientos válidos destacados, lógica de jaque y jaque mate.
- **Integración Stockfish local:** motor Stockfish compilado para arm64-v8a incluido como librería nativa. Usado para calcular el movimiento del bot en partidas locales.
- **Partida local contra bot:** selector de nivel (Fácil 1–5, Medio 6–15, Difícil 16–20) y color del jugador.
- **Acceso anónimo:** inicio de sesión anónimo con Firebase Auth para probar la app sin cuenta.

### Backend / Cloud Functions
- Sin cambios en esta versión.

---

## v0.0.2 — 2026-04-13 (Closed Testing)

### Backend / Cloud Functions
- Nueva función callable `searchOpenGames`: devuelve hasta 30 partidas activas con `voteRound=0` (creadas pero no iniciadas), ordenadas por fecha de creación descendente.
- Nueva función callable `leaveGame`: elimina al jugador de la partida; si su equipo queda sin jugadores, ese equipo pierde automáticamente (`finishReason=abandoned`).
- Nuevo índice compuesto en Firestore: `status ASC + voteRound ASC + createdAt DESC` sobre la colección `games`.

### Android App
- **Buscar partidas abiertas:** el icono de lupa 🔍 en el diálogo "Buscar Partida" muestra un listado de partidas creadas pero aún no iniciadas (lobby). Al pulsar una fila se rellena automáticamente el código de partida.
- **Nombre de partida:** al crear una partida, el creador puede asignarle un nombre opcional (máx. 50 caracteres).
- **Auto-cierre de ronda:** la ronda se cierra automáticamente cuando todos los miembros del equipo han votado, sin esperar al temporizador.
- **Cierre de ronda independiente del creador:** cualquier jugador puede cerrar la ronda una vez expirado el temporizador.
- **Mensajes de inbox:** `MessagesActivity` rediseñada con tabla de cabeceras, checkbox de selección múltiple, redactar, eliminar y responder mensajes.

---

## v0.0.1 — 2026-04-13 (Closed Testing)

### Android App
- Primera versión publicada en Google Play (closed testing).
- Soporte para partidas online multijugador con votación por equipo.
- Chat de equipo en tiempo real (blancas/negras).
- Historial de movimientos con notación de ajedrez.
- Perfil de usuario en Firestore (`users/{uid}`): email, nombre, apellidos, idioma.
- Registro, inicio de sesión y cambio de contraseña con Firebase Auth.
- Selección de equipo al unirse a partida (blancas, negras, espectador).
- Partidas con bot: el robot ocupa el equipo contrario; el creador puede iniciar con 1 solo jugador humano.

### Backend / Cloud Functions
- Funciones callable Gen2 en `europe-west1`: `createGame`, `joinGameByCode`, `submitVote`, `closeVoteRound`.
- Integrado `chess.js` para validar y aplicar movimientos reales sobre FEN.
- `closeVoteRound` resuelve empates aleatoriamente, guarda `fenAfter`, `lastMove`, `turn` y `voteRound` actualizados.
- Runtime Node.js 22 (Gen2, europe-west1).

---

## Plantilla para nuevas entradas

### YYYY-MM-DD

#### Backend / Cloud Functions
- ...

#### Android App
- ...

#### Documentación
- ...
