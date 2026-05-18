/**
 * Genera y sube a Firestore las 960 posiciones de Chess960 (Fischer Random Chess).
 * Uso: node scripts/upload-chess960.js
 *
 * Antes de subir, borra todos los documentos de la colección "positions"
 * con category == "INICIALES" y subcategory == "FREECHESS" para evitar duplicados.
 *
 * Usa el token activo de gcloud CLI para autenticarse contra la API REST de Firestore.
 */

'use strict';

const https = require('https');
const crypto = require('crypto');
const { execSync } = require('child_process');

const PROJECT_ID = 'voteteamchess';
const BASE_PATH = `/v1/projects/${PROJECT_ID}/databases/(default)/documents`;

function getAccessToken() {
    return execSync('gcloud auth print-access-token', { encoding: 'utf8' }).trim();
}

// ---------------------------------------------------------------------------
// Generador de FEN para Chess960 (algoritmo Scharnagl/FIDE, SP 0-959)
// ---------------------------------------------------------------------------
function generateChess960Fen(sp) {
    let n = sp;
    const pieces = new Array(8).fill(null);
    const lightSq = [1, 3, 5, 7];
    pieces[lightSq[n % 4]] = 'b';
    n = Math.floor(n / 4);
    const darkSq = [0, 2, 4, 6];
    pieces[darkSq[n % 4]] = 'b';
    n = Math.floor(n / 4);
    let empty = pieces.map((p, i) => (p === null ? i : -1)).filter(i => i >= 0);
    pieces[empty[n % 6]] = 'q';
    n = Math.floor(n / 6);
    const knightCombos = [
        [0,1],[0,2],[0,3],[0,4],[1,2],[1,3],[1,4],[2,3],[2,4],[3,4],
    ];
    empty = pieces.map((p, i) => (p === null ? i : -1)).filter(i => i >= 0);
    const [k1, k2] = knightCombos[n];
    pieces[empty[k1]] = 'n';
    pieces[empty[k2]] = 'n';
    empty = pieces.map((p, i) => (p === null ? i : -1)).filter(i => i >= 0);
    pieces[empty[0]] = 'r';
    pieces[empty[1]] = 'k';
    pieces[empty[2]] = 'r';

    const blackRank = pieces.join('');
    const whiteRank = blackRank.toUpperCase();
    const files = 'abcdefgh';
    const rookFiles = pieces.map((p, i) => (p === 'r' ? i : -1)).filter(i => i >= 0);
    const kingFile = pieces.indexOf('k');
    const qRookFile = rookFiles.find(f => f < kingFile);
    const kRookFile = rookFiles.find(f => f > kingFile);
    const castling =
        files[kRookFile].toUpperCase() + files[qRookFile].toUpperCase() +
        files[kRookFile] + files[qRookFile];
    return `${blackRank}/pppppppp/8/8/8/8/PPPPPPPP/${whiteRank} w ${castling} - 0 1`;
}

// ---------------------------------------------------------------------------
// Firestore REST helpers
// ---------------------------------------------------------------------------
function sv(s) { return { stringValue: s }; }

function buildWrite(positionNumber, fen) {
    const docId = crypto.randomUUID();
    return {
        update: {
            name: `projects/${PROJECT_ID}/databases/(default)/documents/positions/${docId}`,
            fields: {
                category:    sv('INICIALES'),
                subcategory: sv('FREECHESS'),
                name:        sv(String(positionNumber)),
                description: sv(`POSICIÓN FREECHESS ${positionNumber}`),
                fen:         sv(fen),
                player:      sv('both'),
            },
        },
    };
}

function httpsRequest(method, path, body, token) {
    return new Promise((resolve, reject) => {
        const data = body ? JSON.stringify(body) : null;
        const options = {
            hostname: 'firestore.googleapis.com',
            path,
            method,
            headers: {
                'Content-Type': 'application/json',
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
// Borrado de posiciones existentes (category=INICIALES, subcategory=FREECHESS)
// ---------------------------------------------------------------------------
async function deleteExistingFreechessPositions(token) {
    console.log('Buscando posiciones existentes con category=INICIALES, subcategory=FREECHESS...');

    let pageToken = null;
    let totalDeleted = 0;

    do {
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
                                    value: sv('INICIALES'),
                                },
                            },
                            {
                                fieldFilter: {
                                    field: { fieldPath: 'subcategory' },
                                    op: 'EQUAL',
                                    value: sv('FREECHESS'),
                                },
                            },
                        ],
                    },
                },
                limit: 500,
            },
        };

        const results = await httpsPost(
            `/v1/projects/${PROJECT_ID}/databases/(default)/documents:runQuery`,
            queryBody,
            token
        );

        // runQuery devuelve un array; cada elemento puede tener "document" o solo "readTime"
        const docs = results.filter(r => r.document && r.document.name);

        if (docs.length === 0) break;

        // Borrar en lotes de 499
        const BATCH_SIZE = 499;
        for (let i = 0; i < docs.length; i += BATCH_SIZE) {
            const batch = docs.slice(i, i + BATCH_SIZE).map(r => ({
                delete: r.document.name,
            }));
            await httpsPost(`${BASE_PATH}:batchWrite`, { writes: batch }, token);
            totalDeleted += batch.length;
            console.log(`  Borrados ${totalDeleted} documentos...`);
        }

        // Si devuelve menos de 500, no hay más páginas
        pageToken = docs.length === 500 ? docs[docs.length - 1].document.name : null;

    } while (pageToken);

    console.log(`✔ Borrado completado. Total eliminados: ${totalDeleted} documentos.\n`);
}

// ---------------------------------------------------------------------------
// Subida de las 960 posiciones
// ---------------------------------------------------------------------------
async function uploadChess960Positions() {
    const token = getAccessToken();
    const BATCH_SIZE = 499;
    let totalUploaded = 0;

    // 1. Borrar posiciones existentes para evitar duplicados
    await deleteExistingFreechessPositions(token);

    // 2. Generar y subir las 960 posiciones
    console.log('Generando y subiendo 960 posiciones Chess960...\n');

    const allWrites = [];
    for (let sp = 0; sp < 960; sp++) {
        allWrites.push(buildWrite(sp + 1, generateChess960Fen(sp)));
    }

    for (let i = 0; i < allWrites.length; i += BATCH_SIZE) {
        const batch = allWrites.slice(i, i + BATCH_SIZE);
        await httpsPost(`${BASE_PATH}:batchWrite`, { writes: batch }, token);
        totalUploaded += batch.length;
        console.log(`  Subidas ${totalUploaded} posiciones...`);
    }

    console.log(`\n✔ Completado. Total subido: ${totalUploaded} posiciones.`);
}

uploadChess960Positions().catch(err => {
    console.error('Error durante la subida:', err.message || err);
    process.exit(1);
});
