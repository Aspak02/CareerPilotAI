import { ApiError } from '../utils/apiError.js';

function parseBearerToken(authHeader) {
  const [scheme, token, ...rest] = authHeader.trim().split(/\s+/);
  if (scheme !== 'Bearer' || !token || rest.length > 0) {
    return null;
  }
  return token;
}

export function createRequireAuth({ verifyIdToken }) {
  return async (req, _res, next) => {
    const authHeader = req.get('authorization');
    if (!authHeader) {
      return next(ApiError.unauthorized('Missing Authorization header.'));
    }

    const token = parseBearerToken(authHeader);
    if (!token) {
      return next(ApiError.unauthorized('Authorization header must use Bearer token format.'));
    }

    try {
      const decoded = await verifyIdToken(token);
      if (!decoded?.uid) {
        return next(ApiError.unauthorized('Invalid authentication token.'));
      }
      req.auth = {
        uid: decoded.uid,
        email: decoded.email ?? '',
        name: decoded.name ?? null
      };
      return next();
    } catch (err) {
      if (err instanceof ApiError) {
        return next(err);
      }
      return next(ApiError.unauthorized('Invalid or expired authentication token.'));
    }
  };
}

export function createOptionalAuth({ verifyIdToken }) {
  return async (req, _res, next) => {
    const authHeader = req.get('authorization');
    if (!authHeader) {
      req.auth = null;
      return next();
    }

    const token = parseBearerToken(authHeader);
    if (!token) {
      return next(ApiError.unauthorized('Authorization header must use Bearer token format.'));
    }

    try {
      const decoded = await verifyIdToken(token);
      if (!decoded?.uid) {
        return next(ApiError.unauthorized('Invalid authentication token.'));
      }
      req.auth = {
        uid: decoded.uid,
        email: decoded.email ?? '',
        name: decoded.name ?? null
      };
      return next();
    } catch (err) {
      if (err instanceof ApiError) {
        return next(err);
      }
      return next(ApiError.unauthorized('Invalid or expired authentication token.'));
    }
  };
}
