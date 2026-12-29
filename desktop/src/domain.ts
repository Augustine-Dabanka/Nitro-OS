/**
 * Pure domain logic for NITRO PC. No DOM, Tauri or network access lives here so
 * every rule used by the glass UI can be verified with Vitest.
 */

export type WallpaperId = "dawn" | "coast" | "aurora" | "dusk" | "forest";
export type ThemeMode = "auto" | "light" | "dark";
export type ResolvedTheme = "light" | "dark";
export type AccentId = "frost" | "meadow" | "amber" | "coral" | "violet";
export type AppSource = "start_apps" | "shortcut" | "preview";
export type CategoryId = "all" | "frequent" | "social" | "games" | "media" | "work" | "tools" | "other";
export type ViewName = "home" | "library" | "workspace" | "controls" | "settings";

export interface AppEntry {
  id: string;
  name: string;
  source: AppSource;
}

export interface AppIndexEntry extends AppEntry {
  category: Exclude<CategoryId, "all" | "frequent">;
}

export interface WeatherCity {
  name: string;
  region: string;
  country: string;
  latitude: number;
  longitude: number;
}

export interface WeatherCache {
  cityName: string;
  temperatureC: number;
  feelsLikeC: number;
  highC: number;
  lowC: number;
  windKmh: number;
  humidity: number;
  weatherCode: number;
  isDay: boolean;
  updatedAt: number;
}

export interface DesktopSettings {
  onboarded: boolean;
  wallpaper: WallpaperId;
  theme: ThemeMode;
  accent: AccentId;
  reduceTransparency: boolean;
  clock24h: boolean;
  homeClock: boolean;
  homeWeather: boolean;
  homeControls: boolean;
  homeDock: boolean;
  pinnedApps: string[];
  recentApps: string[];
  city: WeatherCity | null;
  weather: WeatherCache | null;
}

export interface WallpaperPreset {
  id: WallpaperId;
  label: string;
  note: string;
}

export interface AccentPreset {
  id: AccentId;
  label: string;
  note: string;
  swatch: string;
}

export const WALLPAPER_PRESETS: readonly WallpaperPreset[] = [
  { id: "dawn", label: "Alpine Dawn", note: "Peach sunrise over misty ridges" },
  { id: "coast", label: "Quiet Coast", note: "Teal water and a low golden sun" },
  { id: "aurora", label: "Aurora Night", note: "Violet and green light over snow" },
  { id: "dusk", label: "City Dusk", note: "Coral haze and deep blue hour" },
  { id: "forest", label: "Moss Forest", note: "Emerald mist with warm sunbeams" },
] as const;

export const ACCENT_PRESETS: readonly AccentPreset[] = [
  { id: "frost", label: "Frost", note: "Cool sky blue", swatch: "#7cc4ff" },
  { id: "meadow", label: "Meadow", note: "Fresh green", swatch: "#63dba0" },
  { id: "amber", label: "Amber", note: "Warm sunlight", swatch: "#ffbe6b" },
  { id: "coral", label: "Coral", note: "Soft sunset red", swatch: "#ff8e7a" },
  { id: "violet", label: "Violet", note: "Twilight purple", swatch: "#b39bff" },
] as const;

export const THEME_OPTIONS: readonly { id: ThemeMode; label: string; note: string }[] = [
  { id: "auto", label: "Auto", note: "Follow Windows appearance" },
  { id: "light", label: "Light", note: "Bright frosted glass" },
  { id: "dark", label: "Dark", note: "Deep tinted glass" },
] as const;

export const WALLPAPER_IDS: readonly WallpaperId[] = WALLPAPER_PRESETS.map((w) => w.id);
export const ACCENT_IDS: readonly AccentId[] = ACCENT_PRESETS.map((a) => a.id);
export const THEME_IDS: readonly ThemeMode[] = THEME_OPTIONS.map((t) => t.id);

export const MAX_PINNED = 12;
export const MAX_RECENT = 12;

export const CATEGORY_META: Record<CategoryId, { label: string; hint: string }> = {
  all: { label: "All apps", hint: "Everything Windows lists for this account" },
  frequent: { label: "Recent", hint: "Apps you opened from NITRO recently" },
  social: { label: "Social", hint: "Chat, calls and community" },
  games: { label: "Games", hint: "Play and game launchers" },
  media: { label: "Media", hint: "Music, video, photos and capture" },
  work: { label: "Work", hint: "Docs, mail, notes and meetings" },
  tools: { label: "Tools", hint: "Utilities, browsers and system apps" },
  other: { label: "Other", hint: "Everything else in your Start Menu" },
};

const DISPLAY_CATEGORIES: Array<Exclude<CategoryId, "all" | "frequent">> = [
  "social", "games", "media", "work", "tools", "other",
];

// ---------------------------------------------------------------------------
// Settings defaults / normalization
// ---------------------------------------------------------------------------

export function defaultSettings(): DesktopSettings {
  return {
    onboarded: false,
    wallpaper: "dawn",
    theme: "auto",
    accent: "frost",
    reduceTransparency: false,
    clock24h: true,
    homeClock: true,
    homeWeather: true,
    homeControls: true,
    homeDock: true,
    pinnedApps: [],
    recentApps: [],
    city: null,
    weather: null,
  };
}

function asRecord(value: unknown): Record<string, unknown> {
  return value !== null && typeof value === "object" && !Array.isArray(value)
    ? (value as Record<string, unknown>)
    : {};
}

function boolOr(value: unknown, fallback: boolean): boolean {
  return typeof value === "boolean" ? value : fallback;
}

function cleanIds(value: unknown, limit: number): string[] {
  if (!Array.isArray(value)) return [];
  const output: string[] = [];
  for (const item of value) {
    if (typeof item !== "string") continue;
    const trimmed = item.trim();
    if (!trimmed || /[\u0000-\u001f\u007f]/.test(trimmed)) continue;
    if (!output.includes(trimmed)) output.push(trimmed);
    if (output.length >= limit) break;
  }
  return output;
}

function finiteNumber(value: unknown): number | null {
  return typeof value === "number" && Number.isFinite(value) ? value : null;
}

function normalizeCity(value: unknown): WeatherCity | null {
  const raw = asRecord(value);
  const name = typeof raw.name === "string" ? raw.name.trim() : "";
  const lat = finiteNumber(raw.latitude);
  const lon = finiteNumber(raw.longitude);
  if (!name || lat === null || lon === null) return null;
  if (lat < -90 || lat > 90 || lon < -180 || lon > 180) return null;
  return {
    name,
    region: typeof raw.region === "string" ? raw.region.trim() : "",
    country: typeof raw.country === "string" ? raw.country.trim() : "",
    latitude: lat,
    longitude: lon,
  };
}

function normalizeWeather(value: unknown, city: WeatherCity | null): WeatherCache | null {
  if (!city) return null;
  const raw = asRecord(value);
  const cityName = typeof raw.cityName === "string" ? raw.cityName : "";
  const temp = finiteNumber(raw.temperatureC);
  const feels = finiteNumber(raw.feelsLikeC);
  const high = finiteNumber(raw.highC);
  const low = finiteNumber(raw.lowC);
  const wind = finiteNumber(raw.windKmh);
  const humidity = finiteNumber(raw.humidity);
  const code = finiteNumber(raw.weatherCode);
  const updatedAt = finiteNumber(raw.updatedAt);
  if (
    cityName !== cityDisplayName(city) ||
    temp === null || feels === null || high === null || low === null || wind === null ||
    humidity === null || code === null || updatedAt === null
  ) {
    return null;
  }
  if (temp < -120 || temp > 70 || wind < 0 || wind > 500 || updatedAt <= 0) return null;
  return {
    cityName,
    temperatureC: temp,
    feelsLikeC: feels,
    highC: high,
    lowC: low,
    windKmh: wind,
    humidity: Math.min(100, Math.max(0, Math.round(humidity))),
    weatherCode: Math.round(code),
    isDay: raw.isDay !== false,
    updatedAt,
  };
}

/** Sanitises anything loaded from disk, localStorage or the Rust bridge. */
export function normalizeSettings(raw: unknown): DesktopSettings {
  const data = asRecord(raw);
  const base = defaultSettings();
  const wallpaper = WALLPAPER_IDS.includes(data.wallpaper as WallpaperId)
    ? (data.wallpaper as WallpaperId)
    : base.wallpaper;
  const theme = THEME_IDS.includes(data.theme as ThemeMode) ? (data.theme as ThemeMode) : base.theme;
  const accent = ACCENT_IDS.includes(data.accent as AccentId) ? (data.accent as AccentId) : base.accent;
  const city = normalizeCity(data.city);
  return {
    onboarded: boolOr(data.onboarded, false),
    wallpaper,
    theme,
    accent,
    reduceTransparency: boolOr(data.reduceTransparency, false),
    clock24h: boolOr(data.clock24h, true),
    homeClock: boolOr(data.homeClock, true),
    homeWeather: boolOr(data.homeWeather, true),
    homeControls: boolOr(data.homeControls, true),
    homeDock: boolOr(data.homeDock, true),
    pinnedApps: cleanIds(data.pinnedApps, MAX_PINNED),
    recentApps: cleanIds(data.recentApps, MAX_RECENT),
    city,
    weather: normalizeWeather(data.weather, city),
  };
}

// ---------------------------------------------------------------------------
// App classification / filtering
// ---------------------------------------------------------------------------

const SOCIAL_WORDS = [
  "whatsapp", "telegram", "instagram", "facebook", "messenger", "signal", "discord", "snapchat",
  "tiktok", "twitter", "linkedin", "threads", "sms", "messages", "messaging", "dialer", "phone",
  "contacts", "mastodon", "bluesky", "wechat", "viber", "line",
];
const GAME_WORDS = [
  "game", "games", "gaming", "pubg", "freefire", "minecraft", "roblox", "candy", "clash", "among",
  "brawl", "genshin", "pokemon", "chess", "fortnite", "stumble", "ludo", "sudoku", "steam", "epic",
  "xbox", "playnite", "riot", "battle",
];
const MEDIA_WORDS = [
  "youtube", "spotify", "netflix", "music", "video", "gallery", "photos", "camera", "podcast",
  "podcasts", "radio", "vlc", "twitch", "primevideo", "disney", "media", "player", "movies",
  "shazam", "audible", "recorder", "paint", "clipchamp", "obs", "vlc media player", "movies & tv",
];
const WORK_WORDS = [
  "gmail", "mail", "outlook", "calendar", "docs", "drive", "sheets", "slides", "notes", "keep",
  "office", "word", "excel", "powerpoint", "notion", "trello", "asana", "dropbox",
  "todo", "tasks", "onenote", "teams", "slack", "zoom", "meet", "figma", "wordpad", "notepad",
];
const TOOL_WORDS = [
  "clock", "calculator", "weather", "settings", "browser", "chrome", "firefox", "opera", "brave",
  "edge", "store", "play", "compass", "scanner", "maps", "navigation", "wallet", "tools", "utility",
  "utilities", "vpn", "translate", "keyboard", "cleaner", "explorer", "terminal", "powershell",
  "cmd", "command", "prompt", "control", "panel", "snipping", "snip", "task", "manager", "security",
  "defender", "powershell", "windows", "system", "configuration", "update", "recovery",
];

function tokens(value: string): string[] {
  return value.toLowerCase().split(/[^a-z0-9]+/).filter(Boolean);
}

export function categorizeApp(name: string, id: string): AppIndexEntry["category"] {
  const words = [...tokens(name), ...tokens(id)];
  const padded = ` ${words.join(" ")} `;
  const has = (set: string[]) => set.some((word) => (word.includes(" ") ? padded.includes(` ${word} `) : words.includes(word)));
  // More specific categories first so "YouTube Music" is media, not a tool.
  if (has(MEDIA_WORDS)) return "media";
  if (has(SOCIAL_WORDS)) return "social";
  if (has(GAME_WORDS)) return "games";
  if (has(WORK_WORDS)) return "work";
  if (has(TOOL_WORDS)) return "tools";
  return "other";
}

export function indexApps(apps: readonly AppEntry[]): AppIndexEntry[] {
  const seen = new Set<string>();
  const out: AppIndexEntry[] = [];
  for (const app of apps) {
    const id = app.id.trim();
    const name = app.name.trim();
    if (!id || !name || seen.has(id)) continue;
    seen.add(id);
    out.push({ id, name, source: app.source, category: categorizeApp(name, id) });
  }
  return out.sort((a, b) => a.name.localeCompare(b.name, "en", { sensitivity: "base" }));
}

export interface AppFilter {
  query: string;
  category: CategoryId;
  frequent: readonly string[];
}

export function filterApps(apps: readonly AppIndexEntry[], filter: AppFilter): AppIndexEntry[] {
  const needle = filter.query.trim().toLowerCase();
  const frequent = new Set(filter.frequent);
  return apps
    .filter((app) => {
      if (filter.category === "frequent") {
        if (!frequent.has(app.id)) return false;
      } else if (filter.category !== "all" && app.category !== filter.category) {
        return false;
      }
      if (!needle) return true;
      return app.name.toLowerCase().includes(needle) || app.id.toLowerCase().includes(needle);
    })
    .sort((a, b) => a.name.localeCompare(b.name, "en", { sensitivity: "base" }));
}

export function categoriesFor(apps: readonly AppIndexEntry[], frequent: readonly string[]): CategoryId[] {
  const ids = new Set(apps.map((app) => app.id));
  const result: CategoryId[] = ["all"];
  if (frequent.some((id) => ids.has(id))) result.push("frequent");
  for (const category of DISPLAY_CATEGORIES) {
    if (apps.some((app) => app.category === category)) result.push(category);
  }
  return result;
}

export function pinnedEntries(apps: readonly AppIndexEntry[], pinned: readonly string[]): AppIndexEntry[] {
  const byId = new Map(apps.map((app) => [app.id, app]));
  const out: AppIndexEntry[] = [];
  for (const id of pinned) {
    const app = byId.get(id);
    if (app) out.push(app);
  }
  return out;
}

export function recentEntries(apps: readonly AppEntry[], recent: readonly string[]): AppEntry[] {
  const byId = new Map(apps.map((app) => [app.id, app]));
  const out: AppEntry[] = [];
  for (const id of recent) {
    const app = byId.get(id);
    if (app) out.push(app);
  }
  return out;
}

export function togglePinned(pinned: readonly string[], id: string, limit = MAX_PINNED): string[] {
  const clean = id.trim();
  if (!clean) return [...pinned];
  if (pinned.includes(clean)) return pinned.filter((item) => item !== clean);
  if (pinned.length >= limit) return [...pinned];
  return [...pinned, clean];
}

export function recordRecent(recent: readonly string[], id: string, limit = MAX_RECENT): string[] {
  const clean = id.trim();
  if (!clean) return [...recent];
  return [clean, ...recent.filter((item) => item !== clean)].slice(0, limit);
}

export function frequentIds(recent: readonly string[], apps: readonly AppEntry[], limit = 8): string[] {
  const ids = new Set(apps.map((app) => app.id));
  return recent.filter((id) => ids.has(id)).slice(0, limit);
}

// ---------------------------------------------------------------------------
// Weather text/format helpers
// ---------------------------------------------------------------------------

export type WeatherCondition = "clear" | "partly-cloudy" | "cloudy" | "fog" | "drizzle" | "rain" | "snow" | "thunder" | "unknown";

export function weatherCondition(code: number | null | undefined): WeatherCondition {
  if (code === 0) return "clear";
  if (code === 1 || code === 2) return "partly-cloudy";
  if (code === 3) return "cloudy";
  if (code === 45 || code === 48) return "fog";
  if (code !== null && code !== undefined && [51, 53, 55, 56, 57].includes(code)) return "drizzle";
  if (code !== null && code !== undefined && [61, 63, 65, 66, 67, 80, 81, 82].includes(code)) return "rain";
  if (code !== null && code !== undefined && [71, 73, 75, 77, 85, 86].includes(code)) return "snow";
  if (code !== null && code !== undefined && [95, 96, 99].includes(code)) return "thunder";
  return "unknown";
}

export function weatherLabel(condition: WeatherCondition): string {
  switch (condition) {
    case "clear": return "Clear sky";
    case "partly-cloudy": return "Partly cloudy";
    case "cloudy": return "Cloudy";
    case "fog": return "Fog";
    case "drizzle": return "Drizzle";
    case "rain": return "Rain";
    case "snow": return "Snow";
    case "thunder": return "Thunderstorm";
    default: return "Weather";
  }
}

export function weatherIcon(condition: WeatherCondition): string {
  switch (condition) {
    case "clear": return "sun";
    case "partly-cloudy": return "partly-cloudy";
    case "cloudy": return "cloud";
    case "fog": return "fog";
    case "drizzle":
    case "rain": return "rain";
    case "snow": return "snow";
    case "thunder": return "thunder";
    default: return "cloud";
  }
}

export function weatherMood(condition: WeatherCondition, isDay: boolean): string {
  switch (condition) {
    case "clear": return isDay ? "sunny" : "clear-night";
    case "partly-cloudy": return isDay ? "partly" : "clear-night";
    case "cloudy": return "cloudy";
    case "fog": return "fog";
    case "drizzle":
    case "rain": return "rain";
    case "snow": return "snow";
    case "thunder": return "thunder";
    default: return "cloudy";
  }
}

export function formatTemperature(celsius: number | null | undefined): string {
  return typeof celsius === "number" && Number.isFinite(celsius) ? `${Math.round(celsius)}°` : "--°";
}

export function formatWind(kmh: number | null | undefined): string {
  return typeof kmh === "number" && Number.isFinite(kmh) ? `${Math.round(kmh)} km/h` : "--";
}

export function weatherIsStale(updatedAt: number, now: number, maxAgeMs = 3 * 60 * 60 * 1000): boolean {
  if (!Number.isFinite(updatedAt) || updatedAt <= 0) return true;
  if (now < updatedAt) return true;
  return now - updatedAt > maxAgeMs;
}

export function cityDisplayName(city: WeatherCity): string {
  const name = city.name.trim();
  const region = city.region.trim();
  const country = city.country.trim();
  if (!country) return name;
  if (!region || region.toLowerCase() === name.toLowerCase()) return `${name}, ${country}`;
  return `${name}, ${region}`;
}

// ---------------------------------------------------------------------------
// Clock / greeting / file formatting
// ---------------------------------------------------------------------------

const WEEKDAYS = ["Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday"];
const MONTHS = [
  "January", "February", "March", "April", "May", "June",
  "July", "August", "September", "October", "November", "December",
];

export interface ClockText {
  time: string;
  period: string;
  date: string;
}

export function formatClock(date: Date, use24h: boolean): ClockText {
  const hours = date.getHours();
  const minutes = String(date.getMinutes()).padStart(2, "0");
  const period = use24h ? "" : hours < 12 ? "AM" : "PM";
  const displayHour = use24h ? String(hours).padStart(2, "0") : String(hours % 12 === 0 ? 12 : hours % 12);
  return {
    time: `${displayHour}:${minutes}`,
    period,
    date: `${WEEKDAYS[date.getDay()]}, ${date.getDate()} ${MONTHS[date.getMonth()]}`,
  };
}

export function greeting(date: Date): string {
  const hour = date.getHours();
  if (hour < 5) return "Good night";
  if (hour < 12) return "Good morning";
  if (hour < 17) return "Good afternoon";
  if (hour < 22) return "Good evening";
  return "Good night";
}

export function formatBytes(bytes: number | null | undefined): string {
  if (typeof bytes !== "number" || !Number.isFinite(bytes) || bytes < 0) return "—";
  if (bytes < 1024) return `${bytes} B`;
  const units = ["KB", "MB", "GB", "TB"];
  let value = bytes / 1024;
  let unit = 0;
  while (value >= 1024 && unit < units.length - 1) {
    value /= 1024;
    unit += 1;
  }
  const rounded = value >= 10 ? value.toFixed(0) : value.toFixed(1);
  return `${rounded} ${units[unit]}`;
}

export function formatRelativeTime(unixSeconds: number | null | undefined, nowMs: number): string {
  if (typeof unixSeconds !== "number" || !Number.isFinite(unixSeconds) || unixSeconds <= 0) return "—";
  const diffMs = nowMs - unixSeconds * 1000;
  if (diffMs < 60_000) return "Just now";
  const minutes = Math.floor(diffMs / 60_000);
  if (minutes < 60) return `${minutes} min ago`;
  const hours = Math.floor(minutes / 60);
  if (hours < 24) return `${hours} h ago`;
  const days = Math.floor(hours / 24);
  if (days < 30) return `${days} day${days === 1 ? "" : "s"} ago`;
  const months = Math.floor(days / 30);
  if (months < 12) return `${months} month${months === 1 ? "" : "s"} ago`;
  const years = Math.floor(months / 12);
  return `${years} year${years === 1 ? "" : "s"} ago`;
}

export function baseName(path: string): string {
  const parts = path.split(/[\\/]+/).filter(Boolean);
  return parts.length ? parts[parts.length - 1] : path;
}

export function resolveTheme(mode: ThemeMode, prefersDark: boolean): ResolvedTheme {
  if (mode === "dark") return "dark";
  if (mode === "light") return "light";
  return prefersDark ? "dark" : "light";
}

export function visibleHomeWidgets(settings: DesktopSettings): Array<"clock" | "weather" | "controls" | "dock"> {
  const widgets: Array<"clock" | "weather" | "controls" | "dock"> = [];
  if (settings.homeClock) widgets.push("clock");
  if (settings.homeWeather) widgets.push("weather");
  if (settings.homeControls) widgets.push("controls");
  if (settings.homeDock) widgets.push("dock");
  return widgets;
}
