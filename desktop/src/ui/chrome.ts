import { formatClock } from "../domain";
import { icon, type IconName } from "../icons";
import { HOST_PAGES, type AppView, type Overlay, type ViewState } from "../state";
import { backdropHtml, brandMark, esc } from "./common";

const NAV_ITEMS: ReadonlyArray<{ view: AppView | "controls"; label: string; icon: IconName }> = [
  { view: "home", label: "Home", icon: "home" },
  { view: "library", label: "Apps", icon: "apps" },
  { view: "workspace", label: "Files", icon: "folder" },
  { view: "controls", label: "Controls", icon: "controls" },
  { view: "settings", label: "Settings", icon: "settings" },
];

export function topbarHtml(state: ViewState): string {
  const mini = formatClock(state.now, state.settings.clock24h);
  const nav = NAV_ITEMS.map((item) => {
    const isControls = item.view === "controls";
    const active = isControls ? state.overlay === "controls" : state.view === item.view && state.overlay !== "controls";
    const attrs = isControls
      ? `data-action="open-overlay" data-overlay="controls"`
      : `data-action="nav" data-view="${item.view}"`;
    return `
      <button class="topnav-btn${active ? " is-active" : ""}" type="button" ${attrs} aria-current="${active ? "page" : "false"}" title="${esc(item.label)}">
        ${icon(item.icon, 17)}<span class="topnav-label">${esc(item.label)}</span>
      </button>`;
  }).join("");

  return `
    <header class="topbar">
      <button class="brand-btn" type="button" data-action="nav" data-view="home" title="NITRO PC home">
        ${brandMark()}
      </button>
      <nav class="topnav glass" aria-label="Primary">${nav}</nav>
      <div class="topbar-right">
        ${
          state.host
            ? ""
            : `<span class="badge badge-preview" title="Browser preview — Windows host features are unavailable here.">${icon("globe", 13)}<span>Browser preview</span></span>`
        }
        <span class="clock-chip glass" title="${esc(mini.date)}">
          ${icon("clock", 15)}<span data-clock="mini">${esc(mini.time)}${mini.period ? ` ${esc(mini.period)}` : ""}</span>
        </span>
      </div>
    </header>`;
}

function overlayHeader(eyebrow: string, titleId: string, title: string, note: string, closeLabel: string): string {
  return `
    <header class="modal-head">
      <div class="modal-head-text">
        <span class="eyebrow">${esc(eyebrow)}</span>
        <h2 id="${esc(titleId)}">${esc(title)}</h2>
        <p>${esc(note)}</p>
      </div>
      <button class="icon-btn" type="button" data-action="close-overlay" aria-label="${esc(closeLabel)}" title="${esc(closeLabel)}">${icon("close", 18)}</button>
    </header>`;
}

function controlsOverlay(state: ViewState): string {
  const tiles = HOST_PAGES.map(
    (page) => `
    <button class="control-tile control-tile--lg" type="button" data-action="host-page" data-page="${esc(page.page)}" title="Open Windows ${esc(page.label)} settings">
      <span class="control-tile-icon">${icon(page.icon, 22)}</span>
      <span class="control-tile-text">
        <span class="control-tile-label">${esc(page.label)}</span>
        <span class="control-tile-note">${esc(page.note)}</span>
      </span>
      <span class="control-tile-go">${icon("external", 14)}</span>
    </button>`
  ).join("");
  return `
    <div class="overlay-layer" data-overlay="controls">
      <div class="overlay-backdrop" data-action="overlay-backdrop"></div>
      <section class="modal glass controls-modal" role="dialog" aria-modal="true" aria-labelledby="controls-title">
        ${overlayHeader(
          "Windows quick controls",
          "controls-title",
          "Control panel",
          "These open the real Windows Settings app on a fixed allowlist of pages. NITRO never fakes switches or changes radios itself.",
          "Close control panel"
        )}
        <div class="controls-grid controls-grid--modal">${tiles}</div>
        <footer class="modal-foot">
          <span class="modal-hint">${state.host ? "Opened with ms-settings: links in Windows Settings." : "Preview only: these buttons explain that Windows is unavailable here."}</span>
          <button class="btn btn-soft btn-small" type="button" data-action="open-settings" data-tab="system">${icon("settings", 15)}<span>System info</span></button>
        </footer>
      </section>
    </div>`;
}

function cityOverlay(state: ViewState): string {
  const query = state.cityQuery.trim();
  let results: string;
  if (state.cityBusy) {
    results = `<div class="city-status" role="status"><span class="spinner" aria-hidden="true"></span><span>Searching Open-Meteo for “${esc(query)}”…</span></div>`;
  } else if (state.cityError) {
    results = `<div class="city-status city-status--error" role="alert">${icon("info", 18)}<span>${esc(state.cityError)}</span></div>`;
  } else if (state.cityResults.length > 0) {
    results = state.cityResults
      .map(
        (city, index) => `
      <button class="city-result" type="button" role="option" data-action="pick-city" data-index="${index}">
        <span class="city-result-icon">${icon("pin", 17)}</span>
        <span class="city-result-text">
          <strong>${esc(city.name)}</strong>
          <span>${esc([city.region, city.country].filter(Boolean).join(", ") || "Coordinates " + city.latitude.toFixed(2) + ", " + city.longitude.toFixed(2))}</span>
        </span>
        <span class="city-result-go">${icon("arrow-right", 15)}</span>
      </button>`
      )
      .join("");
  } else if (state.citySearched && query.length >= 2) {
    results = `<div class="city-status">${icon("search", 18)}<span>No cities matched “${esc(query)}”. Try a different spelling or a nearby larger town.</span></div>`;
  } else {
    results = `<div class="city-status">${icon("globe", 18)}<span>Type at least two letters to search cities worldwide.</span></div>`;
  }
  return `
    <div class="overlay-layer" data-overlay="city">
      <div class="overlay-backdrop" data-action="overlay-backdrop"></div>
      <section class="modal glass city-modal" role="dialog" aria-modal="true" aria-labelledby="city-title">
        ${overlayHeader(
          "Open-Meteo geocoding",
          "city-title",
          "Choose a city",
          "Search by city name. NITRO uses this only for the weather widget and never reads your location.",
          "Close city picker"
        )}
        <form class="city-form" data-form="city" autocomplete="off">
          <span class="search-icon">${icon("search", 18)}</span>
          <input id="city-search" data-focus="city-search" data-search="city" type="text" value="${esc(state.cityQuery)}"
            placeholder="Start typing a city, e.g. Lagos" aria-label="Search for a city" autocomplete="off" spellcheck="false" />
          <button class="btn btn-primary btn-small" type="submit"${state.cityBusy || query.length < 2 ? " disabled" : ""}>
            ${state.cityBusy ? "Searching…" : "Search"}
          </button>
        </form>
        <div class="city-results" role="listbox" aria-label="City results">${results}</div>
        <footer class="modal-foot">
          <span class="modal-hint">Choosing a city saves it and fetches a fresh forecast right away.</span>
        </footer>
      </section>
    </div>`;
}

export function overlayHtml(state: ViewState): string {
  if (state.overlay === "controls") return controlsOverlay(state);
  if (state.overlay === "city") return cityOverlay(state);
  return "";
}

const TOAST_ICONS: Record<string, IconName> = {
  info: "info",
  success: "check",
  error: "info",
};

export function toastsHtml(state: ViewState): string {
  if (!state.toasts.length) return `<div class="toast-stack" aria-live="polite"></div>`;
  return `
    <div class="toast-stack" aria-live="polite">
      ${state.toasts
        .map(
          (toast) => `
        <div class="toast glass toast--${esc(toast.tone)}" role="${toast.tone === "error" ? "alert" : "status"}">
          <span class="toast-icon">${icon(TOAST_ICONS[toast.tone] ?? "info", 17)}</span>
          <span class="toast-text">${esc(toast.message)}</span>
          <button class="toast-close" type="button" data-action="dismiss-toast" data-id="${toast.id}" aria-label="Dismiss notification">${icon("close", 14)}</button>
        </div>`
        )
        .join("")}
    </div>`;
}

export function bootHtml(): string {
  return `
    <div class="boot" role="status" aria-live="polite">
      <div class="boot-mark">${icon("spark", 30)}</div>
      <strong>NITRO PC</strong>
      <p>Warming the glass…</p>
    </div>`;
}

export function shellHtml(state: ViewState, viewHtml: string): string {
  return `
    <div class="app-shell" data-view="${esc(state.view)}"${state.overlay !== "none" ? ` data-overlay="${esc(state.overlay)}"` : ""}>
      ${backdropHtml()}
      ${topbarHtml(state)}
      <main class="stage" id="stage">${viewHtml}</main>
      ${overlayHtml(state)}
      ${toastsHtml(state)}
    </div>`;
}

export type { Overlay };
