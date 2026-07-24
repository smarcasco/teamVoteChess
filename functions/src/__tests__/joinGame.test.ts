import { joinGameByCodeLogic } from '../index';
import { HttpsError } from 'firebase-functions/v2/https';

describe('joinGameByCodeLogic', () => {
    test('debería unirse a un juego correctamente', async () => {
        const request = {
            auth: { uid: 'user123' },
            data: {
                gameCode: 'ABC234',
                team: 'white'
            }
        };

        const result = await joinGameByCodeLogic(request);
        expect(result).toHaveProperty('ok', true);
        expect(result).toHaveProperty('gameId');
    });
});
