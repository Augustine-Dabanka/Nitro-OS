import {
  CATEGORY_META,
  MAX_PINNED,
  categoriesFor,
  filterApps,
  frequentIds,
  type CategoryId,
} from "../domain";
import { icon, type IconName } from "../icons";
import type { ViewState } from "../state";
import { appTileHtml, emptyState, esc } from "./common";

const CATEGORY_ICONS: Record<CategoryId, IconName> = {
  all: "apps",
  frequent: "clock",
  social: "globe",
  games: "spark",
  media: "volume",
  work: "file",
  tools: "controls",
  other: "folder",
};

function statusBlock(state: ViewState): string {
  if (state.appsStatus === "loading") {
    return `
      <div class="library-loading" role="status" aria-live="polite">
        <div class="skeleton-grid" aria-hidden="true">
          ${Array.from({ length: 8 }, () => `<span class="skeleton-tile"></span>`).join("")}
        </div>
        <p>Reading your Windows Start Menu…</p>
      </div>`;
  }
  if (state.appsStatus === "error") {
    return emptyState(
      "refresh",
      "Couldn't read your Start Menu",
      state.appsError ?? "Windows didn't return a Start Menu app list.",
      `<button class="btn btn-primary" type="button" data-action="refresh-apps"${state.appsRefreshing ? " disabled" : ""}>
        ${icon("refresh", 16)}<span>${state.appsRefreshing ? "Refreshing…" : "Try again"}</span>
      </button>`
    );
  }
  return "";
}

export function libraryView(state: ViewState): string {
  const frequent = frequentIds(state.settings.recentApps, state.apps, 8);
  const categories = categoriesFor(state.apps, frequent);
  const active: CategoryId = categories.includes(state.category) ? state.category : "all";
  const filtered = filterApps(state.apps, { query: state.query, category: active, frequent });
  const pinned = state.settings.pinnedApps;
  const hasQuery = state.query.trim().length > 0;
  const hasApps = state.apps.length > 0;
  const busy = state.appsStatus === "loading" || state.appsStatus === "error";

  const rail = hasApps && !busy
    ? `
      <nav class="glass cat-rail" aria-label="App categories">
        ${categories
          .map((category) => {
            const count = filterApps(state.apps, { query: "", category, frequent }).length;
            const isActive = category === active;
            return `
              <button class="cat-btn${isActive ? " is-active" : ""}" type="button" data-action="set-category"
                data-category="${esc(category)}" aria-current="${isActive ? "true" : "false"}">
                <span class="cat-icon">${icon(CATEGORY_ICONS[category], 17)}</span>
                <span class="cat-label">${esc(CATEGORY_META[category].label)}</span>
                <span class="cat-count">${count}</span>
              </button>`;
          })
          .join("")}
      </nav>`
    : "";

  const grid = !hasApps || busy
    ? ""
    : filtered.length === 0
      ? `<div class="glass library-empty">
          ${emptyState(
            "search",
            hasQuery ? `No apps match “${state.query.trim()}”` : "Nothing in this category yet",
            hasQuery
              ? "Try a shorter name, or clear the search to see every app."
              : "Pick another category to keep browsing.",
            hasQuery
              ? `<button class="btn btn-soft" type="button" data-action="clear-search">${icon("close", 15)}<span>Clear search</span></button>`
              : `<button class="btn btn-soft" type="button" data-action="set-category" data-category="all">${icon("apps", 15)}<span>All apps</span></button>`
          )}
        </div>`
      : `<div class="app-grid" role="list">
          ${filtered
            .map((app) =>
              appTileHtml(app, {
                pinned: pinned.includes(app.id),
                showPin: true,
                locked: pinned.length >= MAX_PINNED && !pinned.includes(app.id),
                busy: state.launchingId === app.id,
              })
            )
            .join("")}
        </div>`;

  const previewBanner =
    state.appsStatus === "preview"
      ? `<div class="notice-banner" role="note">
          ${icon("info", 17)}
          <span><strong>Preview sample library.</strong> These are example apps shown in the browser preview. Your real Windows Start Menu apps appear in the installed NITRO PC build, and sample apps cannot be launched from here.</span>
        </div>`
      : "";

  return `
    <section class="view view-library" data-view="library">
      <header class="view-head">
        <div>
          <span class="eyebrow">${state.appsStatus === "preview" ? "Preview" : "Start Menu"}</span>
          <h1>App library</h1>
          <p class="section-note">${
            state.appsStatus === "preview"
              ? "Browse, search and pin the sample apps to try the layout."
              : "Your Windows apps, sorted into calm categories. Pin what you use often."
          }</p>
        </div>
        <div class="view-head-actions">
          ${
            state.host
              ? `<button class="btn btn-soft" type="button" data-action="refresh-apps"${state.appsRefreshing ? " disabled" : ""}>
                  ${icon("refresh", 16)}<span>${state.appsRefreshing ? "Refreshing…" : "Refresh"}</span>
                </button>`
              : ""
          }
        </div>
      </header>

      <div class="glass search-bar">
        <span class="search-icon">${icon("search", 19)}</span>
        <input id="library-search" data-focus="library-search" data-search="apps" type="text"
          placeholder="Search apps by name or ID…" aria-label="Search apps" autocomplete="off" autocapitalize="off"
          spellcheck="false" value="${esc(state.query)}" />
        ${
          hasQuery
            ? `<button class="search-clear" type="button" data-action="clear-search" aria-label="Clear search" title="Clear search">${icon("close", 16)}</button>`
            : `<kbd class="search-kbd">Ctrl K</kbd>`
        }
      </div>

      ${previewBanner}

      ${busy ? statusBlock(state) : ""}

      ${
        !busy
          ? `<div class="library-layout">
              ${rail}
              <div class="library-main">
                ${grid}
                ${
                  hasApps
                    ? `<div class="library-foot">
                        <span>${filtered.length} of ${state.apps.length} app${state.apps.length === 1 ? "" : "s"}${active !== "all" ? ` · ${esc(CATEGORY_META[active].label)}` : ""}</span>
                        <span>${pinned.length} pinned on Home · up to ${MAX_PINNED}</span>
                      </div>`
                    : ""
                }
              </div>
            </div>`
          : ""
      }
    </section>`;
}
