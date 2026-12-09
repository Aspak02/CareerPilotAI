import { ApiError } from '../utils/apiError.js';

/**
 * Validates req.body, req.query, or req.params against a Zod schema.
 */
export function validate(schema, source = 'body') {
  return (req, _res, next) => {
    const parsed = schema.safeParse(req[source]);
    if (!parsed.success) {
      const fields = {};
      for (const issue of parsed.error.issues) {
        const key = issue.path.length > 0 ? issue.path.join('.') : source;
        if (!fields[key]) {
          fields[key] = issue.message;
        }
      }
      return next(ApiError.badRequest('Check submitted fields.', fields));
    }

    req[source] = parsed.data;
    return next();
  };
}

