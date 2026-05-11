# Guía Rápida: Actualizar Versión Mínima Obligatoria

## Scenario: Forzar actualización de la app

### Paso 1: Actualizar la versión mínima en Firebase Functions

Edita el archivo `functions/src/index.ts` y busca la función `getMinimumAppVersion`:

```typescript
// ANTES (permite todas las versiones >= 0.1.5):
export const getMinimumAppVersion = onCall(async (request) => {
  return {
    ok: true,
    minimumVersion: "0.1.5",
  };
});

// DESPUÉS (fuerza a los usuarios a actualizar a 0.1.6 o superior):
export const getMinimumAppVersion = onCall(async (request) => {
  return {
    ok: true,
    minimumVersion: "0.1.6",  // ← Cambió de 0.1.5 a 0.1.6
  };
});
```

### Paso 2: Desplegar a Firebase

```bash
cd C:\workspaces\projects\VoteChess\functions

# Instalar dependencias (primera vez)
npm install

# Desplegar funciones
npm run deploy
# o directo con
firebase deploy --only functions
```

### Paso 3: Verificar el cambio

Para verificar que el cambio fue exitoso:

```bash
firebase functions:list
```

### Qué ven los usuarios

Una vez desplegado, cuando en usuarios abran la app VoteChess:

1. **Si versión < 0.1.6**: Ven el diálogo bloqueador
   - Título: "Actualización Requerida"
   - Mensaje: "Debes actualizar la aplicación a la versión más reciente para continuar usando VoteChess. Haz clic en 'Actualizar' para ir a la tienda."
   - Botón: "Actualizar" → Abre Play Store

2. **Si versión >= 0.1.6**: App continúa normalmente

## Casos de Uso Comunes

### Caso 1: Corrección de Bug Crítico
```typescript
minimumVersion: "0.1.6";  // Versión que contiene el fix
```

### Caso 2: API Breaking Change
```typescript
minimumVersion: "0.1.7";  // Versión actualizada con nueva API
```

### Caso 3: Permitir versiones antiguas
```typescript
minimumVersion: "0.1.0";  // Versión muy antigua, prácticamente todos pueden usar
```

## Testing Local

Para probar sin desplegar a Firebase:

1. **Simular versión antigua**: Edita `app/build.gradle.kts`
   ```kotlin
   versionName = "0.1.4"  // Simular versión antigua
   ```

2. **Cambiar versión mínima local**: En `functions/src/index.ts`
   ```typescript
   minimumVersion: "0.1.5"  // Versión local será menor (0.1.4)
   ```

3. **Compilar y ejecutar**
   ```bash
   cd C:\workspaces\projects\VoteChess
   .\gradlew.bat clean build
   # Luego ejecutar en emulador
   ```

4. **Resultado**: Deberías ver el diálogo bloqueador

## Notas Importantes

⚠️ **Recuerda**:
- La versión actual está en `app/build.gradle.kts` linea 20
- La versión mínima se actualiza en `functions/src/index.ts`
- Después de actualizar Firebase, espera ~30 segundos para que todos los servidores sincronicen
- No olvides actualizar `app/build.gradle.kts` cuando lances una nueva versión en Play Store

## Versiones en el Código

| Ubicación | Variable | Propósito |
|-----------|----------|----------|
| `app/build.gradle.kts` | `versionName = "0.1.5"` | Versión actual de la app |
| `app/build.gradle.kts` | `versionCode = 105` | Código numérico interno |
| `functions/src/index.ts` | `minimumVersion: "0.1.5"` | Versión mínima requerida |

## Flujo de Actualización Típico

1. Desarrollas una nueva versión (ej: 0.1.6)
2. Cambias en `app/build.gradle.kts`: `versionName = "0.1.6"`
3. Compilas y generas APK/AAB
4. Subes a Play Store (actualmente oculto)
5. Una vez que muchos usuarios tengan la nueva versión, actualizas Firebase a `minimumVersion: "0.1.6"`
6. Los usuarios con versiona antiguas verán el diálogo de actualización

