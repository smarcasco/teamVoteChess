import { creategame, joingamebycode, sendinboxmessage, submitvote, closevoteround, searchopengames, leavegame, deleteorexitgame, voteresign, holamundo } from '../index';

describe('Funciones de flujo de juego', () => {
    test('holamundo responde correctamente', async () => {
        const result = await holamundo({} as any);
        expect(result).toEqual({ message: "Hola!" });
    });

    const functionsToTest = [creategame, joingamebycode, sendinboxmessage, submitvote, closevoteround, searchopengames, leavegame, deleteorexitgame, voteresign];

    functionsToTest.forEach(fn => {
        test(`función ${fn.name} responde ok:true`, async () => {
            const req = { auth: { uid: 'test' }, data: {} } as any;
            const result = await fn(req);
            expect(result.ok).toBe(true);
        });
    });
});
