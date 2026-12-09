import { sendSuccess } from '../../utils/response.js';

export function createHealthController({ checkDatabase }) {
  return async (_req, res) => {
    const database = checkDatabase ? await checkDatabase() : 'not_configured';
    return sendSuccess(res, {
      status: 'ok',
      service: 'careerpilot-api',
      database,
      timestamp: new Date().toISOString()
    });
  };
}

