import { applicationDefault, getApps, initializeApp } from 'firebase-admin/app';
import { getAuth } from 'firebase-admin/auth';
import { ApiError } from '../utils/apiError.js';

export function createFirebaseTokenVerifier({ projectId, credentialsPath } = {}) {
  const isConfigured = Boolean(credentialsPath || projectId);

  if (isConfigured && getApps().length === 0) {
    const options = {};
    if (projectId) {
      options.projectId = projectId;
    }
    if (credentialsPath) {
      options.credential = applicationDefault();
    }
    initializeApp(options);
  }

  return async function verifyFirebaseIdToken(idToken) {
    if (!isConfigured || getApps().length === 0) {
      throw new ApiError(
        503,
        'AUTH_NOT_CONFIGURED',
        'Firebase Admin verification is not configured on this server.'
      );
    }

    try {
      const decoded = await getAuth().verifyIdToken(idToken, true);
      if (!decoded?.uid) {
        throw ApiError.unauthorized('Invalid authentication token.');
      }
      return {
        uid: decoded.uid,
        email: decoded.email ?? '',
        name: decoded.name ?? null
      };
    } catch (err) {
      if (err instanceof ApiError) {
        throw err;
      }
      throw ApiError.unauthorized('Invalid or expired authentication token.');
    }
  };
}

