import { cleanupoldgames } from '../index';

describe('cleanupoldgames', () => {
    test('ejecución básica no debería lanzar errores', async () => {
        await expect(cleanupoldgames({} as any)).resolves.toBeUndefined();
    });
});
