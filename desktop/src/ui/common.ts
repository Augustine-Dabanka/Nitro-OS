import type { AppEntry, CategoryId } from "../domain";
import { CATEGORY_META } from "../domain";
import { icon } from "../icons";

const ESCAPES: Record<string, string> = {
  "&": "&amp;",
  "<": "&lt;",
  ">": "&gt;",
  '"': "&quot;",
  "'": "&#39;",
};

/** Escapes every value that is interpolated into an HTML template. */
export function esc(value: unknown): string {
  return String(value ?? "").replace(/[&<>"']/g, (ch) => ESCAPES[ch]);
}

export function cx(...parts: Array<string | false | null | undefined>): string {
  return parts.filter(Boolean).join(" ");
}

function hash(value: string): number {
  let h = 2166136261;
  for (let i = 0; i < value.length; i += 1) {
    h ^= value.charCodeAt(i);
    h = Math.imul(h, 16777619);
  }
  return Math.abs(h);
}

/** Deterministic glass-tile gradient for an app, derived from its id. */
export function tileVars(seed: string): string {
  const h = hash(seed || "app") % 360;
  const h2 = (h + 46) % 360;
  return `--tile-a:hsl(${h} 82% 64%);--tile-b:hsl(${h2} 74% 46%)`;
}

export function appInitials(name: string): string {
  const words = name
    .replace(/[^\p{L}\p{N}\s]+/gu, " ")
    .trim()
    .split(/\s+/)
    .filter(Boolean);
  if (words.length === 0) return "?";
  if (words.length === 1) return words[0].slice(0, 2).toUpperCase();
  return (Array.from(words[0])[0] + Array.from(words[1])[0]).toUpperCase();
}

export function appIconHtml(name: string, id: string, size: "sm" | "md" | "lg" = "md"): string {
  return `<span class="app-icon app-icon--${size}" style="${tileVars(id)}" aria-hidden="true">${esc(appInitials(name))}</span>`;
}

export interface TileOptions {
  pinned: boolean;
  showPin: boolean;
  busy?: boolean;
  locked?: boolean;
}

/** Start-Menu style app card with a launch button and a separate pin button. */
export function appTileHtml(app: AppEntry, options: TileOptions): string {
  const sample = app.source === "preview" ? " · Sample" : "";
  const label = CATEGORY_META[(app as { category?: CategoryId }).category ?? "other"]?.label ?? "App";
  const pinTitle = options.locked
    ? "Pin to Home"
    : options.pinned
      ? `Unpin ${app.name} from Home`
      : `Pin ${app.name} to Home`;
  return `
    <div class="app-tile${options.pinned ? " is-pinned" : ""}${options.busy ? " is-busy" : ""}" data-app-id="${esc(app.id)}">
      <button class="app-main" type="button" data-action="launch" data-id="${esc(app.id)}"
        title="Open ${esc(app.name)}"${options.busy ? " disabled" : ""}>
        ${appIconHtml(app.name, app.id, "lg")}
        <span class="app-name">${esc(app.name)}</span>
        <span class="app-sub">${esc(label)}${sample}</span>
      </button>
      ${
        options.showPin
          ? `<button class="app-pin${options.pinned ? " is-pinned" : ""}" type="button"
              data-action="toggle-pin" data-id="${esc(app.id)}" data-locked="${options.locked ? "true" : "false"}"
              aria-pressed="${options.pinned}" aria-label="${esc(pinTitle)}" title="${esc(pinTitle)}">
              ${icon("pin", 15)}<span class="pin-check">${icon("check", 11, 2.4)}</span>
            </button>`
          : ""
      }
    </div>`;
}

/** Small dock button for a pinned or recent app. */
export function dockAppHtml(app: AppEntry): string {
  return `
    <button class="dock-app" type="button" data-action="launch" data-id="${esc(app.id)}"
      title="Open ${esc(app.name)}" aria-label="Open ${esc(app.name)}">
      ${appIconHtml(app.name, app.id, "md")}
      <span class="dock-app-name">${esc(app.name)}</span>
    </button>`;
}

export function switchHtml(key: string, on: boolean, label: string): string {
  return `<button class="switch${on ? " is-on" : ""}" type="button" role="switch" aria-checked="${on}"
    aria-label="${esc(label)}" data-action="toggle-setting" data-key="${esc(key)}"><span class="switch-knob"></span></button>`;
}

export function switchRow(
  key: string,
  title: string,
  note: string,
  on: boolean,
  iconName?: Parameters<typeof icon>[0]
): string {
  return `
    <div class="setting-row">
      ${iconName ? `<span class="setting-row-icon">${icon(iconName, 18)}</span>` : ""}
      <span class="setting-row-text">
        <span class="setting-row-title">${esc(title)}</span>
        <span class="setting-row-note">${esc(note)}</span>
      </span>
      ${switchHtml(key, on, title)}
    </div>`;
}

/** Formats a unix-ms timestamp as a short local update time. */
export function updatedLabel(timestampMs: number): string {
  const date = new Date(timestampMs);
  if (Number.isNaN(date.getTime())) return "Unknown update time";
  const hours = String(date.getHours()).padStart(2, "0");
  const minutes = String(date.getMinutes()).padStart(2, "0");
  return `Updated ${hours}:${minutes}`;
}

export function sectionHeading(eyebrow: string, title: string, note?: string): string {
  return `
    <header class="section-head">
      <span class="eyebrow">${esc(eyebrow)}</span>
      <h1>${esc(title)}</h1>
      ${note ? `<p class="section-note">${esc(note)}</p>` : ""}
    </header>`;
}

export function brandMark(): string {
  return `
    <div class="brand">
      <span class="brand-mark" aria-hidden="true">${icon("spark", 18)}</span>
      <span class="brand-text"><strong>NITRO</strong><span>PC</span></span>
    </div>`;
}

export function backdropHtml(): string {
  return `
    <div class="backdrop" aria-hidden="true">
      <div class="backdrop-image" id="backdrop-image"></div>
      <div class="backdrop-tint"></div>
      <div class="backdrop-glow"></div>
      <div class="backdrop-grain"></div>
    </div>`;
}

export function emptyState(
  iconName: Parameters<typeof icon>[0],
  title: string,
  body: string,
  actionHtml = ""
): string {
  return `
    <div class="empty-state">
      <span class="empty-icon">${icon(iconName, 26)}</span>
      <h2>${esc(title)}</h2>
      <p>${esc(body)}</p>
      ${actionHtml ? `<div class="empty-actions">${actionHtml}</div>` : ""}
    </div>`;
}
