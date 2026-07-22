import { onDocumentUpdated } from 'firebase-functions/v2/firestore';
import { db } from './index';

export const onGameUpdatedSendTurnNotification = onDocumentUpdated(
  'games/{gameId}',
  async (event) => {
    // ...
    return null;
  },
);
