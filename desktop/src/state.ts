import type { AutostartStatus, FolderListing, Place, PlatformInfo } from "./bridge";
import type {
  AppEntry,
  AppIndexEntry,
  CategoryId,
  DesktopSettings,
  WeatherCity,
} from "./domain";
import { defaultSettings } from "./domain";
import type { IconName } from "./icons";

/** Primary views. The controls panel is an overlay, not a route. */
export type AppView = "home" | "library" | "workspace" | "settings";
export type Overlay = "none" | "controls" | "city";
export type SettingsTab = "appearance" | "home" | "apps" | "weather" | "system";
export type AppsStatus = "loading" | "ready" | "error" | "preview";
export type ToastTone = "info" | "error" | "success";

export interface Toast {
  id: number;
  message: string;
  tone: ToastTone;
}

export interface HostPage {
  page: string;
  label: string;
  note: string;
  icon: IconName;
}

/** Allowlisted ms-settings: pages exposed by the Rust host. */
export const HOST_PAGES: readonly HostPage[] = [
  { page: "wifi", label: "Wi-Fi", note: "Networks and adapters", icon: "wifi" },
  { page: "bluetooth", label: "Bluetooth", note: "Pair devices", icon: "bluetooth" },
  { page: "display", label: "Display", note: "Resolution, scale, night light", icon: "display" },
  { page: "sound", label: "Sound", note: "Output, volume, microphone", icon: "volume" },
  { page: "notifications", label: "Notifications", note: "Alerts and focus assist", icon: "bell" },
  { page: "power", label: "Power", note: "Sleep and battery saver", icon: "battery" },
  { page: "background", label: "Wallpaper", note: "Windows background settings", icon: "palette" },
  { page: "colors", label: "Colours", note: "Windows mode and accent", icon: "sparkles" },
  { page: "accessibility", label: "Accessibility", note: "Vision, hearing, input", icon: "accessibility" },
  { page: "apps", label: "Installed apps", note: "Manage Windows apps", icon: "apps" },
  { page: "updates", label: "Windows Update", note: "Check for updates", icon: "update" },
  { page: "about", label: "About PC", note: "Device and Windows specs", icon: "info" },
];

export const PRIMARY_CONTROL_PAGES = ["wifi", "bluetooth", "display", "sound"] as const;

export const SAMPLE_APPS: readonly AppEntry[] = [
  { id: "sample.outlook", name: "Outlook", source: "preview" },
  { id: "sample.whatsapp", name: "WhatsApp", source: "preview" },
  { id: "sample.spotify", name: "Spotify", source: "preview" },
  { id: "sample.edge", name: "Microsoft Edge", source: "preview" },
  { id: "sample.explorer", name: "File Explorer", source: "preview" },
  { id: "sample.terminal", name: "Windows Terminal", source: "preview" },
  { id: "sample.photos", name: "Photos", source: "preview" },
  { id: "sample.calculator", name: "Calculator", source: "preview" },
  { id: "sample.settings", name: "Settings", source: "preview" },
  { id: "sample.steam", name: "Steam", source: "preview" },
  { id: "sample.minecraft", name: "Minecraft Launcher", source: "preview" },
  { id: "sample.notion", name: "Notion", source: "preview" },
  { id: "sample.teams", name: "Microsoft Teams", source: "preview" },
  { id: "sample.netflix", name: "Netflix", source: "preview" },
];

export interface ViewState {
  /** False until settings, platform info and the app list finished their first load. */
  ready: boolean;
  settings: DesktopSettings;
  host: boolean;
  platform: PlatformInfo | null;
  view: AppView;
  overlay: Overlay;
  settingsTab: SettingsTab;
  now: Date;

  // App library
  apps: AppIndexEntry[];
  appsStatus: AppsStatus;
  appsError: string | null;
  appsRefreshing: boolean;
  query: string;
  category: CategoryId;
  launchingId: string | null;

  // Onboarding
  onboardingStep: number;

  // Weather
  cityQuery: string;
  cityResults: WeatherCity[];
  cityBusy: boolean;
  cityError: string | null;
  citySearched: boolean;
  weatherBusy: boolean;

  // Workspace
  places: Place[];
  folder: FolderListing | null;
  folderBusy: boolean;
  folderError: string | null;
  folderPath: string | null;

  // Windows autostart
  autostart: AutostartStatus | null;
  autostartBusy: boolean;

  toasts: Toast[];
}

export function initialState(host: boolean): ViewState {
  return {
    ready: false,
    settings: defaultSettings(),
    host,
    platform: null,
    view: "home",
    overlay: "none",
    settingsTab: "appearance",
    now: new Date(),
    apps: [],
    appsStatus: "loading",
    appsError: null,
    appsRefreshing: false,
    query: "",
    category: "all",
    launchingId: null,
    onboardingStep: 0,
    cityQuery: "",
    cityResults: [],
    cityBusy: false,
    cityError: null,
    citySearched: false,
    weatherBusy: false,
    places: [],
    folder: null,
    folderBusy: false,
    folderError: null,
    folderPath: null,
    autostart: null,
    autostartBusy: false,
    toasts: [],
  };
}
