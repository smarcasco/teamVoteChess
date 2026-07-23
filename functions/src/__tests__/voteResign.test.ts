import { voteResignLogic } from '../index';

describe('voteResignLogic', () => {
    test('debería fallar sin parámetros', async () => {
        const mockDb = {} as any;
        await expect(voteResignLogic(mockDb, '', '')).rejects.toThrow();
    });
});
