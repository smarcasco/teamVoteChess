/**
 * Elimina de Firestore las partidas que cumplen alguna de estas condiciones:
 *
 *   1. No tienen ningún miembro registrado en ninguno de los dos equipos
 *      (whiteCloserUid == null  AND  blackCloserUid == null).
 *
 *   2. No se han iniciado todavía (voteRound == 0)  Y  tienen más de 1 día
 *      de antigüedad (createdAt < ahora - 24 h).
 *
 * NOTA: En Firestore, borrar un documento NO borra sus subcolecciones
 * (members, votes, moves…). Esas quedan huérfanas pero son invisibles
 * para la app. Puedes eliminarlas con delete-orphan-positions.js o
 * directamente desde la consola de Firebase.
 *
 * Uso: node scripts/delete-stale-games.js
 *
 * Requisitos:
 *   - gcloud CLI autenticado con una cuenta con permisos de escritura en Firestore.
 */

'use strict';

const https = require('https');
const { execSync } = require('child_process');

const PROJECT_ID = 'voteteamchess';
const BASE_PATH  = `/v1/projects/${PROJECT_ID}/databases/(default)/documents`;

function getAccessToken() {
    return execSync('gcloud auth print-access-token', { encoding: 'utf8' }).trim();
}

// ---------------------------------------------------------------------------
// Firestore REST helpers
// ---------------------------------------------------------------------------
function httpsRequest(method, path, body, token) {
    return new Promise((resolve, reject) => {
        const data = body ? JSON.stringify(body) : null;
        const options = {
            hostname: 'firestore.googleapis.com',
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
                    reject(new Error(`HTTP ${res.statusCode}: ${raw}`));
                }
            });
        });
        req.on('error', reject);
        if (data) req.write(data);
        req.end();
    });
}

const httpsPost = (path, body, token) => httpsRequest('POST', path, body, token);

// Valor null para filtros Firestore
const nullValue = () => ({ nullValue: null });

// ---------------------------------------------------------------------------
// Consulta 1: partidas sin miembros en ningún equipo
//   whiteCloserUid == null  AND  blackCloserUid == null
// ---------------------------------------------------------------------------
async function findGamesWithNoMembers(token) {
    console.log('Buscando partidas sin miembros en ningún equipo…');

    const queryBody = {
        structuredQuery: {
            from: [{ collectionId: 'games' }],
            where: {
                compositeFilter: {
                    op: 'AND',
                    filters: [
                        {
                            fieldFilter: {
                                field: { fieldPath: 'whiteCloserUid' },
                                op: 'EQUAL',
                                value: nullValue(),
                            },
                        },
                        {
                            fieldFilter: {
                                field: { fieldPath: 'blackCloserUid' },
                                op: 'EQUAL',
                                value: nullValue(),
                            },
                        },
                    ],
                },
            },
        },
    };

    const results = await httpsPost(
        `/v1/projects/${PROJECT_ID}/databases/(default)/documents:runQuery`,
        queryBody,
        token
    );

    const docs = results.filter(r => r.document && r.document.name);
    console.log(`  → ${docs.length} partidas encontradas sin miembros en ningún equipo.`);
    return docs.map(r => r.document.name);
}

// ---------------------------------------------------------------------------
// Consulta 2: partidas no iniciadas con más de 1 día de antigüedad
//   voteRound == 0  AND  createdAt < (ahora - 24 h)
// ---------------------------------------------------------------------------
async function findOldUnstartedGames(token) {
    console.log('Buscando partidas no iniciadas con más de 1 día…');

    const oneDayAgoMs  = Date.now() - 24 * 60 * 60 * 1000;
    const oneDayAgoISO = new Date(oneDayAgoMs).toISOString();   // RFC 3339

    const queryBody = {
        structuredQuery: {
            from: [{ collectionId: 'games' }],
            where: {
                compositeFilter: {
                    op: 'AND',
                    filters: [
                        {
                            fieldFilter: {
                                field: { fieldPath: 'voteRound' },
                                op: 'EQUAL',
                                value: { integerValue: 0 },
                            },
                        },
                        {
                            fieldFilter: {
                                field: { fieldPath: 'createdAt' },
                                op: 'LESS_THAN',
                                value: { timestampValue: oneDayAgoISO },
                            },
                        },
                    ],
                },
            },
        },
    };

    const results = await httpsPost(
        `/v1/projects/${PROJECT_ID}/databases/(default)/documents:runQuery`,
        queryBody,
        token
    );

    const docs = results.filter(r => r.document && r.document.name);
    console.log(`  → ${docs.length} partidas no iniciadas con más de 1 día encontradas.`);
    return docs.map(r => r.document.name);
}

// ---------------------------------------------------------------------------
// Elimina en lotes de 499 los documentos indicados por su ruta completa
// ---------------------------------------------------------------------------
async function deleteInBatches(token, docNames) {
    const BATCH_SIZE = 499;
    let totalDeleted = 0;

    for (let i = 0; i < docNames.length; i += BATCH_SIZE) {
        const batch = docNames.slice(i, i + BATCH_SIZE).map(name => ({ delete: name }));
        await httpsPost(`${BASE_PATH}:batchWrite`, { writes: batch }, token);
        totalDeleted += batch.length;
        console.log(`  Eliminados ${totalDeleted} / ${docNames.length}…`);
    }

    return totalDeleted;
}

// ---------------------------------------------------------------------------
// Punto de entrada
// ---------------------------------------------------------------------------
async function deleteStaleGames() {
    const token = getAccessToken();

    // Ejecutar las dos consultas en paralelo
    const [noMembersNames, oldUnstartedNames] = await Promise.all([
        findGamesWithNoMembers(token),
        findOldUnstartedGames(token),
    ]);

    // Deduplicar por nombre de documento
    const uniqueNames = [...new Set([...noMembersNames, ...oldUnstartedNames])];

    if (uniqueNames.length === 0) {
        console.log('\n✔ No se encontraron partidas obsoletas. Nada que eliminar.');
        return;
    }

    console.log(`\nTotal de partidas únicas a eliminar: ${uniqueNames.length}`);
    console.log('Eliminando…\n');

    const deleted = await deleteInBatches(token, uniqueNames);

    console.log(`\n✔ Completado. Se han eliminado ${deleted} partidas obsoletas.`);
    console.log('   (Las subcolecciones members/votes/moves quedan huérfanas en Firestore.)');
}

deleteStaleGames().catch(err => {
    console.error('Error:', err.message || err);
    process.exit(1);
});

