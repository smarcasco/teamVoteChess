import { jumpplayer } from '../index';

describe('jumpplayer', () => {
    test('falla sin autenticación', async () => {
        const req = { data: { gameId: 'g1', userId: 'u2' } } as any;
        await expect(jumpplayer(req)).rejects.toThrow();
    });
});
