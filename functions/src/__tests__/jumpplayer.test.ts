import { jumpPlayerLogic } from '../index';

describe('jumpplayer', () => {
    test('falla sin usuario', async () => {
        await expect(jumpPlayerLogic('', 'g1', 'u2')).rejects.toThrow();
    });
});
