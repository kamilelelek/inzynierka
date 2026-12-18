import type { ThermostatSettings } from "../api/types";
import { formatTemp } from "../format";

interface Props {
  temperature: number;
  thermostat: ThermostatSettings | null;
  heating: boolean;
}

// Skala temperatury z pasmem histerezy: grzałka włącza się na lewej krawędzi pasma, wyłącza na prawej.
export function ThermoScale({ temperature, thermostat, heating }: Props) {
  const target = thermostat?.targetTemperature ?? temperature;
  const half = (thermostat?.hysteresis ?? 0) / 2;
  const lo = Math.floor(Math.min(16, temperature, target - half)) - 1;
  const hi = Math.ceil(Math.max(28, temperature, target + half)) + 1;
  const at = (value: number) => `${((value - lo) / (hi - lo)) * 100}%`;
  const ticks = Array.from({ length: hi - lo + 1 }, (_, i) => lo + i);

  return (
    <div className="scale" data-heating={heating}>
      <div className="scale-track" aria-hidden="true">
        {thermostat?.enabled && (
          <div
            className="scale-band"
            style={{ left: at(target - half), width: `calc(${at(target + half)} - ${at(target - half)})` }}
          />
        )}
        {thermostat?.enabled && <div className="scale-target" style={{ left: at(target) }} />}
        {ticks.map((t) => (
          <span key={t} className="scale-tick" data-major={t % 5 === 0} style={{ left: at(t) }}>
            {t % 5 === 0 && <span className="scale-label">{t}°</span>}
          </span>
        ))}
        <div className="scale-needle" style={{ left: at(temperature) }} />
      </div>
      <p className="scale-caption">
        {thermostat?.enabled ? (
          <>
            Termostat utrzymuje {formatTemp(target)}. Grzałka włącza się poniżej {formatTemp(target - half)} i
            wyłącza powyżej {formatTemp(target + half)}.
          </>
        ) : (
          "Termostat jest wyłączony, grzałką sterujesz ręcznie."
        )}
      </p>
    </div>
  );
}
