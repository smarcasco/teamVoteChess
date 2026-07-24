import { createGameLogic } from '../index';

describe('createGameLogic', () => {
    test('debería crear un juego correctamente', async () => {
        const request = {
            auth: { uid: 'user123' },
            data: {
                team: 'white',
                gameName: 'Test Game',
                voteDurationSec: 30
            }
        };

        const result = await createGameLogic(request);
        expect(result).toHaveProperty('ok', true);
        expect(result).toHaveProperty('gameId');
        expect(result).toHaveProperty('gameCode');
    });
});
