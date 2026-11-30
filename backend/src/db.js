import fs from 'node:fs';
import path from 'node:path';
import { DatabaseSync } from 'node:sqlite';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
export const DEFAULT_MIGRATIONS_DIR = path.resolve(__dirname, '../migrations');

export function openDatabase(dbPath = ':memory:', { migrationsDir = DEFAULT_MIGRATIONS_DIR, now = () => Date.now() } = {}) {
  if (dbPath !== ':memory:') {
    fs.mkdirSync(path.dirname(dbPath), { recursive: true });
  }
  const db = new DatabaseSync(dbPath);
  db.exec('PRAGMA foreign_keys = ON;');
  if (dbPath !== ':memory:') {
    db.exec('PRAGMA journal_mode = WAL;');
    db.exec('PRAGMA synchronous = NORMAL;');
  }
  db.exec('PRAGMA busy_timeout = 5000;');

  const migrationsApplied = runMigrations(db, migrationsDir, now);
  return { db, dbPath, migrationsApplied };
}

export function runMigrations(db, migrationsDir = DEFAULT_MIGRATIONS_DIR, now = () => Date.now()) {
  db.exec(`
    CREATE TABLE IF NOT EXISTS schema_migrations (
      version TEXT PRIMARY KEY,
      name TEXT NOT NULL,
      applied_at_epoch_ms INTEGER NOT NULL
    );
  `);

  const files = fs.readdirSync(migrationsDir)
    .filter((f) => /^\d+_.*\.sql$/i.test(f))
    .sort();

  const appliedRows = db.prepare('SELECT version FROM schema_migrations').all();
  const appliedVersions = new Set(appliedRows.map((r) => r.version));

  for (const file of files) {
    const version = file.split('_')[0];
    if (appliedVersions.has(version)) continue;

    const sql = fs.readFileSync(path.join(migrationsDir, file), 'utf8');
    db.exec('BEGIN IMMEDIATE;');
    try {
      db.exec(sql);
      db.prepare(
        'INSERT INTO schema_migrations (version, name, applied_at_epoch_ms) VALUES (?, ?, ?)',
      ).run(version, file, now());
      db.exec('COMMIT;');
      appliedVersions.add(version);
    } catch (err) {
      try {
        db.exec('ROLLBACK;');
      } catch {
      }
      throw err;
    }
  }

  return db.prepare('SELECT version, name, applied_at_epoch_ms FROM schema_migrations ORDER BY version ASC').all();
}

export function verifyDatabaseReadiness(db) {
  if (!db) {
    return {
      ok: false,
      driver: 'node:sqlite',
      integrity: 'closed',
      migrationsApplied: 0,
    };
  }
  try {
    const integrityRow = db.prepare('PRAGMA integrity_check;').get();
    const integrity = integrityRow ? String(Object.values(integrityRow)[0]) : 'unknown';
    const migrations = db.prepare('SELECT COUNT(*) AS count FROM schema_migrations').get();
    return {
      ok: integrity === 'ok' && Number(migrations?.count || 0) > 0,
      driver: 'node:sqlite',
      integrity,
      migrationsApplied: Number(migrations?.count || 0),
    };
  } catch (err) {
    return {
      ok: false,
      driver: 'node:sqlite',
      integrity: 'error',
      error: err?.message || 'Database readiness probe failed',
      migrationsApplied: 0,
    };
  }
}
