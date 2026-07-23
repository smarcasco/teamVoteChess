// Mocks para las dependencias de Firebase
jest.mock('firebase-admin/app', () => ({
    initializeApp: jest.fn(),
}));

jest.mock('firebase-admin/firestore', () => {
    const mockBatch = {
        delete: jest.fn(),
        commit: jest.fn().mockResolvedValue(undefined),
    };
    const mockTx = {
        get: jest.fn().mockResolvedValue({ exists: true, data: () => ({ createdBy: 'test', status: 'active', skippedPlayers: [] }) }),
        update: jest.fn(),
    };
    return {
        getFirestore: jest.fn().mockReturnValue({
            collection: jest.fn().mockReturnThis(),
            doc: jest.fn().mockReturnThis(),
            where: jest.fn().mockReturnThis(),
            get: jest.fn().mockResolvedValue({ empty: true, docs: [] }),
            batch: jest.fn().mockReturnValue(mockBatch),
            runTransaction: jest.fn(async (cb: any) => await cb(mockTx)),
        }),
        Timestamp: { fromMillis: jest.fn() },
        FieldValue: { serverTimestamp: jest.fn() }
    };
});
