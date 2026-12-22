import assert from 'node:assert/strict';
import crypto from 'node:crypto';
import fs from 'node:fs';
import path from 'node:path';
import { execFileSync } from 'node:child_process';

const root = path.resolve(import.meta.dirname);
const repoRoot = path.resolve(root, '..');
const html = fs.readFileSync(path.join(root, 'index.html'), 'utf8');
const js = fs.readFileSync(path.join(root, 'app.js'), 'utf8');
const css = fs.readFileSync(path.join(root, 'styles.css'), 'utf8');

function sha256(filePath) {
  return crypto.createHash('sha256').update(fs.readFileSync(filePath)).digest('hex');
}

const EXPECTED_LOGO_SHA256 = 'f58c1719791c1012f3d14b792e31cc98237cce2315c299e72c2fd23662d6d70a';
const EXPECTED_WELCOME_SHA256 = '7be911fa84ae393446b48ad8f6a308452946c560e4c2d7560f2ad6a1bba006a3';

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

// 4. Byte-for-byte original asset SHA-256 preservation checks
const origLogo = path.join(repoRoot, 'assets', 'logo.png');
const origWelcome = path.join(repoRoot, 'assets', 'tarms-welcome.png');
const miniLogo = path.join(root, 'assets', 'logo.png');
const miniWelcome = path.join(root, 'assets', 'tarms-welcome.png');
assert.equal(sha256(origLogo), EXPECTED_LOGO_SHA256, 'Original assets/logo.png SHA-256 changed!');
assert.equal(sha256(miniLogo), EXPECTED_LOGO_SHA256, 'mini-app/assets/logo.png differs from original logo!');
assert.equal(sha256(origWelcome), EXPECTED_WELCOME_SHA256, 'Original assets/tarms-welcome.png SHA-256 changed!');
assert.equal(sha256(miniWelcome), EXPECTED_WELCOME_SHA256, 'mini-app/assets/tarms-welcome.png differs from original welcome!');

// 5. Security hygiene: no innerHTML, no embedded bot tokens
assert.doesNotMatch(js, /\.innerHTML\s*=/, 'Avoid innerHTML assignments in mini-app/app.js');
assert.doesNotMatch(html + js + css, /\b\d{8,12}:[A-Za-z0-9_-]{30,}\b/, 'Potential bot token detected');

// 6. Accessibility / branding / reduced-motion / low-resource fallback
assert.match(html, /T\.A\.R\.M\.S\./, 'Missing official T.A.R.M.S. title');
assert.match(html, /Shajeduzzaman Enan/, 'Missing founder credit');
assert.match(html, /id="runtime-alert"/, 'Missing runtime offline/error alert element');
assert.match(css, /prefers-reduced-motion:\s*reduce/, 'Missing CSS prefers-reduced-motion rule');
assert.match(css, /@supports not/, 'Missing backdrop-filter fallback for older WebViews');
assert.match(css, /\.tab\s*\{[^}]*min-height:\s*48px/, 'Tab touch target should be at least 48px');

console.log(`MINI_APP_VERIFY_PASS (assets=${srcMatches.length}, originals_sha256=VERIFIED)`);
