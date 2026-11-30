import path from 'node:path';
import { loadConfig } from './config.js';
import { SqliteStore } from './store.js';

const args = process.argv.slice(2);
const command = args[0] || 'backup';
const targetArg = args[1] || '';
const config = loadConfig();

function resolveConfinedBackupTarget(baseDir, inputArg, defaultFilename) {
  const resolvedBase = path.resolve(baseDir);
  if (!inputArg) {
    return path.resolve(resolvedBase, defaultFilename);
  }
  const cleanName = path.basename(String(inputArg).trim()).replace(/[^A-Za-z0-9._-]/g, '_');
  if (!cleanName || cleanName === '.' || cleanName === '..') {
    throw new Error('INVALID_BACKUP_FILENAME');
  }
  const candidate = path.resolve(resolvedBase, cleanName);
  if (!candidate.startsWith(resolvedBase + path.sep)) {
    throw new Error('BACKUP_PATH_OUTSIDE_ALLOWED_DIR');
  }
  return candidate;
}

if (command === 'verify') {
  if (!targetArg) {
    console.error('Usage: node src/backupCli.js verify <backup_filename>');
    process.exit(1);
  }
  try {
    const resolvedTarget = resolveConfinedBackupTarget(config.backupDir, targetArg, '');
    const result = SqliteStore.verifyBackupArchive(resolvedTarget, { allowedDir: config.backupDir });
    const { backupPath: _backupPath, ...safeResult } = result;
    console.log(JSON.stringify(safeResult, null, 2));
    process.exit(safeResult.ok ? 0 : 1);
  } catch (err) {
    console.log(JSON.stringify({ ok: false, integrityStatus: err?.code || 'INVALID_BACKUP_REQUEST', verifiedTablesCount: 0 }, null, 2));
    process.exit(1);
  }
}

const store = new SqliteStore(config.dbFile, { legacyJsonPath: config.dataFile });
try {
  const resolvedOut = resolveConfinedBackupTarget(
    config.backupDir,
    targetArg,
    `tarms-backup-${Date.now()}.sqlite`,
  );
  const rec = store.createVerifiedBackup(resolvedOut, Date.now(), { allowedDir: config.backupDir });
  const { backupPath: _backupPath, ...safeRec } = rec;
  console.log(JSON.stringify(safeRec, null, 2));
  process.exit(rec.ok ? 0 : 1);
} catch {
  console.log(JSON.stringify({ ok: false, integrityStatus: 'BACKUP_FAILED', verifiedTablesCount: 0 }, null, 2));
  process.exit(1);
} finally {
  store.close();
}
