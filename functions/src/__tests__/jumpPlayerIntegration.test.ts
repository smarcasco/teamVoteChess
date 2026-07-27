import { jumpPlayerLogic } from '../index';
import { getFirestore } from 'firebase-admin/firestore';

describe('jumpPlayerLogic Integration', () => {
    it('debería cerrar la ronda si al saltar al último jugador se cumplen los votos', async () => {
        const db = getFirestore();
        const mockTx = (db as any).runTransaction.mock.calls[0][0];

        // Mock del juego
        const mockGame = {
            createdBy: 'creator',
            status: 'active',
            turn: 'white',
            voteRound: 1,
            maxMovesPerPlayer: 1,
            skippedPlayers: []
        };

        // Mock de Firestore
        (db.collection as any).mockReturnValue({
            doc: () => ({
                get: jest.fn().mockResolvedValue({ exists: true, data: () => mockGame }),
                collection: () => ({
                    where: () => ({
                        get: jest.fn().mockResolvedValue({
                            docs: [
                                { id: 'vote1', get: (f: string) => (f === 'uid' ? 'player1' : 'e4'), ref: {} },
                                { id: 'vote2', get: (f: string) => (f === 'uid' ? 'player2' : 'e4'), ref: {} }
                            ]
                        })
                    })
                })
            })
        });

        // Configuración de miembros (2 miembros, uno será saltado)
        (db.collection as any).mockReturnValue({
            where: () => ({
                get: jest.fn().mockResolvedValue({
                    docs: [
                        { id: 'player1' },
                        { id: 'player2' } // Este será saltado
                    ]
                })
            })
        });

        // Ejecutar
        const result = await jumpPlayerLogic(db, 'creator', 'game123', 'player2');

        // Verificar resultados
        expect(result).toHaveProperty('ok', true);
        // Debería haberse llamado a tx.update para marcar el skip y cerrar la ronda
        expect((db as any).runTransaction.mock.calls[0][0].update).toHaveBeenCalled();
    });
});
