# Implementación: Sistema de Control de Versiones Obligatorias

## 📋 Resumen Ejecutivo

Se ha implementado un sistema completo que obliga a los usuarios a actualizar la aplicación VoteChess si su versión está por debajo de un mínimo especificado. El sistema es:

- ✅ **Automático**: Se verifica al iniciar la app
- ✅ **Bloqueante**: Si la versión es antigua, no deja entrar
- ✅ **Flexible**: Se puede cambiar la versión mínima desde Firebase en tiempo real
- ✅ **Resiliente**: Si falla Firebase, la app sigue funcionando
- ✅ **Internacionalizado**: Mensajes en español

## 🏗️ Arquitectura

```
┌────────────────┐
│   MainActivity │
│   (Android)    │
└────────────────┘
        │
        ├─ Inicializa VersionCheckService (inyección Hilt)
        │
        └─► LaunchedEffect en MainContent
            │
            ├─ Llama checkVersion()
            │
            └─► VersionCheckService.kt
                │
                ├─ Lee BuildConfig.VERSION_NAME (actual)
                │
                ├─ Llama getMinimumAppVersion() en Firebase
                │
                ├─ Compara versiones (major.minor.patch)
                │
                └─ Retorna:
                   ├─ UpToDate → App continúa
                   ├─ UpdateRequired → Muestra diálogo bloqueador
                   └─ Error → Registra pero no bloquea

Firebase Functions (TypeScript)
└─► getMinimumAppVersion()
    └─ Retorna { minimumVersion: "0.1.5" }
```

## 📦 Archivos Modificados

### 1. **Firebase Functions**
   - **Archivo**: `functions/src/index.ts`
   - **Cambios**: Agregada función `getMinimumAppVersion`
   - **Qué hace**: Retorna la versión mínima requerida

### 2. **Servicio Kotlin**
   - **Archivo**: `app/src/main/kotlin/org/sergiomc/chess/domain/service/VersionCheckService.kt`
   - **Nuevo**: Servicio completo que verifica versiones
   - **Funciones**:
     - `checkVersion()`: Verifica si la app está actualizada
     - `isVersionOutdated()`: Compara versiones
     - `parseVersion()`: Parsea formato "major.minor.patch"
     - `openPlayStore()`: Abre Play Store para actualizar

### 3. **MainActivity**
   - **Archivo**: `app/src/main/kotlin/org/sergiomc/chess/MainActivity.kt`
   - **Cambios**:
     - Inyecta VersionCheckService con @Inject
     - Pasa el servicio a MainContent
     - MainContent verifica versión en LaunchedEffect
     - Muestra diálogo bloqueador si es necesario

## 🔄 Flujo de Ejecución

```
1. Usuario abre VoteChess (v0.1.5)
   ↓
2. MainActivity.onCreate()
   ├─ FirebaseApp.initializeApp()
   ├─ VersionCheckService inyectado
   └─ setContent con MainContent
   ↓
3. MainContent compuesto
   ├─ LaunchedEffect(Unit) dispara
   └─ Llama versionCheckService.checkVersion()
   ↓
4. VersionCheckService.checkVersion()
   ├─ currentVersion = "0.1.5" (de BuildConfig)
   ├─ Llama functions.getHttpsCallable("getMinimumAppVersion").call()
   └─ Firebase retorna { minimumVersion: "0.1.5" }
   ↓
5. Comparación
   ├─ Versión actual: 0.1.5
   ├─ Versión mínima: 0.1.5
   └─ Resultado: 0.1.5 >= 0.1.5 ✅ UpToDate
   ↓
6. MainContent muestra pantalla de Login
   └─ Usuario puede usar la app normalmente
```

## 📊 Matriz de Decisión

| Escenario | Versión Usuario | Versión Mínima | Decisión | Acción |
|-----------|---|---|---|---|
| App actualizada | 0.1.5 | 0.1.5 | ✅ Permitir | Mostrar Login |
| App más nueva | 0.1.6 | 0.1.5 | ✅ Permitir | Mostrar Login |
| App antigua | 0.1.4 | 0.1.5 | ❌ Bloquear | Diálogo bloqueador |
| Versión major | 0.2.0 | 0.1.5 | ✅ Permitir | Mostrar Login |
| Error en Firebase | 0.1.5 | ERROR | ⚠️ Permitir | Mostrar Login (seguridad) |

## 🎯 Casos de Uso

### Caso 1: Actualización Voluntaria
- Usuario con v0.1.5 abre app
- Firebase dice: mínimo 0.1.5
- Usuario puede entrar
- Cuando Play Store tenga v0.1.6, el usuario actualiza voluntariamente

### Caso 2: Actualización Obligatoria
- Usuario con v0.1.5 abre app
- Cambias Firebase a: mínimo 0.1.6
- Usuario ve diálogo bloqueador
- Usuario debe actualizar a 0.1.6 desde Play Store

### Caso 3: Soporte a Versiones Antiguas
- Usuario con v0.1.2 abre app
- Firebase dice: mínimo 0.1.0
- Usuario puede entrar (versión muy antigua pero aún soportada)

## 🔐 Seguridad

- El diálogo no tiene botón "Cancelar"
- No se puede cerrar sin ir a Play Store
- Si la app cierra, se volverá a verificar en el siguiente inicio
- Los usuarios cuidadosos pueden limpiar caché, pero se re-verificará igual

## 📱 Interfaz de Usuario

### Diálogo Bloqueador (cuando se necesita actualizar)

```
┌──────────────────────────────────────┐
│ Actualización Requerida              │
├──────────────────────────────────────┤
│                                      │
│  Debes actualizar la aplicación a    │
│  la versión más reciente para        │
│  continuar usando VoteChess. Haz     │
│  clic en 'Actualizar' para ir a la   │
│  tienda.                             │
│                                      │
│                  ┌──────────────────┐│
│                  │   Actualizar     ││
│                  └──────────────────┘│
│                                      │
│  (Sin botón de cancelar)             │
│                                      │
└──────────────────────────────────────┘
```

## 🚀 Despliegue

### Paso 1: Desarrollar Nueva Versión
```kotlin
// app/build.gradle.kts
versionName = "0.1.6"  // Incrementar
versionCode = 106      // Incrementar
```

### Paso 2: Compilar y Subir a Play Store
```bash
./gradlew.bat clean build
# Generar APK/AAB y subir a Google Play Console
```

### Paso 3: Esperar a que Usuarios Actualicen
- Esperar 1-7 días mientras los usuarios descargan la nueva versión

### Paso 4: Forzar Actualización en Firebase
```typescript
// functions/src/index.ts
minimumVersion: "0.1.6"  // Cambiar de "0.1.5" a "0.1.6"
```
```bash
cd functions
npm run deploy
```

## 📈 Monitoreo

### Logs de Versión
En Android Studio Logcat:
```
D/VersionCheck: Checking app version 0.1.5
D/VersionCheck: Firebase returned minimum version: 0.1.6
I/VersionCheck: Update required from 0.1.5 to 0.1.6
E/VersionCheck: Error checking version: Network error
```

### Firebase Console
- Verificar que `getMinimumAppVersion` se ejecuta
- Ver counters de llamadas
- Monitorear errores en la función

## 💡 Tips y Trucos

### Actualizar sin Forzar
```typescript
minimumVersion: "0.0.0"  // Versión tan baja que nadie la necesita
```

### Forzar Actualizar Todas las Versiones
```typescript
minimumVersion: "99.99.99"  // Solo las versiones futuros cumplirán
```

### Versiones Pre-release
```typescript
minimumVersion: "0.1.6-beta"  // Compatible con parseVersion()
```

## ⚠️ Consideraciones Importantes

1. **No abuses de las actualizaciones obligatorias**: Los usuarios se frustran
2. **Planifica con tiempo**: Espera a que muchos usuarios actualicen antes de forzar
3. **Comunica cambios**: Avisa en Discord/email sobre actualizaciones críticas
4. **Testing**: Prueba localmente beforede desplegar a Firebase
5. **Rollback**: Si cometes un error, cambia `minimumVersion` rápidamente

## 📚 Documentación Relacionada

- `version-control-system.md` - Guía técnica completa
- `version-update-guide.md` - Guía paso a paso para actualizar
- `version-flow.md` - Diagramas del flujo de versiones

## ✅ Checklist de Implementación

- [x] Crear VersionCheckService.kt
- [x] Agregar getMinimumAppVersion en Firebase Functions
- [x] Modificar MainActivity para inyectar VersionCheckService
- [x] Modificar MainContent para verificar versión
- [x] Agregar diálogo bloqueador
- [x] Implementar comparador de versiones
- [x] Implementar apertura de Play Store
- [x] Manejar errores de Firebase
- [x] Documentación completa
- [x] Testing manual

## 🎉 Conclusión

El sistema está listo para usar. Los usuarios ahora están protegidos por un sistema robusto de control de versiones que permite forzar actualizaciones críticas cuando sea necesario.

