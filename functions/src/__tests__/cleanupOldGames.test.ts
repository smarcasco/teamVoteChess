import { cleanupOldGamesLogic } from '../index';

describe('cleanupoldgames', () => {
    test('ejecución básica no debería lanzar errores con mock db', async () => {
        const mockDb = {
            collection: jest.fn().mockReturnValue({
                where: jest.fn().mockReturnThis(),
                get: jest.fn().mockResolvedValue({ empty: true })
            })
        };
        await expect(cleanupOldGamesLogic(mockDb as any)).resolves.toBeUndefined();
    });
});
