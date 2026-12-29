import { describe, expect, it } from "vitest";
import {
  ACCENT_IDS,
  ACCENT_PRESETS,
  CATEGORY_META,
  MAX_PINNED,
  MAX_RECENT,
  THEME_IDS,
  WALLPAPER_IDS,
  WALLPAPER_PRESETS,
  baseName,
  categoriesFor,
  categorizeApp,
  cityDisplayName,
  defaultSettings,
  filterApps,
  formatBytes,
  formatClock,
  formatRelativeTime,
  formatTemperature,
  formatWind,
  frequentIds,
  greeting,
  indexApps,
  normalizeSettings,
  pinnedEntries,
  recentEntries,
  recordRecent,
  resolveTheme,
  togglePinned,
  visibleHomeWidgets,
  weatherCondition,
  weatherIcon,
  weatherIsStale,
  weatherLabel,
  weatherMood,
  type AppEntry,
  type AppIndexEntry,
  type DesktopSettings,
  type WeatherCache,
  type WeatherCity,
} from "./domain";

const lagos: WeatherCity = {
  name: "Lagos",
  region: "Lagos",
  country: "Nigeria",
  latitude: 6.45,
  longitude: 3.39,
};

function weather(overrides: Partial<WeatherCache> = {}): WeatherCache {
  return {
    cityName: "Lagos, Nigeria",
    temperatureC: 29,
    feelsLikeC: 31,
    highC: 32,
    lowC: 25,
    windKmh: 12,
    humidity: 70,
    weatherCode: 1,
    isDay: true,
    updatedAt: 1_700_000_000_000,
    ...overrides,
  };
}

const sampleApps: AppEntry[] = [
  { id: "com.whatsapp", name: "WhatsApp", source: "start_apps" },
  { id: "com.spotify.music", name: "Spotify", source: "start_apps" },
  { id: "com.microsoft.office.outlook", name: "Outlook", source: "start_apps" },
  { id: "com.king.candycrush", name: "Candy Crush", source: "start_apps" },
  { id: "org.example.kite", name: "Kite", source: "shortcut" },
];

const indexed: AppIndexEntry[] = indexApps(sampleApps);

// ---------------------------------------------------------------------------
// Appearance presets & settings normalization
// ---------------------------------------------------------------------------

describe("appearance presets", () => {
  it("keeps ids in sync with metadata lists", () => {
    expect(WALLPAPER_IDS).toEqual(WALLPAPER_PRESETS.map((w) => w.id));
    expect(ACCENT_IDS).toEqual(ACCENT_PRESETS.map((a) => a.id));
    expect(THEME_IDS).toEqual(["auto", "light", "dark"]);
    expect(WALLPAPER_IDS).toEqual(["dawn", "coast", "aurora", "dusk", "forest"]);
  });

  it("has labels, notes and swatches for every choice", () => {
    for (const w of WALLPAPER_PRESETS) {
      expect(w.label.length).toBeGreaterThan(2);
      expect(w.note.length).toBeGreaterThan(5);
    }
    for (const a of ACCENT_PRESETS) {
      expect(a.label.length).toBeGreaterThan(2);
      expect(a.swatch).toMatch(/^#[0-9a-f]{6}$/i);
    }
  });

  it("defines metadata for every category", () => {
    for (const key of ["all", "frequent", "social", "games", "media", "work", "tools", "other"] as const) {
      expect(CATEGORY_META[key].label.length).toBeGreaterThan(1);
      expect(CATEGORY_META[key].hint.length).toBeGreaterThan(3);
    }
  });
});

describe("defaultSettings / normalizeSettings", () => {
  it("returns the calm glass defaults", () => {
    const s = defaultSettings();
    expect(s.onboarded).toBe(false);
    expect(s.wallpaper).toBe("dawn");
    expect(s.theme).toBe("auto");
    expect(s.accent).toBe("frost");
    expect(s.clock24h).toBe(true);
    expect(s.homeClock && s.homeWeather && s.homeControls && s.homeDock).toBe(true);
    expect(s.pinnedApps).toEqual([]);
    expect(s.recentApps).toEqual([]);
    expect(s.city).toBeNull();
    expect(s.weather).toBeNull();
  });

  it("sanitises unknown or corrupted raw values", () => {
    const s = normalizeSettings({
      onboarded: "yes",
      wallpaper: "neon",
      theme: "midnight",
      accent: "lime",
      clock24h: "no",
      homeClock: false,
      pinnedApps: "nope",
      city: { name: "   ", latitude: 400, longitude: 0 },
      weather: { temperatureC: 20 },
    });
    expect(s).toEqual({ ...defaultSettings(), homeClock: false });
  });

  it("handles non-object input", () => {
    expect(normalizeSettings(null)).toEqual(defaultSettings());
    expect(normalizeSettings(42)).toEqual(defaultSettings());
    expect(normalizeSettings([1, 2, 3])).toEqual(defaultSettings());
  });

  it("keeps every supported appearance value", () => {
    for (const wallpaper of WALLPAPER_IDS) {
      expect(normalizeSettings({ wallpaper }).wallpaper).toBe(wallpaper);
    }
    for (const theme of THEME_IDS) {
      expect(normalizeSettings({ theme }).theme).toBe(theme);
    }
    for (const accent of ACCENT_IDS) {
      expect(normalizeSettings({ accent }).accent).toBe(accent);
    }
  });

  it("cleans, deduplicates and caps pinned and recent apps", () => {
    const pinned = ["  ", "a", "a", "b\n", ...Array.from({ length: 20 }, (_, i) => `app-${i}`)];
    const s = normalizeSettings({ pinnedApps: pinned, recentApps: ["x", "x", "y", 7, null] });
    expect(s.pinnedApps).toHaveLength(MAX_PINNED);
    expect(s.pinnedApps[0]).toBe("a");
    expect(s.pinnedApps.some((v) => v.includes("\n"))).toBe(false);
    expect(s.recentApps).toEqual(["x", "y"]);
    expect(MAX_PINNED).toBe(12);
    expect(MAX_RECENT).toBe(12);
  });

  it("accepts a valid city and trims its fields", () => {
    const s = normalizeSettings({
      city: { name: "  Lagos ", region: " Lagos ", country: " Nigeria ", latitude: 6.45, longitude: 3.39 },
    });
    expect(s.city).toEqual(lagos);
  });

  it.each([
    ["blank name", { name: "  ", latitude: 1, longitude: 1 }],
    ["latitude too high", { name: "A", latitude: 91, longitude: 0 }],
    ["latitude too low", { name: "A", latitude: -91, longitude: 0 }],
    ["longitude too high", { name: "A", latitude: 0, longitude: 181 }],
    ["longitude too low", { name: "A", latitude: 0, longitude: -181 }],
    ["NaN coordinate", { name: "A", latitude: Number.NaN, longitude: 0 }],
    ["infinite coordinate", { name: "A", latitude: 0, longitude: Number.POSITIVE_INFINITY }],
    ["string coordinate", { name: "A", latitude: "1", longitude: 0 }],
  ])("drops a city with %s", (_label, city) => {
    expect(normalizeSettings({ city }).city).toBeNull();
  });

  it("keeps a matching weather cache and fills safe humidity bounds", () => {
    const s = normalizeSettings({ city: lagos, weather: weather({ humidity: 180 }) });
    expect(s.weather).not.toBeNull();
    expect(s.weather?.humidity).toBe(100);
    expect(s.weather?.cityName).toBe("Lagos, Nigeria");
  });

  it("drops weather that belongs to another city", () => {
    const s = normalizeSettings({
      city: { ...lagos, name: "Abuja" },
      weather: weather(),
    });
    expect(s.city?.name).toBe("Abuja");
    expect(s.weather).toBeNull();
  });

  it("drops weather without a city", () => {
    const s = normalizeSettings({ city: null, weather: weather() });
    expect(s.weather).toBeNull();
  });

  it.each([
    ["absurd temperature", { temperatureC: 999 }],
    ["absurd wind", { windKmh: 700 }],
    ["negative wind", { windKmh: -1 }],
    ["non-finite temperature", { temperatureC: Number.NaN }],
    ["missing update time", { updatedAt: 0 }],
  ])("drops a cache with %s", (_label, overrides) => {
    const s = normalizeSettings({ city: lagos, weather: weather(overrides) });
    expect(s.weather).toBeNull();
  });

  it("clamps negative humidity to zero", () => {
    const s = normalizeSettings({ city: lagos, weather: weather({ humidity: -20 }) });
    expect(s.weather?.humidity).toBe(0);
  });

  it("normalizes isDay to a boolean defaulting to day", () => {
    const raw = { city: lagos, weather: { ...weather(), isDay: "false" } };
    const s = normalizeSettings(raw);
    expect(s.weather?.isDay).toBe(true);
    const night = normalizeSettings({ city: lagos, weather: weather({ isDay: false }) });
    expect(night.weather?.isDay).toBe(false);
  });
});

// ---------------------------------------------------------------------------
// App categorization and filtering
// ---------------------------------------------------------------------------

describe("categorizeApp", () => {
  it.each([
    ["WhatsApp", "com.whatsapp", "social"],
    ["Telegram Desktop", "org.telegram.desktop", "social"],
    ["Discord", "com.discordapp.Discord", "social"],
    ["Spotify", "com.spotify.music", "media"],
    ["YouTube Music", "com.google.android.apps.youtube.music", "media"],
    ["Netflix", "com.netflix", "media"],
    ["Photos", "Microsoft.Windows.Photos", "media"],
    ["Minecraft Launcher", "com.mojang.minecraftpe", "games"],
    ["Steam", "com.valvesoftware.steam", "games"],
    ["Microsoft Teams", "MSTeams", "work"],
    ["Slack", "com.slack", "work"],
    ["Zoom Workplace", "us.zoom", "work"],
    ["Outlook", "com.microsoft.office.outlook", "work"],
    ["Notion", "com.notion", "work"],
    ["Microsoft Edge", "MSEdge", "tools"],
    ["Google Chrome", "com.google.Chrome", "tools"],
    ["File Explorer", "Microsoft.Windows.Explorer", "tools"],
    ["Windows Terminal", "Microsoft.WindowsTerminal", "tools"],
    ["Calculator", "com.vendor.app1", "tools"],
    ["Settings", "com.vendor.app2", "tools"],
    ["Kite", "org.example.kite", "other"],
    ["", "", "other"],
  ])("classifies %s (%s) as %s", (name, id, expected) => {
    expect(categorizeApp(name, id)).toBe(expected);
  });

  it("prefers media when a title contains both media and tool words", () => {
    expect(categorizeApp("Media Player", "org.videolan.vlc")).toBe("media");
    expect(categorizeApp("Spotify", "com.spotify.music")).toBe("media");
  });

  it("is case insensitive", () => {
    expect(categorizeApp("WHATSAPP", "COM.WHATSAPP")).toBe("social");
    expect(categorizeApp("my SPOTIFY player", "unknown")).toBe("media");
  });
});

describe("indexApps", () => {
  it("trims, deduplicates by id and sorts case-insensitively", () => {
    const apps = indexApps([
      { id: " b ", name: " Zeta ", source: "start_apps" },
      { id: "a", name: "alpha", source: "start_apps" },
      { id: "b", name: "Duplicate", source: "shortcut" },
      { id: "", name: "No id", source: "start_apps" },
      { id: "c", name: "   ", source: "start_apps" },
    ]);
    expect(apps.map((a) => a.name)).toEqual(["alpha", "Zeta"]);
    expect(apps[1].id).toBe("b");
    expect(apps[0].category).toBe("other");
  });

  it("attaches categories to every app", () => {
    expect(indexed.find((a) => a.id === "com.whatsapp")?.category).toBe("social");
    expect(indexed.find((a) => a.id === "com.spotify.music")?.category).toBe("media");
    expect(indexed.find((a) => a.id === "com.microsoft.office.outlook")?.category).toBe("work");
    expect(indexed.find((a) => a.id === "com.king.candycrush")?.category).toBe("games");
    expect(indexed.find((a) => a.id === "org.example.kite")?.category).toBe("other");
  });
});

describe("filterApps / categoriesFor", () => {
  it("returns everything sorted when query is blank and category is all", () => {
    expect(filterApps(indexed, { query: "  ", category: "all", frequent: [] }).map((a) => a.name)).toEqual([
      "Candy Crush",
      "Kite",
      "Outlook",
      "Spotify",
      "WhatsApp",
    ]);
  });

  it("matches names and ids case-insensitively", () => {
    expect(filterApps(indexed, { query: "whats", category: "all", frequent: [] }).map((a) => a.name)).toEqual(["WhatsApp"]);
    expect(filterApps(indexed, { query: "CANDYCRUSH", category: "all", frequent: [] }).map((a) => a.name)).toEqual(["Candy Crush"]);
    expect(filterApps(indexed, { query: "office", category: "all", frequent: [] }).map((a) => a.name)).toEqual(["Outlook"]);
  });

  it("filters by category and frequent list", () => {
    expect(filterApps(indexed, { query: "", category: "media", frequent: [] }).map((a) => a.name)).toEqual(["Spotify"]);
    expect(
      filterApps(indexed, { query: "", category: "frequent", frequent: ["com.whatsapp", "org.example.kite"] }).map((a) => a.name)
    ).toEqual(["Kite", "WhatsApp"]);
    expect(filterApps(indexed, { query: "", category: "frequent", frequent: [] })).toEqual([]);
  });

  it("combines query and category", () => {
    expect(filterApps(indexed, { query: "o", category: "tools", frequent: [] }).map((a) => a.name)).toEqual([]);
    expect(filterApps(indexed, { query: "s", category: "social", frequent: [] }).map((a) => a.name)).toEqual(["WhatsApp"]);
  });

  it("only offers categories that have apps and frequent when recent ids match", () => {
    expect(categoriesFor(indexed, [])).toEqual(["all", "social", "games", "media", "work", "other"]);
    expect(categoriesFor(indexed, ["missing"])).toEqual(["all", "social", "games", "media", "work", "other"]);
    expect(categoriesFor(indexed, ["com.whatsapp", "missing"])).toEqual([
      "all", "frequent", "social", "games", "media", "work", "other",
    ]);
    expect(categoriesFor([], ["com.whatsapp"])).toEqual(["all"]);
  });
});

describe("pinned / recent helpers", () => {
  const apps: AppEntry[] = [
    { id: "a", name: "Alpha", source: "start_apps" },
    { id: "b", name: "Beta", source: "start_apps" },
    { id: "c", name: "Gamma", source: "start_apps" },
  ];

  it("preserves configured order and skips missing ids", () => {
    expect(pinnedEntries(indexed, ["org.example.kite", "gone", "com.whatsapp"]).map((a) => a.name)).toEqual([
      "Kite", "WhatsApp",
    ]);
    expect(recentEntries(apps, ["c", "missing", "a"]).map((a) => a.name)).toEqual(["Gamma", "Alpha"]);
  });

  it("toggles pins and respects the limit", () => {
    expect(togglePinned([], "a")).toEqual(["a"]);
    expect(togglePinned(["a", "b"], "a")).toEqual(["b"]);
    expect(togglePinned(["a"], "   ")).toEqual(["a"]);
    expect(togglePinned(["a"], " b ")).toEqual(["a", "b"]);
    const full = Array.from({ length: MAX_PINNED }, (_, i) => `p${i}`);
    expect(togglePinned(full, "new")).toHaveLength(MAX_PINNED);
    expect(togglePinned(full, "new")).not.toContain("new");
    expect(togglePinned(full, "p0")).not.toContain("p0");
  });

  it("records recents at the front, deduplicated and capped", () => {
    expect(recordRecent([], "a")).toEqual(["a"]);
    expect(recordRecent(["a", "b"], "b")).toEqual(["b", "a"]);
    expect(recordRecent(["a"], "  ")).toEqual(["a"]);
    const many = Array.from({ length: MAX_RECENT }, (_, i) => `r${i}`);
    const next = recordRecent(many, "new");
    expect(next).toHaveLength(MAX_RECENT);
    expect(next[0]).toBe("new");
    expect(next).not.toContain(many[MAX_RECENT - 1]);
  });

  it("filters frequent ids down to installed apps", () => {
    expect(frequentIds(["c", "missing", "a", "b"], apps, 2)).toEqual(["c", "a"]);
    expect(frequentIds(["x"], apps)).toEqual([]);
    expect(frequentIds([], apps)).toEqual([]);
  });
});

// ---------------------------------------------------------------------------
// Weather helpers
// ---------------------------------------------------------------------------

describe("weather helpers", () => {
  it.each([
    [0, "clear"],
    [1, "partly-cloudy"],
    [2, "partly-cloudy"],
    [3, "cloudy"],
    [45, "fog"],
    [48, "fog"],
    [51, "drizzle"],
    [53, "drizzle"],
    [55, "drizzle"],
    [56, "drizzle"],
    [57, "drizzle"],
    [61, "rain"],
    [63, "rain"],
    [65, "rain"],
    [66, "rain"],
    [67, "rain"],
    [80, "rain"],
    [81, "rain"],
    [82, "rain"],
    [71, "snow"],
    [73, "snow"],
    [75, "snow"],
    [77, "snow"],
    [85, "snow"],
    [86, "snow"],
    [95, "thunder"],
    [96, "thunder"],
    [99, "thunder"],
    [42, "unknown"],
    [null, "unknown"],
    [undefined, "unknown"],
    [Number.NaN, "unknown"],
  ])("maps WMO code %s to %s", (code, expected) => {
    expect(weatherCondition(code as number | null | undefined)).toBe(expected);
  });

  it("provides human labels and icon names", () => {
    expect(weatherLabel("clear")).toBe("Clear sky");
    expect(weatherLabel("partly-cloudy")).toBe("Partly cloudy");
    expect(weatherLabel("thunder")).toBe("Thunderstorm");
    expect(weatherLabel("unknown")).toBe("Weather");
    for (const condition of [
      "clear", "partly-cloudy", "cloudy", "fog", "drizzle", "rain", "snow", "thunder", "unknown",
    ] as const) {
      expect(weatherLabel(condition).length).toBeGreaterThan(2);
      expect(weatherIcon(condition).length).toBeGreaterThan(1);
      expect(weatherMood(condition, true)).toBeTruthy();
      expect(weatherMood(condition, false)).toBeTruthy();
    }
    expect(weatherMood("clear", true)).toBe("sunny");
    expect(weatherMood("clear", false)).toBe("clear-night");
    expect(weatherMood("rain", false)).toBe("rain");
  });

  it("formats temperatures and wind defensively", () => {
    expect(formatTemperature(23.4)).toBe("23°");
    expect(formatTemperature(-5.6)).toBe("-6°");
    expect(formatTemperature(null)).toBe("--°");
    expect(formatTemperature(Number.NaN)).toBe("--°");
    expect(formatTemperature(Number.POSITIVE_INFINITY)).toBe("--°");
    expect(formatWind(13.6)).toBe("14 km/h");
    expect(formatWind(0)).toBe("0 km/h");
    expect(formatWind(Number.NaN)).toBe("--");
    expect(formatWind(null)).toBe("--");
  });

  it("detects stale weather with a three hour window", () => {
    const now = 1_700_000_000_000;
    const threeHours = 3 * 60 * 60 * 1000;
    expect(weatherIsStale(0, now)).toBe(true);
    expect(weatherIsStale(-5, now)).toBe(true);
    expect(weatherIsStale(now + 1, now)).toBe(true);
    expect(weatherIsStale(now, now)).toBe(false);
    expect(weatherIsStale(now - threeHours, now)).toBe(false);
    expect(weatherIsStale(now - threeHours - 1, now)).toBe(true);
  });

  it("builds readable city names", () => {
    expect(cityDisplayName(lagos)).toBe("Lagos, Nigeria");
    expect(cityDisplayName({ ...lagos, name: "Paris", region: "Île-de-France", country: "France" })).toBe(
      "Paris, Île-de-France"
    );
    expect(cityDisplayName({ ...lagos, region: "", country: "" })).toBe("Lagos");
    expect(cityDisplayName({ ...lagos, region: "Lagos", country: "  " })).toBe("Lagos");
  });
});

// ---------------------------------------------------------------------------
// Clock, greeting, file and theme helpers
// ---------------------------------------------------------------------------

describe("clock and greeting", () => {
  it("formats 24-hour time and date", () => {
    const date = new Date(2026, 11, 24, 15, 7, 9);
    expect(formatClock(date, true)).toEqual({ time: "15:07", period: "", date: "Thursday, 24 December" });
    expect(formatClock(new Date(2026, 0, 1, 0, 5), true).time).toBe("00:05");
  });

  it("formats 12-hour time with midnight and noon handled", () => {
    const base = new Date(2026, 2, 2, 0, 0).getTime();
    expect(formatClock(new Date(2026, 2, 2, 0, 0), false)).toMatchObject({ time: "12:00", period: "AM" });
    expect(formatClock(new Date(2026, 2, 2, 12, 30), false)).toMatchObject({ time: "12:30", period: "PM" });
    expect(formatClock(new Date(2026, 2, 2, 15, 7), false)).toMatchObject({ time: "3:07", period: "PM" });
    expect(formatClock(new Date(base + 9 * 3600_000 + 5 * 60_000), false)).toMatchObject({
      time: "9:05",
      period: "AM",
    });
  });

  it("greets across the day", () => {
    const at = (hour: number) => new Date(2026, 5, 10, hour, 0);
    expect(greeting(at(3))).toBe("Good night");
    expect(greeting(at(5))).toBe("Good morning");
    expect(greeting(at(11))).toBe("Good morning");
    expect(greeting(at(12))).toBe("Good afternoon");
    expect(greeting(at(16))).toBe("Good afternoon");
    expect(greeting(at(17))).toBe("Good evening");
    expect(greeting(at(21))).toBe("Good evening");
    expect(greeting(at(22))).toBe("Good night");
  });
});

describe("file and path formatting", () => {
  it("formats byte sizes", () => {
    expect(formatBytes(0)).toBe("0 B");
    expect(formatBytes(1023)).toBe("1023 B");
    expect(formatBytes(1024)).toBe("1.0 KB");
    expect(formatBytes(1536)).toBe("1.5 KB");
    expect(formatBytes(10 * 1024)).toBe("10 KB");
    expect(formatBytes(1024 * 1024)).toBe("1.0 MB");
    expect(formatBytes(5.5 * 1024 * 1024 * 1024)).toBe("5.5 GB");
    expect(formatBytes(null)).toBe("—");
    expect(formatBytes(-4)).toBe("—");
    expect(formatBytes(Number.NaN)).toBe("—");
  });

  it("formats relative times for file listings", () => {
    const now = 1_700_000_000_000;
    const seconds = (diff: number) => now / 1000 - diff;
    expect(formatRelativeTime(seconds(10), now)).toBe("Just now");
    expect(formatRelativeTime(seconds(60), now)).toBe("1 min ago");
    expect(formatRelativeTime(seconds(59 * 60), now)).toBe("59 min ago");
    expect(formatRelativeTime(seconds(3600), now)).toBe("1 h ago");
    expect(formatRelativeTime(seconds(25 * 3600), now)).toBe("1 day ago");
    expect(formatRelativeTime(seconds(3 * 24 * 3600), now)).toBe("3 days ago");
    expect(formatRelativeTime(seconds(31 * 24 * 3600), now)).toBe("1 month ago");
    expect(formatRelativeTime(seconds(400 * 24 * 3600), now)).toBe("1 year ago");
    expect(formatRelativeTime(0, now)).toBe("—");
    expect(formatRelativeTime(null, now)).toBe("—");
  });

  it("extracts base names from either path separator", () => {
    expect(baseName("C:\\Users\\sam\\Documents\\plan.txt")).toBe("plan.txt");
    expect(baseName("/home/sam/Pictures/photo.jpg")).toBe("photo.jpg");
    expect(baseName("Desktop")).toBe("Desktop");
  });
});

describe("theme and widgets", () => {
  it("resolves auto theme from the OS preference", () => {
    expect(resolveTheme("dark", false)).toBe("dark");
    expect(resolveTheme("light", true)).toBe("light");
    expect(resolveTheme("auto", true)).toBe("dark");
    expect(resolveTheme("auto", false)).toBe("light");
  });

  it("lists visible home widgets in order and respects toggles", () => {
    const s: DesktopSettings = defaultSettings();
    expect(visibleHomeWidgets(s)).toEqual(["clock", "weather", "controls", "dock"]);
    expect(visibleHomeWidgets({ ...s, homeWeather: false, homeDock: false })).toEqual(["clock", "controls"]);
    expect(visibleHomeWidgets({ ...s, homeClock: false, homeWeather: false, homeControls: false, homeDock: false })).toEqual([]);
  });
});
