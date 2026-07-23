import { submitVoteLogic } from '../index';

describe('submitVoteLogic', () => {
    test('debería fallar sin parámetros', async () => {
        const mockDb = {} as any;
        await expect(submitVoteLogic(mockDb, '', '', '')).rejects.toThrow();
    });
});
