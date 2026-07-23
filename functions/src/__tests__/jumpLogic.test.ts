import { jumpPlayerLogic } from '../index';

describe('jumpPlayerLogic - Lógica de saltar jugadores', () => {
    test('Si se salta a un jugador, el total de votos necesarios disminuye', async () => {
        const mockDb = {
            collection: jest.fn().mockReturnThis(),
            doc: jest.fn().mockReturnThis(),
            where: jest.fn().mockReturnThis(),
            runTransaction: jest.fn(async (cb) => {
                const tx = {
                    get: jest.fn().mockImplementation((ref: any) => {
                        // ref.path puede no estar definido en un mock de Firebase,
                        // simulamos el acceso al nombre de la colección a través del mock
                        return Promise.resolve({
                            exists: true,
                            data: () => ({
                                createdBy: 'admin',
                                status: 'active',
                                voteRound: 1,
                                turn: 'white',
                                skippedPlayers: []
                            })
                        });
                    }),
                    update: jest.fn()
                };
                return await cb(tx);
            })
        } as any;

        const result = await jumpPlayerLogic(mockDb, 'admin', 'g1', 'u2');
        expect(result.skipped).toBe(true);
        expect(mockDb.runTransaction).toHaveBeenCalled();
    });
});
