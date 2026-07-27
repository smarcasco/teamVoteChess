import { jumpPlayerLogic } from '../index';

describe('jumpPlayerLogic Integration', () => {
    it('debería cerrar la ronda si al saltar al último jugador se cumplen los votos', async () => {
        // Mock de un documento de Firestore que responde a collection().where()
        const mockDoc = {
            collection: jest.fn().mockReturnThis(),
            where: jest.fn().mockReturnThis(),
            get: jest.fn().mockResolvedValue({
                docs: [
                    { id: 'vote1', get: (f: string) => (f === 'uid' ? 'player1' : 'e4'), ref: {} }
                ]
            }),
            exists: true,
            data: () => ({
                createdBy: 'creator',
                status: 'active',
                turn: 'white',
                voteRound: 1,
                maxMovesPerPlayer: 1,
                skippedPlayers: ['player1']
            })
        };

        const mockDb = {
            collection: jest.fn().mockReturnValue({
                doc: jest.fn().mockReturnValue(mockDoc)
            }),
            runTransaction: jest.fn(async (cb: any) => {
                const tx = {
                    get: jest.fn().mockImplementation((ref: any) => {
                        return Promise.resolve({
                            docs: [
                                { id: 'vote1', get: (f: string) => (f === 'uid' ? 'player1' : 'e4'), ref: {} }
                            ],
                            exists: true,
                            data: () => ({
                                createdBy: 'creator',
                                status: 'active',
                                turn: 'white',
                                voteRound: 1,
                                maxMovesPerPlayer: 1,
                                skippedPlayers: ['player1']
                            })
                        });
                    }),
                    update: jest.fn(),
                    set: jest.fn(),
                    delete: jest.fn()
                };
                return await cb(tx);
            })
        };

        const result = await jumpPlayerLogic(mockDb, 'creator', 'game123', 'player2');
        expect(result).toHaveProperty('ok', true);
    });
});
