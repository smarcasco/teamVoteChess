import { cleanupoldgames } from '../index';

describe('cleanupoldgames', () => {
    test('ejecución básica no debería lanzar errores', async () => {
        // cleanupoldgames es un ScheduledFunction, el handler es una propiedad
        await expect((cleanupoldgames as any).__trigger.handler({} as any)).resolves.toBeUndefined();
    });
});
