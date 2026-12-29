const ICON_PATHS = {
  home: '<path d="M3 11.2 12 3.4l9 7.8V20a1 1 0 0 1-1 1h-5v-6.6H9V21H4a1 1 0 0 1-1-1z"/>',
  apps:
    '<rect x="3.5" y="3.5" width="7" height="7" rx="2"/><rect x="13.5" y="3.5" width="7" height="7" rx="2"/><rect x="3.5" y="13.5" width="7" height="7" rx="2"/><rect x="13.5" y="13.5" width="7" height="7" rx="2"/>',
  library:
    '<path d="M4 5.5h4V20H4zM10 5.5h4V20h-4zM15.6 5.9l3.6-1 3.3 13.4-3.6 1z"/>',
  folder:
    '<path d="M3 7.2A2.2 2.2 0 0 1 5.2 5h4l2 2.1h7.6A2.2 2.2 0 0 1 21 9.3v8.5A2.2 2.2 0 0 1 18.8 20H5.2A2.2 2.2 0 0 1 3 17.8z"/>',
  controls:
    '<path d="M4 7h8M17 7h3M4 17h3M12 17h8"/><circle cx="14.5" cy="7" r="2.4"/><circle cx="9.5" cy="17" r="2.4"/>',
  settings:
    '<circle cx="12" cy="12" r="3.3"/><path d="M12 2.8v2.3M12 18.9v2.3M4.9 4.9l1.6 1.6M17.5 17.5l1.6 1.6M2.8 12h2.3M18.9 12h2.3M4.9 19.1l1.6-1.6M17.5 6.5l1.6-1.6"/>',
  search: '<circle cx="10.8" cy="10.8" r="6.6"/><path d="m15.6 15.6 4.9 4.9"/>',
  refresh:
    '<path d="M20 11.5A8 8 0 0 0 5.6 7.2M4 3.8v4.4h4.4M4 12.5a8 8 0 0 0 14.4 4.3M20 20.2v-4.4h-4.4"/>',
  plus: '<path d="M12 5v14M5 12h14"/>',
  close: '<path d="m6 6 12 12M18 6 6 18"/>',
  check: '<path d="m5 12.5 4.6 4.6L19.5 7"/>',
  "chevron-left": '<path d="m14.5 5.5-6.5 6.5 6.5 6.5"/>',
  "chevron-right": '<path d="m9.5 5.5 6.5 6.5-6.5 6.5"/>',
  "chevron-down": '<path d="m5.5 9.5 6.5 6.5 6.5-6.5"/>',
  "chevron-up": '<path d="m5.5 14.5 6.5-6.5 6.5 6.5"/>',
  "arrow-right": '<path d="M4 12h15M13 6l6 6-6 6"/>',
  "arrow-up": '<path d="M12 20V5M6 11l6-6 6 6"/>',
  external:
    '<path d="M14 4h6v6M20 4l-9 9M10.5 5H6a2 2 0 0 0-2 2v11a2 2 0 0 0 2 2h11a2 2 0 0 0 2-2v-4.5"/>',
  launch:
    '<path d="M14 4h6v6M20 4l-9 9M10.5 5H6a2 2 0 0 0-2 2v11a2 2 0 0 0 2 2h11a2 2 0 0 0 2-2v-4.5"/>',
  pin: '<path d="M9 3.8h6l-.9 5.8 3.4 3.2H6.5l3.4-3.2z"/><path d="M12 12.8V21"/>',
  star: '<path d="m12 3.6 2.6 5.4 5.9.8-4.3 4.1 1 5.8L12 17l-5.2 2.7 1-5.8-4.3-4.1 5.9-.8z"/>',
  sun: '<circle cx="12" cy="12" r="4"/><path d="M12 2.5v2.2M12 19.3v2.2M4.4 4.4l1.6 1.6M18 18l1.6 1.6M2.5 12h2.2M19.3 12h2.2M4.4 19.6 6 18M18 6l1.6-1.6"/>',
  moon: '<path d="M20.4 14.6A8.6 8.6 0 0 1 9.4 3.6a8.6 8.6 0 1 0 11 11z"/>',
  cloud:
    '<path d="M7.2 18.2a4.4 4.4 0 0 1-.8-8.7 6 6 0 0 1 11.4-.9 4.5 4.5 0 0 1-.8 9.6z"/>',
  "partly-cloudy":
    '<path d="M13.2 4.2a3.7 3.7 0 0 1 6.4 2.6M16 2.5v1.3M20.4 4.2l.9-.9M21.4 9.6h1.3"/><path d="M6.8 20.2a4 4 0 0 1-.7-7.9 5.5 5.5 0 0 1 10.5-.8 4.2 4.2 0 0 1-.7 8.7z"/>',
  rain: '<path d="M7 15.5a4.2 4.2 0 0 1-.7-8.3 5.8 5.8 0 0 1 11.1-.9 4.3 4.3 0 0 1-.7 9.2z"/><path d="M8.5 18.2 7.5 21M12.5 18.2l-1 2.8M16.5 18.2l-1 2.8"/>',
  snow: '<path d="M7 15a4.2 4.2 0 0 1-.7-8.3 5.8 5.8 0 0 1 11.1-.9 4.3 4.3 0 0 1-.7 9.2z"/><path d="M8 18.3v2.6M6.9 19l2.2 1.2M9.1 19 6.9 20.2M16 18.3v2.6M14.9 19l2.2 1.2M17.1 19l-2.2 1.2"/>',
  thunder:
    '<path d="M7 15a4.2 4.2 0 0 1-.7-8.3 5.8 5.8 0 0 1 11.1-.9 4.3 4.3 0 0 1-.7 9.2z"/><path d="m12.5 15.4-2.2 3.4h2.6l-1.1 3.4 3.4-4.2h-2.6z"/>',
  fog: '<path d="M7 12.5a4 4 0 0 1-.6-7.9 5.6 5.6 0 0 1 10.6-.8 4.1 4.1 0 0 1 .5 8.7z"/><path d="M5 16.2h14M7.5 19.2h9"/>',
  wifi: '<path d="M3.5 9.4a12.7 12.7 0 0 1 17 0M6.6 12.7a8.3 8.3 0 0 1 10.8 0M9.6 16a4 4 0 0 1 4.8 0"/><circle cx="12" cy="19" r="1" fill="currentColor" stroke="none"/>',
  bluetooth: '<path d="M7 7.2 17 16.8l-5 4.2V3l5 4.2L7 16.8"/>',
  brightness:
    '<circle cx="12" cy="12" r="4.2"/><path d="M12 2.5v2.2M12 19.3v2.2M4.4 4.4l1.6 1.6M18 18l1.6 1.6M2.5 12h2.2M19.3 12h2.2M4.4 19.6 6 18M18 6l1.6-1.6"/>',
  volume:
    '<path d="M4 9.5h3l4.5-3.8v12.6L7 14.5H4zM15.5 9a4.2 4.2 0 0 1 0 6M18.2 6.4a8 8 0 0 1 0 11.2"/>',
  display: '<rect x="3" y="4" width="18" height="12.5" rx="2"/><path d="M8.5 20h7M12 16.5V20"/>',
  bell: '<path d="M6 16.5V11a6 6 0 0 1 12 0v5.5l1.8 2H4.2zM10 21h4"/>',
  power: '<path d="M12 3v8.5M7.2 6.3a7.2 7.2 0 1 0 9.6 0"/>',
  battery:
    '<rect x="2.5" y="7.5" width="16" height="9" rx="2.2"/><path d="M21 10.5v3"/><path d="M6 10.5h5.5v3H6z" fill="currentColor" stroke="none"/>',
  accessibility:
    '<circle cx="12" cy="5" r="1.8"/><path d="M5 9h14M12 9v5M12 14l-3.5 6.5M12 14l3.5 6.5"/>',
  info: '<circle cx="12" cy="12" r="8.8"/><path d="M12 11v5.5M12 7.6v.2"/>',
  update:
    '<path d="M20 11.5A8 8 0 0 0 5.6 7.2M4 3.8v4.4h4.4M4 12.5a8 8 0 0 0 14.4 4.3M20 20.2v-4.4h-4.4"/>',
  palette:
    '<path d="M12 3.2a8.8 8.8 0 0 0 0 17.6c1.4 0 2-.9 2-1.8 0-1.2-1-1.6-1-2.7 0-.9.7-1.5 1.8-1.5h1.9a4.1 4.1 0 0 0 4.1-4.1c0-4.1-3.9-7.5-8.8-7.5z"/><circle cx="7.8" cy="11.2" r="1" fill="currentColor" stroke="none"/><circle cx="10.3" cy="7.5" r="1" fill="currentColor" stroke="none"/><circle cx="14.6" cy="7.6" r="1" fill="currentColor" stroke="none"/>',
  clock: '<circle cx="12" cy="12" r="8.8"/><path d="M12 7v5.4l3.6 2.2"/>',
  shield: '<path d="M12 3 4.6 6v5.4c0 4.3 3 7.8 7.4 9.6 4.4-1.8 7.4-5.3 7.4-9.6V6z"/><path d="m8.8 12 2.2 2.2 4.2-4.4"/>',
  trash: '<path d="M4.5 6.5h15M9.5 6.5V4.2h5v2.3M6.5 6.5l.9 13a1.6 1.6 0 0 0 1.6 1.5h6a1.6 1.6 0 0 0 1.6-1.5l.9-13M10 10.5v6M14 10.5v6"/>',
  file: '<path d="M6 3.2h7.5L18.5 8v12.8H6z"/><path d="M13.5 3.2V8h5"/>',
  globe: '<circle cx="12" cy="12" r="8.8"/><path d="M3.4 12h17.2M12 3.2c2.4 2.5 3.5 5.5 3.5 8.8s-1.1 6.3-3.5 8.8c-2.4-2.5-3.5-5.5-3.5-8.8s1.1-6.3 3.5-8.8z"/>',
  sparkles:
    '<path d="m11 3.5 1.8 4.7 4.7 1.8-4.7 1.8L11 16.5l-1.8-4.7L4.5 10l4.7-1.8zM18 14.5l.9 2.3 2.3.9-2.3.9-.9 2.3-.9-2.3-2.3-.9 2.3-.9z"/>',
  laptop:
    '<rect x="4" y="5" width="16" height="10.5" rx="1.8"/><path d="M2 18.8h20"/>',
  drag: '<circle cx="9" cy="6" r="1.3" fill="currentColor" stroke="none"/><circle cx="15" cy="6" r="1.3" fill="currentColor" stroke="none"/><circle cx="9" cy="12" r="1.3" fill="currentColor" stroke="none"/><circle cx="15" cy="12" r="1.3" fill="currentColor" stroke="none"/><circle cx="9" cy="18" r="1.3" fill="currentColor" stroke="none"/><circle cx="15" cy="18" r="1.3" fill="currentColor" stroke="none"/>',
  spark: '<path d="M12 2.5 14 9l6.5 3-6.5 3-2 6.5-2-6.5L3.5 12 10 9z"/>',
  weather: '<circle cx="9" cy="9" r="3.4"/><path d="M9 2.6v1.6M9 13.8v1.6M3.7 3.7l1.1 1.1M13.2 13.2l1.1 1.1M2.6 9h1.6M13.8 9h1.6M3.7 14.3l1.1-1.1"/><path d="M11.5 20.2h5.2a2.7 2.7 0 0 0 .4-5.4 3.6 3.6 0 0 0-6.9-.6 3 3 0 0 0 1.3 6z" fill="var(--glass-solid, #1c2636)"/>',
  "arrow-down": '<path d="M12 4v15M6 13l6 6 6-6"/>',
  desktop: '<rect x="3" y="4" width="18" height="12.5" rx="2"/><path d="M8.5 20h7M12 16.5V20"/>',
  lock: '<rect x="5" y="10.5" width="14" height="10" rx="2.2"/><path d="M8 10.5V7.5a4 4 0 0 1 8 0v3"/>',
} as const;

export type IconName = keyof typeof ICON_PATHS;

export function icon(name: IconName, size = 20, strokeWidth = 1.8): string {
  const paths = ICON_PATHS[name] ?? ICON_PATHS.apps;
  return `<svg class="icon" width="${size}" height="${size}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="${strokeWidth}" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">${paths}</svg>`;
}

export function weatherIconName(condition: string): IconName {
  switch (condition) {
    case "clear":
      return "sun";
    case "partly-cloudy":
      return "partly-cloudy";
    case "cloudy":
      return "cloud";
    case "fog":
      return "fog";
    case "drizzle":
    case "rain":
      return "rain";
    case "snow":
      return "snow";
    case "thunder":
      return "thunder";
    default:
      return "cloud";
  }
}
