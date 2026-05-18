/**
 * Sube a Firestore posiciones de práctica de Finales.
 * Uso: node scripts/upload-finales.js
 *
 * Crea una posición de ejemplo (nombre "1") para cada subcategoría
 * SOLO si no existe ya un documento con esa categoría + subcategoría + nombre.
 * Es idempotente: se puede ejecutar varias veces sin duplicar.
 *
 * Categoría:    FINALES
 * Subcategorías: CABALLO, TORRE, ALFIL, DAMA
 *
 * Usa el token activo de gcloud CLI para autenticarse contra la API REST de Firestore.
 */

'use strict';

const https  = require('https');
const crypto = require('crypto');
const { execSync } = require('child_process');

const PROJECT_ID = 'voteteamchess';
const BASE_PATH  = `/v1/projects/${PROJECT_ID}/databases/(default)/documents`;

function getAccessToken() {
    return execSync('gcloud auth print-access-token', { encoding: 'utf8' }).trim();
}

// ---------------------------------------------------------------------------
// Posiciones de ejemplo para cada subcategoría
// Estas son posiciones de referencia; se pueden añadir más desde la app.
// ---------------------------------------------------------------------------
const EXAMPLE_POSITIONS = [
    {
        subcategory: 'CABALLO',
        name: '1',
        player: 'white',
        // Final de Rey + Alfil + Caballo vs Rey
        // Blancas: Ra6, Ab5, Cc5 · Negras: Rh8
        // El rey negro está acorralado en la esquina del mismo color que el alfil
        fen: '7k/8/K7/1BN5/8/8/8/8 w - - 0 1',
    },
    {
        subcategory: 'TORRE',
        name: '1',
        player: 'white',
        // Final de Rey + Torre vs Rey
        // Blancas: Ra1, Th1 · Negras: Rh8
        fen: '7k/8/8/8/8/8/8/K6R w - - 0 1',
    },
    {
        subcategory: 'ALFIL',
        name: '1',
        player: 'white',
        // Final de Rey + 2 Alfiles vs Rey — alfiles en casillas de distinto color
        // Blancas: Ra6, Ac5 (casilla oscura), Ae4 (casilla clara) · Negras: Rh8
        fen: '7k/8/K7/2B5/4B3/8/8/8 w - - 0 1',
    },
    {
        subcategory: 'DAMA',
        name: '1',
        player: 'white',
        // Final de Rey + Dama vs Rey
        // Blancas: Ra1, Db1 · Negras: Rh8 (sin jaque inicial)
        fen: '7k/8/8/8/8/8/8/KQ6 w - - 0 1',
    },
];

const CATEGORY = 'FINALES';

// ---------------------------------------------------------------------------
// Firestore REST helpers
// ---------------------------------------------------------------------------
function sv(s) { return { stringValue: s }; }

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

// ---------------------------------------------------------------------------
// Comprueba si ya existe una posición con category + subcategory + name
// ---------------------------------------------------------------------------
async function positionExists(token, subcategory, name) {
    const queryBody = {
        structuredQuery: {
            from: [{ collectionId: 'positions' }],
            where: {
                compositeFilter: {
                    op: 'AND',
                    filters: [
                        {
                            fieldFilter: {
                                field: { fieldPath: 'category' },
                                op: 'EQUAL',
                                value: sv(CATEGORY),
                            },
                        },
                        {
                            fieldFilter: {
                                field: { fieldPath: 'subcategory' },
                                op: 'EQUAL',
                                value: sv(subcategory),
                            },
                        },
                        {
                            fieldFilter: {
                                field: { fieldPath: 'name' },
                                op: 'EQUAL',
                                value: sv(name),
                            },
                        },
                    ],
                },
            },
            limit: 1,
        },
    };

    const results = await httpsPost(
        `/v1/projects/${PROJECT_ID}/databases/(default)/documents:runQuery`,
        queryBody,
        token
    );

    return results.some(r => r.document && r.document.name);
}

// ---------------------------------------------------------------------------
// Crea una posición si no existe todavía
// ---------------------------------------------------------------------------
async function createPositionIfMissing(token, subcategory, name, fen, player) {
    const exists = await positionExists(token, subcategory, name);

    if (exists) {
        console.log(`  ⏭  Ya existe "${subcategory}" / nombre "${name}" — se omite.`);
        return;
    }

    const docId = crypto.randomUUID();
    const write = {
        update: {
            name: `projects/${PROJECT_ID}/databases/(default)/documents/positions/${docId}`,
            fields: {
                category:    sv(CATEGORY),
                subcategory: sv(subcategory),
                name:        sv(name),
                description: sv(subcategory),
                fen:         sv(fen),
                player:      sv(player),
            },
        },
    };

    await httpsPost(`${BASE_PATH}:batchWrite`, { writes: [write] }, token);
    console.log(`  ✔  Creada posición "${subcategory}" / nombre "${name}" (player: ${player}).`);
}

// ---------------------------------------------------------------------------
// Punto de entrada
// ---------------------------------------------------------------------------
async function uploadFinalesPositions() {
    const token = getAccessToken();

    console.log(`Procesando posiciones de categoría "${CATEGORY}"…\n`);

    for (const { subcategory, name, fen, player } of EXAMPLE_POSITIONS) {
        await createPositionIfMissing(token, subcategory, name, fen, player);
    }

    console.log('\n✔ Proceso completado.');
}

uploadFinalesPositions().catch(err => {
    console.error('Error:', err.message || err);
    process.exit(1);
});
