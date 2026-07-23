import { getminimumappversion } from '../index';

describe('getminimumappversion', () => {
    test('debería devolver la versión 0.2.8', async () => {
        const result = await getminimumappversion({} as any);
        expect(result).toEqual({ ok: true, minimumVersion: "0.2.8" });
    });
});
