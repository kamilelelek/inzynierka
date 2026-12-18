import type { ClimateReading, Device, DeviceState, HubStatus, MotionEvent, ThermostatSettings } from "./types";

export const API_URL = (import.meta.env.VITE_API_URL ?? "http://localhost:8090").replace(/\/$/, "");
export const WS_URL = API_URL.replace(/^http/, "ws") + "/ws";

// Backend zwraca błędy jako ProblemDetail (RFC 9457); pole detail jest gotowym komunikatem po polsku.
export class ApiError extends Error {
  readonly status: number;

  constructor(status: number, message: string) {
    super(message);
    this.status = status;
  }
}

async function request<T>(path: string, init?: RequestInit): Promise<T> {
  let response: Response;
  try {
    response = await fetch(API_URL + path, {
      ...init,
      headers: init?.body ? { "Content-Type": "application/json" } : undefined,
    });
  } catch {
    throw new ApiError(0, `Serwer ${API_URL} nie odpowiada. Sprawdź, czy backend jest uruchomiony.`);
  }
  if (!response.ok) {
    const problem = await response.json().catch(() => null);
    throw new ApiError(response.status, problem?.detail ?? `Serwer zwrócił błąd ${response.status}`);
  }
  if (response.status === 202 || response.status === 204) {
    return undefined as T;
  }
  return response.json() as Promise<T>;
}

export const api = {
  // 404, dopóki hub nie przyśle pierwszego odczytu: to normalny stan, nie błąd.
  latestClimate: () =>
    request<ClimateReading>("/api/climate/latest").catch((e: unknown) => {
      if (e instanceof ApiError && e.status === 404) return null;
      throw e;
    }),
  climateHistory: (from: Date, to: Date) =>
    request<ClimateReading[]>(
      `/api/climate/history?from=${from.toISOString()}&to=${to.toISOString()}`,
    ),
  devices: () => request<Device[]>("/api/devices"),
  hubStatus: () => request<HubStatus>("/api/hub/status"),
  motionEvents: (limit = 30) => request<MotionEvent[]>(`/api/motion/events?limit=${limit}`),
  thermostat: () => request<ThermostatSettings>("/api/thermostat"),
  // 202: komenda poszła do huba, nowy stan przyjdzie przez WebSocket
  sendCommand: (code: string, state: DeviceState) =>
    request<void>(`/api/devices/${code}/command`, { method: "POST", body: JSON.stringify({ state }) }),
  saveThermostat: (settings: ThermostatSettings) =>
    request<ThermostatSettings>("/api/thermostat", { method: "PUT", body: JSON.stringify(settings) }),
};
