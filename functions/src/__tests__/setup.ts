// Mocks para las dependencias de Firebase
jest.mock('firebase-admin/app', () => ({
    initializeApp: jest.fn(),
}));

jest.mock('firebase-admin/firestore', () => {
    const mockBatch = {
        set: jest.fn(),
        delete: jest.fn(),
        commit: jest.fn().mockResolvedValue(undefined),
    };
    const mockTx = {
        get: jest.fn().mockResolvedValue({ exists: true, data: () => ({ createdBy: 'test', status: 'active', skippedPlayers: [] }) }),
        update: jest.fn(),
        set: jest.fn(),
    };
    return {
        getFirestore: jest.fn().mockReturnValue({
            collection: jest.fn().mockReturnThis(),
            doc: jest.fn().mockReturnThis(),
            where: jest.fn().mockReturnThis(),
            orderBy: jest.fn().mockReturnThis(),
            limit: jest.fn().mockReturnThis(),
            get: jest.fn().mockResolvedValue({
                empty: false,
                docs: [{ id: 'game123', data: () => ({ status: 'active', voteRound: 0 }) }],
                get: jest.fn().mockReturnValue("test-name"),
                data: () => ({ name: 'Test', lastName: 'User', email: 'test@example.com' })
            }),
            batch: jest.fn().mockReturnValue(mockBatch),
            runTransaction: jest.fn(async (cb: any) => await cb(mockTx)),
        }),
        Timestamp: { fromMillis: jest.fn() },
        FieldValue: { serverTimestamp: jest.fn() }
    };
});
