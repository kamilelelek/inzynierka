// Te same kształty co DTO backendu (pl.pk.smarthome.dto); daty przychodzą jako ISO 8601.

export type DeviceState = "ON" | "OFF";
export type DeviceType = "LIGHT" | "HEATER";

export interface ClimateReading {
  temperature: number;
  humidity: number;
  measuredAt: string;
}

export interface Device {
  code: string;
  name: string;
  type: DeviceType;
  state: DeviceState;
  stateUpdatedAt: string | null;
}

export interface HubStatus {
  online: boolean;
  since: string | null;
}

export interface MotionEvent {
  motion: boolean;
  detectedAt: string;
}

export interface ThermostatSettings {
  enabled: boolean;
  targetTemperature: number;
  hysteresis: number;
}

// Granice z walidacji backendu (ThermostatSettingsDto)
export const TARGET_MIN = 5;
export const TARGET_MAX = 30;
export const HYSTERESIS_MAX = 5;
