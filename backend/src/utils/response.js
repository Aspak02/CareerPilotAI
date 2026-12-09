export function sendSuccess(res, data = {}, statusCode = 200) {
  return res.status(statusCode).json({
    success: true,
    data,
    meta: {
      requestId: res.locals.requestId ?? null
    }
  });
}

export function sendError(res, { statusCode = 500, code = 'INTERNAL_ERROR', message, fields = null }) {
  const errorPayload = {
    code,
    message
  };
  if (fields && Object.keys(fields).length > 0) {
    errorPayload.fields = fields;
  }

  return res.status(statusCode).json({
    success: false,
    error: errorPayload,
    meta: {
      requestId: res.locals.requestId ?? null
    }
  });
}

