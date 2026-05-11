# Flujo Visual: Control de Versiones

## 1. Usuario Abre la App VoteChess

```
┌─────────────────────────────────┐
│         VoteChess App            │
│      (Versión: 0.1.5)            │
│                                  │
│  MainActivity iniciado...        │
│  ✓ Firebase inicializado         │
│  ✗ Verificando versión mínima... │
│                                  │
│     (Llamando a Firebase)        │
└─────────────────────────────────┘
```

## 2. Firebase Retorna Versión Mínima

### Escenario A: App Actualizada ✅

```
Firebase responde:
{
  ok: true,
  minimumVersion: "0.1.5"
}

Comparación:
  Versión Usuario:    0.1.5
  Versión Mínima:     0.1.5
  Resultado:          ✅ IGUAL → App continúa normalmente

┌─────────────────────────────────┐
│         VoteChess App            │
│      (Versión: 0.1.5)            │
│                                  │
│  ✓ Verificación completada       │
│  ✓ App actualizada               │
│  → Mostrando pantalla de Login   │
│                                  │
└─────────────────────────────────┘
```

### Escenario B: App Desactualizada ❌

```
Firebase responde:
{
  ok: true,
  minimumVersion: "0.1.6"
}

Comparación:
  Versión Usuario:    0.1.5
  Versión Mínima:     0.1.6
  Resultado:          ❌ ANTIGUA → Mostrar diálogo bloqueador

┌──────────────────────────────────────┐
│         VoteChess App                 │
│      (Versión: 0.1.5)                 │
│                                       │
│  ┌────────────────────────────────┐   │
│  │  Actualización Requerida       │   │
│  │                                │   │
│  │  Debes actualizar la           │   │
│  │  aplicación a la versión       │   │
│  │  más reciente para continuar   │   │
│  │  usando VoteChess. Haz clic    │   │
│  │  en 'Actualizar' para ir a la  │   │
│  │  tienda.                       │   │
│  │                                │   │
│  │  ┌──────────────────────────┐  │   │
│  │  │     Actualizar           │  │   │
│  │  └──────────────────────────┘  │   │
│  │                                │   │
│  │  (Sin botón Cancelar)          │   │
│  └────────────────────────────────┘   │
│                                       │
│  El usuario NO puede cerrar           │
│  el diálogo sin ir a Play Store       │
│                                       │
└──────────────────────────────────────┘
```

## 3. Usuario Hace Clic en "Actualizar"

```
El botón abre Play Store:

┌─────────────────────────────────┐
│       Google Play Store          │
│                                  │
│  VoteChess                       │
│  Versión instalada: 0.1.5        │
│  Versión disponible: 0.1.6       │
│                                  │
│  ┌──────────────────────────────┐│
│  │    [Actualizar]              ││
│  └──────────────────────────────┘│
│                                  │
│  El usuario descarga e instala   │
│  la nueva versión 0.1.6          │
│                                  │
└─────────────────────────────────┘
```

## 4. Usuario Abre la App Nuevamente (con v0.1.6)

```
┌─────────────────────────────────┐
│         VoteChess App            │
│      (Versión: 0.1.6)            │
│                                  │
│  MainActivity iniciado...        │
│  ✓ Firebase inicializado         │
│  ✗ Verificando versión mínima... │
│                                  │
│     (Llamando a Firebase)        │
│                                  │
│  Firebase responde:              │
│  minimumVersion: "0.1.6"         │
│                                  │
│  Comparación:                    │
│  0.1.6 >= 0.1.6 ✅              │
│                                  │
│  ✓ Verificación completada       │
│  ✓ App actualizada               │
│  → Mostrando pantalla de Login   │
│                                  │
└─────────────────────────────────┘
```

## Matriz de Comparación de Versiones

| Usuario | Firebase | Bloquear? | Acción |
|---------|----------|-----------|--------|
| 0.1.0 | 0.1.5 | ✅ SI | Mostrar diálogo bloqueador |
| 0.1.4 | 0.1.5 | ✅ SI | Mostrar diálogo bloqueador |
| 0.1.5 | 0.1.5 | ❌ NO | Dejar entrar |
| 0.1.6 | 0.1.5 | ❌ NO | Dejar entrar |
| 1.0.0 | 0.1.5 | ❌ NO | Dejar entrar |

## Casos Especiales

### Error de Conexión

```
Si la llamada a Firebase falla:

┌─────────────────────────────────┐
│         VoteChess App            │
│      (Versión: 0.1.5)            │
│                                  │
│  ❌ Error: No se pudo conectar   │
│     con Firebase                 │
│                                  │
│  Decisión: NO BLOQUEAR APP      │
│  (El usuario puede entrar)       │
│                                  │
│  Registrado en logcat:           │
│  "Error checking version: ..."   │
│                                  │
│  → Mostrando pantalla de Login   │
│                                  │
└─────────────────────────────────┘
```

### Versión Inválida

```
Si Firebase retorna versión con formato inválido:

Firebase responde:
{
  ok: true,
  minimumVersion: "invalid"
}

Decisión: NO BLOQUEAR APP
(Mejor dejar entrar que bloquear sin razón)

Registrado en logcat:
"Error parsing version: invalid"

→ Mostrando pantalla de Login
```

## Timeline: Despliegue de Actualización Obligatoria

```
Día 1:
  10:00 - Detectas bug crítico
  10:30 - Creas versión 0.1.6 con el fix
  11:00 - Compilas APK y subes a Play Store
  12:00 - Google aprueba la versión (puede tardar)

Día 2-3:
  Los usuarios empiezan a descargar 0.1.6 voluntariamente

Día 3 (cuando mayoría tiene 0.1.6):
  15:00 - Actualizas Firebase Functions:
          minimumVersion: "0.1.6"
  15:30 - Verificas que el cambio esté vivo
  
  Los usuarios sin actualizar ahora ven:
  💬 "Actualización Requerida"
  
  Ellos tienen 2 opciones:
  1. Actualizar a 0.1.6 (recomendado)
  2. Dejar de usar la app

Día 4+:
  Prácticamente todos han actualizado
  La app funciona correctamente
```

