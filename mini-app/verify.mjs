import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import { execFileSync } from 'node:child_process';

const root = path.resolve(import.meta.dirname);
const html = fs.readFileSync(path.join(root, 'index.html'), 'utf8');
const js = fs.readFileSync(path.join(root, 'app.js'), 'utf8');
const css = fs.readFileSync(path.join(root, 'styles.css'), 'utf8');

// 1. JS syntax check
execFileSync(process.execPath, ['--check', path.join(root, 'app.js')]);

// 2. CSP & zero broken parent-relative asset references
assert.match(html, /Content-Security-Policy/i, 'Missing CSP meta header');
assert.doesNotMatch(html, /\.\.\/assets\//, 'Broken parent-relative ../assets/ path found');

// 3. Every local asset referenced in index.html exists and is non-empty
const srcMatches = [...html.matchAll(/(?:src|href)="(assets\/[^"]+)"/g)].map((m) => m[1]);
assert.ok(srcMatches.length >= 2, 'Expected bundled official assets in index.html');
for (const rel of srcMatches) {
  const full = path.join(root, rel);
  assert.ok(fs.existsSync(full), `Missing bundled asset: ${rel}`);
  assert.ok(fs.statSync(full).size > 0, `Empty bundled asset: ${rel}`);
}

// 4. Security hygiene: no innerHTML, no embedded bot tokens
assert.doesNotMatch(js, /\.innerHTML\s*=/, 'Avoid innerHTML assignments in mini-app/app.js');
assert.doesNotMatch(html + js + css, /\b\d{8,12}:[A-Za-z0-9_-]{30,}\b/, 'Potential bot token detected');

// 5. Accessibility / reduced-motion / low-resource fallback
assert.match(css, /prefers-reduced-motion:\s*reduce/, 'Missing CSS prefers-reduced-motion rule');
assert.match(css, /@supports not/, 'Missing backdrop-filter fallback for older WebViews');
assert.match(css, /\.tab\s*\{[^}]*min-height:\s*48px/, 'Tab touch target should be at least 48px');

console.log(`MINI_APP_VERIFY_PASS (assets=${srcMatches.length})`);
