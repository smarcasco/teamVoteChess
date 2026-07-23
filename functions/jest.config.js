module.exports = {
  preset: 'ts-jest',
  testEnvironment: 'node',
  testMatch: ['**/__tests__/**/*.test.ts'],
  moduleFileExtensions: ['ts', 'js'],
  transform: {
    '^.+\\.ts$': ['ts-jest', {
      tsconfig: 'tsconfig.json'
    }],
    '^.+\\.(js|mjs)$': 'babel-jest'
  },
  transformIgnorePatterns: [
    'node_modules/(?!(jose|firebase-admin|firebase-functions|jwks-rsa|@firebase)/)'
  ],
  setupFilesAfterEnv: ['<rootDir>/src/__tests__/setup.ts']
};
