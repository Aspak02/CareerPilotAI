import { ApiError } from '../../utils/apiError.js';
import { sendSuccess } from '../../utils/response.js';

export function createJobsController({ jobsRepository }) {
  return {
    async listJobs(req, res) {
      const query = req.validated?.query ?? req.query;
      const result = await jobsRepository.listJobs({
        ...query,
        firebaseUid: req.auth?.uid ?? null
      });
      return sendSuccess(res, result);
    },

    async getJobById(req, res) {
      const job = await jobsRepository.getJobById(req.params.jobId, req.auth?.uid ?? null);
      if (!job) {
        throw ApiError.notFound('Job listing not found.');
      }
      return sendSuccess(res, { job });
    },

    async listSavedJobs(req, res) {
      const items = await jobsRepository.listSavedJobs(req.auth.uid);
      return sendSuccess(res, { items });
    },

    async saveJob(req, res) {
      const result = await jobsRepository.saveJob({
        firebaseUid: req.auth.uid,
        email: req.auth.email,
        displayName: req.auth.name,
        jobId: req.params.jobId
      });
      return sendSuccess(res, result);
    },

    async unsaveJob(req, res) {
      const result = await jobsRepository.unsaveJob({
        firebaseUid: req.auth.uid,
        jobId: req.params.jobId
      });
      return sendSuccess(res, result);
    }
  };
}
