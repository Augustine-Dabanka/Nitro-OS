import "./style.css";

type Section = "Home" | "Applications" | "Files" | "Calendar" | "Settings" | "Design Studio";
type StudioTab = "Sitemap" | "Wireframes" | "Visual preview";
const sections: Section[] = ["Home", "Applications", "Files", "Calendar", "Settings", "Design Studio"];
const screens = ["Home", "App launcher", "Workspace", "Quick settings", "Notifications", "File manager", "Calendar", "Settings"];
let active: Section = "Home";
let studioTab: StudioTab = "Sitemap";
let selectedScreen = "Home";
let selectedNode = "Home";
let wireframeMode = "Low fidelity";
let mode: "Desktop" | "Focus" = "Desktop";
let search = "";
let startupChoice = "Home workspace";
let restoreSession = true;
let startupPrompt = false;
let windowMode: "Hybrid" | "Freeform" | "Snap assist" = "Hybrid";
let toastTimer: number | undefined;
const icons: Record<Section,string> = {Home:"⌂",Applications:"▦",Files:"▤",Calendar:"▣",Settings:"◉","Design Studio":"⌘"};
const descriptions: Record<Section,string> = {
  Home:"A calm starting point for everything you do.",
  Applications:"Your apps, arranged around the way you work.",
  Files:"A clear home for local files and recent work.",
  Calendar:"Your time, without the noise.",
  Settings:"Shape NITRO around your device and habits.",
  "Design Studio":"Map the experience, test the structure, then inspect the visual direction."
};
function esc(value:string){return value.replace(/[&<>"]/g,c=>({"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;"}[c]!));}
function toast(message:string){let el=document.querySelector<HTMLDivElement>(".toast");if(!el){el=document.createElement("div");el.className="toast";document.body.append(el);}el.textContent=message;if(toastTimer)window.clearTimeout(toastTimer);toastTimer=window.setTimeout(()=>el?.remove(),2600);}
function navButton(item:Section){return `<button class="nav-item ${active===item?"selected":""}" data-section="${item}"><span class="nav-icon">${icons[item]}</span><span>${item}</span></button>`;}
function shell(content:string){const current=active;return `
<div class="shell ${mode==="Focus"?"focus-mode":""}">
 <aside class="rail"><div class="brand"><span class="brand-mark">N</span><span>NITRO</span></div>
 <div class="rail-label">YOUR SPACE</div><nav>${sections.map(navButton).join("")}</nav>
 <div class="rail-bottom"><div class="profile"><div class="avatar">N</div><div><strong>Local profile</strong><small>Personal workspace</small></div><span class="more">···</span></div></div></aside>
 <main class="main"><header class="topbar"><div class="crumb"><span>NITRO</span><i>/</i><strong>${current}</strong></div>
 <div class="top-actions"><label class="search"><span>⌕</span><input id="global-search" placeholder="Search NITRO" value="${esc(search)}"/><kbd>Ctrl K</kbd></label><button class="icon-button" id="quick" title="Quick settings">☷</button><button class="icon-button" id="bell" title="Notifications">◌</button></div></header>
 <section class="content">${content}</section>
 <footer class="taskbar"><button class="task-home" id="task-home">N</button><div class="task-apps">${sections.slice(0,5).map(x=>`<button class="task-app ${active===x?"task-active":""}" data-section="${x}" title="${x}">${icons[x]}</button>`).join("")}</div><div class="task-status"><span class="status-dot"></span> All systems ready <i></i><span id="clock"></span></div></footer>
</main></div>`;}
function home(){return `
<div class="page-heading"><div><div class="eyebrow">NITRO DESKTOP · EXPERIENCE PREVIEW</div><h1>Make room<br/>for what matters.</h1><p>A flexible workspace that feels natural with touch, mouse, keyboard and trackpad.</p></div><div class="heading-meta"><span class="live-dot"></span> Local preview</div></div>
<div class="home-hero"><div class="hero-copy"><div class="eyebrow">A MORE PERSONAL DESKTOP</div><h2>Your work,<br/>in its place.</h2><p>Move between a spacious home, focused applications and flexible windows without losing your flow.</p><button class="primary" data-go="Applications">Explore your apps <span>↗</span></button></div><div class="hero-art"><div class="art-ring ring-a"></div><div class="art-ring ring-b"></div><div class="art-window"><div class="art-window-top"><i></i><i></i><i></i></div><div class="art-window-lines"><b></b><span></span><span></span><span></span></div></div><div class="art-disc">N</div></div></div>
<div class="section-head"><div><h2>Pick up where you left off</h2><p>Your everyday spaces, one step away.</p></div><button class="text-button" data-go="Design Studio">Shape the experience ↗</button></div>
<div class="launch-grid">${["Applications","Files","Calendar","Settings"].map(x=>`<button class="launch-card" data-go="${x}"><span class="launch-icon">${icons[x as Section]}</span><strong>${x}</strong><small>Open workspace <b>↗</b></small></button>`).join("")}</div>
<div class="home-footnote"><span class="info-mark">i</span><div><strong>Design foundation in progress</strong><p>This build focuses on navigation, responsive layout and an interactive design studio. Native app launching, filesystem access and OS-level integrations are not connected yet.</p></div></div>`;}
const sitemap = [
 {name:"Home",desc:"Personal starting point",children:["Pinned apps","Recent work","Widgets & glanceable info"]},
 {name:"Applications",desc:"Find and launch tools",children:["All apps","Categories","Pinned & frequent","Search"]},
 {name:"Workspace",desc:"Freeform windows with optional intelligent snap layouts",children:["Freeform window canvas","Snap assist layouts","Window overview","Keyboard & touch shortcuts","Virtual desktops","Multi-display"]},
 {name:"Quick settings",desc:"Fast device controls",children:["Connectivity","Display & sound","Power","Accessibility"]},
 {name:"Notifications",desc:"Prioritised activity",children:["Priority inbox","Quiet delivery","Action centre"]},
 {name:"File manager",desc:"Browse local content",children:["Locations","Recent","Favourites","Transfers"]},
 {name:"Calendar",desc:"Time and commitments",children:["Agenda","Week","Month","Tasks"]},
 {name:"Settings",desc:"Personalise and maintain",children:["Startup & sign-in","Appearance","Input & touch","Display","Privacy","About NITRO"]}
];
function sitemapView(){return `<div class="studio-head"><div><div class="eyebrow">STRUCTURE · INFORMATION ARCHITECTURE</div><h1>Product sitemap</h1><p>Choose a destination to inspect its child screens. This is the proposed navigation map, not a fixed implementation.</p></div><span class="status-pill">Editable concept</span></div>
<div class="sitemap-layout"><div class="map-root"><div class="map-root-node"><span class="map-symbol">N</span><div><strong>NITRO Desktop</strong><small>Root experience</small></div></div><div class="map-branches">${sitemap.map((node,i)=>`<button class="map-node ${selectedNode===node.name?"node-active":""}" data-node="${node.name}"><span class="node-index">0${i+1}</span><span class="node-copy"><strong>${node.name}</strong><small>${node.desc}</small></span><span class="node-count">${node.children.length}</span><span class="node-arrow">›</span></button>`).join("")}</div></div>
<div class="map-detail"><div class="detail-top"><span class="eyebrow">SELECTED SECTION</span><span class="detail-count">${(sitemap.find(x=>x.name===selectedNode)?.children.length||0)} destinations</span></div><h2>${selectedNode}</h2><p>${sitemap.find(x=>x.name===selectedNode)?.desc}</p><div class="child-list">${(sitemap.find(x=>x.name===selectedNode)?.children||[]).map((x,i)=>`<button class="child-node" data-screen="${x}"><span>0${i+1}</span>${x}<b>↗</b></button>`).join("")}</div><div class="detail-note">Select a destination to open it in the wireframe and visual preview stages.</div><button class="secondary" data-tab="Wireframes">Inspect wireframes <span>↗</span></button></div></div>`;}
function frameFor(screen:string,low:boolean){const items:Record<string,string[]> = {
 "Home":["Welcome / identity","Pinned application grid","Recent work","Contextual glance cards"],
 "App launcher":["Search and filters","Pinned apps","Category navigation","Frequent applications"],
 "Workspace":["Freeform window canvas","Snap assist layouts","Window switcher","Keyboard & touch shortcuts"],
 "Quick settings":["Connectivity controls","Brightness & sound","Power profile","Accessibility shortcuts"],
 "Notifications":["Priority messages","Quiet notifications","Inline actions","Notification history"],
 "File manager":["Locations sidebar","Recent files","File list / grid","Preview and details"],
 "Calendar":["Mini calendar","Agenda timeline","Event details","Create event"],
 "Settings":["Settings categories","Search settings","Preference controls","Device information"]
 };return `<div class="device-frame ${low?"lofi":""}"><div class="frame-top"><span>NITRO</span><span>${screen}</span><span>•••</span></div><div class="frame-body"><div class="frame-side"><b></b><i></i><i></i><i></i><i></i></div><div class="frame-main"><div class="frame-title"><span></span><b></b></div><div class="frame-feature"><div class="feature-copy"><b></b><i></i><i></i><span></span></div><div class="feature-shape"></div></div><div class="frame-cards">${(items[screen]||items.Home).map((x,i)=>`<div class="frame-card"><span>0${i+1}</span><b>${low?"":x}</b><i></i></div>`).join("")}</div><div class="frame-bottom"><span></span><span></span><span></span></div></div></div></div>`;}
function wireframes(){return `<div class="studio-head"><div><div class="eyebrow">LAYOUT · INTERACTION CONCEPTS</div><h1>Wireframe lab</h1><p>Switch screens and inspect structure before visual styling. The preview is responsive and selectable.</p></div><div class="segmented"><button class="${wireframeMode==="Low fidelity"?"active":""}" data-wire="Low fidelity">Low fidelity</button><button class="${wireframeMode==="High fidelity"?"active":""}" data-wire="High fidelity">High fidelity</button></div></div>
<div class="wire-layout"><aside class="screen-list"><span class="eyebrow">SCREENS · 08</span>${screens.map((s,i)=>`<button class="${selectedScreen===s?"screen-active":""}" data-screen-select="${s}"><span>0${i+1}</span>${s}</button>`).join("")}</aside><div class="wire-stage"><div class="stage-toolbar"><span><b>${selectedScreen}</b><small>Desktop · 1440 × 900 concept</small></span><span class="status-pill">${wireframeMode}</span></div>${frameFor(selectedScreen,wireframeMode==="Low fidelity")}<div class="stage-caption"><span>STRUCTURE PREVIEW</span><p>Layout blocks are representative. Exact spacing, component behaviour and touch targets will be refined during visual design.</p></div></div></div>`;}
function workspaceDemo(){return `<section class="workspace-demo"><div class="workspace-demo-head"><div><span class="eyebrow">WINDOW MANAGEMENT · INTERACTIVE CONCEPT</span><h3>One workspace. Your way.</h3><p>Move windows freely, or let Snap Assist arrange them into useful layouts.</p></div><div class="window-mode-switch">${(["Freeform","Snap assist","Hybrid"] as const).map(x=>`<button class="${windowMode===x?"active":""}" data-window-mode="${x}">${x}</button>`).join("")}</div></div><div class="workspace-canvas ${windowMode==="Snap assist"?"snap-view":windowMode==="Freeform"?"free-view":"hybrid-view"}"><div class="canvas-toolbar"><span>WORKSPACE 01</span><span>${windowMode==="Freeform"?"FREE POSITIONING":windowMode==="Snap assist"?"SNAP LAYOUT":"FREEFORM + SNAP ASSIST"}</span></div><div class="window-card window-browser"><div class="window-chrome"><span>◉  Browser</span><span>—　□　×</span></div><div class="window-content"><b>Research & explore</b><i></i><i></i><i></i><div class="window-mini-row"><span></span><span></span><span></span></div></div></div><div class="window-card window-notes"><div class="window-chrome"><span>◉  Notes</span><span>—　□　×</span></div><div class="window-content"><b>Project notes</b><i></i><i></i><i></i></div></div><div class="window-card window-files"><div class="window-chrome"><span>◉  Files</span><span>—　□　×</span></div><div class="window-content"><b>Recent files</b><div class="file-lines"><span></span><span></span><span></span></div></div></div><div class="snap-hint">${windowMode==="Freeform"?"Windows stay where you place them.":windowMode==="Snap assist"?"Choose a zone to arrange the active window.":"Snap suggestions appear when useful. You stay in control."}</div></div><div class="workspace-demo-foot"><span><b>Touch:</b> drag title bars · resize from edges</span><span><b>Keyboard:</b> Win + arrow for snap suggestions</span></div></section>`;}
function visualPreview(){return `<div class="studio-head"><div><div class="eyebrow">VISUAL DIRECTION · TITANIUM FROST</div><h1>See the experience.</h1><p>Proposed high-fidelity direction using the custom graphite, titanium and porcelain palette.</p></div><span class="status-pill">Concept · not final</span></div>
<div class="visual-controls"><span>Preview screen</span>${screens.map(s=>`<button class="${selectedScreen===s?"active":""}" data-screen-select="${s}">${s}</button>`).join("")}</div>
<div class="visual-device"><div class="visual-sidebar"><div class="visual-brand"><span>N</span>NITRO</div><div class="visual-side-label">WORKSPACE</div>${["Home","Applications","Files","Calendar","Settings"].map((s,i)=>`<div class="visual-side-item ${(selectedScreen==="Home"&&s==="Home")?"on":""}"><i>${["⌂","▦","▤","▣","◉"][i]}</i>${s}</div>`).join("")}<div class="visual-user"><span>N</span><div>Local profile<small>Personal workspace</small></div></div></div><div class="visual-screen"><div class="visual-top"><span>Workspace / ${selectedScreen}</span><span>⌕　☷　◌</span></div><div class="visual-inner"><div class="eyebrow">NITRO DESKTOP</div><h2>${selectedScreen==="Home"?"Make room for what matters.":selectedScreen}</h2><p>A considered space that adapts to your work and your device.</p><div class="visual-feature"><div><small>YOUR SPACE, IN BALANCE</small><h3>Clarity in<br/>every detail.</h3><p>Spacious by default. Flexible when you need it.</p></div><div class="visual-emblem">N</div></div><div class="visual-tiles"><div><span>01</span><b>Focused</b><small>Less noise, more flow</small></div><div><span>02</span><b>Adaptive</b><small>Touch and desktop ready</small></div><div><span>03</span><b>Personal</b><small>Your space, your rules</small></div></div></div><div class="visual-dock"><span>N</span><i>⌂</i><i>▦</i><i>▤</i><i>▣</i><small>23:41</small></div></div></div>${selectedScreen==="Workspace"?workspaceDemo():""}<div class="palette-row">${[["Titanium","#AEB6BE"],["Porcelain","#F0F0EC"],["Steel","#68737D"],["Graphite","#343A40"],["Obsidian","#15191E"],["Muted copper","#A77C62"]].map(([n,c])=>`<div><span style="background:${c}"></span><small>${n}</small><code>${c}</code></div>`).join("")}</div><p class="concept-note">Titanium Frost is a working palette proposal. Copper is an occasional accent only; the interface remains predominantly neutral. Final palette approval is still yours.</p>`;}
function studio(){return `<div class="studio-tabs">${(["Sitemap","Wireframes","Visual preview"] as StudioTab[]).map(t=>`<button class="${studioTab===t?"tab-active":""}" data-tab="${t}">${t}</button>`).join("")}</div>${studioTab==="Sitemap"?sitemapView():studioTab==="Wireframes"?wireframes():visualPreview()}`;}
function settings(){return `
<div class="studio-head"><div><div class="eyebrow">PERSONALISATION · STARTUP</div><h1>Choose how NITRO begins.</h1><p>Your computer should open into the kind of workspace that suits the moment. You can change this whenever you like.</p></div><span class="status-pill">Customisable startup</span></div>
<div class="settings-layout"><section class="settings-card"><div class="settings-card-head"><div><span class="eyebrow">STARTUP EXPERIENCE</span><h2>When you sign in</h2><p>Choose the first screen NITRO should show.</p></div><span class="settings-symbol">◉</span></div>
<div class="startup-options">
${[["Home workspace","A clean home with pinned apps and recent work.","⌂"],["Restore last session","Reopen your previous workspace and active windows.","↶"],["Ask me each time","Choose your starting point at every sign-in.","◇"]].map(([name,desc,icon])=>`<button class="startup-option ${startupChoice===name?"option-selected":""}" data-startup="${name}"><span class="option-icon">${icon}</span><span class="option-copy"><strong>${name}</strong><small>${desc}</small></span><span class="option-radio">${startupChoice===name?"●":"○"}</span></button>`).join("")}
</div>
<div class="settings-divider"></div>
<div class="setting-row"><div><strong>Restore app windows</strong><small>Bring back supported applications after sign-in.</small></div><button class="toggle ${restoreSession?"toggle-on":""}" id="restore-toggle" aria-pressed="${restoreSession}"><span></span></button></div>
<div class="setting-row"><div><strong>Show startup chooser</strong><small>Display a short choice screen before opening your workspace.</small></div><button class="toggle ${startupPrompt?"toggle-on":""}" id="prompt-toggle" aria-pressed="${startupPrompt}"><span></span></button></div>
<div class="settings-save"><span class="save-indicator">● Preview settings</span><button class="secondary" id="reset-startup">Reset choices</button></div>
</section>
<aside class="startup-preview"><span class="eyebrow">STARTUP PREVIEW</span><div class="preview-screen"><div class="preview-top"><span>N</span><small>NITRO DESKTOP</small></div><div class="preview-center"><div class="preview-orb">N</div><strong>${startupChoice==="Ask me each time"?"Where would you like to begin?":startupChoice==="Restore last session"?"Welcome back.":"Your space is ready."}</strong><small>${startupChoice==="Ask me each time"?"Choose your starting workspace.":startupChoice==="Restore last session"?"Your previous workspace will be restored.":"A fresh workspace, ready when you are."}</small><div class="preview-choice">${startupChoice}</div></div><div class="preview-bottom">PERSONALISED STARTUP</div></div><p>These controls currently demonstrate the intended experience. Persistent preferences and actual session restoration require native desktop integration.</p></aside></div>`;}
function generic(){return `<div class="page-heading"><div><div class="eyebrow">NITRO DESKTOP</div><h1>${active}</h1><p>${descriptions[active]}</p></div></div><div class="generic-panel"><div class="generic-icon">${icons[active]}</div><h2>${active} is taking shape.</h2><p>This destination is mapped in the product structure. Its detailed interactions and native integrations will be implemented after the experience is approved.</p><button class="secondary" data-go="Design Studio">Open Design Studio <span>↗</span></button></div>`;}
function render(){const content=active==="Home"?home():active==="Design Studio"?studio():active==="Settings"?settings():generic();document.querySelector<HTMLDivElement>("#app")!.innerHTML=shell(content);
 const root=document.querySelector("#app")!;
 root.querySelectorAll<HTMLElement>("[data-section]").forEach(b=>b.addEventListener("click",()=>{active=b.dataset.section as Section;render();}));
 root.querySelectorAll<HTMLElement>("[data-go]").forEach(b=>b.addEventListener("click",()=>{active=b.dataset.go as Section;render();}));
 root.querySelectorAll<HTMLElement>("[data-tab]").forEach(b=>b.addEventListener("click",()=>{studioTab=b.dataset.tab as StudioTab;active="Design Studio";render();}));
 root.querySelectorAll<HTMLElement>("[data-node]").forEach(b=>b.addEventListener("click",()=>{selectedNode=b.dataset.node!;render();}));
 root.querySelectorAll<HTMLElement>("[data-screen]").forEach(b=>b.addEventListener("click",()=>{selectedScreen=b.dataset.screen!;studioTab="Wireframes";render();}));
 root.querySelectorAll<HTMLElement>("[data-screen-select]").forEach(b=>b.addEventListener("click",()=>{selectedScreen=b.dataset.screenSelect!;render();}));
 root.querySelectorAll<HTMLElement>("[data-wire]").forEach(b=>b.addEventListener("click",()=>{wireframeMode=b.dataset.wire!;render();}));
 root.querySelectorAll<HTMLElement>("[data-window-mode]").forEach(b=>b.addEventListener("click",()=>{windowMode=b.dataset.windowMode as typeof windowMode;render();}));
 root.querySelector<HTMLButtonElement>("#task-home")?.addEventListener("click",()=>{active="Home";render();});
 root.querySelectorAll<HTMLElement>("[data-startup]").forEach(b=>b.addEventListener("click",()=>{startupChoice=b.dataset.startup!;render();}));
 root.querySelector<HTMLButtonElement>("#restore-toggle")?.addEventListener("click",()=>{restoreSession=!restoreSession;render();});
 root.querySelector<HTMLButtonElement>("#prompt-toggle")?.addEventListener("click",()=>{startupPrompt=!startupPrompt;render();});
 root.querySelector<HTMLButtonElement>("#reset-startup")?.addEventListener("click",()=>{startupChoice="Home workspace";restoreSession=true;startupPrompt=false;render();toast("Startup preview reset.");});
 root.querySelector<HTMLButtonElement>("#quick")?.addEventListener("click",()=>toast("Quick settings panel is mapped; device controls are not connected yet."));
 root.querySelector<HTMLButtonElement>("#bell")?.addEventListener("click",()=>toast("You're all caught up."));
 const input=root.querySelector<HTMLInputElement>("#global-search");input?.addEventListener("input",()=>search=input.value);
 input?.addEventListener("keydown",e=>{if(e.key==="Enter"){const hit=sections.find(s=>s.toLowerCase().includes(search.toLowerCase()));if(hit){active=hit;render();}else toast("No matching destination.");}});
 updateClock();
}
function updateClock(){const el=document.querySelector("#clock");if(el)el.textContent=new Intl.DateTimeFormat(undefined,{hour:"2-digit",minute:"2-digit"}).format(new Date());}
render();window.setInterval(updateClock,30000);
