#!/usr/bin/env node
'use strict';

/**
 * NITRO download center — zero-dependency local server.
 *
 *   node site/server.cjs
 *
 * Serves site/ (landing page, guides, interactive preview) and streams the real
 * artifacts listed in site/releases.json from the deliverables folder. Sizes and
 * SHA-256 values are computed from the files on disk every time the API is asked,
 * so the page can never show a hash for a file that is not there.
 *
 * Environment overrides:
 *   NITRO_ARTIFACTS  folder containing the built APK/PC files (default ../deliverables)
 *   NITRO_DOCS       folder containing the markdown guides (default ../docs)
 *   PORT             default 8791
 *   HOST             default 127.0.0.1
 */

const http = require('http');
const fs = require('fs');
const path = require('path');
const crypto = require('crypto');

const SITE_DIR = __dirname;
const REPO_DIR = path.resolve(__dirname, '..');
const ARTIFACTS_DIR = path.resolve(process.env.NITRO_ARTIFACTS || path.join(REPO_DIR, '..', 'deliverables'));
const DOCS_DIR = path.resolve(process.env.NITRO_DOCS || path.join(REPO_DIR, 'docs'));
const PORT = Number(process.env.PORT || 8791);
const HOST = process.env.HOST || '127.0.0.1';

const MIME = {
  '.html': 'text/html; charset=utf-8',
  '.css': 'text/css; charset=utf-8',
  '.js': 'text/javascript; charset=utf-8',
  '.json': 'application/json; charset=utf-8',
  '.md': 'text/markdown; charset=utf-8',
  '.svg': 'image/svg+xml',
  '.png': 'image/png',
  '.ico': 'image/x-icon',
  '.apk': 'application/vnd.android.package-archive',
  '.msi': 'application/x-msi',
  '.exe': 'application/vnd.microsoft.portable-executable',
  '.dmg': 'application/x-apple-diskimage',
  '.AppImage': 'application/octet-stream',
  '.zip': 'application/zip',
};

const hashCache = new Map(); // absolute path -> { mtimeMs, size, sha256 }

function sha256Of(file) {
  const st = fs.statSync(file);
  const cached = hashCache.get(file);
  if (cached && cached.mtimeMs === st.mtimeMs && cached.size === st.size) return cached.sha256;
  const hash = crypto.createHash('sha256');
  const fd = fs.openSync(file, 'r');
  try {
    const buf = Buffer.allocUnsafe(1024 * 1024);
    let read;
    while ((read = fs.readSync(fd, buf, 0, buf.length, null)) > 0) hash.update(buf.subarray(0, read));
  } finally {
    fs.closeSync(fd);
  }
  const sha256 = hash.digest('hex').toUpperCase();
  hashCache.set(file, { mtimeMs: st.mtimeMs, size: st.size, sha256 });
  return sha256;
}

function readReleaseManifest() {
  return JSON.parse(fs.readFileSync(path.join(SITE_DIR, 'releases.json'), 'utf8'));
}

/** Merge the release manifest with what actually exists on disk right now. */
function enrichedReleases() {
  const manifest = readReleaseManifest();
  const items = (manifest.items || []).map((item) => {
    const out = { ...item };
    let filePath = null;
    if (item.file) {
      const candidate = path.join(ARTIFACTS_DIR, path.basename(item.file));
      if (fs.existsSync(candidate) && fs.statSync(candidate).isFile()) filePath = candidate;
    }
    if (filePath) {
      const st = fs.statSync(filePath);
      out.available = true;
      out.sizeBytes = st.size;
      out.sha256 = sha256Of(filePath);
      out.downloadUrl = `/download/${item.id}`;
      out.missingReason = null;
    } else {
      out.available = false;
      out.sizeBytes = 0;
      out.sha256 = '';
      out.downloadUrl = null;
      out.missingReason = item.file ? `Expected ${item.file} in ${ARTIFACTS_DIR}` : 'No file published for this platform yet.';
    }
    return out;
  });
  return { ...manifest, items, artifactsDir: ARTIFACTS_DIR };
}

function sendJSON(res, status, data) {
  const body = JSON.stringify(data, null, 2);
  res.writeHead(status, {
    'Content-Type': 'application/json; charset=utf-8',
    'Cache-Control': 'no-store',
    'Content-Length': Buffer.byteLength(body),
    'X-Content-Type-Options': 'nosniff',
  });
  res.end(body);
}

function sendFile(res, filePath, req, extraHeaders = {}) {
  let st;
  try { st = fs.statSync(filePath); } catch { return false; }
  if (!st.isFile()) return false;
  const type = MIME[path.extname(filePath).toLowerCase()] || 'application/octet-stream';
  res.writeHead(200, {
    'Content-Type': type,
    'Content-Length': st.size,
    'Cache-Control': 'no-store',
    'X-Content-Type-Options': 'nosniff',
    ...extraHeaders,
  });
  if (req.method === 'HEAD') { res.end(); return true; }
  fs.createReadStream(filePath).pipe(res);
  return true;
}

function serveDownload(req, res, idOrName) {
  let releases;
  try { releases = readReleaseManifest(); } catch (err) { res.writeHead(500); return res.end('releases.json is invalid: ' + err.message); }
  const item = (releases.items || []).find((i) =>
    i.id === idOrName || (i.file && path.basename(i.file) === path.basename(idOrName)));
  if (!item || !item.file) { res.writeHead(404, { 'Content-Type': 'text/plain; charset=utf-8' }); return res.end('No downloadable artifact with that name.'); }
  const filePath = path.join(ARTIFACTS_DIR, path.basename(item.file));
  if (!fs.existsSync(filePath)) {
    res.writeHead(404, { 'Content-Type': 'text/plain; charset=utf-8' });
    return res.end(`${item.file} is not available in the artifacts folder yet.`);
  }
  const asciiName = path.basename(item.file).replace(/[^\x20-\x7e]/g, '_');
  const encoded = encodeURIComponent(path.basename(item.file));
  const headers = {
    'Content-Disposition': `attachment; filename="${asciiName}"; filename*=UTF-8''${encoded}`,
    'Accept-Ranges': 'none',
  };
  if (!sendFile(res, filePath, req, headers)) { res.writeHead(404); res.end('Artifact missing'); }
}

function serveStatic(req, res, urlPath) {
  const rel = urlPath === '/' ? 'index.html' : urlPath.replace(/^\/+/, '');
  const filePath = path.resolve(SITE_DIR, rel);
  // Never serve anything outside the site directory, and never serve server.cjs itself.
  if (!filePath.startsWith(SITE_DIR + path.sep) || path.basename(filePath) === 'server.cjs') {
    res.writeHead(404); return res.end('Not found');
  }
  if (!sendFile(res, filePath, req)) { res.writeHead(404, { 'Content-Type': 'text/plain; charset=utf-8' }); res.end('Not found'); }
}

function serveDoc(req, res, name) {
  const base = path.basename(name);
  if (!/^[A-Za-z0-9._-]+\.md$/.test(base)) { res.writeHead(400, { 'Content-Type': 'text/plain' }); return res.end('Invalid document name.'); }
  const filePath = path.join(DOCS_DIR, base);
  if (!fs.existsSync(filePath)) { res.writeHead(404, { 'Content-Type': 'text/plain; charset=utf-8' }); return res.end(`${base} has not been written yet.`); }
  if (!sendFile(res, filePath, req)) { res.writeHead(404); res.end('Not found'); }
}

const server = http.createServer((req, res) => {
  const url = new URL(req.url || '/', `http://${req.headers.host || '127.0.0.1'}`);
  const pathname = decodeURIComponent(url.pathname);
  const method = req.method || 'GET';

  if (method !== 'GET' && method !== 'HEAD') {
    res.writeHead(405, { Allow: 'GET, HEAD' });
    return res.end('Method not allowed');
  }
  if (pathname === '/health') { res.writeHead(200, { 'Content-Type': 'text/plain' }); return res.end('ok'); }
  if (pathname === '/api/releases') {
    try { return sendJSON(res, 200, enrichedReleases()); }
    catch (err) { return sendJSON(res, 500, { error: err.message }); }
  }
  if (pathname.startsWith('/download/')) return serveDownload(req, res, pathname.slice('/download/'.length));
  if (pathname.startsWith('/downloads/')) return serveDownload(req, res, pathname.slice('/downloads/'.length));
  if (pathname.startsWith('/docs/')) return serveDoc(req, res, pathname.slice('/docs/'.length));
  if (pathname === '/favicon.ico') { res.writeHead(204); return res.end(); }
  if (pathname === '/guides') { res.writeHead(302, { Location: '/guide.html' }); return res.end(); }
  return serveStatic(req, res, pathname);
});

server.listen(PORT, HOST, () => {
  console.log(`NITRO download center on http://${HOST}:${PORT}`);
  console.log(`  site:      ${SITE_DIR}`);
  console.log(`  artifacts: ${ARTIFACTS_DIR}`);
  console.log(`  docs:      ${DOCS_DIR}`);
  try {
    const r = enrichedReleases();
    for (const item of r.items) {
      console.log(`  - ${item.id.padEnd(10)} ${item.available ? `${item.file} (${item.sizeBytes} bytes)` : 'not available - ' + (item.missingReason || 'pending')}`);
    }
  } catch (err) { console.warn('  releases.json not readable yet:', err.message); }
});
