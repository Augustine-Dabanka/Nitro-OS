import "./style.css";
import {
  errorMessage,
  host,
  isTauriHost,
  PREVIEW_HOST_NOTICE,
} from "./bridge";
import {
  ACCENT_IDS,
  MAX_PINNED,
  THEME_IDS,
  WALLPAPER_IDS,
  baseName,
  cityDisplayName,
  defaultSettings,
  formatClock,
  greeting,
  indexApps,
  normalizeSettings,
  recordRecent,
  resolveTheme,
  togglePinned,
  type AccentId,
  type CategoryId,
  type DesktopSettings,
  type ThemeMode,
  type WallpaperId,
  type WeatherCity,
} from "./domain";
import { sceneDataUri } from "./scenes";
import {
  SAMPLE_APPS,
  initialState,
  type AppView,
  type Overlay,
  type SettingsTab,
  type ToastTone,
  type ViewState,
} from "./state";
import { fetchForecast, searchCities } from "./weather";
import { bootHtml, overlayHtml, shellHtml, toastsHtml } from "./ui/chrome";
import { homeView } from "./ui/home";
import { libraryView } from "./ui/library";
import { ONBOARDING_STEPS, onboardingView } from "./ui/onboarding";
import { settingsView } from "./ui/settings";
import { workspaceView } from "./ui/workspace";

// ---------------------------------------------------------------------------
// Constants & element refs
// ---------------------------------------------------------------------------

const PREVIEW_STORAGE_KEY = "nitro-pc-preview-settings-v1";
const rootElement = document.getElementById("app");
if (!rootElement) throw new Error("NITRO PC couldn't find its root element.");
const root: HTMLElement = rootElement;

const state: ViewState = initialState(isTauriHost());
const darkQuery = window.matchMedia("(prefers-color-scheme: dark)");

const VIEWS: readonly AppView[] = ["home", "library", "workspace", "settings"];
const SETTINGS_TABS: readonly SettingsTab[] = ["appearance", "home", "apps", "weather", "system"];
const CATEGORIES: readonly CategoryId[] = ["all", "frequent", "social", "games", "media", "work", "tools", "other"];
const BOOLEAN_KEYS = [
  "reduceTransparency",
  "clock24h",
  "homeClock",
  "homeWeather",
  "homeControls",
  "homeDock",
] as const;
type BooleanKey = (typeof BOOLEAN_KEYS)[number];

function isOneOf<T extends string>(list: readonly T[], value: string | undefined): value is T {
  return value !== undefined && (list as readonly string[]).includes(value);
}

// ---------------------------------------------------------------------------
// Toasts
// ---------------------------------------------------------------------------

let toastSeq = 1;
const toastTimers = new Map<number, number>();

function syncToasts(): void {
  const existing = root.querySelector(".toast-stack");
  if (existing) {
    existing.outerHTML = toastsHtml(state);
  } else {
    root.insertAdjacentHTML("beforeend", toastsHtml(state));
  }
}

function toast(message: string, tone: ToastTone = "info", duration?: number): void {
  const id = toastSeq++;
  state.toasts = [...state.toasts.slice(-3), { id, message, tone }];
  syncToasts();
  const ms = duration ?? (tone === "error" ? 7000 : 4500);
  toastTimers.set(id, window.setTimeout(() => dismissToast(id), ms));
}

function dismissToast(id: number): void {
  const timer = toastTimers.get(id);
  if (timer !== undefined) {
    window.clearTimeout(timer);
    toastTimers.delete(id);
  }
  if (!state.toasts.some((t) => t.id === id)) return;
  state.toasts = state.toasts.filter((t) => t.id !== id);
  syncToasts();
}

function previewBlocked(): void {
  toast(PREVIEW_HOST_NOTICE, "info", 6500);
}

// ---------------------------------------------------------------------------
// Settings persistence
// ---------------------------------------------------------------------------

let saveTimer: number | undefined;
let saveVersion = 0;

function persist(): void {
  const version = ++saveVersion;
  if (!state.host) {
    try {
      window.localStorage.setItem(PREVIEW_STORAGE_KEY, JSON.stringify(state.settings));
    } catch {
      /* Storage can be blocked in private windows; the preview still works in memory. */
    }
    return;
  }
  window.clearTimeout(saveTimer);
  saveTimer = window.setTimeout(() => {
    saveTimer = undefined;
    const snapshot = state.settings;
    void host
      .saveSettings(snapshot)
      .then(() => {
        if (version === saveVersion) saveTimer = undefined;
      })
      .catch((error: unknown) => {
        toast(`Couldn't save settings: ${errorMessage(error)}`, "error");
      });
  }, 250);
}

function loadPreviewSettings(): DesktopSettings {
  try {
    const raw = window.localStorage.getItem(PREVIEW_STORAGE_KEY);
    if (raw) return normalizeSettings(JSON.parse(raw) as unknown);
  } catch {
    /* Corrupted or blocked localStorage falls back to defaults. */
  }
  return defaultSettings();
}

function commitSettings(next: DesktopSettings): void {
  state.settings = normalizeSettings(next);
  persist();
}

// ---------------------------------------------------------------------------
// Appearance, backdrop and live clock
// ---------------------------------------------------------------------------

function applyTheme(): void {
  const html = document.documentElement;
  const resolved = resolveTheme(state.settings.theme, darkQuery.matches);
  html.dataset.theme = resolved;
  html.dataset.wallpaper = state.settings.wallpaper;
  html.dataset.accent = state.settings.accent;
  html.dataset.glass = state.settings.reduceTransparency ? "solid" : "glass";
  const backdrop = document.getElementById("backdrop-image");
  if (backdrop) backdrop.style.backgroundImage = sceneDataUri(state.settings.wallpaper);
  const meta = document.querySelector('meta[name="theme-color"]');
  if (meta) meta.setAttribute("content", resolved === "dark" ? "#08111f" : "#dbe8f7");
}

function tick(): void {
  state.now = new Date();
  if (!state.ready) return;
  const clock = formatClock(state.now, state.settings.clock24h);
  const setText = (selector: string, text: string) => {
    root.querySelectorAll<HTMLElement>(selector).forEach((el) => {
      if (el.textContent !== text) el.textContent = text;
    });
  };
  setText('[data-clock="time"]', clock.time);
  setText('[data-clock="period"]', clock.period);
  root.querySelectorAll<HTMLElement>('[data-clock="period"]').forEach((el) => {
    el.hidden = !clock.period;
  });
  setText('[data-clock="date"]', clock.date);
  setText('[data-clock="greeting"]', greeting(state.now));
  setText('[data-clock="mini"]', clock.period ? `${clock.time} ${clock.period}` : clock.time);
}

// ---------------------------------------------------------------------------
// Render: full template swap with focus / caret / scroll preservation
// ---------------------------------------------------------------------------

let renderedViewKey = "";

function currentViewHtml(): string {
  switch (state.view) {
    case "library":
      return libraryView(state);
    case "workspace":
      return workspaceView(state);
    case "settings":
      return settingsView(state);
    default:
      return homeView(state);
  }
}

function render(): void {
  if (!state.ready) {
    root.innerHTML = bootHtml();
    return;
  }
  const onboarded = state.settings.onboarded;
  const viewKey = onboarded ? `view:${state.view}` : `onboarding:${state.onboardingStep}`;
  const sameView = viewKey === renderedViewKey;

  const active = document.activeElement;
  const focusKey = active instanceof HTMLElement ? active.dataset.focus ?? null : null;
  let selStart: number | null = null;
  let selEnd: number | null = null;
  if (focusKey && active instanceof HTMLInputElement) {
    selStart = active.selectionStart;
    selEnd = active.selectionEnd;
  }
  const previousScroller = root.querySelector<HTMLElement>(".stage, .onboarding-body");
  const scrollTop = sameView ? previousScroller?.scrollTop ?? 0 : 0;

  if (onboarded) {
    root.innerHTML = shellHtml(state, currentViewHtml());
  } else {
    root.innerHTML = onboardingView(state) + overlayHtml(state) + toastsHtml(state);
  }
  renderedViewKey = viewKey;
  applyTheme();

  const scroller = root.querySelector<HTMLElement>(".stage, .onboarding-body");
  if (scroller && scrollTop > 0) scroller.scrollTop = scrollTop;

  if (focusKey) {
    const next = root.querySelector<HTMLElement>(`[data-focus="${focusKey}"]`);
    if (next) {
      next.focus({ preventScroll: true });
      if (next instanceof HTMLInputElement && selStart !== null) {
        const start = Math.min(selStart, next.value.length);
        const end = Math.min(selEnd ?? selStart, next.value.length);
        try {
          next.setSelectionRange(start, end);
        } catch {
          /* Some input types do not support selection ranges. */
        }
      }
    }
  }
}

darkQuery.addEventListener("change", () => {
  if (state.settings.theme === "auto") applyTheme();
});

// ---------------------------------------------------------------------------
// Boot
// ---------------------------------------------------------------------------

async function boot(): Promise<void> {
  state.now = new Date();
  if (!state.host) {
    state.settings = loadPreviewSettings();
    state.apps = indexApps(SAMPLE_APPS);
    state.appsStatus = "preview";
    state.ready = true;
    render();
  } else {
    const [settingsResult, platformResult] = await Promise.allSettled([host.loadSettings(), host.getPlatformInfo()]);
    if (settingsResult.status === "fulfilled") {
      state.settings = normalizeSettings(settingsResult.value);
    }
    if (platformResult.status === "fulfilled") {
      state.platform = platformResult.value;
    }
    state.ready = true;
    render();
    if (settingsResult.status === "rejected") {
      toast(`Couldn't load saved settings, so NITRO started with defaults. ${errorMessage(settingsResult.reason)}`, "error", 8000);
    }
    void loadApps(false);
    void loadAutostart();
  }
  window.setInterval(tick, 1000);
}

window.addEventListener("beforeunload", () => {
  if (state.host && saveTimer !== undefined) {
    window.clearTimeout(saveTimer);
    void host.saveSettings(state.settings).catch(() => undefined);
  }
});

// ---------------------------------------------------------------------------
// Navigation & overlays
// ---------------------------------------------------------------------------

let citySearchTimer: number | undefined;
let citySearchSeq = 0;
let folderRequest = 0;

function focusLibrarySearch(select: boolean): void {
  const input = root.querySelector<HTMLInputElement>("#library-search");
  if (!input) return;
  input.focus({ preventScroll: true });
  if (select) input.select();
}

function navigate(view: AppView, tab?: SettingsTab): void {
  state.view = view;
  state.overlay = "none";
  if (tab) state.settingsTab = tab;
  if (view === "workspace" && state.host) void ensureWorkspace();
  else render();
  if (view === "library") focusLibrarySearch(false);
}

function openOverlay(overlay: Overlay): void {
  if (overlay === "none") {
    closeOverlay();
    return;
  }
  state.overlay = overlay;
  if (overlay === "city") {
    window.clearTimeout(citySearchTimer);
    citySearchSeq += 1;
    state.cityQuery = "";
    state.cityResults = [];
    state.cityError = null;
    state.cityBusy = false;
    state.citySearched = false;
  }
  render();
  if (overlay === "city") root.querySelector<HTMLInputElement>("#city-search")?.focus();
}

function closeOverlay(): void {
  if (state.overlay === "none") return;
  window.clearTimeout(citySearchTimer);
  citySearchSeq += 1;
  state.cityBusy = false;
  state.overlay = "none";
  render();
}

// ---------------------------------------------------------------------------
// App library & launching
// ---------------------------------------------------------------------------

async function loadApps(announce: boolean): Promise<void> {
  if (!state.host || state.appsRefreshing) return;
  state.appsRefreshing = true;
  if (state.appsStatus !== "ready") state.appsStatus = "loading";
  state.appsError = null;
  render();
  try {
    const list = await host.listApps(true);
    state.apps = indexApps(list);
    state.appsStatus = "ready";
    state.appsError = null;
    if (announce) {
      toast(`Found ${state.apps.length} Start Menu app${state.apps.length === 1 ? "" : "s"}.`, "success", 3000);
    }
  } catch (error) {
    const message = errorMessage(error, "Windows didn't return a Start Menu app list.");
    state.appsError = message;
    if (state.apps.length === 0) state.appsStatus = "error";
    if (announce || state.apps.length > 0) toast(`Couldn't refresh apps: ${message}`, "error");
  } finally {
    state.appsRefreshing = false;
    render();
  }
}

async function launchApp(id: string): Promise<void> {
  const app = state.apps.find((entry) => entry.id === id);
  if (!app) return;
  if (!state.host) {
    previewBlocked();
    return;
  }
  if (state.launchingId) return;
  state.launchingId = id;
  render();
  try {
    await host.launchApp(id);
    commitSettings({ ...state.settings, recentApps: recordRecent(state.settings.recentApps, id) });
    toast(`Opening ${app.name}…`, "success", 2400);
  } catch (error) {
    toast(errorMessage(error, `Couldn't open ${app.name}.`), "error");
  } finally {
    state.launchingId = null;
    render();
  }
}

function togglePin(id: string, locked: boolean): void {
  const clean = id.trim();
  if (!clean) return;
  const pinned = state.settings.pinnedApps;
  const isPinned = pinned.includes(clean);
  if (!isPinned && (locked || pinned.length >= MAX_PINNED)) {
    toast(`Home holds up to ${MAX_PINNED} pinned apps. Unpin one first.`, "info", 3800);
    return;
  }
  const next = togglePinned(pinned, clean);
  const app = state.apps.find((entry) => entry.id === clean);
  commitSettings({ ...state.settings, pinnedApps: next });
  render();
  if (app) {
    toast(next.includes(clean) ? `Pinned ${app.name} to Home.` : `Unpinned ${app.name}.`, "success", 2200);
  }
}

// ---------------------------------------------------------------------------
// Weather & city picker
// ---------------------------------------------------------------------------

async function refreshWeather(announce: boolean): Promise<void> {
  const city = state.settings.city;
  if (!city) {
    openOverlay("city");
    return;
  }
  if (state.weatherBusy) return;
  state.weatherBusy = true;
  render();
  try {
    const forecast = await fetchForecast(city);
    const still = state.settings.city;
    if (still && still.name === city.name && still.latitude === city.latitude && still.longitude === city.longitude) {
      commitSettings({ ...state.settings, weather: forecast });
      if (announce) toast(`Forecast updated for ${cityDisplayName(city)}.`, "success", 2800);
    }
  } catch (error) {
    toast(errorMessage(error, "Couldn't fetch the forecast."), "error");
  } finally {
    state.weatherBusy = false;
    render();
  }
}

async function runCitySearch(query: string, seq: number): Promise<void> {
  if (seq !== citySearchSeq) return;
  state.cityBusy = true;
  state.cityError = null;
  state.citySearched = true;
  render();
  try {
    const results = await searchCities(query);
    if (seq !== citySearchSeq) return;
    state.cityResults = results;
  } catch (error) {
    if (seq !== citySearchSeq) return;
    state.cityResults = [];
    state.cityError = errorMessage(error, "Couldn't search for cities. Check your connection and try again.");
  } finally {
    if (seq === citySearchSeq) {
      state.cityBusy = false;
      render();
    }
  }
}

function onCityQueryInput(value: string): void {
  window.clearTimeout(citySearchTimer);
  citySearchSeq += 1;
  const seq = citySearchSeq;
  state.cityQuery = value;
  state.cityError = null;
  state.cityResults = [];
  state.cityBusy = false;
  state.citySearched = false;
  const trimmed = value.trim();
  render();
  if (trimmed.length < 2) return;
  citySearchTimer = window.setTimeout(() => {
    void runCitySearch(trimmed, seq);
  }, 450);
}

function submitCitySearch(): void {
  const query = state.cityQuery.trim();
  if (query.length < 2 || state.cityBusy) return;
  window.clearTimeout(citySearchTimer);
  citySearchSeq += 1;
  void runCitySearch(query, citySearchSeq);
}

function pickCity(city: WeatherCity): void {
  window.clearTimeout(citySearchTimer);
  citySearchSeq += 1;
  state.overlay = "none";
  state.cityBusy = false;
  state.cityError = null;
  state.cityResults = [];
  state.citySearched = false;
  state.cityQuery = "";
  commitSettings({ ...state.settings, city, weather: null });
  render();
  void refreshWeather(true);
}

// ---------------------------------------------------------------------------
// Workspace (host folder browsing)
// ---------------------------------------------------------------------------

async function ensureWorkspace(): Promise<void> {
  if (!state.host) return;
  if (state.places.length === 0) {
    try {
      state.places = await host.knownPlaces();
    } catch (error) {
      state.folderError = errorMessage(error, "Couldn't read your user folders.");
      render();
      return;
    }
  }
  if (!state.folder && !state.folderBusy && !state.folderPath) {
    const start = state.places.find((place) => place.id === "home") ?? state.places[0];
    if (start) await openFolder(start.path);
    else render();
  } else {
    render();
  }
}

async function openFolder(path: string): Promise<void> {
  if (!state.host) {
    previewBlocked();
    return;
  }
  if (!path) return;
  const token = ++folderRequest;
  state.folderBusy = true;
  state.folderError = null;
  state.folderPath = path;
  render();
  try {
    const listing = await host.listFolder(path);
    if (token !== folderRequest) return;
    state.folder = listing;
    state.folderPath = listing.path;
    state.folderError = null;
  } catch (error) {
    if (token !== folderRequest) return;
    state.folder = null;
    state.folderError = errorMessage(error, "Couldn't read that folder.");
  } finally {
    if (token === folderRequest) {
      state.folderBusy = false;
      render();
    }
  }
}

async function openFile(path: string): Promise<void> {
  if (!state.host) {
    previewBlocked();
    return;
  }
  try {
    await host.openPath(path);
  } catch (error) {
    toast(errorMessage(error, `Couldn't open ${baseName(path)}.`), "error");
  }
}

function workspaceUp(): void {
  const parent = state.folder?.parent;
  if (parent) void openFolder(parent);
}

function workspaceRefresh(): void {
  if (!state.host) {
    previewBlocked();
    return;
  }
  if (state.folderPath) void openFolder(state.folderPath);
  else void ensureWorkspace();
}

async function openCurrentFolder(): Promise<void> {
  const current = state.folder?.path;
  if (!state.host) {
    previewBlocked();
    return;
  }
  if (!current) return;
  try {
    await host.openPath(current);
  } catch (error) {
    toast(errorMessage(error, "Couldn't open that folder in Explorer."), "error");
  }
}

// ---------------------------------------------------------------------------
// Host integration: settings pages, autostart, config folder
// ---------------------------------------------------------------------------

async function loadAutostart(): Promise<void> {
  if (!state.host) return;
  try {
    state.autostart = await host.autostartStatus();
    if (state.ready && state.view === "settings" && state.settingsTab === "system") render();
  } catch {
    state.autostart = null;
  }
}

async function toggleAutostart(): Promise<void> {
  if (!state.host) {
    previewBlocked();
    return;
  }
  if (state.autostartBusy) return;
  const target = !(state.autostart?.enabled ?? false);
  state.autostartBusy = true;
  render();
  try {
    const status = await host.setAutostart(target);
    state.autostart = status;
    toast(status.enabled ? "NITRO PC will now start with Windows." : "NITRO PC won't start with Windows anymore.", "success", 3600);
  } catch (error) {
    toast(errorMessage(error, "Couldn't change autostart."), "error");
  } finally {
    state.autostartBusy = false;
    render();
  }
}

async function openHostPage(page: string): Promise<void> {
  if (!state.host) {
    previewBlocked();
    return;
  }
  try {
    await host.openHostSettings(page);
    toast("Opened Windows Settings.", "success", 2200);
  } catch (error) {
    toast(errorMessage(error, "Couldn't open that Windows settings page."), "error");
  }
}

async function openConfigDir(): Promise<void> {
  if (!state.host) {
    previewBlocked();
    return;
  }
  try {
    await host.openConfigDir();
  } catch (error) {
    toast(errorMessage(error, "Couldn't open the config folder."), "error");
  }
}

// ---------------------------------------------------------------------------
// Onboarding & settings mutations
// ---------------------------------------------------------------------------

function onboardingNext(): void {
  state.onboardingStep = Math.min(state.onboardingStep + 1, ONBOARDING_STEPS - 1);
  render();
}

function onboardingBack(): void {
  state.onboardingStep = Math.max(0, state.onboardingStep - 1);
  render();
}

function completeOnboarding(): void {
  state.onboardingStep = 0;
  state.overlay = "none";
  state.view = "home";
  commitSettings({ ...state.settings, onboarded: true });
  render();
}

function replayOnboarding(): void {
  state.view = "home";
  state.overlay = "none";
  window.clearTimeout(citySearchTimer);
  citySearchSeq += 1;
  state.cityBusy = false;
  state.onboardingStep = 0;
  commitSettings({ ...state.settings, onboarded: false });
  render();
}

function setWallpaper(value: string | undefined): void {
  if (!isOneOf(WALLPAPER_IDS, value) || state.settings.wallpaper === value) return;
  commitSettings({ ...state.settings, wallpaper: value });
  render();
}

function setTheme(value: string | undefined): void {
  if (!isOneOf(THEME_IDS, value) || state.settings.theme === value) return;
  commitSettings({ ...state.settings, theme: value });
  render();
}

function setAccent(value: string | undefined): void {
  if (!isOneOf(ACCENT_IDS, value) || state.settings.accent === value) return;
  commitSettings({ ...state.settings, accent: value });
  render();
}

function toggleSetting(key: string | undefined): void {
  if (!isOneOf(BOOLEAN_KEYS, key)) return;
  const next: DesktopSettings = { ...state.settings };
  next[key] = !next[key];
  commitSettings(next);
  render();
}

function clearPins(): void {
  if (state.settings.pinnedApps.length === 0) return;
  commitSettings({ ...state.settings, pinnedApps: [] });
  render();
  toast("Cleared all pinned apps.", "success", 2400);
}

function clearRecents(): void {
  if (state.settings.recentApps.length === 0) return;
  commitSettings({ ...state.settings, recentApps: [] });
  render();
  toast("Cleared recent apps.", "success", 2400);
}

// ---------------------------------------------------------------------------
// Action dispatch
// ---------------------------------------------------------------------------

function handleAction(action: string | undefined, el: HTMLElement): void {
  const data = el.dataset;
  switch (action) {
    case "nav":
      if (isOneOf(VIEWS, data.view)) navigate(data.view);
      break;
    case "open-settings":
      navigate("settings", isOneOf(SETTINGS_TABS, data.tab) ? data.tab : "appearance");
      break;
    case "open-overlay":
      if (data.overlay === "controls" || data.overlay === "city") openOverlay(data.overlay);
      break;
    case "close-overlay":
      closeOverlay();
      break;
    case "launch":
      void launchApp(data.id ?? "");
      break;
    case "toggle-pin":
      togglePin(data.id ?? "", data.locked === "true");
      break;
    case "refresh-apps":
      if (state.host) void loadApps(true);
      else previewBlocked();
      break;
    case "set-category":
      if (isOneOf(CATEGORIES, data.category)) {
        state.category = data.category;
        render();
      }
      break;
    case "clear-search":
      state.query = "";
      render();
      focusLibrarySearch(false);
      break;
    case "set-wallpaper":
      setWallpaper(data.id);
      break;
    case "set-theme":
      setTheme(data.value);
      break;
    case "set-accent":
      setAccent(data.value);
      break;
    case "toggle-setting":
      toggleSetting(data.key);
      break;
    case "settings-tab":
      if (isOneOf(SETTINGS_TABS, data.tab)) {
        state.settingsTab = data.tab;
        render();
      }
      break;
    case "clear-pins":
      clearPins();
      break;
    case "clear-recents":
      clearRecents();
      break;
    case "refresh-weather":
      void refreshWeather(true);
      break;
    case "pick-city": {
      const picked = state.cityResults[Number(data.index)];
      if (picked) pickCity(picked);
      break;
    }
    case "workspace-place": {
      const place = state.places.find((entry) => entry.id === data.id);
      if (place) void openFolder(place.path);
      break;
    }
    case "workspace-open":
      if (data.dir === "true") void openFolder(data.path ?? "");
      else void openFile(data.path ?? "");
      break;
    case "workspace-up":
      workspaceUp();
      break;
    case "workspace-refresh":
      workspaceRefresh();
      break;
    case "workspace-open-current":
      void openCurrentFolder();
      break;
    case "host-page":
      void openHostPage(data.page ?? "");
      break;
    case "toggle-autostart":
      void toggleAutostart();
      break;
    case "open-config-dir":
      void openConfigDir();
      break;
    case "onboarding-next":
      onboardingNext();
      break;
    case "onboarding-back":
      onboardingBack();
      break;
    case "onboarding-skip":
    case "finish-onboarding":
      completeOnboarding();
      break;
    case "replay-onboarding":
      replayOnboarding();
      break;
    case "dismiss-toast":
      dismissToast(Number(data.id));
      break;
    default:
      break;
  }
}

root.addEventListener("click", (event) => {
  const target = event.target;
  if (!(target instanceof Element)) return;
  const el = target.closest<HTMLElement>("[data-action]");
  if (!el || !root.contains(el)) return;
  const action = el.dataset.action;
  if (action === "overlay-backdrop") {
    if (event.target === el) closeOverlay();
    return;
  }
  handleAction(action, el);
});

root.addEventListener("input", (event) => {
  const target = event.target;
  if (!(target instanceof HTMLInputElement)) return;
  if (event instanceof InputEvent && event.isComposing) return;
  if (target.dataset.search === "apps") {
    state.query = target.value;
    render();
  } else if (target.dataset.search === "city") {
    onCityQueryInput(target.value);
  }
});

root.addEventListener("submit", (event) => {
  const form = event.target;
  if (form instanceof HTMLFormElement && form.dataset.form === "city") {
    event.preventDefault();
    submitCitySearch();
  }
});

window.addEventListener("keydown", (event) => {
  const key = event.key.toLowerCase();
  const mod = event.ctrlKey || event.metaKey;
  if (mod && key === "k") {
    event.preventDefault();
    if (!state.ready || !state.settings.onboarded) return;
    navigate("library");
    focusLibrarySearch(true);
    return;
  }
  if (mod && event.key === ",") {
    event.preventDefault();
    if (!state.ready || !state.settings.onboarded) return;
    navigate("settings");
    return;
  }
  if (mod && ["1", "2", "3", "4"].includes(event.key)) {
    if (!state.ready || !state.settings.onboarded) return;
    event.preventDefault();
    const target: AppView[] = ["home", "library", "workspace", "settings"];
    navigate(target[Number(event.key) - 1]);
    return;
  }
  if (event.key === "Escape" && state.overlay !== "none") {
    event.preventDefault();
    closeOverlay();
  }
});

void boot();
