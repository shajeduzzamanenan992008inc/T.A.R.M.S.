import path from 'node:path';
import { loadConfig } from './config.js';
import { SqliteStore } from './store.js';

const args = process.argv.slice(2);
const command = args[0] || 'backup';
const targetArg = args[1] || '';
const config = loadConfig();

if (command === 'verify') {
  if (!targetArg) {
    console.error('Usage: node src/backupCli.js verify <backup_file_path>');
    process.exit(1);
  }
  const result = SqliteStore.verifyBackupArchive(targetArg);
  console.log(JSON.stringify(result, null, 2));
  process.exit(result.ok ? 0 : 1);
}

const store = new SqliteStore(config.dbFile, { legacyJsonPath: config.dataFile });
try {
  const outPath = targetArg || path.resolve(config.backupDir, `tarms-backup-${Date.now()}.sqlite`);
  const rec = store.createVerifiedBackup(outPath);
  const { backupPath: _backupPath, ...safeRec } = rec;
  console.log(JSON.stringify(safeRec, null, 2));
  process.exit(rec.ok ? 0 : 1);
} finally {
  store.close();
}
