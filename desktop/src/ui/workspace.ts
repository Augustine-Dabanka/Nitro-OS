import { formatBytes, formatRelativeTime } from "../domain";
import { icon, type IconName } from "../icons";
import type { ViewState } from "../state";
import { emptyState, esc } from "./common";

const PLACE_ICONS: Record<string, IconName> = {
  home: "home",
  desktop: "desktop",
  documents: "file",
  downloads: "arrow-down",
  pictures: "sparkles",
  music: "volume",
  videos: "display",
};

function placeIcon(id: string): IconName {
  return PLACE_ICONS[id] ?? "folder";
}

function activePlaceId(state: ViewState): string | null {
  const current = state.folder?.path ?? state.folderPath;
  if (!current) return null;
  let best: { id: string; length: number } | null = null;
  for (const place of state.places) {
    const normalized = place.path.replace(/[\\/]+$/, "");
    if (current === normalized || current.startsWith(`${normalized}\\`) || current.startsWith(`${normalized}/`)) {
      if (!best || normalized.length > best.length) best = { id: place.id, length: normalized.length };
    }
  }
  return best?.id ?? null;
}

function gateView(): string {
  const points = [
    ["folder", "Real folders", "Desktop, Documents, Downloads, Pictures, Music and Videos from your own user profile."],
    ["launch", "Opens with Explorer", "Folders open in File Explorer and files open with their default Windows app."],
    ["shield", "Scoped on purpose", "Only folders inside your user profile are listed. NITRO never uploads or copies files."],
  ];
  return `
    <section class="view view-workspace" data-view="workspace">
      <header class="view-head">
        <div>
          <span class="eyebrow">Workspace</span>
          <h1>Files</h1>
          <p class="section-note">A calm window into your user folders, handed off to Windows Explorer.</p>
        </div>
      </header>
      <div class="glass workspace-gate">
        ${emptyState(
          "folder",
          "Folder browsing lives in the installed NITRO PC app",
          "The browser preview cannot read your drives. In the installed build this workspace lists real folders from your user profile and opens them with Windows Explorer.",
          `<button class="btn btn-primary" type="button" data-action="nav" data-view="library">${icon("apps", 16)}<span>Open app library</span></button>
           <button class="btn btn-ghost" type="button" data-action="nav" data-view="settings">${icon("info", 16)}<span>See what is real</span></button>`
        )}
        <div class="gate-points">
          ${points
            .map(
              ([iconName, title, body]) => `
            <div class="gate-point">
              <span class="gate-point-icon">${icon(iconName as IconName, 19)}</span>
              <span><strong>${esc(title)}</strong><span>${esc(body)}</span></span>
            </div>`
            )
            .join("")}
        </div>
      </div>
    </section>`;
}

function panelBody(state: ViewState): string {
  if (state.folderError) {
    return emptyState(
      "refresh",
      "Couldn't open that folder",
      state.folderError,
      `<button class="btn btn-primary" type="button" data-action="workspace-refresh">${icon("refresh", 16)}<span>Try again</span></button>`
    );
  }
  if (state.folderBusy && !state.folder) {
    return `
      <div class="folder-loading" role="status" aria-live="polite">
        <span class="spinner" aria-hidden="true"></span>
        <p>Reading folder…</p>
      </div>`;
  }
  if (!state.folder) {
    const home = state.places.find((place) => place.id === "home") ?? state.places[0];
    return emptyState(
      "folder",
      "Pick a place to start",
      state.places.length
        ? "Choose a folder from the left, or start from your Home folder."
        : "Windows didn't expose any user folders for this account.",
      home
        ? `<button class="btn btn-primary" type="button" data-action="workspace-place" data-id="${esc(home.id)}">${icon("home", 16)}<span>Open ${esc(home.label)}</span></button>`
        : ""
    );
  }
  const folder = state.folder;
  const entries = [...folder.entries].sort((a, b) => {
    if (a.isDir !== b.isDir) return a.isDir ? -1 : 1;
    return a.name.localeCompare(b.name, "en", { sensitivity: "base" });
  });
  if (entries.length === 0) {
    return emptyState("folder", "This folder is empty", "Nothing to show here yet.");
  }
  return `
    <div class="file-list" role="list"${state.folderBusy ? ' aria-busy="true"' : ""}>
      ${entries
        .map(
          (entry) => `
        <div class="file-row${entry.isDir ? " is-dir" : ""}" role="listitem">
          <button class="file-main" type="button" data-action="workspace-open" data-path="${esc(entry.path)}"
            data-dir="${entry.isDir ? "true" : "false"}" title="${entry.isDir ? "Open folder" : "Open with Windows"}">
            <span class="file-icon">${icon(entry.isDir ? "folder" : "file", 20)}</span>
            <span class="file-name">${esc(entry.name)}</span>
            <span class="file-size">${entry.isDir ? "Folder" : esc(formatBytes(entry.size))}</span>
            <span class="file-time">${esc(formatRelativeTime(entry.modified, state.now.getTime()))}</span>
            <span class="file-go">${icon(entry.isDir ? "chevron-right" : "external", 15)}</span>
          </button>
        </div>`
        )
        .join("")}
    </div>
    ${
      folder.truncated
        ? `<p class="folder-note">${icon("info", 14)}<span>Showing the first ${entries.length} items in this folder.</span></p>`
        : ""
    }`;
}

function hostWorkspace(state: ViewState): string {
  const activePlace = activePlaceId(state);
  const currentPath = state.folder?.path ?? state.folderPath;
  const canGoUp = Boolean(state.folder?.parent);
  return `
    <section class="view view-workspace" data-view="workspace">
      <header class="view-head">
        <div>
          <span class="eyebrow">Workspace</span>
          <h1>Files</h1>
          <p class="section-note">Browse your user folders and hand off to Windows Explorer.</p>
        </div>
        <div class="view-head-actions">
          <button class="btn btn-soft" type="button" data-action="workspace-up"${canGoUp && !state.folderBusy ? "" : " disabled"}>
            ${icon("arrow-up", 15)}<span>Up</span>
          </button>
          <button class="btn btn-soft" type="button" data-action="workspace-refresh"${state.folder && !state.folderBusy ? "" : " disabled"}>
            ${icon("refresh", 15)}<span>${state.folderBusy ? "Loading…" : "Refresh"}</span>
          </button>
        </div>
      </header>
      <div class="workspace-layout">
        ${
          state.places.length
            ? `<nav class="glass places-rail" aria-label="Places">
                <span class="rail-title">Places</span>
                ${state.places
                  .map(
                    (place) => `
                  <button class="place-btn${place.id === activePlace ? " is-active" : ""}" type="button"
                    data-action="workspace-place" data-id="${esc(place.id)}" title="${esc(place.path)}"
                    aria-current="${place.id === activePlace ? "true" : "false"}">
                    <span class="place-icon">${icon(placeIcon(place.id), 18)}</span>
                    <span class="place-label">${esc(place.label)}</span>
                    ${icon("chevron-right", 14)}
                  </button>`
                  )
                  .join("")}
              </nav>`
            : ""
        }
        <div class="glass workspace-panel">
          <div class="folder-bar">
            <span class="path-pill" title="${esc(currentPath ?? "")}">${icon("folder", 15)}<span>${esc(currentPath ?? "No folder open")}</span></span>
            <button class="link-btn" type="button" data-action="workspace-open-current"${state.folder ? "" : " disabled"}>
              ${icon("external", 14)}<span>Open in Explorer</span>
            </button>
          </div>
          <div class="folder-body">${panelBody(state)}</div>
          <p class="folder-privacy">${icon("shield", 13)}<span>Browsing is limited to folders inside your user profile. Files open with their default Windows app.</span></p>
        </div>
      </div>
    </section>`;
}

export function workspaceView(state: ViewState): string {
  return state.host ? hostWorkspace(state) : gateView();
}
