import { sendSuccess } from '../../utils/response.js';

export function createUsersController({ usersRepository }) {
  return {
    async getMe(req, res) {
      const profile = await usersRepository.getOrProvisionMe({
        firebaseUid: req.auth.uid,
        email: req.auth.email,
        displayName: req.auth.name
      });
      return sendSuccess(res, { profile });
    },

    async updateMe(req, res) {
      const profile = await usersRepository.updateMe({
        firebaseUid: req.auth.uid,
        email: req.auth.email,
        payload: req.body
      });
      return sendSuccess(res, { profile });
    },

    async deleteMe(req, res) {
      const deleted = await usersRepository.deleteMe({
        firebaseUid: req.auth.uid
      });
      return sendSuccess(res, {
        deleted,
        message: deleted
          ? 'Account and associated records deleted.'
          : 'No stored account record found.'
      });
    }
  };
}

