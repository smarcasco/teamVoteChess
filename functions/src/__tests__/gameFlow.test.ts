import { holaMundoLogic, createGameLogic } from '../index';

describe('Funciones de flujo de juego', () => {

    test('creategame responde ok:true', async () => {
        const result = await createGameLogic({ auth: { uid: "test-uid" }, data: {} });
        expect(result.ok).toBe(true);
    });
});
