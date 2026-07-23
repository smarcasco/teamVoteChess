import { cleanupOldGamesLogic } from '../index';

describe('cleanupoldgames', () => {
    test('ejecución básica no debería lanzar errores', async () => {
        // En lugar de expect().resolves, llamamos a la lógica y verificamos
        try {
            await cleanupOldGamesLogic();
        } catch (e) {
            throw e;
        }
    }, 20000);
});
