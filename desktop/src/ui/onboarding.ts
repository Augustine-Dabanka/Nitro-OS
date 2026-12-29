import {
  ACCENT_PRESETS,
  THEME_OPTIONS,
  WALLPAPER_PRESETS,
  cityDisplayName,
  formatClock,
  greeting,
} from "../domain";
import { icon, type IconName } from "../icons";
import { sceneDataUri } from "../scenes";
import type { ViewState } from "../state";
import { backdropHtml, brandMark, esc } from "./common";

export const ONBOARDING_STEPS = 4;
const STEP_LABELS = ["Welcome", "Look", "Weather", "Ready"] as const;

const FEATURES: ReadonlyArray<{ icon: IconName; title: string; body: string }> = [
  { icon: "sparkles", title: "Scenic glass Home", body: "A live clock, weather and quick controls floating over hand-drawn scenes." },
  { icon: "apps", title: "Start-Menu library", body: "Every Windows app, grouped into calm categories with instant search and pins." },
  { icon: "folder", title: "File workspace", body: "Browse your user folders and open them in Explorer without leaving the flow." },
  { icon: "shield", title: "Honest host controls", body: "Real Windows settings pages and autostart — clearly labelled, never faked." },
];

function topBar(state: ViewState, step: number, showSkip: boolean): string {
  return `
    <header class="onboarding-top">
      ${brandMark()}
      <span class="onboarding-step-label">Step ${step + 1} of ${ONBOARDING_STEPS} · ${esc(STEP_LABELS[step])}</span>
      ${
        showSkip
          ? `<button class="link-btn onboarding-skip" type="button" data-action="onboarding-skip">Skip tour</button>`
          : `<span class="onboarding-host-chip">${state.host ? icon("laptop", 14) + "<span>Windows host connected</span>" : icon("globe", 14) + "<span>Browser preview</span>"}</span>`
      }
    </header>`;
}

function welcomeStep(state: ViewState): string {
  const clock = formatClock(state.now, true);
  return `
    <div class="onboarding-split">
      <div class="onboarding-copy">
        <span class="eyebrow">Welcome to the remaster</span>
        <h1>Your PC,<br/><span class="grad-text">behind glass.</span></h1>
        <p class="onboarding-lead">NITRO PC is a calm launcher for Windows: a scenic glass Home, a Start-Menu style app library, a simple file workspace and quick controls that hand off to the real Windows settings pages.</p>
        <div class="feature-grid">
          ${FEATURES.map(
            (f) => `
            <div class="feature-card glass">
              <span class="feature-icon">${icon(f.icon, 19)}</span>
              <span class="feature-text"><strong>${esc(f.title)}</strong><span>${esc(f.body)}</span></span>
            </div>`
          ).join("")}
        </div>
      </div>
      <div class="onboarding-preview glass">
        <span class="eyebrow">Live preview</span>
        <span class="onboarding-preview-greeting">${esc(greeting(state.now))}</span>
        <span class="onboarding-preview-time" data-clock="time">${esc(clock.time)}</span>
        <span class="onboarding-preview-date" data-clock="date">${esc(clock.date)}</span>
        <div class="onboarding-preview-row">
          <span class="preview-chip">${icon("weather", 15)}<span>Live weather</span></span>
          <span class="preview-chip">${icon("controls", 15)}<span>Quick controls</span></span>
          <span class="preview-chip">${icon("apps", 15)}<span>Pinned apps</span></span>
        </div>
        <p class="onboarding-preview-note">${state.host ? "Connected to Windows on this PC." : "You're in the browser preview. Host features are marked clearly and stay unavailable until you open the installed app."}</p>
      </div>
    </div>`;
}

function lookStep(state: ViewState): string {
  const { settings } = state;
  const wallpapers = WALLPAPER_PRESETS.map((w) => {
    const selected = settings.wallpaper === w.id;
    const bg = sceneDataUri(w.id).replace(/"/g, "&quot;");
    return `
      <button class="wallpaper-card wallpaper-card--sm${selected ? " is-selected" : ""}" type="button" data-action="set-wallpaper"
        data-id="${esc(w.id)}" aria-pressed="${selected}" title="${esc(w.note)}">
        <span class="wallpaper-thumb" style="background-image:${bg}"><span class="wallpaper-check">${icon("check", 13, 2.4)}</span></span>
        <span class="wallpaper-text"><span class="wallpaper-label">${esc(w.label)}</span><span class="wallpaper-note">${esc(w.note)}</span></span>
      </button>`;
  }).join("");
  const themes = THEME_OPTIONS.map((t) => {
    const selected = settings.theme === t.id;
    return `<button class="seg-btn${selected ? " is-selected" : ""}" type="button" data-action="set-theme" data-value="${esc(t.id)}" aria-pressed="${selected}">
      <span class="seg-label">${esc(t.label)}</span><span class="seg-note">${esc(t.note)}</span></button>`;
  }).join("");
  const accents = ACCENT_PRESETS.map((a) => {
    const selected = settings.accent === a.id;
    return `<button class="accent-btn${selected ? " is-selected" : ""}" type="button" data-action="set-accent" data-value="${esc(a.id)}" aria-pressed="${selected}" title="${esc(a.note)}">
      <span class="accent-swatch" style="--swatch:${esc(a.swatch)}">${selected ? icon("check", 13, 2.6) : ""}</span><span class="accent-label">${esc(a.label)}</span></button>`;
  }).join("");
  return `
    <div class="onboarding-section">
      <span class="eyebrow">Make it yours</span>
      <h1>Pick a scene and a <span class="grad-text">mood.</span></h1>
      <p class="onboarding-lead">The backdrop tints every glass panel in real time. You can change any of this later in Settings.</p>
      <h3 class="onboarding-sub">Wallpaper</h3>
      <div class="wallpaper-grid">${wallpapers}</div>
      <div class="onboarding-two-col">
        <div>
          <h3 class="onboarding-sub">Theme</h3>
          <div class="seg-row seg-row--col">${themes}</div>
        </div>
        <div>
          <h3 class="onboarding-sub">Accent</h3>
          <div class="accent-row">${accents}</div>
          <p class="onboarding-tip">${icon("info", 14)}<span>Auto theme follows whether Windows is set to light or dark.</span></p>
        </div>
      </div>
    </div>`;
}

function weatherStep(state: ViewState): string {
  const city = state.settings.city;
  const busy = state.weatherBusy;
  return `
    <div class="onboarding-section">
      <span class="eyebrow">Optional</span>
      <h1>Want weather on <span class="grad-text">Home?</span></h1>
      <p class="onboarding-lead">Pick a city and NITRO fetches a live forecast straight from Open-Meteo. Your location is never read automatically, and you can skip this and add a city later.</p>
      <div class="glass onboarding-city-card">
        <span class="onboarding-city-icon">${icon("globe", 24)}</span>
        <div class="onboarding-city-text">
          <strong>${city ? esc(cityDisplayName(city)) : "No city selected yet"}</strong>
          <span>${city ? "NITRO will show this city's conditions, high and low, wind and humidity on Home." : "Choose any city in the world — a searchable list powered by Open-Meteo geocoding."}</span>
        </div>
        <div class="onboarding-city-actions">
          <button class="btn btn-primary" type="button" data-action="open-overlay" data-overlay="city">
            ${icon("search", 16)}<span>${city ? "Change city" : "Choose city"}</span>
          </button>
          ${
            city
              ? `<button class="btn btn-soft" type="button" data-action="refresh-weather"${busy ? " disabled" : ""}>
                  ${icon("refresh", 16)}<span>${busy ? "Fetching…" : "Fetch forecast"}</span>
                </button>`
              : ""
          }
        </div>
      </div>
      <p class="onboarding-tip">${icon("info", 14)}<span>No city is fine too. The weather widget simply waits until you pick one in Settings.</span></p>
    </div>`;
}

function readyStep(state: ViewState): string {
  const { settings } = state;
  const wallpaper = WALLPAPER_PRESETS.find((w) => w.id === settings.wallpaper);
  const theme = THEME_OPTIONS.find((t) => t.id === settings.theme);
  const accent = ACCENT_PRESETS.find((a) => a.id === settings.accent);
  const rows: Array<[string, string]> = [
    ["Wallpaper", wallpaper?.label ?? settings.wallpaper],
    ["Theme", theme ? `${theme.label} · ${theme.note.toLowerCase()}` : settings.theme],
    ["Accent", accent?.label ?? settings.accent],
    ["Weather", settings.city ? cityDisplayName(settings.city) : "Not set yet — add it in Settings › Weather"],
    ["Host", state.host ? "Connected to Windows" : "Browser preview — host actions stay clearly unavailable"],
  ];
  return `
    <div class="onboarding-section onboarding-section--ready">
      <span class="eyebrow">Ready</span>
      <h1>You're all <span class="grad-text">set.</span></h1>
      <p class="onboarding-lead">${state.host
        ? "NITRO PC is connected to Windows. Start Menu apps, folder browsing, real settings pages and optional autostart are ready on Home and in Settings."
        : "You've finished the tour in the browser preview. Open the installed NITRO PC build on Windows to connect the Start Menu, folders, settings pages and autostart."}</p>
      <div class="glass onboarding-summary">
        <dl class="info-list">
          ${rows.map(([label, value]) => `<div class="info-row"><dt>${esc(label)}</dt><dd>${esc(value)}</dd></div>`).join("")}
        </dl>
      </div>
      <div class="onboarding-tips">
        <span class="preview-chip">${icon("search", 14)}<span>Ctrl K jumps to app search</span></span>
        <span class="preview-chip">${icon("controls", 14)}<span>Esc closes overlays</span></span>
        <span class="preview-chip">${icon("settings", 14)}<span>Ctrl , opens Settings</span></span>
      </div>
    </div>`;
}

export function onboardingView(state: ViewState): string {
  const step = Math.max(0, Math.min(ONBOARDING_STEPS - 1, state.onboardingStep));
  const body =
    step === 0 ? welcomeStep(state) : step === 1 ? lookStep(state) : step === 2 ? weatherStep(state) : readyStep(state);
  const last = step === ONBOARDING_STEPS - 1;
  return `
    <div class="onboarding" data-step="${step}">
      ${backdropHtml()}
      <div class="onboarding-panel glass">
        ${topBar(state, step, step > 0 && !last)}
        <div class="onboarding-body">${body}</div>
        <footer class="onboarding-foot">
          <div class="onboarding-dots" aria-hidden="true">
            ${Array.from({ length: ONBOARDING_STEPS }, (_, i) => `<span class="onboarding-dot${i === step ? " is-active" : ""}${i < step ? " is-done" : ""}"></span>`).join("")}
          </div>
          <div class="onboarding-actions">
            ${step > 0 ? `<button class="btn btn-ghost" type="button" data-action="onboarding-back">${icon("chevron-left", 16)}<span>Back</span></button>` : ""}
            ${
              last
                ? `<button class="btn btn-primary btn-wide" type="button" data-action="finish-onboarding">${icon("spark", 16)}<span>Enter NITRO PC</span></button>`
                : `<button class="btn btn-primary btn-wide" type="button" data-action="onboarding-next"><span>${step === 2 ? "Continue" : "Next"}</span>${icon("arrow-right", 16)}</button>`
            }
          </div>
        </footer>
      </div>
    </div>`;
}
