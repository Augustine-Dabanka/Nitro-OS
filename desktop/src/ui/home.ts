import {
  cityDisplayName,
  formatClock,
  formatTemperature,
  formatWind,
  greeting,
  pinnedEntries,
  recentEntries,
  visibleHomeWidgets,
  weatherCondition,
  weatherIcon,
  weatherIsStale,
  weatherLabel,
} from "../domain";
import { icon, weatherIconName } from "../icons";
import { PRIMARY_CONTROL_PAGES, type HostPage, type ViewState, HOST_PAGES } from "../state";
import {
  appIconHtml,
  dockAppHtml,
  emptyState,
  esc,
  sectionHeading,
} from "./common";

function clockWidget(state: ViewState): string {
  const clock = formatClock(state.now, state.settings.clock24h);
  const host = state.platform?.hostname;
  return `
    <section class="hero-clock" aria-label="Clock">
      <span class="hero-greeting"><span class="hero-greeting-icon">${icon("sparkles", 18)}</span><span data-clock="greeting">${esc(greeting(state.now))}</span></span>
      <div class="hero-time-row">
        <span class="hero-time" data-clock="time">${esc(clock.time)}</span>
        ${clock.period ? `<span class="hero-period" data-clock="period">${esc(clock.period)}</span>` : `<span class="hero-period" data-clock="period" hidden></span>`}
      </div>
      <span class="hero-date" data-clock="date">${esc(clock.date)}</span>
      <span class="hero-sub">${icon("laptop", 15)}<span>${host ? `NITRO PC on ${esc(host)}` : "NITRO PC · glass remaster"}</span></span>
    </section>`;
}

function weatherWidget(state: ViewState): string {
  const { city, weather } = state.settings;
  const busy = state.weatherBusy;
  if (!city) {
    return `
      <section class="glass weather-card weather-card--empty">
        <div class="weather-empty-text">
          <span class="eyebrow">Weather</span>
          <h2>Live conditions for your city</h2>
          <p>Choose a city to fetch an Open-Meteo forecast. NITRO never reads your location automatically.</p>
        </div>
        <button class="btn btn-primary" type="button" data-action="open-overlay" data-overlay="city">
          ${icon("globe", 16)}<span>Choose city</span>
        </button>
      </section>`;
  }
  const cityName = cityDisplayName(city);
  if (!weather) {
    return `
      <section class="glass weather-card weather-card--empty">
        <div class="weather-empty-text">
          <span class="eyebrow">Weather</span>
          <h2>${esc(cityName)}</h2>
          <p>${busy ? "Fetching the forecast from Open-Meteo…" : "No forecast has been saved for this city yet."}</p>
        </div>
        <div class="weather-actions">
          <button class="btn btn-primary" type="button" data-action="refresh-weather"${busy ? " disabled" : ""}>
            ${icon("refresh", 16)}<span>${busy ? "Fetching…" : "Fetch forecast"}</span>
          </button>
          <button class="btn btn-ghost" type="button" data-action="open-overlay" data-overlay="city">Change city</button>
        </div>
      </section>`;
  }
  const condition = weatherCondition(weather.weatherCode);
  const stale = weatherIsStale(weather.updatedAt, state.now.getTime());
  const iconName = weatherIconName(weatherIcon(condition));
  return `
    <section class="glass weather-card">
      <div class="weather-top">
        <div class="weather-main">
          <span class="weather-glyph${weather.isDay ? "" : " is-night"}">${icon(iconName, 46, 1.5)}</span>
          <div class="weather-reading">
            <span class="weather-temp">${esc(formatTemperature(weather.temperatureC))}</span>
            <span class="weather-cond">${esc(weatherLabel(condition))}</span>
            <span class="weather-city">${icon("pin", 13)}<span>${esc(cityName)}</span></span>
          </div>
        </div>
        <button class="icon-btn" type="button" data-action="refresh-weather" aria-label="Refresh forecast" title="Refresh forecast"${busy ? " disabled" : ""}>
          ${icon("refresh", 18)}
        </button>
      </div>
      <div class="weather-facts">
        <span><b>H</b> ${esc(formatTemperature(weather.highC))}</span>
        <span><b>L</b> ${esc(formatTemperature(weather.lowC))}</span>
        <span><b>Feels</b> ${esc(formatTemperature(weather.feelsLikeC))}</span>
        <span><b>Wind</b> ${esc(formatWind(weather.windKmh))}</span>
        <span><b>Humidity</b> ${Math.round(weather.humidity)}%</span>
      </div>
      <div class="weather-foot">
        <span class="weather-updated">${busy ? "Refreshing…" : stale ? "Forecast is more than 3 hours old" : "Open-Meteo · updated recently"}</span>
        <button class="link-btn" type="button" data-action="open-overlay" data-overlay="city">Change city</button>
      </div>
    </section>`;
}

function controlPage(pageId: string): HostPage | undefined {
  return HOST_PAGES.find((entry) => entry.page === pageId);
}

function controlsWidget(state: ViewState): string {
  const tiles = PRIMARY_CONTROL_PAGES.map((id) => controlPage(id)).filter((p): p is HostPage => Boolean(p));
  return `
    <section class="glass widget-card controls-card">
      <header class="card-head">
        <div>
          <span class="eyebrow">Control panel</span>
          <h2>Quick controls</h2>
        </div>
        <span class="card-head-icon">${icon("controls", 20)}</span>
      </header>
      <div class="control-grid">
        ${tiles
          .map(
            (tile) => `
          <button class="control-tile" type="button" data-action="host-page" data-page="${esc(tile.page)}" title="Open Windows ${esc(tile.label)} settings">
            <span class="control-tile-icon">${icon(tile.icon, 20)}</span>
            <span class="control-tile-label">${esc(tile.label)}</span>
            <span class="control-tile-note">${esc(tile.note)}</span>
          </button>`
          )
          .join("")}
      </div>
      <footer class="card-foot">
        <span class="card-hint">${state.host ? "Opens real Windows Settings pages." : "Preview only: opens real Windows pages in the installed app."}</span>
        <button class="link-btn" type="button" data-action="open-overlay" data-overlay="controls">
          All controls ${icon("arrow-right", 13)}
        </button>
      </footer>
    </section>`;
}

function appsWidget(state: ViewState): string {
  const pinned = pinnedEntries(state.apps, state.settings.pinnedApps);
  const recent = recentEntries(state.apps, state.settings.recentApps)
    .filter((app) => !state.settings.pinnedApps.includes(app.id))
    .slice(0, 5);
  const body = pinned.length
    ? `
      <div class="mini-app-grid">
        ${pinned
          .map(
            (app) => `
          <button class="mini-app" type="button" data-action="launch" data-id="${esc(app.id)}" title="Open ${esc(app.name)}">
            ${appIconHtml(app.name, app.id, "md")}
            <span class="mini-app-name">${esc(app.name)}</span>
          </button>`
          )
          .join("")}
      </div>`
    : `
      <div class="apps-card-empty">
        <span class="apps-card-empty-icon">${icon("pin", 20)}</span>
        <p>Pin apps from the library to keep them one click away on Home.</p>
        <button class="btn btn-soft" type="button" data-action="nav" data-view="library">
          ${icon("apps", 16)}<span>Open app library</span>
        </button>
      </div>`;
  return `
    <section class="glass widget-card pinned-card">
      <header class="card-head">
        <div>
          <span class="eyebrow">Shortcuts</span>
          <h2>${pinned.length ? "Pinned apps" : "Your apps"}</h2>
        </div>
        <button class="link-btn" type="button" data-action="nav" data-view="library">Library ${icon("arrow-right", 13)}</button>
      </header>
      ${body}
      ${
        recent.length
          ? `<div class="recent-strip">
              <span class="recent-label">Recent</span>
              <div class="recent-chips">
                ${recent
                  .map(
                    (app) =>
                      `<button class="recent-chip" type="button" data-action="launch" data-id="${esc(app.id)}">${appIconHtml(app.name, app.id, "sm")}<span>${esc(app.name)}</span></button>`
                  )
                  .join("")}
              </div>
            </div>`
          : ""
      }
    </section>`;
}

function dockWidget(state: ViewState): string {
  const pinned = pinnedEntries(state.apps, state.settings.pinnedApps);
  const recent = pinned.length ? [] : recentEntries(state.apps, state.settings.recentApps);
  const dockApps = (pinned.length ? pinned : recent).slice(0, 7);
  const empty = dockApps.length === 0;
  return `
    <div class="dock-wrap">
      <nav class="dock glass" aria-label="Dock">
        ${dockApps.map((app) => dockAppHtml(app)).join("")}
        ${empty ? `<span class="dock-hint">${icon("pin", 14)}<span>Pin apps to fill your dock</span></span>` : `<span class="dock-divider" aria-hidden="true"></span>`}
        <button class="dock-btn" type="button" data-action="nav" data-view="library" title="Open app library (Ctrl+K)">
          ${icon("apps", 19)}<span>Apps</span>
        </button>
        <button class="dock-btn" type="button" data-action="open-overlay" data-overlay="controls" title="Open control panel">
          ${icon("controls", 19)}<span>Controls</span>
        </button>
      </nav>
    </div>`;
}

export function homeView(state: ViewState): string {
  const widgets = visibleHomeWidgets(state.settings);
  const has = (name: (typeof widgets)[number]) => widgets.includes(name);
  const hasAny = widgets.length > 0;
  if (!hasAny) {
    return `
      <section class="view view-home" data-view="home">
        <div class="home-blank glass">
          ${emptyState(
            "sparkles",
            "Home is clear",
            "Every Home widget is switched off. Turn widgets back on to bring your clock, weather and quick controls back.",
            `<button class="btn btn-primary" type="button" data-action="open-settings" data-tab="home">${icon("controls", 16)}<span>Widget settings</span></button>
             <button class="btn btn-ghost" type="button" data-action="nav" data-view="library">${icon("apps", 16)}<span>Open app library</span></button>`
          )}
        </div>
      </section>`;
  }
  return `
    <section class="view view-home" data-view="home">
      <div class="home-grid">
        <div class="home-primary">
          ${has("clock") ? clockWidget(state) : ""}
          ${has("weather") ? weatherWidget(state) : ""}
        </div>
        <div class="home-side">
          ${has("controls") ? controlsWidget(state) : ""}
          ${appWidgetVisible(state) ? appsWidget(state) : ""}
        </div>
      </div>
      ${has("dock") ? dockWidget(state) : ""}
    </section>`;
}

/** The apps card stays reachable unless Home is completely empty. */
function appWidgetVisible(_state: ViewState): boolean {
  return true;
}

export function notFoundView(): string {
  return `<section class="view">${sectionHeading("NITRO PC", "Nothing here", "That view does not exist.")}</section>`;
}
