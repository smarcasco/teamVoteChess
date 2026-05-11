# Testing: Verificar Sistema de Control de Versiones

## 🧪 Testing Manual

### Configuración Inicial

1. **Asegúrate de que Firebase esté disponible**
   ```bash
   # Verifica que Firebase Functions esté desplegada
   firebase functions:list
   ```

2. **Versión Actual**
   ```kotlin
   // En app/build.gradle.kts (línea 20)
   versionName = "0.1.5"
   ```

3. **Versión Mínima en Firebase**
   ```typescript
   // En functions/src/index.ts
   minimumVersion: "0.1.5"  // Actualmente igual
   ```

## ✅ Test 1: App Actualizada (Caso Normal)

### Escenario
- Versión actual: 0.1.5
- Versión mínima: 0.1.5
- Esperado: App funciona normalmente

### Pasos

1. Asegúrate de que Firebase tiene:
   ```typescript
   minimumVersion: "0.1.5"
   ```

2. Compila la app:
   ```bash
   ./gradlew.bat clean build
   ```

3. Ejecuta en emulador o device

4. **Resultado esperado**:
   - ✅ No hay diálogo bloqueador
   - ✅ Se muestra pantalla de Login
   - ✅ En Logcat: "VersionCheck: App is up to date"

## ⛔ Test 2: App Desactualizada (Bloqueador)

### Escenario
- Versión actual: 0.1.5
- Versión mínima: 0.1.6 (más alta)
- Esperado: Diálogo bloqueador

### Pasos

1. Cambia Firebase a versión mínima mayor:
   ```typescript
   // En functions/src/index.ts
   minimumVersion: "0.1.6"
   ```

2. Despliega:
   ```bash
   cd functions
   npm run deploy
   ```

3. Espera 5-10 segundos para que Firebase sincronice

4. Abre la app en emulador

5. **Resultado esperado**:
   - ✅ Aparece diálogo "Actualización Requerida"
   - ✅ Texto claramente visible
   - ✅ Botón "Actualizar" disponible
   - ✅ No hay botón "Cancelar"
   - ✅ Diálogo no se puede cerrar tocando atrás
   - ✅ En Logcat: "Update required from 0.1.5 to 0.1.6"

### Probar el Botón "Actualizar"
1. Haz clic en "Actualizar"
2. **Resultado esperado**:
   - ✅ Se abre Play Store (en device real)
   - ✅ O intenta abrir en emulador
   - ✅ App se cierra después

## 🔄 Test 3: Recuperación de Versión

### Escenario
- App fue bloqueada (0.1.5 < 0.1.6)
- Usuario actualiza a 0.1.6
- Abre la app nuevamente

### Pasos

1. Simula que usuario actualizó:
   ```kotlin
   // En app/build.gradle.kts (línea 20)
   versionName = "0.1.6"  // Cambiar de 0.1.5 a 0.1.6
   versionCode = 106      // Incrementar
   ```

2. Compila nuevamente:
   ```bash
   ./gradlew.bat clean build
   ```

3. Ejecuta (o reinstala en emulador)

4. Firebase sigue teniendo:
   ```typescript
   minimumVersion: "0.1.6"
   ```

5. **Resultado esperado**:
   - ✅ No aparece diálogo bloqueador
   - ✅ App abre normalmente
   - ✅ En Logcat: "App is up to date"

## ❌ Test 4: Error de Firebase (Resilencia)

### Escenario
- Firebase está caído o inaccesible
- App debe funcionar igualmente

### Pasos

1. Desconecta internet en el emulador/device:
   ```
   Emulator: Settings > Extended Controls > Disable Network
   o
   Device: Airplane Mode ON
   ```

2. Abre la app

3. **Resultado esperado**:
   - ✅ No aparece diálogo bloqueador
   - ✅ App abre normalmente (sin bloquear)
   - ✅ En Logcat: "Error checking version: [Network error]"

4. Conecta internet nuevamente

## 📊 Test 5: Diferentes Versiones

### Matriz de Testing

```
┌─────────────────┬──────────────┬──────────────┬────────────┬──────────────┐
│ Versión Usuario │ Versión Min  │ Bloquear?    │ Resultado  │ Comando      │
├─────────────────┼──────────────┼──────────────┼────────────┼──────────────┤
│ 0.1.0           │ 0.1.5        │ ✅ SI        │ Bloqueador │ Min: "0.1.5" │
│ 0.1.3           │ 0.1.5        │ ✅ SI        │ Bloqueador │ Min: "0.1.5" │
│ 0.1.5           │ 0.1.5        │ ❌ NO        │ Normal     │ Min: "0.1.5" │
│ 0.1.6           │ 0.1.5        │ ❌ NO        │ Normal     │ Min: "0.1.5" │
│ 1.0.0           │ 0.1.5        │ ❌ NO        │ Normal     │ Min: "0.1.5" │
└─────────────────┴──────────────┴──────────────┴────────────┴──────────────┘
```

Para cada caso, repite:
1. Actualiza `versionName` en `build.gradle.kts`
2. Actualiza `minimumVersion` en Firebase Functions
3. Compila y ejecuta
4. Verifica el comportamiento

## 🔍 Debugging

### Ver Logs en Android Studio
```
1. Abre Android Studio
2. View > Tool Windows > Logcat
3. Filtra por: "VersionCheck"
```

### Logs Esperados

#### Cuando es Necesario Actualizar
```
2026-05-11 10:23:45 D/VersionCheck: Checking app version 0.1.5
2026-05-11 10:23:47 D/VersionCheck: Firebase returned minimum version: 0.1.6
2026-05-11 10:23:47 I/VersionCheck: Update required from 0.1.5 to 0.1.6
```

#### Cuando la App Está Actualizada
```
2026-05-11 10:23:45 D/VersionCheck: Checking app version 0.1.5
2026-05-11 10:23:47 D/VersionCheck: Firebase returned minimum version: 0.1.5
2026-05-11 10:23:47 I/VersionCheck: App is up to date
```

#### Cuando hay Error
```
2026-05-11 10:23:45 D/VersionCheck: Checking app version 0.1.5
2026-05-11 10:23:50 E/VersionCheck: Error checking version: Failed to connect
```

## 🎯 Checklist de Testing

- [ ] Test 1: App actualizada funciona
- [ ] Test 2: Diálogo bloqueador aparece
- [ ] Test 2: Botón "Actualizar" abre Play Store
- [ ] Test 3: Versión actualizada deja entrar
- [ ] Test 4: Sin internet, app sigue funcionando
- [ ] Test 5: Matriz de versiones funciona correctamente
- [ ] Logs en Logcat son correctos
- [ ] Sin crashes o excepciones
- [ ] UI se ve bien en diferentes tamaños

## 📝 Casos Edge

### Edge Case 1: Versión vacía
```
versionName = ""
→ VersionCheckService retorna BuildConfig.VERSION_NAME = ""
→ parseVersion("") retorna Version(0, 0, 0)
→ Podría bloquear si minimumVersion > "0.0.0"
```

### Edge Case 2: Versión con sufijo
```
versionName = "0.1.5-SNAPSHOT"
→ parseVersion() intenta parsear "0.1.5-SNAPSHOT"
→ Solo obtiene los primeros 3 números
→ Funciona como "0.1.5"
```

### Edge Case 3: Firebase retorna valor nulo
```
{
  ok: true,
  minimumVersion: null
}
→ VersionCheckService retorna Error
→ App continúa sin bloquear
```

## 🚀 Despliegue en Producción

Después de completar todos los tests:

1. **Commit de cambios**:
   ```bash
   git add .
   git commit -m "feat: implement mandatory version check"
   git push
   ```

2. **Versión en Play Store**:
   - Compilar APK/AAB con versionName 0.1.6
   - Subir a Google Play Console
   - Esperar aprobación y rollout

3. **Habilitar bloqueo en Firebase** (cuando muchos usuarios tengan 0.1.6):
   ```bash
   cd functions
   # Editar minimumVersion: "0.1.6"
   npm run deploy
   ```

---

## 📞 Soporte

Si encuentras problemas durante el testing:

1. **Verifica Logcat** para ver mensajes de error
2. **Limpia el caché** de la app
3. **Reinstala** la app completamente
4. **Verifica conexión** a Firebase
5. **Reconstruye** el proyecto

