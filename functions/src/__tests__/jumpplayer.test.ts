import { jumpPlayerLogic } from '../index';

describe('jumpplayer', () => {
    test('falla sin usuario', async () => {
        const mockDb = {} as any;
        await expect(jumpPlayerLogic(mockDb, '', 'g1', 'u2')).rejects.toThrow();
    });
});
