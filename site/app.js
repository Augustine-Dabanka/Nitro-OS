/* NITRO download center — platform cards, checksums and interactive preview. */
(() => {
  'use strict';

  const $ = (sel, root = document) => root.querySelector(sel);
  const $$ = (sel, root = document) => Array.from(root.querySelectorAll(sel));
  const esc = (s) => String(s ?? '').replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));

  /* ── Icons (inline SVG so the page stays fully offline) ───────────── */
  const ICONS = {
    phone: '<rect x="7" y="2.5" width="10" height="19" rx="3"/><path d="M11 18.5h2"/>',
    tablet: '<rect x="5" y="2.5" width="14" height="19" rx="2.5"/><path d="M11 18.5h2"/>',
    tv: '<rect x="3" y="5" width="18" height="12" rx="2.5"/><path d="M8 21h8M12 17v4"/>',
    sparkle: '<path d="M12 3l1.8 4.7L18.5 9.5l-4.7 1.8L12 16l-1.8-4.7L5.5 9.5l4.7-1.8L12 3z"/><path d="M18.5 15l.8 2.2 2.2.8-2.2.8-.8 2.2-.8-2.2-2.2-.8 2.2-.8.8-2.2z"/>',
    pc: '<rect x="3" y="4" width="18" height="12" rx="2.5"/><path d="M8 20h8M12 16v4"/>',
    linux: '<rect x="3" y="4" width="18" height="16" rx="2.5"/><path d="M7 9l3 3-3 3M12.5 15H17"/>',
    chat: '<path d="M4 5.5h16v10H9l-5 4z"/>',
    camera: '<rect x="3" y="6.5" width="18" height="13" rx="3"/><circle cx="12" cy="13" r="3.5"/><path d="M8.5 6.5l1.3-2.3h4.4l1.3 2.3"/>',
    sun: '<circle cx="12" cy="12" r="4"/><path d="M12 2.5v2.2M12 19.3v2.2M4.2 4.2l1.6 1.6M18.2 18.2l1.6 1.6M2.5 12h2.2M19.3 12h2.2M4.2 19.8l1.6-1.6M18.2 5.8l1.6-1.6"/>',
    globe: '<circle cx="12" cy="12" r="9"/><path d="M3 12h18M12 3c3 3.2 3 14.8 0 18M12 3c-3 3.2-3 14.8 0 18"/>',
    notes: '<path d="M6 3.5h9l3.5 3.5v13.5H6z"/><path d="M9 11h6M9 14.5h6M9 7.5h3"/>',
    music: '<path d="M9 18V6l10-2v12"/><circle cx="6.5" cy="18" r="2.5"/><circle cx="16.5" cy="16" r="2.5"/>',
    settings: '<circle cx="12" cy="12" r="3"/><path d="M12 2.8v2.4M12 18.8v2.4M4.8 4.8l1.7 1.7M17.5 17.5l1.7 1.7M2.8 12h2.4M18.8 12h2.4M4.8 19.2l1.7-1.7M17.5 6.5l1.7-1.7"/>',
    files: '<path d="M3.5 6.5h6l2 2h9v10.5h-17z"/>',
    clock: '<circle cx="12" cy="12" r="9"/><path d="M12 7v5l3.5 2"/>',
    play: '<path d="M8 5.5l11 6.5-11 6.5z"/>',
    star: '<path d="M12 3.5l2.6 5.4 5.9.8-4.3 4.1 1 5.9L12 16.9l-5.2 2.8 1-5.9L3.5 9.7l5.9-.8z"/>',
    bolt: '<path d="M13 2.5L5 13.5h6l-1 8 8-11h-6z"/>',
    moon: '<path d="M20 14.5A8.5 8.5 0 0 1 9.5 4a8.5 8.5 0 1 0 10.5 10.5z"/>',
    wifi: '<path d="M3 9.5a13 13 0 0 1 18 0M6 13a8.5 8.5 0 0 1 12 0M9.2 16.3a4 4 0 0 1 5.6 0"/><circle cx="12" cy="19.3" r=".9"/>',
    bluetooth: '<path d="M7 7.5l10 9-5 4V3.5l5 4-10 9"/>',
    battery: '<rect x="3" y="8" width="16" height="8" rx="2"/><path d="M21 11v2"/><path d="M6 10.5h7v3H6z" fill="currentColor" stroke="none"/>',
    controls: '<path d="M4 7h10M18 7h2M4 17h2M10 17h10M4 12h16"/><circle cx="16" cy="7" r="2"/><circle cx="8" cy="17" r="2"/><circle cx="11" cy="12" r="2"/>',
    apps: '<rect x="4" y="4" width="6.5" height="6.5" rx="1.8"/><rect x="13.5" y="4" width="6.5" height="6.5" rx="1.8"/><rect x="4" y="13.5" width="6.5" height="6.5" rx="1.8"/><rect x="13.5" y="13.5" width="6.5" height="6.5" rx="1.8"/>',
    check: '<path d="M4 12.5l5 5L20 6.5"/>',
  };
  const ico = (name) => `<svg viewBox="0 0 24 24" aria-hidden="true">${ICONS[name] || ICONS.play}</svg>`;

  /* ── Shared helpers ───────────────────────────────────────────────── */
  let toastTimer;
  function toast(msg) {
    const el = $('#toast');
    if (!el) return;
    el.textContent = msg;
    el.classList.add('show');
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => el.classList.remove('show'), 2400);
  }
  function copyText(text, okMsg) {
    const done = () => toast(okMsg || 'Copied to clipboard');
    if (navigator.clipboard && window.isSecureContext) {
      navigator.clipboard.writeText(text).then(done).catch(() => fallbackCopy(text, done));
    } else {
      fallbackCopy(text, done);
    }
  }
  function fallbackCopy(text, done) {
    const ta = document.createElement('textarea');
    ta.value = text;
    ta.setAttribute('readonly', '');
    ta.style.position = 'fixed';
    ta.style.opacity = '0';
    document.body.appendChild(ta);
    ta.select();
    try { document.execCommand('copy'); done(); } catch { toast('Select the hash and copy it manually.'); }
    ta.remove();
  }
  function formatBytes(n) {
    if (!Number.isFinite(n) || n <= 0) return '—';
    if (n < 1024 * 1024) return (n / 1024).toFixed(0) + ' KB';
    return (n / (1024 * 1024)).toFixed(2) + ' MB';
  }

  /* ── Detect this browser ──────────────────────────────────────────── */
  function detectDevice() {
    const ua = navigator.userAgent || '';
    const u = ua.toLowerCase();
    if (/android/.test(u)) {
      const tv = /tv|leanback|aft[a-z0-9]*|bravia|googletv|shield|mibox|chromecast/.test(u);
      return tv
        ? { key: 'tv', label: 'an Android TV / Google TV browser', recommend: 'tvlauncher' }
        : { key: 'phone', label: 'an Android phone or tablet', recommend: 'mobile' };
    }
    if (/iphone|ipad|ipod/.test(u)) return { key: 'ios', label: 'an iPhone or iPad (NITRO does not ship an iOS app)', recommend: null };
    if (/windows/.test(u)) return { key: 'pc', label: 'a Windows PC', recommend: null };
    if (/mac os x|macintosh/.test(u)) return { key: 'pc', label: 'a Mac', recommend: null };
    if (/linux/.test(u)) return { key: 'pc', label: 'a Linux computer', recommend: null };
    return { key: 'unknown', label: 'an unknown device', recommend: null };
  }

  /* ── Data loading ─────────────────────────────────────────────────── */
  async function loadReleases() {
    try {
      const res = await fetch('/api/releases', { cache: 'no-store' });
      if (res.ok) return await res.json();
    } catch { /* static hosting fallback below */ }
    const res = await fetch('releases.json', { cache: 'no-store' });
    if (!res.ok) throw new Error('Could not load releases.json');
    return await res.json();
  }

  /* ── Platform cards ───────────────────────────────────────────────── */
  function hashBox(item) {
    return `<div class="hash-box"><span>SHA-256</span><code title="${esc(item.sha256)}">${esc(item.sha256)}</code><button class="copy-btn" type="button" data-copy-hash="${esc(item.sha256)}">Copy</button></div>`;
  }

  function platformCard(item, recommendedId) {
    const actionable = Boolean(item.available && item.downloadUrl);
    const recommended = recommendedId === item.id;
    const specs = (item.specs || []).map((s) => `<div><dt>${esc(s.label)}</dt><dd>${esc(s.value)}</dd></div>`).join('');
    const steps = item.steps && item.steps.length
      ? `<details class="steps"><summary>How to install</summary><ol>${item.steps.map((s) => `<li>${s}</li>`).join('')}</ol></details>`
      : '';
    const links = item.links && item.links.length
      ? `<div class="card-links">${item.links.map((l) => `<a class="text-link" href="${esc(l.href)}">${esc(l.label)} →</a>`).join('')}</div>`
      : '';
    const pendingReason = item.pendingNote ||
      (item.missingReason
        ? `${esc(item.missingReason)}. Run the site through <code>node site/server.cjs</code> so sizes and SHA-256 are computed from the files on disk.`
        : 'No verified file is published for this item right now.');
    const pending = !actionable
      ? `<div class="pending-note"><span aria-hidden="true">◌</span><span>${pendingReason}</span></div>`
      : '';
    const actions = actionable
      ? `<a class="btn btn-primary" href="${esc(item.downloadUrl)}" download="${esc(item.file)}">${esc(item.ctaLabel || 'Download')} <small>${formatBytes(item.sizeBytes)}</small></a>
         <a class="btn btn-ghost btn-small" href="#verify">Verify hash</a>`
      : `<button class="btn btn-primary" type="button" disabled aria-disabled="true">${esc(item.pendingCta || 'Not available yet')}</button>`;
    const eyebrow = esc(item.eyebrow) + (recommended ? ' · FOR YOUR DEVICE' : '');
    return `<article class="platform-card glass tone-${esc(item.tone)}${recommended ? ' is-recommended' : ''}${actionable ? '' : ' is-pending'}" id="card-${esc(item.id)}">
      <div class="card-top">
        <span class="platform-icon">${ico(item.icon)}</span>
        <div class="card-heading"><p class="card-eyebrow">${eyebrow}</p><h3>${esc(item.title)}</h3></div>
        <span class="badge badge-${esc(item.badgeTone || 'release')}">${esc(item.badge)}</span>
      </div>
      <p class="card-desc">${item.description || ''}</p>
      <dl class="spec-list">${specs}</dl>
      ${actionable ? hashBox(item) : ''}
      <div class="card-actions">${actions}</div>
      ${pending}
      ${steps}
      ${links}
    </article>`;
  }

  function renderCards(data, detected) {
    const grid = $('#platformGrid');
    if (!grid) return;
    grid.innerHTML = data.items.map((item) => platformCard(item, detected.recommend)).join('');

    const table = $('#artifactTable');
    if (table) {
      table.innerHTML = data.items.map((item) => {
        if (item.available && item.file) {
          return `<tr>
            <td>${esc(item.title)}<br><span class="muted" style="font-weight:500">${esc(item.file)}</span></td>
            <td>${formatBytes(item.sizeBytes)}<br><span class="muted">${Number(item.sizeBytes).toLocaleString('en-US')} bytes</span></td>
            <td><code>${esc(item.sha256)}</code></td>
          </tr>`;
        }
        return `<tr>
          <td>${esc(item.title)}<br><span class="muted" style="font-weight:500">${esc(item.file || 'No file published')}</span></td>
          <td class="muted">—</td>
          <td class="muted">${esc(item.pendingCta || 'Not available yet')} — no file or hash is published until a verified build exists.</td>
        </tr>`;
      }).join('');
    }

    const firstAvailable = data.items.find((i) => i.available && i.file);
    const snippet = $('#verifySnippet code');
    if (snippet && firstAvailable) {
      snippet.textContent = `Get-FileHash .\\${firstAvailable.file} -Algorithm SHA256`;
    }

    const navVersion = $('#navVersion');
    if (navVersion) navVersion.textContent = `${data.version} · ${data.codename || 'Glass Remaster'}`;
    const footerMeta = $('#footerMeta');
    if (footerMeta) footerMeta.textContent = `NITRO ${data.version} ${data.codename || ''} · ${data.date || ''} · separate builds per platform`;

    // Hero primary action points straight at the right download when one exists.
    const hero = $('#heroPrimary');
    const rec = data.items.find((i) => i.id === detected.recommend && i.available && i.downloadUrl);
    if (hero && rec) {
      hero.textContent = `Download ${rec.title} (${formatBytes(rec.sizeBytes)})`;
      hero.href = rec.downloadUrl;
      hero.setAttribute('download', rec.file);
    }
  }

  /* ── Preview: interactive glass mock ──────────────────────────────── */
  function buildPreview() {
    const shell = $('#previewShell');
    if (!shell) return;

    const phoneApps = [
      ['Phone', 'phone', 'c-phone'], ['Messages', 'chat', 'c-messages'], ['Camera', 'camera', 'c-camera'], ['Weather', 'sun', 'c-weather'],
      ['Browser', 'globe', 'c-browser'], ['Notes', 'notes', 'c-notes'], ['Music', 'music', 'c-music'], ['Settings', 'settings', 'c-settings'],
    ];
    const dockApps = [['Phone', 'phone', 'c-phone'], ['Messages', 'chat', 'c-messages'], ['Camera', 'camera', 'c-camera'], ['Browser', 'globe', 'c-browser']];

    const tvApps = [
      ['Play Store', 'play', 'linear-gradient(140deg,#8fd0ff,#2b6fe6)'],
      ['YouTube', 'play', 'linear-gradient(140deg,#ff7a7a,#c9132b)'],
      ['Netflix', 'star', 'linear-gradient(140deg,#ff6a6a,#7a0a14)'],
      ['Prime Video', 'play', 'linear-gradient(140deg,#8fb8ff,#1c4bb8)'],
      ['Plex', 'play', 'linear-gradient(140deg,#ffd36b,#d48a13)'],
      ['Spotify', 'music', 'linear-gradient(140deg,#7ff0c8,#128f66)'],
      ['Kodi', 'files', 'linear-gradient(140deg,#b7a6ff,#5b3fd6)'],
      ['Files', 'files', 'linear-gradient(140deg,#c7d2ea,#66738f)'],
    ];
    const tvControls = [
      ['Flashlight', 'bolt', 'No flash', 'linear-gradient(140deg,#ffd36b,#e08a1a)', 'This TV has no flashlight. NITRO tells you instead of pretending.'],
      ['Do Not Disturb', 'moon', 'Off', 'linear-gradient(140deg,#b7a6ff,#5b3fd6)', 'Do Not Disturb opens Android TV notification access on a real device.'],
      ['Wi-Fi', 'wifi', 'Open', 'linear-gradient(140deg,#8fd0ff,#2b6fe6)', 'Opens Android TV Wi-Fi controls. Real system surface, never a fake switch.'],
      ['Bluetooth', 'bluetooth', 'Open', 'linear-gradient(140deg,#8fd0ff,#2b6fe6)', 'Opens Android TV Bluetooth settings.'],
      ['Battery', 'battery', 'Status', 'linear-gradient(140deg,#7ff0c8,#128f66)', 'Opens Android TV battery / power settings when the host offers them.'],
      ['Network', 'globe', 'Open', 'linear-gradient(140deg,#ff9bd0,#b42f86)', 'Opens Android TV network settings.'],
    ];
    const tvDock = [
      ['Apps', 'apps', 'linear-gradient(140deg,#8fe3ff,#5b7cf0)'],
      ['Weather', 'sun', 'linear-gradient(140deg,#ffd36b,#e08a1a)'],
      ['Controls', 'controls', 'linear-gradient(140deg,#8fe3ff,#9a8bff)'],
      ['Browser', 'globe', 'linear-gradient(140deg,#7ff0c8,#128f66)'],
      ['Settings', 'settings', 'linear-gradient(140deg,#c7d2ea,#66738f)'],
    ];

    shell.innerHTML = `
      <div class="preview-top">
        <div class="segmented" role="tablist" aria-label="Preview mode">
          <button class="seg-btn active" type="button" role="tab" aria-selected="true" data-mode="phone">Phone</button>
          <button class="seg-btn" type="button" role="tab" aria-selected="false" data-mode="tv">TV Launcher</button>
          <button class="seg-btn" type="button" role="tab" aria-selected="false" data-mode="tvos">TV OS Preview</button>
        </div>
        <div class="preview-tools">
          <button class="tool-btn" id="pvReplayBtn" type="button" hidden>Replay welcome</button>
          <button class="tool-btn" id="pvThemeBtn" type="button" aria-pressed="false">Theme: Dark</button>
        </div>
      </div>
      <div class="pv-stage" id="pvStage">
        <div class="pv-device pv-phone" data-pane="phone">
          <div class="pv-phone-frame">
            <div class="pv-phone-screen">
              <div class="pv-phone-status"><span>12:48</span><span class="pv-status-icons">●●● ▰</span></div>
              <button class="pv-island" id="pvIsland" type="button" data-state="0" aria-label="Live capsule. Click to change what it shows."><i></i><span id="pvIslandText">24° Partly cloudy</span></button>
              <div class="pv-phone-scroll">
                <div class="pv-phone-clock"><b>12:48</b><span>Sunday, 28 December</span></div>
                <div class="pv-phone-cards">
                  <div class="pv-widget pv-weather"><small>LIVE WEATHER</small><strong>24°</strong><span>Partly cloudy · Lagos</span><em>H 29° · L 22° · Wind 12 km/h</em></div>
                  <div class="pv-widget"><small>NOW PLAYING</small><strong style="font-size:15px;margin-top:6px">Glass Hours</strong><span>NITRO Radio · 2:14</span><div class="pv-wave"><i></i><i></i><i></i><i></i><i></i><i></i></div></div>
                </div>
                <div class="pv-label">APP LIBRARY · 8 APPS</div>
                <div class="pv-phone-grid">
                  ${phoneApps.map(([label, icon, cls]) => `<button class="pv-app" type="button" data-demo="${label}"><span class="pv-app-icon ${cls}">${ico(icon)}</span><span>${label}</span></button>`).join('')}
                </div>
              </div>
              <div class="pv-phone-dock">
                ${dockApps.map(([label, icon, cls]) => `<button class="pv-dock-app ${cls}" type="button" data-demo="${label}" aria-label="${label}">${ico(icon)}</button>`).join('')}
              </div>
              <div class="pv-home-bar"></div>
            </div>
          </div>
        </div>

        <div class="pv-device pv-tv" data-pane="tv" hidden>
          <div class="pv-tv-frame">
            <div class="pv-tv-screen" id="pvTvScreen" tabindex="-1">
              <div class="pv-tv-top">
                <div class="pv-tv-brand"><span class="pv-mono">N</span><div><strong>NITRO</strong><small id="pvTvBadge">TV GLASS LAUNCHER</small></div></div>
                <button class="pv-capsule focusable" type="button" data-action="Live capsule. On a real TV, OK refreshes weather or picks a city."><i></i><b>12:48</b><span>|</span><span>24° Lagos</span></button>
                <button class="pv-chip focusable" type="button" data-action="Weather chip. On a real TV, OK refreshes weather or picks a city."><span class="pv-sun-mini"></span><span><b>24°</b><small>Lagos</small></span></button>
              </div>
              <div class="pv-tv-main">
                <div class="pv-tv-left">
                  <div class="pv-tv-clock">
                    <div class="pv-tv-clock-top"><span>TODAY</span><span>LIVE CLOCK</span></div>
                    <div class="pv-bigtime">12:48<span>06</span></div>
                    <em>Sunday, 28 December</em>
                    <div class="pv-meter"><i></i></div>
                    <label>Share of today elapsed</label>
                  </div>
                  <button class="pv-tv-weather focusable" type="button" data-action="Live weather. On a real TV, OK refreshes Open-Meteo for the city you picked. No location permission is requested.">
                    <small>LIVE WEATHER</small>
                    <div class="wrow"><div><strong>24°</strong><span>Partly cloudy</span><em>H 29° L 22° · Lagos</em></div><span class="pv-sun-mini"></span></div>
                  </button>
                </div>
                <div class="pv-tv-right">
                  <div class="pv-tv-header"><h4>Apps on this TV</h4><span>8 apps | OK opens</span></div>
                  <div class="pv-tv-apps">
                    ${tvApps.map(([label, icon, bg]) => `<button class="pv-tv-app focusable" type="button" data-action="${label}. In the real launcher this opens the installed app through Android."><span class="pv-tv-app-icon" style="background:${bg}">${ico(icon)}</span><span>${label}</span></button>`).join('')}
                  </div>
                  <div class="pv-tv-header small"><span>QUICK CONTROLS</span><em>Real Android actions</em></div>
                  <div class="pv-tv-controls">
                    ${tvControls.map(([label, icon, state, bg, msg]) => `<button class="pv-tv-ctrl focusable" type="button" data-action="${msg}"><span class="pv-ctrl-ico" style="background:${bg}">${ico(icon)}</span><b>${label}</b><small>${state}</small></button>`).join('')}
                  </div>
                </div>
              </div>
              <div class="pv-tv-dock">
                ${tvDock.map(([label, icon, bg]) => `<button class="pv-dock focusable" type="button" data-action="Dock: ${label}. ${label === 'Settings' ? 'Opens NITRO Settings with appearance, TV library and Home-role rows.' : 'On the real launcher this jumps to ' + label + '.'}"><span class="pv-dock-ico" style="background:${bg}">${ico(icon)}</span><span>${label}</span></button>`).join('')}
              </div>
              <div class="pv-tv-welcome" id="pvTvWelcome" hidden>
                <div class="pv-welcome-card">
                  <div class="w-eyebrow">NITRO TV OS EXPERIENCE · PREVIEW</div>
                  <h5>Welcome to your TV shell</h5>
                  <p>NITRO TV OS is an OS-style glass shell that runs as an app on Android TV. It is not a replacement ROM, firmware or kernel - Android TV stays underneath, so your apps, Play Store and remote keep working.</p>
                  <button class="focusable" id="pvWelcomeBtn" type="button" data-action="Welcome dismissed. The real preview stores this in SharedPreferences, so it only appears once.">Start exploring</button>
                </div>
              </div>
            </div>
          </div>
          <div class="pv-dpad" role="group" aria-label="Preview remote D-pad">
            <button type="button" data-dir="up" aria-label="Focus up">▲</button>
            <button type="button" data-dir="left" aria-label="Focus left">◀</button>
            <button type="button" data-ok aria-label="Select focused tile">OK</button>
            <button type="button" data-dir="right" aria-label="Focus right">▶</button>
            <button type="button" data-dir="down" aria-label="Focus down">▼</button>
          </div>
        </div>
        <div class="pv-toast" id="pvToast" role="status" aria-live="polite"></div>
      </div>
      <p class="pv-note" id="pvNote">Click the capsule to change what it shows. Tiles are clickable.</p>
    `;
  }

  function initPreview() {
    const shell = $('#previewShell');
    if (!shell || !$('#pvStage')) return;
    const stage = $('#pvStage');
    const tvScreen = $('#pvTvScreen');
    const welcome = $('#pvTvWelcome');
    const welcomeBtn = $('#pvWelcomeBtn');
    const badge = $('#pvTvBadge');
    const note = $('#pvNote');
    const toastEl = $('#pvToast');
    const replayBtn = $('#pvReplayBtn');
    const themeBtn = $('#pvThemeBtn');
    const island = $('#pvIsland');
    const islandText = $('#pvIslandText');

    const state = { mode: 'phone', light: false, edition: 'tv', welcomeDismissed: false, focused: null };
    const islandMessages = ['24° Partly cloudy', 'Now playing · Glass Hours', 'Charging · 78%'];
    let islandIndex = 0;
    let pvToastTimer;

    const showPvToast = (msg) => {
      toastEl.textContent = msg;
      toastEl.classList.add('show');
      clearTimeout(pvToastTimer);
      pvToastTimer = setTimeout(() => toastEl.classList.remove('show'), 3400);
    };

    const setPvMode = (mode) => {
      state.mode = mode;
      state.edition = mode === 'tvos' ? 'tvos' : 'tv';
      $$('.seg-btn', shell).forEach((b) => {
        const active = b.dataset.mode === mode;
        b.classList.toggle('active', active);
        b.setAttribute('aria-selected', active ? 'true' : 'false');
      });
      const isPhone = mode === 'phone';
      $('.pv-device[data-pane="phone"]', shell).hidden = !isPhone;
      $('.pv-device[data-pane="tv"]', shell).hidden = isPhone;
      replayBtn.hidden = mode !== 'tvos';
      if (isPhone) {
        note.textContent = 'Click the capsule to change what it shows. Tiles are clickable.';
        return;
      }
      badge.textContent = mode === 'tvos' ? 'TV OS SHELL · PREVIEW' : 'TV GLASS LAUNCHER';
      if (mode === 'tvos' && !state.welcomeDismissed) {
        welcome.hidden = false;
        note.textContent = 'This preview shows the one-time TV OS welcome. Click Start exploring (or press OK) to enter the shell.';
        setFocus(welcomeBtn);
      } else if (mode === 'tvos') {
        welcome.hidden = true;
        note.textContent = 'Preview shell active. The real build shows this welcome only once and stays immersive afterwards.';
        setFocus(firstFocusable());
      } else {
        welcome.hidden = true;
        note.textContent = 'Use the D-pad buttons, or click a tile and use your arrow keys and Enter.';
        setFocus(firstFocusable());
      }
    };

    const focusables = () => {
      if (!welcome.hidden) return [welcomeBtn];
      return $$('.focusable', tvScreen).filter((el) => el.offsetParent !== null && !el.closest('[hidden]'));
    };
    const firstFocusable = () => focusables()[0] || null;

    function setFocus(el, moveDomFocus = true) {
      if (!el) return;
      if (state.focused && state.focused !== el) state.focused.classList.remove('focused');
      state.focused = el;
      el.classList.add('focused');
      if (moveDomFocus && document.activeElement !== el) {
        try { el.focus({ preventScroll: true }); } catch { /* older browsers */ }
      }
    }

    function moveFocus(dir) {
      const list = focusables();
      if (!list.length) return;
      const cur = state.focused && list.includes(state.focused) ? state.focused : null;
      if (!cur) { setFocus(list[0]); return; }
      const cr = cur.getBoundingClientRect();
      const cx = cr.left + cr.width / 2;
      const cy = cr.top + cr.height / 2;
      let best = null;
      let bestScore = Infinity;
      for (const el of list) {
        if (el === cur) continue;
        const r = el.getBoundingClientRect();
        const dx = (r.left + r.width / 2) - cx;
        const dy = (r.top + r.height / 2) - cy;
        let primary, secondary;
        if (dir === 'left') { if (dx > -6) continue; primary = -dx; secondary = Math.abs(dy); }
        else if (dir === 'right') { if (dx < 6) continue; primary = dx; secondary = Math.abs(dy); }
        else if (dir === 'up') { if (dy > -6) continue; primary = -dy; secondary = Math.abs(dx); }
        else { if (dy < 6) continue; primary = dy; secondary = Math.abs(dx); }
        const score = primary + secondary * 2.4;
        if (score < bestScore) { bestScore = score; best = el; }
      }
      if (best) setFocus(best);
    }

    function dismissWelcome() {
      state.welcomeDismissed = true;
      welcome.hidden = true;
      note.textContent = 'Preview shell active. The real build shows this welcome only once and stays immersive afterwards.';
      showPvToast('Welcome dismissed — stored once in SharedPreferences on a real TV.');
      const first = firstFocusable();
      if (first) setFocus(first);
    }

    // Segmented control
    $$('.seg-btn', shell).forEach((btn) => btn.addEventListener('click', () => setPvMode(btn.dataset.mode)));

    // Theme toggle
    themeBtn.addEventListener('click', () => {
      state.light = !state.light;
      stage.classList.toggle('light', state.light);
      themeBtn.textContent = state.light ? 'Theme: Light' : 'Theme: Dark';
      themeBtn.setAttribute('aria-pressed', state.light ? 'true' : 'false');
    });

    // Replay TV OS welcome
    replayBtn.addEventListener('click', () => {
      state.welcomeDismissed = false;
      welcome.hidden = false;
      note.textContent = 'This preview shows the one-time TV OS welcome. Click Start exploring (or press OK) to enter the shell.';
      setFocus(welcomeBtn);
    });

    // Phone: island cycling
    const setIsland = (i) => {
      islandIndex = (i + islandMessages.length) % islandMessages.length;
      island.dataset.state = String(islandIndex);
      islandText.textContent = islandMessages[islandIndex];
    };
    island.addEventListener('click', () => setIsland(islandIndex + 1));
    setInterval(() => { if (state.mode === 'phone' && !document.hidden) setIsland(islandIndex + 1); }, 3600);

    // Phone demo tiles
    $$('.pv-app, .pv-dock-app', shell).forEach((btn) => {
      btn.addEventListener('click', () => {
        const name = btn.dataset.demo;
        showPvToast(`${name} · in the phone build this opens the real Android app via the launcher intent.`);
      });
    });

    // TV screen interactions
    tvScreen.addEventListener('click', (e) => {
      const f = e.target.closest('.focusable');
      if (!f) return;
      setFocus(f);
    });
    tvScreen.addEventListener('focusin', (e) => {
      const f = e.target.closest('.focusable');
      if (f && f !== state.focused) setFocus(f, false);
    });
    tvScreen.addEventListener('keydown', (e) => {
      const map = { ArrowUp: 'up', ArrowDown: 'down', ArrowLeft: 'left', ArrowRight: 'right' };
      if (map[e.key]) {
        e.preventDefault();
        moveFocus(map[e.key]);
      } else if (e.key === 'Enter' && document.activeElement === tvScreen) {
        e.preventDefault();
        (state.focused || firstFocusable())?.click();
      }
    });
    // OK / action delegation (click bubbles from buttons)
    tvScreen.addEventListener('click', (e) => {
      const f = e.target.closest('[data-action]');
      if (!f) return;
      if (f === welcomeBtn) { dismissWelcome(); return; }
      showPvToast(f.dataset.action || 'Preview only');
    });

    // D-pad buttons
    $$('.pv-dpad button', shell).forEach((btn) => {
      btn.addEventListener('click', () => {
        if (btn.dataset.dir) { moveFocus(btn.dataset.dir); return; }
        const target = state.focused || firstFocusable();
        if (target) target.click();
      });
    });

    setPvMode('phone');
  }

  /* ── Boot ─────────────────────────────────────────────────────────── */
  async function boot() {
    const detected = detectDevice();
    const detEl = $('#detectedPlatform');
    if (detEl) detEl.textContent = detected.label;

    document.addEventListener('click', (e) => {
      const btn = e.target.closest('[data-copy-hash]');
      if (btn) copyText(btn.dataset.copyHash, 'SHA-256 copied');
    });

    const copySnippet = $('#copySnippet');
    if (copySnippet) {
      copySnippet.addEventListener('click', () => {
        const text = $('#verifySnippet code')?.textContent || '';
        copyText(text, 'PowerShell command copied');
      });
    }

    try {
      const data = await loadReleases();
      renderCards(data, detected);
    } catch (err) {
      const grid = $('#platformGrid');
      if (grid) {
        grid.innerHTML = `<div class="loading-card glass" style="min-height:160px">Could not load the release list. Run this page through <code>node site/server.cjs</code>, or check <code>site/releases.json</code>.</div>`;
      }
    }

    buildPreview();
    initPreview();
  }

  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', boot);
  else boot();
})();
