# Sistema de Control de Versiones Obligatorias

## Descripción General

Este sistema verifica automáticamente si la versión actual del usuario cumple con la versión mínima requerida. Si la versión es menor que la mínima, se muestra un diálogo bloqueador que fuerza al usuario a actualizar desde la Play Store.

## Componentes

### 1. **Firebase Function: `getMinimumAppVersion`**
   - **Ubicación**: `functions/src/index.ts`
   - **Responsabilidad**: Devuelve la versión mínima requerida en formato "major.minor.patch"
   - **Actualizar la versión mínima**: Modifica el campo `minimumVersion` en la función

### 2. **Servicio Kotlin: `VersionCheckService`**
   - **Ubicación**: `app/src/main/kotlin/org/sergiomc/chess/domain/service/VersionCheckService.kt`
   - **Responsabilidad**:
     - Obtiene la versión actual desde `BuildConfig.VERSION_NAME`
     - Llama a Firebase para obtener la versión mínima
     - Compara versiones (soporta formato "major.minor.patch")
     - Abre la Play Store si es necesario

### 3. **MainActivity**
   - **Ubicación**: `app/src/main/kotlin/org/sergiomc/chess/MainActivity.kt`
   - **Responsabilidad**: 
     - Inyecta el VersionCheckService
     - Verifica la versión en el LaunchedEffect de MainContent
     - Muestra el diálogo bloqueador si es necesario

## Flujo de Funcionamiento

1. **Inicio de la App**
   - MainActivity se inicializa
   - MainContent se compone
   - En el LaunchedEffect, se llama a `versionCheckService.checkVersion()`

2. **Verificación de Versión**
   - Se obtiene `BuildConfig.VERSION_NAME` (ej: "0.1.5")
   - Se llama a `getMinimumAppVersion` en Firebase
   - Se comparan las versiones en formato "major.minor.patch"

3. **Resultado**
   - **UpToDate**: App funciona normalmente
   - **UpdateRequired**: Se muestra diálogo bloqueador con botón "Actualizar"
   - **Error**: Se registra error pero app continúa funcionando (sin bloquear)

## Cómo Usar

### Actualizar la Versión Mínima Requerida

**Opción 1: Localmente en Firebase Functions**

Edita `functions/src/index.ts`:

```typescript
export const getMinimumAppVersion = onCall(async (request) => {
  return {
    ok: true,
    minimumVersion: "0.1.6",  // ← Cambia aquí
  };
});
```

Luego despliega:
```bash
cd functions
npm run deploy
```

**Opción 2: Usando Firebase Console (futuro)**
Podrías guardar este valor en Firestore y consultarlo.

### Ejemplo de Escenarios

| Versión Usuario | Versión Mínima | Resultado |
|-----------------|---|---|
| 0.1.5 | 0.1.5 | ✅ UpToDate |
| 0.1.6 | 0.1.5 | ✅ UpToDate |
| 0.1.5 | 0.1.6 | ❌ UpdateRequired |
| 0.1.4 | 0.1.5 | ❌ UpdateRequired |
| 0.2.0 | 0.1.5 | ✅ UpToDate |

## Textos del Diálogo

El diálogo muestra:
- **Título**: "Actualización Requerida"
- **Mensaje**: "Debes actualizar la aplicación a la versión más reciente para continuar usando VoteChess. Haz clic en 'Actualizar' para ir a la tienda."
- **Botón**: "Actualizar" (abre Play Store)
- **Comportamiento**: No se puede cerrar sin actualizar

## Versiones Actuales

- **Versión Actual de la App**: 0.1.5 (definida en `app/build.gradle.kts`)
- **Versión Mínima Requerida**: 0.1.5 (definida en `functions/src/index.ts`)

## Notas de Implementación

1. **Comparación de Versiones**: Soporta formato "major.minor.patch" (ej: "1.2.3")
   - Compara primero major, luego minor, luego patch
   - Si el parsing falla, retorna Error (no bloquea la app)

2. **Manejo de Errores**:
   - Si falla la conexión a Firebase, se registra el error pero la app continúa
   - El texto descriptivo del error se registra en logcat

3. **Play Store**:
   - Intenta abrir con link HTTPS primero
   - Si falla, intenta con scheme `market://`
   - Si ambos fallan, el usuario deberá actualizar manualmente

4. **Diálogo Bloqueador**:
   - No tiene botón "Cancelar"
   - Solo puede finalizar la app yendo a la Play Store
   - Se muestra encima de todo el contenido

## Testing

Para probar localmente:

1. Cambia la versión mínima en Firebase a algo mayor que la versión actual
   ```typescript
   minimumVersion: "0.1.6",  // Mayor que 0.1.5
   ```

2. Reconstruye y ejecuta la app

3. Deberías ver el diálogo bloqueador

4. Cambia nuevamente la versión mínima a "0.1.5" o menor

## Mantenimiento Futuro

- Considera guardar la versión mínima en Firestore o Realtime Database
- Podrías agregar diferentes versiones mínimas por plataforma (iOS, Android)
- Podrías agregar mensajes personalizados en diferentes idiomas

