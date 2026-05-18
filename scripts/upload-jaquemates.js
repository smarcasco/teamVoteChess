/**
 * Sube a Firestore posiciones de práctica de Jaque Mate.
 * Uso: node scripts/upload-jaquemates.js
 *
 * Crea una posición de ejemplo (nombre "1") para cada subcategoría
 * SOLO si no existe ya un documento con esa categoría + subcategoría + nombre.
 * Es idempotente: se puede ejecutar varias veces sin duplicar.
 *
 * Categoría:    JAQUE MATE
 * Subcategorías: JAQUE MATE EN 1 … JAQUE MATE EN 5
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
        subcategory: 'JAQUE MATE EN 1',
        name: '1',
        player: 'white',
        // Jaque Pastor: Blancas juegan Dxf7# (jaque mate en 1)
        fen: 'r1bqkb1r/pppp1ppp/2n2n2/4p2Q/2B1P3/8/PPPP1PPP/RNB1K1NR w KQkq - 4 4',
    },
    {
        subcategory: 'JAQUE MATE EN 1',
        name: '2',
        player: 'black',
        // Blancas juegan Dxf7# (jaque mate en 1)
        fen: '8/6k1/6q1/8/8/8/5PPP/6K1 b - - 0 1',
    },
    {
        subcategory: 'JAQUE MATE EN 1',
        name: '3',
        player: 'white',
        // Jaque Pastor: Blancas juegan Dxf7# (jaque mate en 1)
        fen: 'r2q3b/1b3k1p/p5pB/1p2Q3/3N2n1/2P5/PP3PPP/R5K1',
    },
    {
        subcategory: 'JAQUE MATE EN 1',
        name: '4',
        player: 'white',
        // Jaque Pastor: Blancas juegan Dxf7# (jaque mate en 1)
        fen: '4R3/2NP1k2/2r5/4p2p/6p1/8/5PPP/6K1',
    },
    {
        subcategory: 'JAQUE MATE EN 2',
        name: '1',
        player: 'white',
        // Blancas juegan 1.Dh6! amenazando 2.Dxh7# (si 1...Rg8 → 2.Df8#)
        fen: '7k/6pp/6K1/8/8/8/8/7Q w - - 0 1',
    },
    {
        subcategory: 'JAQUE MATE EN 3',
        name: '1',
        player: 'white',
        // Blancas juegan 1.Da7! (si 1...Rg8 → 2.Dg7#; si 1...g6 → 2.Dh7+ Rg8 3.Dg7#)
        fen: '7k/6pp/8/5K2/8/8/Q7/8 w - - 0 1',
    },
    {
        subcategory: 'JAQUE MATE EN 4',
        name: '1',
        player: 'white',
        // Posición de ejemplo — reemplazar con un problema real de mate en 4
        fen: '6k1/5ppp/8/8/2R5/8/8/3R2K1 w - - 0 1',
    },
    {
        subcategory: 'JAQUE MATE EN 5',
        name: '1',
        player: 'white',
        // Posición de ejemplo — reemplazar con un problema real de mate en 5
        fen: 'r1b1k2r/pppp1ppp/2n2n2/4p3/1bB1P3/2NP1N2/PPP2PPP/R1BQK2R w KQkq - 2 5',
    },
];

const CATEGORY = 'JAQUE MATE';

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

    // runQuery devuelve array; si hay documento real, tiene la propiedad "document"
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
async function uploadJaqueMatePositions() {
    const token = getAccessToken();

    console.log(`Procesando posiciones de categoría "${CATEGORY}"…\n`);

    for (const { subcategory, name, fen, player } of EXAMPLE_POSITIONS) {
        await createPositionIfMissing(token, subcategory, name, fen, player);
    }

    console.log('\n✔ Proceso completado.');
}

uploadJaqueMatePositions().catch(err => {
    console.error('Error:', err.message || err);
    process.exit(1);
});
