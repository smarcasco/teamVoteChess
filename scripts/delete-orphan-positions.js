/**
 * Borra de la subcolección positionResults de cada usuario aquellos documentos
 * cuyo ID (= positionId) no existe en la colección "positions".
 *
 * Uso: node scripts/delete-orphan-positions.js
 *
 * Requiere tener gcloud CLI autenticado con un token activo:
 *   gcloud auth login
 *   gcloud config set project voteteamchess
 *
 * El script es seguro de ejecutar varias veces (idempotente).
 */

'use strict';

const https  = require('https');
const { execSync } = require('child_process');

const PROJECT_ID  = 'voteteamchess';
const BASE_PATH   = `/v1/projects/${PROJECT_ID}/databases/(default)/documents`;
const HOST        = 'firestore.googleapis.com';

// ---------------------------------------------------------------------------
// Helpers HTTP
// ---------------------------------------------------------------------------

function getAccessToken() {
    return execSync('gcloud auth print-access-token', { encoding: 'utf8' }).trim();
}

function httpsRequest(method, path, body, token) {
    return new Promise((resolve, reject) => {
        const data = body ? JSON.stringify(body) : null;
        const options = {
            hostname: HOST,
            path,
            method,
            headers: {
                'Content-Type':  'application/json',
                'Authorization': `Bearer ${token}`,
                ...(data ? { 'Content-Length': Buffer.byteLength(data) } : {}),
            },
        };
        const req = https.request(options, res => {
            let raw = '';
            res.on('data', chunk => (raw += chunk));
            res.on('end', () => {
                if (res.statusCode >= 200 && res.statusCode < 300) {
                    resolve(raw ? JSON.parse(raw) : {});
                } else {
                    reject(new Error(`HTTP ${res.statusCode} ${method} ${path}: ${raw}`));
                }
            });
        });
        req.on('error', reject);
        if (data) req.write(data);
        req.end();
    });
}

const httpsGet    = (path, token)         => httpsRequest('GET',    path, null, token);
const httpsPost   = (path, body, token)   => httpsRequest('POST',   path, body, token);
const httpsDelete = (path, token)         => httpsRequest('DELETE', path, null, token);

// ---------------------------------------------------------------------------
// Listar todos los documentos de una colección (con paginación)
// Devuelve array de nombres completos de recursos, p.ej.:
//   "projects/voteteamchess/databases/(default)/documents/positions/abc123"
// ---------------------------------------------------------------------------
async function listAllDocNames(collectionPath, token) {
    const names = [];
    let pageToken = null;
    do {
        const qs    = pageToken ? `?pageToken=${encodeURIComponent(pageToken)}` : '';
        const resp  = await httpsGet(`${BASE_PATH}/${collectionPath}${qs}`, token);
        const docs  = resp.documents || [];
        for (const doc of docs) names.push(doc.name);
        pageToken = resp.nextPageToken || null;
    } while (pageToken);
    return names;
}

// ---------------------------------------------------------------------------
// Extraer el último segmento de un resource name (= el ID del documento)
// ---------------------------------------------------------------------------
function docId(resourceName) {
    return resourceName.split('/').pop();
}

// ---------------------------------------------------------------------------
// Lógica principal
// ---------------------------------------------------------------------------
async function deleteOrphanPositions() {
    const token = getAccessToken();

    // 1. Obtener el conjunto de IDs válidos de la colección "positions"
    console.log('📥  Cargando IDs de la colección "positions"…');
    const positionNames = await listAllDocNames('positions', token);
    const validIds = new Set(positionNames.map(docId));
    console.log(`    → ${validIds.size} posiciones encontradas.\n`);

    // 2. Obtener todos los usuarios
    console.log('👥  Cargando lista de usuarios…');
    const userNames = await listAllDocNames('users', token);
    console.log(`    → ${userNames.length} usuario(s) encontrado(s).\n`);

    let totalDeleted = 0;
    let totalChecked = 0;

    // 3. Por cada usuario, revisar su subcolección positionResults
    for (const userResourceName of userNames) {
        const uid = docId(userResourceName);
        const subPath = `users/${uid}/positionResults`;

        let posResultNames;
        try {
            posResultNames = await listAllDocNames(subPath, token);
        } catch (err) {
            // Si no tiene subcolección o hay un error puntual, pasar al siguiente
            console.warn(`  ⚠  No se pudo leer positionResults de ${uid}: ${err.message}`);
            continue;
        }

        if (posResultNames.length === 0) continue;

        const orphans = posResultNames.filter(n => !validIds.has(docId(n)));
        totalChecked += posResultNames.length;

        if (orphans.length === 0) {
            console.log(`  ✅  ${uid}  (${posResultNames.length} resultados, 0 huérfanos)`);
            continue;
        }

        console.log(`  🗑️   ${uid}  — ${orphans.length} huérfano(s) de ${posResultNames.length}:`);

        for (const orphanResourceName of orphans) {
            const pid = docId(orphanResourceName);
            const deletePath = `${BASE_PATH}/users/${uid}/positionResults/${pid}`;
            try {
                await httpsDelete(deletePath, token);
                console.log(`        - Borrado: ${pid}`);
                totalDeleted++;
            } catch (err) {
                console.error(`        ✗ Error borrando ${pid}: ${err.message}`);
            }
        }
    }

    console.log('\n──────────────────────────────────────────');
    console.log(`✔  Proceso completado.`);
    console.log(`   Resultados revisados : ${totalChecked}`);
    console.log(`   Documentos borrados  : ${totalDeleted}`);
}

deleteOrphanPositions().catch(err => {
    console.error('Error fatal:', err.message || err);
    process.exit(1);
});

