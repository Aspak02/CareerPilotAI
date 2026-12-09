import { ApiError } from '../../utils/apiError.js';
import { sendSuccess } from '../../utils/response.js';

export function createApplicationsController({ applicationsRepository }) {
  return {
    async listMine(req, res) {
      const query = req.validated?.query ?? req.query;
      const items = await applicationsRepository.listMine({
        firebaseUid: req.auth.uid,
        status: query.status
      });
      return sendSuccess(res, { items });
    },

    async create(req, res) {
      const application = await applicationsRepository.create({
        firebaseUid: req.auth.uid,
        email: req.auth.email,
        displayName: req.auth.name,
        payload: req.body
      });
      return sendSuccess(res, { application }, 201);
    },

    async updateMine(req, res) {
      const application = await applicationsRepository.updateMine({
        firebaseUid: req.auth.uid,
        id: req.params.id,
        payload: req.body
      });
      if (!application) {
        throw ApiError.notFound('Application entry not found.');
      }
      return sendSuccess(res, { application });
    },

    async deleteMine(req, res) {
      const deleted = await applicationsRepository.deleteMine({
        firebaseUid: req.auth.uid,
        id: req.params.id
      });
      if (!deleted) {
        throw ApiError.notFound('Application entry not found.');
      }
      return sendSuccess(res, { deleted: true });
    }
  };
}
