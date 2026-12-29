use serde::{Deserialize, Serialize};
use std::fs;
use std::path::{Path, PathBuf};
use std::process::Command;
use std::sync::Mutex;
use tauri::{Manager, State};

// ---------------------------------------------------------------------------
// Domain types (persisted settings, apps, files, platform info)
// ---------------------------------------------------------------------------

pub const WALLPAPERS: [&str; 5] = ["dawn", "coast", "aurora", "dusk", "forest"];
pub const THEMES: [&str; 3] = ["auto", "light", "dark"];
pub const ACCENTS: [&str; 5] = ["frost", "meadow", "amber", "coral", "violet"];

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Default)]
#[serde(rename_all = "camelCase", default)]
pub struct WeatherCity {
    pub name: String,
    pub region: String,
    pub country: String,
    pub latitude: f64,
    pub longitude: f64,
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Default)]
#[serde(rename_all = "camelCase", default)]
pub struct WeatherCache {
    pub city_name: String,
    pub temperature_c: f64,
    pub feels_like_c: f64,
    pub high_c: f64,
    pub low_c: f64,
    pub wind_kmh: f64,
    pub humidity: u32,
    pub weather_code: i32,
    pub is_day: bool,
    pub updated_at: i64,
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq)]
#[serde(rename_all = "camelCase", default)]
pub struct DesktopSettings {
    pub onboarded: bool,
    pub wallpaper: String,
    pub theme: String,
    pub accent: String,
    pub reduce_transparency: bool,
    pub clock_24h: bool,
    pub home_clock: bool,
    pub home_weather: bool,
    pub home_controls: bool,
    pub home_dock: bool,
    pub pinned_apps: Vec<String>,
    pub recent_apps: Vec<String>,
    pub city: Option<WeatherCity>,
    pub weather: Option<WeatherCache>,
}

impl Default for DesktopSettings {
    fn default() -> Self {
        Self {
            onboarded: false,
            wallpaper: "dawn".into(),
            theme: "auto".into(),
            accent: "frost".into(),
            reduce_transparency: false,
            clock_24h: true,
            home_clock: true,
            home_weather: true,
            home_controls: true,
            home_dock: true,
            pinned_apps: Vec::new(),
            recent_apps: Vec::new(),
            city: None,
            weather: None,
        }
    }
}

impl DesktopSettings {
    /// Validates every field against the supported allowlists and drops any
    /// corrupt or stale data so the UI can trust what it receives.
    pub fn normalized(mut self) -> Self {
        if !WALLPAPERS.contains(&self.wallpaper.as_str()) {
            self.wallpaper = "dawn".into();
        }
        if !THEMES.contains(&self.theme.as_str()) {
            self.theme = "auto".into();
        }
        if !ACCENTS.contains(&self.accent.as_str()) {
            self.accent = "frost".into();
        }
        self.pinned_apps = clean_ids(self.pinned_apps, 12);
        self.recent_apps = clean_ids(self.recent_apps, 12);

        let valid_city = self.city.take().and_then(|city| {
            let name = city.name.trim().to_string();
            if name.is_empty()
                || !city.latitude.is_finite()
                || !city.longitude.is_finite()
                || city.latitude < -90.0
                || city.latitude > 90.0
                || city.longitude < -180.0
                || city.longitude > 180.0
            {
                return None;
            }
            Some(WeatherCity {
                name,
                region: city.region.trim().to_string(),
                country: city.country.trim().to_string(),
                latitude: city.latitude,
                longitude: city.longitude,
            })
        });
        self.city = valid_city;
        let raw_weather = self.weather.take();
        self.weather = raw_weather.filter(|w| weather_matches_cache(self.city.as_ref(), w));
        if self.city.is_none() {
            self.weather = None;
        }
        self
    }
}

pub fn weather_matches_cache(city: Option<&WeatherCity>, w: &WeatherCache) -> bool {
    let Some(city) = city else { return false };
    let display = match (
        city.region.trim().is_empty() || city.region.eq_ignore_ascii_case(&city.name),
        city.country.trim().is_empty(),
    ) {
        (true, true) => city.name.clone(),
        (true, false) => format!("{}, {}", city.name, city.country),
        (false, _) => format!("{}, {}", city.name, city.region),
    };
    w.city_name == display
        && w.temperature_c.is_finite()
        && w.feels_like_c.is_finite()
        && w.high_c.is_finite()
        && w.low_c.is_finite()
        && w.wind_kmh.is_finite()
        && w.temperature_c >= -120.0
        && w.temperature_c <= 70.0
        && w.wind_kmh >= 0.0
        && w.wind_kmh <= 500.0
        && w.humidity <= 100
        && w.updated_at > 0
}

fn clean_ids(values: Vec<String>, limit: usize) -> Vec<String> {
    let mut output: Vec<String> = Vec::new();
    for value in values {
        let trimmed = value.trim();
        if trimmed.is_empty() || trimmed.chars().any(|c| c.is_control()) {
            continue;
        }
        if !output.iter().any(|existing| existing == trimmed) {
            output.push(trimmed.to_string());
        }
        if output.len() >= limit {
            break;
        }
    }
    output
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq)]
#[serde(rename_all = "camelCase")]
pub struct AppEntry {
    pub id: String,
    pub name: String,
    pub source: String,
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq)]
#[serde(rename_all = "camelCase")]
pub struct PlatformInfo {
    pub os: String,
    pub arch: String,
    pub family: String,
    pub app_version: String,
    pub debug: bool,
    pub home_dir: String,
    pub hostname: String,
    pub autostart_supported: bool,
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq)]
#[serde(rename_all = "camelCase")]
pub struct AutostartStatus {
    pub supported: bool,
    pub enabled: bool,
    pub target: Option<String>,
    pub current_exe: String,
    pub message: String,
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq)]
#[serde(rename_all = "camelCase")]
pub struct Place {
    pub id: String,
    pub label: String,
    pub path: String,
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq)]
#[serde(rename_all = "camelCase")]
pub struct FolderEntry {
    pub name: String,
    pub path: String,
    pub is_dir: bool,
    pub size: Option<u64>,
    pub modified: Option<u64>,
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq)]
#[serde(rename_all = "camelCase")]
pub struct FolderListing {
    pub path: String,
    pub parent: Option<String>,
    pub entries: Vec<FolderEntry>,
    pub truncated: bool,
}

pub const AUTOSTART_NAME: &str = "NITRO PC";
const AUTOSTART_KEY: &str = r"HKCU\Software\Microsoft\Windows\CurrentVersion\Run";

// ---------------------------------------------------------------------------
// Allowlists
// ---------------------------------------------------------------------------

pub fn host_settings_uri(page: &str) -> Option<&'static str> {
    match page {
        "display" => Some("ms-settings:display"),
        "sound" => Some("ms-settings:sound"),
        "bluetooth" => Some("ms-settings:bluetooth"),
        "wifi" => Some("ms-settings:network-wifi"),
        "background" => Some("ms-settings:personalization-background"),
        "colors" => Some("ms-settings:colors"),
        "notifications" => Some("ms-settings:notifications"),
        "power" => Some("ms-settings:powersleep"),
        "apps" => Some("ms-settings:appsfeatures"),
        "accessibility" => Some("ms-settings:easeofaccess"),
        "about" => Some("ms-settings:about"),
        "updates" => Some("ms-settings:windowsupdate"),
        _ => None,
    }
}

// ---------------------------------------------------------------------------
// Settings persistence (app config dir/settings.json)
// ---------------------------------------------------------------------------

fn settings_path(app: &tauri::AppHandle) -> Result<PathBuf, String> {
    let dir = app
        .path()
        .app_config_dir()
        .map_err(|e| format!("Couldn't resolve the NITRO config folder: {e}"))?;
    Ok(dir.join("settings.json"))
}

pub fn load_settings_from(path: &Path) -> DesktopSettings {
    let Ok(raw) = fs::read_to_string(path) else {
        return DesktopSettings::default();
    };
    match serde_json::from_str::<DesktopSettings>(&raw) {
        Ok(parsed) => parsed.normalized(),
        Err(_) => {
            // Preserve the unreadable file for inspection instead of silently losing it.
            let backup = path.with_file_name("settings.corrupt.json");
            let _ = fs::copy(path, backup);
            DesktopSettings::default()
        }
    }
}

pub fn save_settings_to(path: &Path, settings: &DesktopSettings) -> Result<DesktopSettings, String> {
    let clean = settings.clone().normalized();
    let dir = path
        .parent()
        .ok_or_else(|| "Settings path has no parent directory.".to_string())?;
    fs::create_dir_all(dir).map_err(|e| format!("Couldn't create the NITRO config folder: {e}"))?;
    let json = serde_json::to_string_pretty(&clean)
        .map_err(|e| format!("Couldn't encode settings: {e}"))?;
    let tmp = path.with_extension("json.tmp");
    fs::write(&tmp, json.as_bytes()).map_err(|e| format!("Couldn't write settings: {e}"))?;
    if fs::rename(&tmp, path).is_err() {
        fs::write(path, json.as_bytes()).map_err(|e| format!("Couldn't save settings: {e}"))?;
        let _ = fs::remove_file(&tmp);
    }
    Ok(clean)
}

// ---------------------------------------------------------------------------
// Start Menu app discovery / launch (Windows)
// ---------------------------------------------------------------------------

#[derive(Debug, Default)]
pub struct AppCache {
    apps: Mutex<Vec<AppEntry>>,
}

fn run_powershell(script: &str) -> Result<String, String> {
    let output = Command::new("powershell")
        .args([
            "-NoProfile",
            "-NonInteractive",
            "-ExecutionPolicy",
            "Bypass",
            "-Command",
            script,
        ])
        .output()
        .map_err(|e| format!("Couldn't start PowerShell: {e}"))?;
    if !output.status.success() {
        let stderr = String::from_utf8_lossy(&output.stderr);
        return Err(format!("PowerShell lookup failed: {}", stderr.trim()));
    }
    Ok(String::from_utf8_lossy(&output.stdout)
        .trim_start_matches('\u{feff}')
        .trim()
        .to_string())
}

fn parse_app_json(raw: &str) -> Vec<AppEntry> {
    let trimmed = raw.trim();
    if trimmed.is_empty() {
        return Vec::new();
    }
    let wrapped = if trimmed.starts_with('{') {
        format!("[{trimmed}]")
    } else {
        trimmed.to_string()
    };
    let parsed: Result<Vec<AppEntry>, _> = serde_json::from_str(&wrapped);
    match parsed {
        Ok(mut apps) => {
            apps.retain(|app| {
                !app.id.trim().is_empty()
                    && !app.name.trim().is_empty()
                    && !app.id.chars().any(|c| c.is_control())
            });
            apps.sort_by(|a, b| a.name.to_lowercase().cmp(&b.name.to_lowercase()));
            apps.dedup_by(|a, b| a.id == b.id);
            apps.truncate(600);
            apps
        }
        Err(_) => Vec::new(),
    }
}

fn discover_start_apps() -> Vec<AppEntry> {
    let script = r#"[Console]::OutputEncoding=[System.Text.Encoding]::UTF8; $ErrorActionPreference='SilentlyContinue'; $list = @(Get-StartApps | Where-Object { $_.Name -and $_.AppID } | ForEach-Object { [pscustomobject]@{ id=[string]$_.AppID; name=[string]$_.Name; source='start_apps' } }); [Console]::Out.Write((ConvertTo-Json -InputObject @($list) -Compress -Depth 3))"#;
    if let Ok(raw) = run_powershell(script) {
        let apps = parse_app_json(&raw);
        if !apps.is_empty() {
            return apps;
        }
    }
    discover_start_menu_shortcuts()
}

fn discover_start_menu_shortcuts() -> Vec<AppEntry> {
    let script = r#"[Console]::OutputEncoding=[System.Text.Encoding]::UTF8; $ErrorActionPreference='SilentlyContinue'; $out = @(); $dirs = @("$env:APPDATA\Microsoft\Windows\Start Menu\Programs", "$env:ProgramData\Microsoft\Windows\Start Menu\Programs"); foreach ($d in $dirs) { if ($d -and (Test-Path $d)) { Get-ChildItem -Path $d -Recurse -Filter *.lnk | Where-Object { $_.BaseName -notmatch '^(uninstall|remove|help|readme|website|homepage)' } | ForEach-Object { $out += [pscustomobject]@{ id=[string]$_.FullName; name=[string]$_.BaseName; source='shortcut' } } } }; [Console]::Out.Write((ConvertTo-Json -InputObject @($out) -Compress -Depth 3))"#;
    match run_powershell(script) {
        Ok(raw) => parse_app_json(&raw),
        Err(_) => Vec::new(),
    }
}

fn launch_known_app(app: &AppEntry) -> Result<(), String> {
    if !cfg!(windows) {
        return Err("Launching Start Menu apps is only available on Windows.".into());
    }
    if app.id.trim().is_empty() || app.id.chars().any(|c| c.is_control()) {
        return Err("That app entry is not valid.".into());
    }
    let mut command = Command::new("explorer.exe");
    if app.source == "shortcut" {
        command.arg(&app.id);
    } else {
        command.arg(format!("shell:AppsFolder\\{}", app.id));
    }
    command
        .spawn()
        .map(|_| ())
        .map_err(|e| format!("Couldn't ask Windows to open {}: {e}", app.name))
}

// ---------------------------------------------------------------------------
// Files (home-folder allowlist)
// ---------------------------------------------------------------------------

fn home_dir() -> Result<PathBuf, String> {
    std::env::var_os("USERPROFILE")
        .or_else(|| std::env::var_os("HOME"))
        .map(PathBuf::from)
        .ok_or_else(|| "This system didn't report a home folder.".to_string())
}

fn canonical_home() -> Result<PathBuf, String> {
    let home = home_dir()?;
    fs::canonicalize(&home).map_err(|e| format!("Couldn't resolve your home folder: {e}"))
}

fn build_places() -> Vec<Place> {
    let Ok(home) = home_dir() else {
        return Vec::new();
    };
    let candidates: [(&str, &str, &str); 6] = [
        ("desktop", "Desktop", "Desktop"),
        ("documents", "Documents", "Documents"),
        ("downloads", "Downloads", "Downloads"),
        ("pictures", "Pictures", "Pictures"),
        ("music", "Music", "Music"),
        ("videos", "Videos", "Videos"),
    ];
    let mut places = Vec::new();
    places.push(Place {
        id: "home".into(),
        label: "Home".into(),
        path: home.to_string_lossy().to_string(),
    });
    for (id, label, folder) in candidates {
        let direct = home.join(folder);
        let one_drive = home.join("OneDrive").join(folder);
        let chosen = if direct.is_dir() {
            Some(direct)
        } else if one_drive.is_dir() {
            Some(one_drive)
        } else {
            None
        };
        if let Some(path) = chosen {
            places.push(Place {
                id: id.into(),
                label: label.into(),
                path: path.to_string_lossy().to_string(),
            });
        }
    }
    places
}

fn within_home(canonical: &Path, home: &Path) -> bool {
    canonical == home || canonical.starts_with(home)
}

fn list_folder_entries(requested: &str) -> Result<FolderListing, String> {
    let home = canonical_home()?;
    let target = PathBuf::from(requested);
    let canonical = fs::canonicalize(&target)
        .map_err(|e| format!("Couldn't open that folder: {e}"))?;
    if !within_home(&canonical, &home) {
        return Err("NITRO only browses folders inside your home folder.".into());
    }
    let meta = fs::metadata(&canonical).map_err(|e| format!("Couldn't read that folder: {e}"))?;
    if !meta.is_dir() {
        return Err("That path is not a folder.".into());
    }
    let mut truncated = false;
    let mut entries: Vec<FolderEntry> = Vec::new();
    let reader = fs::read_dir(&canonical).map_err(|e| format!("Couldn't list that folder: {e}"))?;
    for item in reader.flatten() {
        let name = item.file_name().to_string_lossy().to_string();
        if name.starts_with('.') {
            continue;
        }
        if entries.len() >= 500 {
            truncated = true;
            break;
        }
        let path = item.path();
        let Ok(meta) = item.metadata() else { continue };
        let is_dir = meta.is_dir();
        let modified = meta
            .modified()
            .ok()
            .and_then(|t| t.duration_since(std::time::UNIX_EPOCH).ok())
            .map(|d| d.as_secs());
        entries.push(FolderEntry {
            name,
            path: path.to_string_lossy().to_string(),
            is_dir,
            size: if is_dir { None } else { Some(meta.len()) },
            modified,
        });
    }
    entries.sort_by(|a, b| {
        b.is_dir
            .cmp(&a.is_dir)
            .then_with(|| a.name.to_lowercase().cmp(&b.name.to_lowercase()))
    });
    let parent = canonical
        .parent()
        .filter(|p| within_home(p, &home))
        .map(|p| p.to_string_lossy().to_string());
    Ok(FolderListing {
        path: canonical.to_string_lossy().to_string(),
        parent,
        entries,
        truncated,
    })
}

fn open_allowed_path(requested: &str) -> Result<(), String> {
    if !cfg!(windows) {
        return Err("Opening files is only wired to Windows Explorer in this build.".into());
    }
    let home = canonical_home()?;
    let canonical = fs::canonicalize(requested)
        .map_err(|e| format!("That item is no longer available: {e}"))?;
    if !within_home(&canonical, &home) {
        return Err("NITRO only opens items inside your home folder.".into());
    }
    Command::new("explorer.exe")
        .arg(&canonical)
        .spawn()
        .map(|_| ())
        .map_err(|e| format!("Couldn't open that item: {e}"))
}

// ---------------------------------------------------------------------------
// Autostart (HKCU Run, no admin required) and host settings pages
// ---------------------------------------------------------------------------

fn current_exe_string() -> String {
    std::env::current_exe()
        .map(|p| p.to_string_lossy().to_string())
        .unwrap_or_default()
}

pub fn parse_reg_run_output(stdout: &str, name: &str) -> Option<String> {
    for line in stdout.lines() {
        let trimmed = line.trim();
        if !trimmed.starts_with(name) {
            continue;
        }
        let rest = trimmed[name.len()..].trim_start();
        let Some(index) = rest.to_uppercase().find("REG_SZ") else {
            continue;
        };
        let value = rest[index + "REG_SZ".len()..].trim();
        if !value.is_empty() {
            return Some(value.to_string());
        }
    }
    None
}

fn autostart_status_impl() -> AutostartStatus {
    let current_exe = current_exe_string();
    if !cfg!(windows) {
        return AutostartStatus {
            supported: false,
            enabled: false,
            target: None,
            current_exe,
            message: "Launch at login is implemented for Windows (HKCU Run) only.".into(),
        };
    }
    let output = Command::new("reg")
        .args(["query", AUTOSTART_KEY, "/v", AUTOSTART_NAME])
        .output();
    match output {
        Ok(out) if out.status.success() => {
            let stdout = String::from_utf8_lossy(&out.stdout);
            let target = parse_reg_run_output(&stdout, AUTOSTART_NAME);
            let matches_current = target
                .as_deref()
                .map(|t| t.trim_matches('"').eq_ignore_ascii_case(&current_exe))
                .unwrap_or(false);
            let enabled = target.is_some();
            AutostartStatus {
                supported: true,
                enabled,
                target,
                current_exe,
                message: if matches_current {
                    "NITRO PC starts when you sign in to Windows.".into()
                } else if enabled {
                    "The current login entry points to a different NITRO PC executable.".into()
                } else {
                    "NITRO PC does not start automatically.".into()
                },
            }
        }
        Ok(_) => AutostartStatus {
            supported: true,
            enabled: false,
            target: None,
            current_exe,
            message: "NITRO PC does not start automatically.".into(),
        },
        Err(e) => AutostartStatus {
            supported: true,
            enabled: false,
            target: None,
            current_exe,
            message: format!("Couldn't read the Windows login items: {e}"),
        },
    }
}

fn set_autostart_impl(enabled: bool) -> Result<AutostartStatus, String> {
    if !cfg!(windows) {
        return Err("Launch at login is implemented for Windows (HKCU Run) only.".into());
    }
    let exe = current_exe_string();
    if exe.is_empty() {
        return Err("Couldn't determine the running NITRO PC executable.".into());
    }
    if enabled {
        let quoted = format!("\"{exe}\" --autostart");
        let output = Command::new("reg")
            .args([
                "add",
                AUTOSTART_KEY,
                "/v",
                AUTOSTART_NAME,
                "/t",
                "REG_SZ",
                "/d",
                &quoted,
                "/f",
            ])
            .output()
            .map_err(|e| format!("Couldn't update Windows login items: {e}"))?;
        if !output.status.success() {
            let stderr = String::from_utf8_lossy(&output.stderr);
            return Err(format!("Windows rejected the login item: {}", stderr.trim()));
        }
    } else {
        let output = Command::new("reg")
            .args(["delete", AUTOSTART_KEY, "/v", AUTOSTART_NAME, "/f"])
            .output()
            .map_err(|e| format!("Couldn't update Windows login items: {e}"))?;
        if !output.status.success() {
            // Deleting a missing value is success from the user's point of view; verify below.
            let status = autostart_status_impl();
            if status.enabled {
                let stderr = String::from_utf8_lossy(&output.stderr);
                return Err(format!("Windows rejected the login item change: {}", stderr.trim()));
            }
        }
    }
    let status = autostart_status_impl();
    if status.enabled != enabled {
        return Err("Windows didn't apply the login item change. Check the Run registry key.".into());
    }
    Ok(status)
}

fn open_host_settings_impl(page: &str) -> Result<(), String> {
    let uri = host_settings_uri(page).ok_or_else(|| "That settings page is not in the NITRO allowlist.".to_string())?;
    if !cfg!(windows) {
        return Err("Opening Windows Settings is only available on Windows.".into());
    }
    Command::new("cmd")
        .args(["/C", "start", "", uri])
        .spawn()
        .map(|_| ())
        .map_err(|e| format!("Couldn't open Windows Settings: {e}"))
}

// ---------------------------------------------------------------------------
// Tauri commands
// ---------------------------------------------------------------------------

#[tauri::command]
fn get_platform_info() -> PlatformInfo {
    let hostname = std::env::var("COMPUTERNAME")
        .or_else(|_| std::env::var("HOSTNAME"))
        .unwrap_or_else(|_| "Unknown".to_string());
    PlatformInfo {
        os: std::env::consts::OS.to_string(),
        arch: std::env::consts::ARCH.to_string(),
        family: std::env::consts::FAMILY.to_string(),
        app_version: env!("CARGO_PKG_VERSION").to_string(),
        debug: cfg!(debug_assertions),
        home_dir: home_dir()
            .map(|p| p.to_string_lossy().to_string())
            .unwrap_or_default(),
        hostname,
        autostart_supported: cfg!(windows),
    }
}

#[tauri::command]
fn list_apps(refresh: bool, cache: State<'_, AppCache>) -> Result<Vec<AppEntry>, String> {
    if !cfg!(windows) {
        return Err("Start Menu discovery is implemented for Windows in this build.".into());
    }
    let mut guard = cache
        .apps
        .lock()
        .map_err(|_| "App cache is unavailable.".to_string())?;
    if !refresh && !guard.is_empty() {
        return Ok(guard.clone());
    }
    let apps = discover_start_apps();
    if apps.is_empty() && refresh {
        return Err("Windows didn't return any Start Menu apps. Try again or check PowerShell access.".into());
    }
    *guard = apps;
    Ok(guard.clone())
}

#[tauri::command]
fn launch_app(id: String, cache: State<'_, AppCache>) -> Result<(), String> {
    let mut guard = cache
        .apps
        .lock()
        .map_err(|_| "App cache is unavailable.".to_string())?;
    if guard.is_empty() && cfg!(windows) {
        *guard = discover_start_apps();
    }
    let found = guard.iter().find(|app| app.id == id).cloned();
    let app = found.ok_or_else(|| "That app is no longer in the Start Menu list. Refresh the library and try again.".to_string())?;
    launch_known_app(&app)
}

#[tauri::command]
fn load_settings(app: tauri::AppHandle) -> Result<DesktopSettings, String> {
    let path = settings_path(&app)?;
    Ok(load_settings_from(&path))
}

#[tauri::command]
fn save_settings(app: tauri::AppHandle, settings: DesktopSettings) -> Result<DesktopSettings, String> {
    let path = settings_path(&app)?;
    save_settings_to(&path, &settings)
}

#[tauri::command]
fn known_places() -> Vec<Place> {
    build_places()
}

#[tauri::command]
fn list_folder(path: String) -> Result<FolderListing, String> {
    list_folder_entries(&path)
}

#[tauri::command]
fn open_path(path: String) -> Result<(), String> {
    open_allowed_path(&path)
}

#[tauri::command]
fn open_host_settings(page: String) -> Result<(), String> {
    open_host_settings_impl(&page)
}

#[tauri::command]
fn autostart_status() -> AutostartStatus {
    autostart_status_impl()
}

#[tauri::command]
fn set_autostart(enabled: bool) -> Result<AutostartStatus, String> {
    set_autostart_impl(enabled)
}

#[tauri::command]
fn open_config_dir(app: tauri::AppHandle) -> Result<(), String> {
    let dir = app
        .path()
        .app_config_dir()
        .map_err(|e| format!("Couldn't resolve the NITRO config folder: {e}"))?;
    fs::create_dir_all(&dir).map_err(|e| format!("Couldn't create the NITRO config folder: {e}"))?;
    if !cfg!(windows) {
        return Err("Opening Explorer is only available on Windows.".into());
    }
    Command::new("explorer.exe")
        .arg(&dir)
        .spawn()
        .map(|_| ())
        .map_err(|e| format!("Couldn't open the config folder: {e}"))
}

#[cfg_attr(mobile, tauri::mobile_entry_point)]
pub fn run() {
    tauri::Builder::default()
        .manage(AppCache::default())
        .invoke_handler(tauri::generate_handler![
            get_platform_info,
            list_apps,
            launch_app,
            load_settings,
            save_settings,
            known_places,
            list_folder,
            open_path,
            open_host_settings,
            autostart_status,
            set_autostart,
            open_config_dir
        ])
        .run(tauri::generate_context!())
        .expect("error while running NITRO PC");
}

#[cfg(test)]
mod tests {
    use super::*;

    fn sample_city() -> WeatherCity {
        WeatherCity {
            name: "Lagos".into(),
            region: "Lagos".into(),
            country: "Nigeria".into(),
            latitude: 6.45,
            longitude: 3.39,
        }
    }

    #[test]
    fn defaults_are_valid_and_onboarding_is_not_done() {
        let s = DesktopSettings::default().normalized();
        assert!(!s.onboarded);
        assert_eq!(s.wallpaper, "dawn");
        assert_eq!(s.theme, "auto");
        assert_eq!(s.accent, "frost");
        assert!(s.home_clock && s.home_weather && s.home_controls && s.home_dock);
    }

    #[test]
    fn unknown_appearance_values_fall_back() {
        let s = DesktopSettings {
            wallpaper: "neon".into(),
            theme: "midnight".into(),
            accent: "lime".into(),
            ..DesktopSettings::default()
        }
        .normalized();
        assert_eq!(s.wallpaper, "dawn");
        assert_eq!(s.theme, "auto");
        assert_eq!(s.accent, "frost");
    }

    #[test]
    fn supported_appearance_values_are_kept() {
        for w in WALLPAPERS {
            let s = DesktopSettings { wallpaper: w.into(), ..Default::default() }.normalized();
            assert_eq!(s.wallpaper, w);
        }
        for t in THEMES {
            let s = DesktopSettings { theme: t.into(), ..Default::default() }.normalized();
            assert_eq!(s.theme, t);
        }
        for a in ACCENTS {
            let s = DesktopSettings { accent: a.into(), ..Default::default() }.normalized();
            assert_eq!(s.accent, a);
        }
    }

    #[test]
    fn pinned_and_recent_lists_are_deduplicated_and_capped() {
        let mut pinned = vec!["  ".to_string(), "a".into(), "a".into(), "b\n".into()];
        pinned.extend((0..20).map(|i| format!("app-{i}")));
        let s = DesktopSettings { pinned_apps: pinned, recent_apps: vec!["x".into(), "x".into()], ..Default::default() }.normalized();
        assert_eq!(s.pinned_apps.len(), 12);
        assert_eq!(s.pinned_apps[0], "a");
        assert!(!s.pinned_apps.iter().any(|v| v.contains('\n')));
        assert_eq!(s.recent_apps, vec!["x".to_string()]);
    }

    #[test]
    fn invalid_city_is_dropped_along_with_weather() {
        let cache = WeatherCache { city_name: "Lagos, Nigeria".into(), temperature_c: 29.0, feels_like_c: 31.0, high_c: 32.0, low_c: 25.0, wind_kmh: 12.0, humidity: 70, weather_code: 1, is_day: true, updated_at: 123 };
        let s = DesktopSettings {
            city: Some(WeatherCity { name: "   ".into(), ..sample_city() }),
            weather: Some(cache),
            ..Default::default()
        }
        .normalized();
        assert!(s.city.is_none());
        assert!(s.weather.is_none());
    }

    #[test]
    fn out_of_range_coordinates_are_rejected() {
        let s = DesktopSettings { city: Some(WeatherCity { latitude: 91.0, ..sample_city() }), ..Default::default() }.normalized();
        assert!(s.city.is_none());
    }

    #[test]
    fn matching_weather_cache_is_kept_only_for_matching_city() {
        let cache = WeatherCache { city_name: "Lagos, Nigeria".into(), temperature_c: 29.0, feels_like_c: 31.0, high_c: 32.0, low_c: 25.0, wind_kmh: 12.0, humidity: 70, weather_code: 1, is_day: true, updated_at: 123 };
        let kept = DesktopSettings { city: Some(sample_city()), weather: Some(cache.clone()), ..Default::default() }.normalized();
        assert!(kept.weather.is_some());
        let wrong_city = DesktopSettings { city: Some(WeatherCity { name: "Abuja".into(), ..sample_city() }), weather: Some(cache.clone()), ..Default::default() }.normalized();
        assert!(wrong_city.weather.is_none());
        let absurd = WeatherCache { temperature_c: 999.0, ..cache };
        let dropped = DesktopSettings { city: Some(sample_city()), weather: Some(absurd), ..Default::default() }.normalized();
        assert!(dropped.weather.is_none());
    }

    #[test]
    fn settings_round_trip_through_disk_and_normalize() {
        let dir = std::env::temp_dir().join(format!("nitro-pc-test-{}", std::process::id()));
        let _ = fs::remove_dir_all(&dir);
        fs::create_dir_all(&dir).unwrap();
        let path = dir.join("settings.json");
        let dirty = DesktopSettings { onboarded: true, wallpaper: "aurora".into(), theme: "dark".into(), accent: "violet".into(), clock_24h: false, pinned_apps: vec!["a".into(), "a".into()], ..Default::default() };
        let saved = save_settings_to(&path, &dirty).unwrap();
        assert_eq!(saved.pinned_apps, vec!["a".to_string()]);
        let loaded = load_settings_from(&path);
        assert_eq!(loaded, saved);
        assert!(loaded.onboarded);
        assert!(!loaded.clock_24h);
        let _ = fs::remove_dir_all(&dir);
    }

    #[test]
    fn corrupt_settings_file_is_backed_up_and_defaults_return() {
        let dir = std::env::temp_dir().join(format!("nitro-pc-corrupt-{}", std::process::id()));
        let _ = fs::remove_dir_all(&dir);
        fs::create_dir_all(&dir).unwrap();
        let path = dir.join("settings.json");
        fs::write(&path, "{ not valid json").unwrap();
        let loaded = load_settings_from(&path);
        assert_eq!(loaded, DesktopSettings::default());
        assert!(dir.join("settings.corrupt.json").exists());
        let _ = fs::remove_dir_all(&dir);
    }

    #[test]
    fn host_settings_are_allowlisted() {
        assert_eq!(host_settings_uri("display"), Some("ms-settings:display"));
        assert_eq!(host_settings_uri("wifi"), Some("ms-settings:network-wifi"));
        assert_eq!(host_settings_uri("shell:calc"), None);
        assert_eq!(host_settings_uri("../about"), None);
        assert_eq!(host_settings_uri(""), None);
    }

    #[test]
    fn app_json_parser_handles_arrays_objects_and_cleans_entries() {
        let array = r#"[{"id":"a","name":"Zeta","source":"start_apps"},{"id":"b","name":"alpha","source":"start_apps"},{"id":"a","name":"Zeta","source":"start_apps"},{"id":"","name":"Bad","source":"start_apps"}]"#;
        let apps = parse_app_json(array);
        assert_eq!(apps.len(), 2);
        assert_eq!(apps[0].name, "alpha");
        assert_eq!(apps[1].id, "a");
        let single = parse_app_json(r#"{"id":"one","name":"One","source":"shortcut"}"#);
        assert_eq!(single.len(), 1);
        assert!(parse_app_json("not json").is_empty());
        assert!(parse_app_json("").is_empty());
    }

    #[test]
    fn reg_output_parser_reads_run_entries() {
        let stdout = "\r\nHKEY_CURRENT_USER\\Software\\Microsoft\\Windows\\CurrentVersion\\Run\r\n    NITRO PC    REG_SZ    \"C:\\Apps\\NITRO PC\\nitro-desktop.exe\" --autostart\r\n\r\n";
        let parsed = parse_reg_run_output(stdout, AUTOSTART_NAME);
        assert_eq!(parsed.as_deref(), Some("\"C:\\Apps\\NITRO PC\\nitro-desktop.exe\" --autostart"));
        assert_eq!(parse_reg_run_output("", AUTOSTART_NAME), None);
        assert_eq!(parse_reg_run_output("    Other    REG_SZ    x", AUTOSTART_NAME), None);
    }

    #[test]
    fn within_home_blocks_sibling_prefixes() {
        let home = PathBuf::from(r"C:\Users\sam");
        assert!(within_home(Path::new(r"C:\Users\sam"), &home));
        assert!(within_home(Path::new(r"C:\Users\sam\Documents"), &home));
        assert!(!within_home(Path::new(r"C:\Users\samuel\Documents"), &home));
        assert!(!within_home(Path::new(r"C:\Windows"), &home));
    }
}
