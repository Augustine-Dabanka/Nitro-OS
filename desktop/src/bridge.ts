import { invoke } from "@tauri-apps/api/core";
import type { AppEntry, DesktopSettings } from "./domain";

export interface PlatformInfo {
  os: string;
  arch: string;
  family: string;
  appVersion: string;
  debug: boolean;
  homeDir: string;
  hostname: string;
  autostartSupported: boolean;
}

export interface AutostartStatus {
  supported: boolean;
  enabled: boolean;
  target: string | null;
  currentExe: string;
  message: string;
}

export interface Place {
  id: string;
  label: string;
  path: string;
}

export interface FolderEntry {
  name: string;
  path: string;
  isDir: boolean;
  size: number | null;
  modified: number | null;
}

export interface FolderListing {
  path: string;
  parent: string | null;
  entries: FolderEntry[];
  truncated: boolean;
}

export const PREVIEW_HOST_NOTICE =
  "This is the browser preview. It is not connected to Windows, so this action is unavailable here. Open the NITRO PC build for the real host integration.";

export class HostUnavailableError extends Error {
  constructor(message = PREVIEW_HOST_NOTICE) {
    super(message);
    this.name = "HostUnavailableError";
  }
}

/** Tauri v2 injects this object before the frontend boots. */
export function isTauriHost(): boolean {
  if (typeof window === "undefined") return false;
  const w = window as unknown as Record<string, unknown>;
  return "__TAURI_INTERNALS__" in w || "__TAURI__" in w;
}

async function call<T>(command: string, args?: Record<string, unknown>): Promise<T> {
  if (!isTauriHost()) throw new HostUnavailableError();
  try {
    return await invoke<T>(command, args);
  } catch (error) {
    if (error instanceof Error) throw error;
    if (typeof error === "string" && error.trim()) throw new Error(error);
    throw new Error("The host did not complete that request.");
  }
}

export function errorMessage(error: unknown, fallback = "Something went wrong."): string {
  if (error instanceof Error && error.message.trim()) return error.message;
  if (typeof error === "string" && error.trim()) return error;
  return fallback;
}

export const host = {
  isHost: isTauriHost,
  getPlatformInfo: () => call<PlatformInfo>("get_platform_info"),
  loadSettings: () => call<DesktopSettings>("load_settings"),
  saveSettings: (settings: DesktopSettings) => call<DesktopSettings>("save_settings", { settings }),
  listApps: (refresh = true) => call<AppEntry[]>("list_apps", { refresh }),
  launchApp: (id: string) => call<void>("launch_app", { id }),
  knownPlaces: () => call<Place[]>("known_places"),
  listFolder: (path: string) => call<FolderListing>("list_folder", { path }),
  openPath: (path: string) => call<void>("open_path", { path }),
  openHostSettings: (page: string) => call<void>("open_host_settings", { page }),
  autostartStatus: () => call<AutostartStatus>("autostart_status"),
  setAutostart: (enabled: boolean) => call<AutostartStatus>("set_autostart", { enabled }),
  openConfigDir: () => call<void>("open_config_dir"),
};
