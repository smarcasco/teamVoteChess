# VoteChess — Lista de Comprobación para Producción

Documento de referencia con todos los puntos a revisar y completar antes de publicar la aplicación en producción (Google Play Store, canal de producción).

---

## 1. Android App — `app/build.gradle.kts`

### 1.1 Versión
- [ ] Incrementar `versionCode` y `versionName` a los valores correctos de la release.
- [ ] Asegurarse de que `versionCode` es mayor que el de la última build publicada en Play Store.

### 1.2 URL de actualización obligatoria
- [ ] Cambiar `PLAY_STORE_UPDATE_URL` de la URL del test interno al enlace de producción de Google Play:
  ```kotlin
  // Actualmente apunta al test interno:
  "https://play.google.com/apps/internaltest/4701043832845544718"
  // En producción debe apuntar a la ficha pública de la app:
  "https://play.google.com/store/apps/details?id=org.sergiomc.votechess"
  ```

### 1.3 Ofuscación y optimización (ProGuard / R8)
- [ ] Cambiar `isMinifyEnabled = false` a `true` en el bloque `release`:
  ```kotlin
  release {
      isMinifyEnabled = true   // <-- activar en producción
      isShrinkResources = true // <-- reducir recursos no usados
      ...
  }
  ```
- [ ] Revisar `proguard-rules.pro` y añadir las reglas necesarias para:
  - Modelos de datos usados con Firestore (evitar que R8 elimine campos).
  - Clases del JNI de Stockfish.
  - Hilt / Dagger.
  - Retrofit / serialización si se usa.

### 1.4 Certificado de firma
- [ ] Verificar que `gradle.properties` (no versionado) tiene correctamente definidos:
  - `VOTECHESS_STORE_FILE`
  - `VOTECHESS_STORE_PASSWORD`
  - `VOTECHESS_KEY_ALIAS`
  - `VOTECHESS_KEY_PASSWORD`
- [ ] Hacer una copia de seguridad del keystore en un lugar seguro (fuera del repositorio).
- [ ] Si se usa Play App Signing (recomendado), subir el certificado de carga a la consola de Google Play.

### 1.5 Generación del AAB
```bash
.\gradlew bundleRelease
# Salida: app/build/outputs/bundle/release/app-release.aab
```
- [ ] Verificar que el AAB se firma correctamente antes de subirlo.

---

## 2. Firebase — Configuración General

### 2.1 Proyecto Firebase
- [ ] Confirmar que la app usa el proyecto Firebase de **producción**, no el de desarrollo/pruebas.
- [ ] Verificar que `google-services.json` corresponde al proyecto de producción.
- [ ] Revisar que el `applicationId` (`org.sergiomc.votechess`) coincide con el registrado en la consola de Firebase.

### 2.2 Firebase Authentication
- [ ] Revisar los métodos de inicio de sesión habilitados (Email/Password, Anónimo, etc.).
- [ ] Considerar activar la verificación de correo electrónico para cuentas nuevas.
- [ ] Revisar la configuración de dominios autorizados.
- [ ] Establecer una política de contraseñas adecuada.

---

## 3. Firestore — Reglas de Seguridad

### 3.1 Revisión del fichero `firestore.rules`
- [ ] **`isCreatorUser()`**: Verificar que el rol `isCreator: true` solo está asignado a los usuarios administradores reales. Esta propiedad da acceso de escritura a posiciones predefinidas y listado de todos los usuarios.
- [ ] **Equipos públicos**: La regla `allow read: if isSignedIn()` en `/teams/{teamId}` permite que cualquier usuario autenticado lea los datos de cualquier equipo (incluyendo privados). Considerar restringir la lectura de equipos privados al creador + miembros si se desea mayor privacidad.
- [ ] **Miembros globales** (`/{path=**}/members/{memberId}`): `allow read, list: if isSignedIn()` es permisiva. Evaluar si es necesario o si se puede restringir.
- [ ] **Solicitudes/Invitaciones** (`/{path=**}/requests/{uid}`): La regla actual permite leer a quien fue invitado (`isSelf(uid)`) y al creador (`invitedBy == request.auth.uid`). Correcto y mínimo.
- [ ] Ejecutar el **simulador de reglas** en la consola de Firebase con casos reales antes del despliegue.
- [ ] Publicar las reglas con: `firebase deploy --only firestore:rules`

### 3.2 Índices de Firestore
- [ ] Revisar `firestore.indexes.json` y asegurarse de que todos los índices necesarios están definidos y desplegados.
- [ ] Publicar índices con: `firebase deploy --only firestore:indexes`
- [ ] Comprobar en la consola de Firebase que no hay consultas fallando por falta de índices.

### 3.3 Cuotas y costes
- [ ] Revisar el plan de Firebase (Spark gratuito vs. Blaze de pago). Para producción se necesita **Blaze** si se usan Cloud Functions.
- [ ] Configurar alertas de presupuesto en Google Cloud Console.
- [ ] Revisar las reglas de Firestore para evitar lecturas innecesarias (e.g., `collectionGroup` queries son caras).

---

## 4. Cloud Functions (`functions/src/index.ts`)

### 4.1 Configuración de región e instancias
- [ ] Confirmar que `region: "europe-west1"` es la región adecuada para los usuarios objetivo.
- [ ] Revisar `maxInstances: 10` — aumentar si se esperan picos de tráfico en producción.

### 4.2 Funciones programadas (scheduler)
- [ ] Verificar que las funciones `onSchedule` están activas y con la frecuencia correcta.
- [ ] Confirmar que el scheduler de cierre automático de rondas funciona correctamente en producción.

### 4.3 Despliegue
```bash
cd functions
npm run build
firebase deploy --only functions
```
- [ ] Ejecutar las funciones en el emulador local antes de desplegar en producción.
- [ ] Revisar los logs de funciones en Firebase Console tras el despliegue.

### 4.4 Versión mínima de la app (`getMinimumAppVersion`)
- [ ] Actualizar el valor de versión mínima en Firestore/Functions para forzar actualizaciones cuando sea necesario.
- [ ] Verificar que la URL de actualización en la función apunta correctamente a la tienda de producción.

---

## 5. Google Play Store

### 5.1 Ficha de la aplicación
- [ ] Completar la descripción corta y larga de la app (en todos los idiomas soportados).
- [ ] Subir capturas de pantalla actualizadas para cada tamaño de pantalla requerido.
- [ ] Actualizar el icono de la aplicación y el gráfico de características (feature graphic).
- [ ] Revisar la categoría de la app y las etiquetas.

### 5.2 Política de privacidad
- [ ] Asegurarse de que la URL de política de privacidad (`docs/privacy-policy.html` / `public/privacy-policy.html`) está desplegada y accesible públicamente.
- [ ] Enlazar la URL de política de privacidad en la ficha de Play Store.
- [ ] Verificar que la política de privacidad describe correctamente el uso de datos (Firebase Auth, Firestore, Analytics si aplica).

### 5.3 Clasificación de contenido
- [ ] Completar el cuestionario de clasificación de contenido en Play Console.
- [ ] La app no contiene contenido inapropiado para menores — verificar clasificación PEGI/ESRB.

### 5.4 Declaración de permisos y datos
- [ ] Completar la sección "Seguridad de los datos" en Play Console declarando qué datos se recopilan.
- [ ] Revisar los permisos de Android declarados en `AndroidManifest.xml` y eliminar los no usados.

### 5.5 Proceso de promoción de release
- [ ] **Testing cerrado** → **Testing abierto** → **Producción** (gradual o completo).
- [ ] Considerar un lanzamiento gradual (e.g., 10% → 50% → 100%) para detectar problemas antes de llegar a todos los usuarios.
- [ ] Monitorizar el índice de crashes en Android Vitals tras cada etapa de lanzamiento.

---

## 6. Seguridad

### 6.1 Gestión de administradores (`isCreator`)
- [ ] El campo `isCreator: true` en Firestore solo debe estar en los documentos de los usuarios administradores.
- [ ] No hay UI de auto-asignación de este rol — verificar que solo puede asignarse desde la consola de Firebase.
- [ ] Revisar si hay usuarios de prueba con `isCreator: true` que deban limpiarse antes de producción.

### 6.2 Datos de prueba
- [ ] Eliminar usuarios, partidas, equipos y posiciones creados durante el desarrollo/testing que no deban estar en producción.
- [ ] Limpiar documentos huérfanos (partidas sin miembros, equipos vacíos, etc.).

### 6.3 Claves y secretos
- [ ] El fichero `google-services.json` **no debe estar versionado** si contiene información sensible de producción (actualmente está en `.gitignore` o debe estarlo).
- [ ] Las contraseñas del keystore en `gradle.properties` **no deben estar versionadas**.
- [ ] No hay claves de API hardcodeadas en el código fuente.

### 6.4 Logs de depuración
- [ ] Revisar todas las llamadas a `android.util.Log.*` y eliminar o deshabilitar los logs que puedan exponer información sensible en producción.
- [ ] En producción, considerar usar una librería de logging que deshabilite los logs en builds de release (e.g., Timber con árbol vacío en release).

---

## 7. Rendimiento y Monitorización

### 7.1 Firebase Crashlytics
- [ ] Confirmar que Crashlytics está integrado y configurado correctamente.
- [ ] Verificar que los crashes se reportan correctamente haciendo un crash de prueba controlado.

### 7.2 Firebase Performance Monitoring
- [ ] Activar Firebase Performance si no lo está.
- [ ] Revisar los traces de rendimiento para detectar operaciones lentas antes del lanzamiento.

### 7.3 Firebase Analytics
- [ ] Verificar que los eventos de Analytics se registran correctamente.
- [ ] Revisar que el tracking de eventos cumple con la política de privacidad declarada.

---

## 8. Funcionalidades Pendientes (TODO antes de producción)

Basado en `docs/todo.md`:

- [ ] **Stockfish 16K**: Convertir el binario nativo de Stockfish a 16K y verificar que sigue funcionando en producción. *(Pendiente según TODO)*
- [ ] **Número de votos en historial**: Mostrar el número de votos por movimiento y lista de votantes. *(Pendiente según TODO)*

---

## 9. Pruebas Finales

### 9.1 Pruebas de humo (smoke tests)
- [ ] Registro de usuario nuevo.
- [ ] Inicio de sesión con usuario existente.
- [ ] Creación de partida online y unión de un segundo usuario.
- [ ] Votación y cierre de ronda.
- [ ] Fin de partida (jaque mate).
- [ ] Modo Adivinar: seleccionar partida, adivinar movimientos, ver resultado.
- [ ] Posiciones predeterminadas: seleccionar, jugar contra Stockfish, ganar/perder.
- [ ] Equipos: crear equipo privado, invitar usuario, aceptar invitación, entrar al chat.
- [ ] Perfil: actualizar nombre, cambiar idioma.
- [ ] Actualización forzada: simular versión antigua para verificar el bloqueo.

### 9.2 Pruebas de dispositivos
- [ ] Probar en `minSdk = 28` (Android 9) — dispositivo o emulador más antiguo soportado.
- [ ] Probar en la última versión de Android disponible.
- [ ] Probar en diferentes tamaños de pantalla (teléfono pequeño, teléfono grande, tablet).

### 9.3 Pruebas de red
- [ ] Probar con conexión lenta / inestable.
- [ ] Probar con modo avión (comportamiento offline).
- [ ] Verificar que los timeouts y errores de red se muestran correctamente en la UI.

---

## 10. Post-lanzamiento

- [ ] Monitorizar **Android Vitals** en Play Console durante las primeras 48h.
- [ ] Revisar **Firebase Crashlytics** para detectar crashes nuevos.
- [ ] Revisar las **valoraciones y reseñas** iniciales en Play Store.
- [ ] Tener preparada una build de **hotfix** por si se detecta un bug crítico.
- [ ] Actualizar `docs/changelog.md` con la entrada de la versión de producción.
- [ ] Crear un **tag de Git** con el número de versión: `git tag v1.0.0 && git push --tags`

---

## 11. Checklist Rápido (resumen)

| # | Tarea | Estado |
|---|-------|--------|
| 1 | `versionCode` y `versionName` actualizados | ☐ |
| 2 | `PLAY_STORE_UPDATE_URL` apunta a producción | ☐ |
| 3 | `isMinifyEnabled = true` en release | ☐ |
| 4 | Keystore seguro y con backup | ☐ |
| 5 | `google-services.json` de producción | ☐ |
| 6 | Reglas de Firestore revisadas y desplegadas | ☐ |
| 7 | Índices de Firestore desplegados | ☐ |
| 8 | Cloud Functions desplegadas y testeadas | ☐ |
| 9 | Datos de prueba eliminados | ☐ |
| 10 | Política de privacidad publicada y enlazada | ☐ |
| 11 | Ficha de Play Store completa | ☐ |
| 12 | Clasificación de contenido completada | ☐ |
| 13 | Declaración de datos completada en Play Console | ☐ |
| 14 | Logs de debug revisados/eliminados | ☐ |
| 15 | Smoke tests pasados en dispositivo real | ☐ |
| 16 | AAB generado y firmado correctamente | ☐ |
| 17 | Crashlytics funcionando | ☐ |
| 18 | Tag de Git creado | ☐ |

