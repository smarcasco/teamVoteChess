import { holaMundoLogic, createGameLogic } from '../index';

describe('Funciones de flujo de juego', () => {
    test('holamundo responde correctamente', async () => {
        const result = await holaMundoLogic();
        expect(result).toEqual({ message: "Hola!" });
    });

    test('creategame responde ok:true', async () => {
        const result = await createGameLogic();
        expect(result).toEqual({ ok: true });
    });
});
