import { ApiError } from '../utils/apiError.js';
import { sendError } from '../utils/response.js';

export function notFoundHandler(req, _res, next) {
  next(ApiError.notFound(`Route ${req.method} ${req.originalUrl} not found.`));
}

export function createErrorHandler({ isProduction = false, logger = console } = {}) {
  return (err, _req, res, _next) => {
    if (err instanceof ApiError) {
      return sendError(res, {
        statusCode: err.statusCode,
        code: err.code,
        message: err.message,
        fields: err.fields
      });
    }

    if (err?.type === 'entity.parse.failed') {
      return sendError(res, {
        statusCode: 400,
        code: 'INVALID_JSON',
        message: 'Request body must be valid JSON.'
      });
    }

    // Never log secrets or request bodies; log safe error summary only
    logger.error('[CareerPilot API Error]', {
      requestId: res.locals.requestId ?? null,
      name: err?.name ?? 'Error',
      message: isProduction ? 'Unhandled server error' : err?.message
    });

    return sendError(res, {
      statusCode: 500,
      code: 'INTERNAL_ERROR',
      message: isProduction
        ? 'An unexpected error occurred.'
        : (err?.message || 'An unexpected error occurred.')
    });
  };
}

