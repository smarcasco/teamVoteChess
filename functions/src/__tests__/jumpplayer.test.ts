import { jumpPlayerLogic } from '../index';

describe('jumpplayer', () => {
    test('falla sin usuario', async () => {
        // Al usar la lógica pura, ahora podemos pasar parámetros directamente
        await expect(jumpPlayerLogic('', 'g1', 'u2')).rejects.toThrow();
    });
});
