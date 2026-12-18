import { useState } from "react";
import { api } from "../api/client";
import type { Device, DeviceState } from "../api/types";
import { formatMoment } from "../format";

// Tyle czekamy na potwierdzenie stanu od huba, zanim pokażemy, że coś poszło nie tak.
const CONFIRM_TIMEOUT_MS = 10_000;

interface Pending {
  state: DeviceState;
  sentAt: number;
}

interface Props {
  devices: Device[];
  hubOnline: boolean;
  thermostatEnabled: boolean;
  now: number;
}

export function Devices({ devices, hubOnline, thermostatEnabled, now }: Props) {
  const [pending, setPending] = useState<Record<string, Pending>>({});
  const [errors, setErrors] = useState<Record<string, string>>({});

  async function toggle(device: Device) {
    const state: DeviceState = device.state === "ON" ? "OFF" : "ON";
    setErrors((e) => ({ ...e, [device.code]: "" }));
    setPending((p) => ({ ...p, [device.code]: { state, sentAt: Date.now() } }));
    try {
      await api.sendCommand(device.code, state);
    } catch (e) {
      setPending((p) => {
        const rest = { ...p };
        delete rest[device.code];
        return rest;
      });
      setErrors((errs) => ({ ...errs, [device.code]: (e as Error).message }));
    }
  }

  return (
    <section className="panel" aria-labelledby="devices-title">
      <h2 id="devices-title" className="panel-title">Urządzenia</h2>
      <ul className="devices">
        {devices.map((device) => {
          const on = device.state === "ON";
          const request = pending[device.code];
          // Oczekuje, dopóki hub nie zgłosi żądanego stanu (przychodzi przez WebSocket).
          const waiting = request && request.state !== device.state;
          const timedOut = waiting && now - request.sentAt > CONFIRM_TIMEOUT_MS;
          const lockedByThermostat = device.type === "HEATER" && thermostatEnabled;
          const disabled = !hubOnline || lockedByThermostat || (waiting && !timedOut);

          let note: string | null = null;
          if (errors[device.code]) note = errors[device.code];
          else if (timedOut) note = "Hub nie potwierdził zmiany. Sprawdź, czy hub działa, i spróbuj ponownie.";
          else if (waiting) note = request.state === "ON" ? "Włączanie…" : "Wyłączanie…";
          else if (lockedByThermostat) note = "Steruje termostat. Wyłącz go, żeby sterować ręcznie.";
          else if (!hubOnline) note = "Hub jest offline, komendy nie dotrą.";

          return (
            <li key={device.code} className="device" data-on={on} data-type={device.type}>
              <div className="device-text">
                <span className="device-name">{device.name}</span>
                <span className="device-state">
                  {on ? "Włączone" : "Wyłączone"}
                  {device.stateUpdatedAt && ` od ${formatMoment(device.stateUpdatedAt, now)}`}
                </span>
                {note && (
                  <span className={errors[device.code] || timedOut ? "device-note warning" : "device-note"} role="status">
                    {note}
                  </span>
                )}
              </div>
              <button
                type="button"
                role="switch"
                aria-checked={on}
                aria-label={device.name}
                className="switch"
                disabled={disabled}
                onClick={() => toggle(device)}
              >
                <span className="switch-knob" />
              </button>
            </li>
          );
        })}
      </ul>
    </section>
  );
}
