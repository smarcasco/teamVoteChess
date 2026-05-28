# Despliegue completo desde WSL

Este documento explica cómo desplegar el proyecto completo (Cloud Functions, reglas e índices de Firestore y Hosting) desde WSL (Ubuntu u otra distribución).

Archivos relevantes
- Script: `scripts/deploy-full-wsl.sh` (usa WSL, instala dependencias, compila y despliega).
- Firebase config: `.firebaserc`, `firebase.json`, `firestore.rules`, `firestore.indexes.json`.

Requisitos previos
- WSL instalado y configurado (ej. Ubuntu).
- Git y Node.js instalados en WSL (el script instala `nvm` y `node` si faltan).
- Acceso a la cuenta Firebase con permisos de deploy sobre el proyecto (Owner o Editor).
- Si vas a usar CI, genera un token con `firebase login:ci` y exporta la variable `FIREBASE_TOKEN`.

Uso (interactivo)
1. Abre WSL y ve al repositorio:

```bash
cd /mnt/c/workspaces/projects/VoteChess
```

2. Ejecuta el script (usa el `projectId` si quieres forzar otro proyecto):

```bash
./scripts/deploy-full-wsl.sh [PROJECT_ID]
```

- Si omites `PROJECT_ID`, el script lee `.firebaserc` y usa `voteteamchess` por defecto.
- El script revisa e instala `firebase-tools` si es necesario y te pedirá `firebase login` si no hay sesión activa.

Modo sin interacción (CI)
1. Genera un token (solo en tu máquina local con navegador):

```bash
firebase login:ci
# copia el token que te devuelva
```

2. Exporta la variable y ejecuta el script (o úsalo en tu pipeline):

```bash
export FIREBASE_TOKEN="<TOKEN_GENERADO>"
./scripts/deploy-full-wsl.sh my-firebase-project-id
```

Notas y troubleshooting
- Si WSL monta archivos desde `/mnt/c/...` puede haber problemas de rendimiento o permisos. Para evitarlo clona el repositorio dentro del filesystem de WSL (por ej. `~/projects/VoteChess`) y ejecuta el script desde allí.
- Si el deploy falla por runtime Node no soportado, ajusta `functions/package.json` `engines.node` a una versión soportada (ej. `20`) y vuelve a intentar.
- Para ver logs después del deploy:

```bash
firebase functions:log --project <PROJECT_ID>
```

- Para listar las funciones desplegadas:

```bash
firebase functions:list --project <PROJECT_ID>
```

Mover/ubicación del script
- He movido el script a `scripts/deploy-full-wsl.sh`.
- El archivo raíz `deploy-full-wsl.sh` queda como copia histórica; usa la versión en `scripts/`.

Si quieres, puedo:
- Añadir un workflow de GitHub Actions que use el token para desplegar automáticamente.
- Ajustar el script para clonar automáticamente el repo en `~` dentro de WSL y trabajar desde allí.
- Añadir comprobaciones adicionales (prechecks de facturación, permisos, APIs habilitadas).


