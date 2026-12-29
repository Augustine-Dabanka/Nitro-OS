import {
  ACCENT_PRESETS,
  CATEGORY_META,
  MAX_PINNED,
  THEME_OPTIONS,
  WALLPAPER_PRESETS,
  cityDisplayName,
  formatTemperature,
  formatWind,
  pinnedEntries,
  recentEntries,
  weatherCondition,
  weatherIcon,
  weatherIsStale,
  weatherLabel,
} from "../domain";
import { icon, weatherIconName, type IconName } from "../icons";
import { sceneDataUri } from "../scenes";
import { HOST_PAGES, type SettingsTab, type ViewState } from "../state";
import { appIconHtml, esc, sectionHeading, switchRow, updatedLabel } from "./common";

const TABS: ReadonlyArray<{ id: SettingsTab; label: string; note: string; icon: IconName }> = [
  { id: "appearance", label: "Appearance", note: "Glass, wallpaper, colour", icon: "palette" },
  { id: "home", label: "Home widgets", note: "Clock, weather, dock", icon: "home" },
  { id: "apps", label: "Apps", note: "Pinned and recent", icon: "apps" },
  { id: "weather", label: "Weather", note: "City and forecast", icon: "weather" },
  { id: "system", label: "System", note: "Host, startup, about", icon: "laptop" },
];

function card(title: string, note: string, body: string, extraClass = ""): string {
  return `
    <section class="glass settings-card${extraClass ? ` ${extraClass}` : ""}">
      <header class="settings-card-head">
        <h2>${esc(title)}</h2>
        <p>${esc(note)}</p>
      </header>
      ${body}
    </section>`;
}

function appearanceTab(state: ViewState): string {
  const { settings } = state;
  const wallpapers = WALLPAPER_PRESETS.map((w) => {
    const selected = settings.wallpaper === w.id;
    const bg = sceneDataUri(w.id).replace(/"/g, "&quot;");
    return `
      <button class="wallpaper-card${selected ? " is-selected" : ""}" type="button" data-action="set-wallpaper"
        data-id="${esc(w.id)}" aria-pressed="${selected}" title="${esc(w.note)}">
        <span class="wallpaper-thumb" style="background-image:${bg}">
          <span class="wallpaper-check">${icon("check", 13, 2.4)}</span>
        </span>
        <span class="wallpaper-text">
          <span class="wallpaper-label">${esc(w.label)}</span>
          <span class="wallpaper-note">${esc(w.note)}</span>
        </span>
      </button>`;
  }).join("");

  const themes = THEME_OPTIONS.map((t) => {
    const selected = settings.theme === t.id;
    return `
      <button class="seg-btn${selected ? " is-selected" : ""}" type="button" data-action="set-theme"
        data-value="${esc(t.id)}" aria-pressed="${selected}" title="${esc(t.note)}">
        <span class="seg-label">${esc(t.label)}</span>
        <span class="seg-note">${esc(t.note)}</span>
      </button>`;
  }).join("");

  const accents = ACCENT_PRESETS.map((a) => {
    const selected = settings.accent === a.id;
    return `
      <button class="accent-btn${selected ? " is-selected" : ""}" type="button" data-action="set-accent"
        data-value="${esc(a.id)}" aria-pressed="${selected}" title="${esc(a.note)}">
        <span class="accent-swatch" style="--swatch:${esc(a.swatch)}">${selected ? icon("check", 13, 2.6) : ""}</span>
        <span class="accent-label">${esc(a.label)}</span>
      </button>`;
  }).join("");

  return `
    ${card(
      "Scenic wallpapers",
      "Every scene is drawn as a lightweight SVG backdrop and tints the glass panels above it.",
      `<div class="wallpaper-grid">${wallpapers}</div>`
    )}
    <div class="settings-two-col">
      ${card("Theme", "Auto follows your Windows app appearance.", `<div class="seg-row seg-row--col">${themes}</div>`)}
      ${card("Accent colour", "Used for highlights, switches and active states.", `<div class="accent-row">${accents}</div>`)}
    </div>
    ${card(
      "Glass & transparency",
      "Control how much of the wallpaper shows through the frosted panels.",
      switchRow(
        "reduceTransparency",
        "Reduce transparency",
        "Use calmer, more solid panels when the blurred glass is hard to read.",
        settings.reduceTransparency,
        "shield"
      ) +
        `<div class="glass-sample" aria-hidden="true">
          <span class="glass-sample-kicker">Glass preview</span>
          <span class="glass-sample-title">${esc(WALLPAPER_PRESETS.find((w) => w.id === settings.wallpaper)?.label ?? "Alpine Dawn")}</span>
          <span class="glass-sample-note">Tinted by the scene behind it · ${esc(ACCENT_PRESETS.find((a) => a.id === settings.accent)?.label ?? "Frost")} accent</span>
        </div>`
    )}`;
}

function homeTab(state: ViewState): string {
  const s = state.settings;
  return `
    ${card(
      "Home widgets",
      "Choose what shows on Home. Changes apply immediately.",
      switchRow("homeClock", "Clock", "Large live time, greeting and date over the scene.", s.homeClock, "clock") +
        switchRow("homeWeather", "Weather", "Live Open-Meteo conditions for your chosen city.", s.homeWeather, "weather") +
        switchRow("homeControls", "Quick controls", "One-click shortcuts to real Windows settings pages.", s.homeControls, "controls") +
        switchRow("homeDock", "Dock", "Floating dock with your pinned apps, library and controls.", s.homeDock, "apps")
    )}
    ${card(
      "Clock",
      "How the Home clock reads.",
      switchRow("clock24h", "24-hour clock", "Show 15:07 instead of 3:07 PM.", s.clock24h, "clock")
    )}
    <div class="settings-actions">
      <button class="btn btn-soft" type="button" data-action="nav" data-view="home">${icon("home", 16)}<span>Back to Home</span></button>
    </div>`;
}

function appsTab(state: ViewState): string {
  const pinned = pinnedEntries(state.apps, state.settings.pinnedApps);
  const hiddenPins = state.settings.pinnedApps.length - pinned.length;
  const recent = recentEntries(state.apps, state.settings.recentApps);
  const pinnedBody = pinned.length
    ? `<div class="manage-list">
        ${pinned
          .map(
            (app) => `
          <div class="manage-row">
            ${appIconHtml(app.name, app.id, "sm")}
            <span class="manage-text"><span class="manage-name">${esc(app.name)}</span><span class="manage-note">${esc(CATEGORY_META[app.category].label)}</span></span>
            <button class="icon-btn icon-btn--small" type="button" data-action="toggle-pin" data-id="${esc(app.id)}" title="Unpin ${esc(app.name)}" aria-label="Unpin ${esc(app.name)}">${icon("close", 15)}</button>
          </div>`
          )
          .join("")}
      </div>
      ${hiddenPins > 0 ? `<p class="settings-hint">${hiddenPins} more pinned shortcut${hiddenPins === 1 ? "" : "s"} ${hiddenPins === 1 ? "is" : "are"} not in the current app list, so ${hiddenPins === 1 ? "it stays" : "they stay"} hidden until ${hiddenPins === 1 ? "that app returns" : "those apps return"}.</p>` : ""}
      <div class="settings-actions">
        <button class="btn btn-ghost btn-danger" type="button" data-action="clear-pins">${icon("trash", 15)}<span>Clear pinned apps</span></button>
      </div>`
    : `<p class="settings-hint">Nothing is pinned yet. Open the library and use the pin button on any app card to add it to Home and the dock.</p>
       ${hiddenPins > 0 ? `<p class="settings-hint">${hiddenPins} pinned shortcut${hiddenPins === 1 ? "" : "s"} not in the current app list.</p>` : ""}`;

  const recentBody = recent.length
    ? `<div class="recent-chips recent-chips--wrap">
        ${recent
          .map(
            (app) =>
              `<button class="recent-chip" type="button" data-action="launch" data-id="${esc(app.id)}">${appIconHtml(app.name, app.id, "sm")}<span>${esc(app.name)}</span></button>`
          )
          .join("")}
      </div>
      <div class="settings-actions">
        <button class="btn btn-ghost btn-danger" type="button" data-action="clear-recents">${icon("trash", 15)}<span>Clear recent apps</span></button>
      </div>`
    : `<p class="settings-hint">Apps you open from NITRO PC show up here and in the library's Recent category.</p>`;

  return `
    ${card(
      "App library",
      state.host
        ? "Apps are discovered from your Windows Start Menu. Launching hands off to Explorer."
        : "Browser preview: the sample library is shown so you can try pinning and browsing. The installed app lists your real Windows Start Menu.",
      `<div class="settings-actions settings-actions--top">
        <button class="btn btn-soft" type="button" data-action="nav" data-view="library">${icon("apps", 16)}<span>Open app library</span></button>
        ${
          state.host
            ? `<button class="btn btn-ghost" type="button" data-action="refresh-apps"${state.appsRefreshing ? " disabled" : ""}>${icon("refresh", 15)}<span>${state.appsRefreshing ? "Refreshing…" : "Refresh Start Menu apps"}</span></button>`
            : ""
        }
      </div>
      <p class="settings-hint">${state.apps.length} app${state.apps.length === 1 ? "" : "s"} available · up to ${MAX_PINNED} pinned.</p>`
    )}
    ${card("Pinned apps", "Your pins appear on Home, in the dock and in the library's Recent category.", pinnedBody)}
    ${card("Recent apps", "A short list of apps you launched from NITRO PC.", recentBody)}`;
}

function weatherTab(state: ViewState): string {
  const { city, weather } = state.settings;
  const busy = state.weatherBusy;
  const cityText = city ? cityDisplayName(city) : "No city selected";
  const facts = weather
    ? (() => {
        const condition = weatherCondition(weather.weatherCode);
        const stale = weatherIsStale(weather.updatedAt, state.now.getTime());
        return `
          <div class="weather-summary">
            <div class="weather-summary-main">
              ${icon(weatherIconName(weatherIcon(condition)), 38, 1.5)}
              <span class="weather-summary-temp">${esc(formatTemperature(weather.temperatureC))}</span>
              <span class="weather-summary-text">
                <strong>${esc(weatherLabel(condition))} in ${esc(weather.cityName)}</strong>
                <span>${esc(updatedLabel(weather.updatedAt))} · Open-Meteo</span>
              </span>
            </div>
            <div class="weather-facts weather-facts--wrap">
              <span><b>Feels</b> ${esc(formatTemperature(weather.feelsLikeC))}</span>
              <span><b>High</b> ${esc(formatTemperature(weather.highC))}</span>
              <span><b>Low</b> ${esc(formatTemperature(weather.lowC))}</span>
              <span><b>Wind</b> ${esc(formatWind(weather.windKmh))}</span>
              <span><b>Humidity</b> ${Math.round(weather.humidity)}%</span>
            </div>
            ${stale ? `<p class="settings-hint settings-hint--warn">${icon("clock", 14)}<span>This forecast is more than three hours old. Refresh it for current conditions.</span></p>` : ""}
          </div>`;
      })()
    : `<p class="settings-hint">${city ? "No forecast saved for this city yet. Fetch one to show live conditions on Home." : "Pick a city to enable the weather widget. Your location is never read automatically."}</p>`;
  return `
    ${card(
      "City",
      "Weather comes straight from Open-Meteo on this PC. No account, no location permission.",
      `<div class="weather-city-row">
        <span class="weather-city-badge">${icon("pin", 17)}<span>${esc(cityText)}</span></span>
      </div>
      <div class="settings-actions">
        <button class="btn btn-primary" type="button" data-action="open-overlay" data-overlay="city">
          ${icon("globe", 16)}<span>${city ? "Change city" : "Choose city"}</span>
        </button>
        <button class="btn btn-soft" type="button" data-action="refresh-weather"${!city || busy ? " disabled" : ""}>
          ${icon("refresh", 16)}<span>${busy ? "Fetching…" : "Refresh forecast"}</span>
        </button>
      </div>
      ${facts}`
    )}
    <div class="settings-card settings-card--plain">
      ${icon("info", 15)}
      <p>Weather data by <a href="https://open-meteo.com/" target="_blank" rel="noreferrer noopener">Open-Meteo.com</a> (CC BY 4.0). Forecasts are cached with your settings so Home still shows the last reading offline.</p>
    </div>`;
}

function systemTab(state: ViewState): string {
  const platform = state.platform;
  const auto = state.autostart;
  const autoSupported = state.host && (auto?.supported ?? false);
  const autoOn = Boolean(auto?.enabled);
  const autoNote = !state.host
    ? "Available in the installed Windows build. It adds NITRO PC to your own Windows startup (HKCU Run) and can be turned off here at any time."
    : auto?.message ?? (autoSupported ? "Adds NITRO PC to your own Windows startup (HKCU Run)." : "Autostart is not available in this build.");
  const infoRows: Array<[string, string]> = [
    ["Mode", state.host ? "Installed app · Tauri host" : "Browser preview · no Windows access"],
    ["Platform", platform ? `${platform.os} · ${platform.arch} · ${platform.family}` : "Not connected"],
    ["Device", platform?.hostname || "—"],
    ["Version", platform ? `v${platform.appVersion}${platform.debug ? " · debug build" : ""}` : "v0.4.0 · preview"],
  ];
  const links = HOST_PAGES.map(
    (page) => `
      <button class="host-link" type="button" data-action="host-page" data-page="${esc(page.page)}" title="Open Windows ${esc(page.label)} settings">
        ${icon(page.icon, 17)}<span>${esc(page.label)}</span>
      </button>`
  ).join("");

  return `
    ${card(
      "This PC",
      "Facts about where NITRO PC is running right now.",
      `<dl class="info-list">
        ${infoRows.map(([label, value]) => `<div class="info-row"><dt>${esc(label)}</dt><dd>${esc(value)}</dd></div>`).join("")}
      </dl>
      ${state.host ? "" : `<p class="settings-hint">${icon("info", 14)}<span>This browser preview cannot list Start Menu apps, open folders, read settings files or launch Windows pages. Every one of those stays clearly unavailable here.</span></p>`}`
    )}
    ${card(
      "Start with Windows",
      "Turn NITRO PC into an optional Windows launcher at sign-in.",
      `<div class="setting-row">
        <span class="setting-row-icon">${icon("power", 18)}</span>
        <span class="setting-row-text">
          <span class="setting-row-title">${autoOn ? "Autostart is on" : "Autostart is off"}</span>
          <span class="setting-row-note">${esc(autoNote)}</span>
        </span>
        <button class="btn ${autoOn ? "btn-soft" : "btn-primary"} btn-small" type="button" data-action="toggle-autostart"
          ${!autoSupported || state.autostartBusy ? "disabled" : ""}>
          ${state.autostartBusy ? "Working…" : autoOn ? "Turn off" : "Turn on"}
        </button>
      </div>
      ${autoOn && auto?.target ? `<p class="settings-hint settings-hint--mono">${icon("info", 14)}<span>${esc(auto.target)}</span></p>` : ""}`
    )}
    ${card(
      "Windows settings pages",
      "These buttons open the real Windows Settings app on a fixed allowlist of pages. NITRO never toggles Wi-Fi, Bluetooth or power itself.",
      `<div class="host-links">${links}</div>`
    )}
    ${card(
      "Settings file",
      "Appearance, pins, city and cached weather live in one small JSON file.",
      `<div class="settings-actions settings-actions--top">
        <button class="btn btn-soft" type="button" data-action="open-config-dir"${state.host ? "" : " disabled"}>
          ${icon("folder", 16)}<span>Open config folder</span>
        </button>
        <button class="btn btn-ghost" type="button" data-action="replay-onboarding">${icon("sparkles", 16)}<span>Replay welcome tour</span></button>
      </div>
      ${state.host ? "" : `<p class="settings-hint">The config folder button is available in the installed app.</p>`}`
    )}`;
}

export function settingsView(state: ViewState): string {
  const tab = state.settingsTab;
  const body =
    tab === "home"
      ? homeTab(state)
      : tab === "apps"
        ? appsTab(state)
        : tab === "weather"
          ? weatherTab(state)
          : tab === "system"
            ? systemTab(state)
            : appearanceTab(state);
  return `
    <section class="view view-settings" data-view="settings">
      ${sectionHeading("Personalise", "Settings", "Shape the glass, choose what lives on Home and see exactly what NITRO can reach on this PC.")}
      <div class="settings-layout">
        <nav class="glass settings-rail" aria-label="Settings sections">
          ${TABS.map(
            (t) => `
            <button class="settings-tab${t.id === tab ? " is-active" : ""}" type="button" data-action="settings-tab"
              data-tab="${esc(t.id)}" aria-current="${t.id === tab ? "true" : "false"}">
              <span class="settings-tab-icon">${icon(t.icon, 18)}</span>
              <span class="settings-tab-text"><span class="settings-tab-label">${esc(t.label)}</span><span class="settings-tab-note">${esc(t.note)}</span></span>
            </button>`
          ).join("")}
        </nav>
        <div class="settings-body">${body}</div>
      </div>
    </section>`;
}
