import { cityDisplayName, type WeatherCache, type WeatherCity } from "./domain";

interface GeocodingResult {
  name?: unknown;
  admin1?: unknown;
  country?: unknown;
  latitude?: unknown;
  longitude?: unknown;
}

interface GeocodingResponse {
  results?: GeocodingResult[];
}

interface ForecastResponse {
  current?: {
    temperature_2m?: unknown;
    apparent_temperature?: unknown;
    relative_humidity_2m?: unknown;
    weather_code?: unknown;
    wind_speed_10m?: unknown;
    is_day?: unknown;
  };
  daily?: {
    temperature_2m_max?: unknown[];
    temperature_2m_min?: unknown[];
  };
}

const TIMEOUT_MS = 12_000;

async function fetchJson<T>(url: string): Promise<T> {
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), TIMEOUT_MS);
  try {
    const response = await fetch(url, { signal: controller.signal, headers: { Accept: "application/json" } });
    if (!response.ok) {
      throw new Error(`Open-Meteo answered with status ${response.status}.`);
    }
    return (await response.json()) as T;
  } catch (error) {
    if (error instanceof DOMException && error.name === "AbortError") {
      throw new Error("The weather service took too long to answer. Check your connection and try again.");
    }
    if (error instanceof TypeError) {
      throw new Error("Couldn't reach Open-Meteo. Check your internet connection and try again.");
    }
    throw error;
  } finally {
    clearTimeout(timer);
  }
}

function text(value: unknown): string {
  return typeof value === "string" ? value.trim() : "";
}

function number(value: unknown): number | null {
  return typeof value === "number" && Number.isFinite(value) ? value : null;
}

export async function searchCities(query: string): Promise<WeatherCity[]> {
  const trimmed = query.trim();
  if (trimmed.length < 2) return [];
  const url =
    "https://geocoding-api.open-meteo.com/v1/search?name=" +
    encodeURIComponent(trimmed) +
    "&count=6&language=en&format=json";
  const data = await fetchJson<GeocodingResponse>(url);
  const results = Array.isArray(data.results) ? data.results : [];
  const seen = new Set<string>();
  const cities: WeatherCity[] = [];
  for (const item of results) {
    const name = text(item.name);
    const latitude = number(item.latitude);
    const longitude = number(item.longitude);
    if (!name || latitude === null || longitude === null) continue;
    if (latitude < -90 || latitude > 90 || longitude < -180 || longitude > 180) continue;
    const city: WeatherCity = {
      name,
      region: text(item.admin1),
      country: text(item.country),
      latitude,
      longitude,
    };
    const key = `${city.name}|${city.region}|${city.country}|${city.latitude.toFixed(2)}`;
    if (seen.has(key)) continue;
    seen.add(key);
    cities.push(city);
  }
  return cities;
}

export async function fetchForecast(city: WeatherCity): Promise<WeatherCache> {
  const params = new URLSearchParams({
    latitude: String(city.latitude),
    longitude: String(city.longitude),
    current:
      "temperature_2m,apparent_temperature,relative_humidity_2m,weather_code,wind_speed_10m,is_day",
    daily: "temperature_2m_max,temperature_2m_min",
    timezone: "auto",
    forecast_days: "1",
  });
  const data = await fetchJson<ForecastResponse>(
    `https://api.open-meteo.com/v1/forecast?${params.toString()}`
  );
  const current = data.current;
  if (!current) throw new Error("Open-Meteo returned an empty forecast.");
  const temperature = number(current.temperature_2m);
  const feels = number(current.apparent_temperature);
  const humidity = number(current.relative_humidity_2m);
  const code = number(current.weather_code);
  const wind = number(current.wind_speed_10m);
  const highs = Array.isArray(data.daily?.temperature_2m_max) ? data.daily?.temperature_2m_max : [];
  const lows = Array.isArray(data.daily?.temperature_2m_min) ? data.daily?.temperature_2m_min : [];
  const high = number(highs?.[0]) ?? temperature ?? 0;
  const low = number(lows?.[0]) ?? temperature ?? 0;
  if (temperature === null || feels === null || humidity === null || code === null || wind === null) {
    throw new Error("Open-Meteo returned an incomplete forecast.");
  }
  const clamp = (value: number, min: number, max: number) => Math.min(max, Math.max(min, value));
  return {
    cityName: cityDisplayName(city),
    temperatureC: clamp(Math.round(temperature * 10) / 10, -120, 70),
    feelsLikeC: clamp(Math.round(feels * 10) / 10, -120, 80),
    highC: clamp(Math.round(high * 10) / 10, -120, 70),
    lowC: clamp(Math.round(low * 10) / 10, -120, 70),
    windKmh: clamp(Math.round(wind), 0, 500),
    humidity: Math.round(clamp(humidity, 0, 100)),
    weatherCode: Math.round(code),
    isDay: current.is_day !== 0,
    updatedAt: Date.now(),
  };
}
