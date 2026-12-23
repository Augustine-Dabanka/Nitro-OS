import "./style.css";

const app = document.querySelector<HTMLDivElement>("#app")!;
const apps = [
  { id: "overview", name: "Overview", icon: "◫", desc: "Your workspace at a glance" },
  { id: "files", name: "Files", icon: "▤", desc: "A place for your work" },
  { id: "calendar", name: "Calendar", icon: "▦", desc: "Keep your time in view" },
  { id: "settings", name: "Settings", icon: "⚙", desc: "Make NITRO yours" }
];
let active = "overview";
let mode: "desktop" | "focus" = "desktop";
let search = "";
const icon = (name: string) => name;
function render() {
  const current = apps.find(x => x.id === active)!;
  app.innerHTML = `
    <div class="shell ${mode === "focus" ? "focus-mode" : ""}">
      <aside class="rail">
        <div class="brand"><span class="brand-mark">N</span><span>NITRO</span></div>
        <div class="rail-label">WORKSPACE</div>
        <nav>${apps.map(x => `<button class="nav-item ${active === x.id ? "selected" : ""}" data-app="${x.id}"><span class="nav-icon">${icon(x.icon)}</span><span>${x.name}</span></button>`).join("")}</nav>
        <div class="rail-bottom"><div class="profile"><div class="avatar">N</div><div><strong>Local profile</strong><small>Not signed in</small></div><span class="more">···</span></div></div>
      </aside>
      <main class="main">
        <header class="topbar">
          <div class="crumb"><span>Workspace</span><i>/</i><strong>${current.name}</strong></div>
          <div class="top-actions">
            <label class="search"><span>⌕</span><input id="search" placeholder="Search NITRO" value="${search.replaceAll('"',"&quot;")}" /><kbd>⌘ K</kbd></label>
            <button class="icon-button" id="mode" title="Switch workspace mode">${mode === "desktop" ? "⛶" : "▣"}</button>
            <button class="icon-button" id="notifications" title="Notifications">♧</button>
          </div>
        </header>
        <section class="content">
          <div class="welcome-row"><div><div class="eyebrow">NITRO DESKTOP · PREVIEW BUILD</div><h1>${current.name}</h1><p>${current.desc}</p></div><div class="date-chip"><span class="live-dot"></span> Local workspace</div></div>
          ${active === "overview" ? overview() : panel(current)}
        </section>
        <footer class="taskbar">
          <button class="task-home" id="home" title="Home">N</button>
          <div class="task-apps">${apps.map(x => `<button class="task-app ${active===x.id?"task-active":""}" data-app="${x.id}" title="${x.name}">${x.icon}</button>`).join("")}</div>
          <div class="task-status"><span>●</span> Ready <i></i><span id="clock"></span></div>
        </footer>
      </main>
    </div>`;
  app.querySelectorAll<HTMLButtonElement>("[data-app]").forEach(b => b.addEventListener("click", () => { active = b.dataset.app!; render(); }));
  app.querySelector<HTMLButtonElement>("#home")!.addEventListener("click", () => { active = "overview"; render(); });
  app.querySelector<HTMLButtonElement>("#mode")!.addEventListener("click", () => { mode = mode === "desktop" ? "focus" : "desktop"; render(); });
  app.querySelector<HTMLButtonElement>("#notifications")!.addEventListener("click", () => toast("You're all caught up."));
  const input = app.querySelector<HTMLInputElement>("#search")!;
  input.addEventListener("input", () => { search = input.value; });
  input.addEventListener("keydown", e => { if (e.key === "Enter" && search.trim()) { const match = apps.find(x => x.name.toLowerCase().includes(search.toLowerCase())); if (match) { active = match.id; render(); } else toast("No matching workspace item."); } });
  app.querySelectorAll<HTMLButtonElement>("[data-action]").forEach(b => b.addEventListener("click", () => toast(b.dataset.action + " is part of a future integration.")));
  updateClock();
}
function overview() {
  return `<div class="hero-card"><div><div class="eyebrow muted">A CALMER WAY TO WORK</div><h2>Your space.<br/>Your pace.</h2><p>NITRO brings your tools into one considered workspace.</p><button class="primary" data-action="Continue setup">Continue setup <span>↗</span></button></div><div class="hero-orbit"><div class="orbit orbit-one"></div><div class="orbit orbit-two"></div><div class="orbit-core">N</div></div></div>
  <div class="section-head"><div><h2>Workspace</h2><p>Jump back into a space</p></div><button class="quiet" data-action="Customise workspace">Customise ↗</button></div>
  <div class="app-grid">${apps.slice(1).map(x => `<button class="app-card" data-app="${x.id}"><span class="app-symbol">${x.icon}</span><strong>${x.name}</strong><small>Open workspace <b>↗</b></small></button>`).join("")}</div>
  <div class="notice"><span class="notice-mark">i</span><div><strong>Early desktop foundation</strong><p>Navigation and workspace switching are interactive. File access, notifications, account sync and system integrations are not connected in this preview.</p></div></div>`;
}
function panel(item: {name:string;desc:string}) {
  return `<div class="empty-panel"><div class="empty-symbol">${item.icon}</div><h2>${item.name} workspace</h2><p>This space is being built. The desktop shell is ready for the next integration stage.</p><button class="secondary" data-action="${item.name} integration">Explore ${item.name.toLowerCase()} <span>↗</span></button></div>`;
}
function toast(message: string) {
  const old = document.querySelector(".toast"); old?.remove();
  const el = document.createElement("div"); el.className = "toast"; el.textContent = message; document.body.append(el); setTimeout(() => el.remove(), 2600);
}
function updateClock() {
  const el = document.querySelector("#clock"); if (el) el.textContent = new Intl.DateTimeFormat(undefined,{hour:"2-digit",minute:"2-digit"}).format(new Date());
}
render(); setInterval(updateClock, 30000);
