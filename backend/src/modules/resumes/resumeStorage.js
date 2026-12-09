import crypto from 'node:crypto';
import fs from 'node:fs/promises';
import path from 'node:path';

export function createPrivateResumeStorage(baseDir) {
  const rootDir = path.resolve(baseDir);

  function resolveSafePath(storageKey) {
    const safeKey = path.basename(storageKey);
    const fullPath = path.resolve(rootDir, safeKey);
    if (!fullPath.startsWith(rootDir + path.sep) && fullPath !== rootDir) {
      throw new Error('Invalid storage path.');
    }
    return fullPath;
  }

  return {
    async savePdf(buffer) {
      await fs.mkdir(rootDir, { recursive: true });
      const storageKey = `${crypto.randomUUID()}.pdf`;
      const targetPath = resolveSafePath(storageKey);
      await fs.writeFile(targetPath, buffer);
      return storageKey;
    },

    async readPdf(storageKey) {
      const targetPath = resolveSafePath(storageKey);
      return fs.readFile(targetPath);
    },

    async deletePdf(storageKey) {
      if (!storageKey) return;
      const targetPath = resolveSafePath(storageKey);
      try {
        await fs.unlink(targetPath);
      } catch (err) {
        if (err?.code !== 'ENOENT') {
          throw err;
        }
      }
    }
  };
}

