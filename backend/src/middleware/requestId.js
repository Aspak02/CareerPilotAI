import crypto from 'node:crypto';

export function requestIdMiddleware(req, res, next) {
  const incomingId = req.get('x-request-id');
  const requestId = incomingId && incomingId.trim().length <= 64
    ? incomingId.trim()
    : crypto.randomUUID();

  req.id = requestId;
  res.locals.requestId = requestId;
  res.setHeader('X-Request-Id', requestId);
  next();
}

