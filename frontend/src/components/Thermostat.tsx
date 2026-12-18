import { useState, type FormEvent } from "react";
import { api } from "../api/client";
import { HYSTERESIS_MAX, TARGET_MAX, TARGET_MIN, type ThermostatSettings } from "../api/types";
import { formatNumber } from "../format";

interface Props {
  settings: ThermostatSettings;
  onSaved: (settings: ThermostatSettings) => void;
}

const round1 = (value: number) => Math.round(value * 10) / 10;

interface StepperProps {
  label: string;
  value: number;
  step: number;
  min: number;
  max: number;
  onChange: (value: number) => void;
}

function Stepper({ label, value, step, min, max, onChange }: StepperProps) {
  return (
    <div className="stepper" role="group" aria-label={label}>
      <span className="stepper-label">{label}</span>
      <button type="button" aria-label={`${label}: mniej`} disabled={value <= min}
        onClick={() => onChange(round1(Math.max(min, value - step)))}>
        −
      </button>
      <output className="stepper-value" aria-live="polite">{formatNumber(value)} °C</output>
      <button type="button" aria-label={`${label}: więcej`} disabled={value >= max}
        onClick={() => onChange(round1(Math.min(max, value + step)))}>
        +
      </button>
    </div>
  );
}

// Szkic nastaw jest lokalny do zapisu. Gdy nastawy na serwerze się zmienią (zapis albo push z innego okna),
// formularz startuje od nowa od wartości serwera.
export function Thermostat({ settings, onSaved }: Props) {
  const [draft, setDraft] = useState(settings);
  const [base, setBase] = useState(settings);
  const [saving, setSaving] = useState(false);
  const [message, setMessage] = useState<{ text: string; error: boolean } | null>(null);
  if (base !== settings) {
    setBase(settings);
    setDraft(settings);
  }
  const changed =
    draft.enabled !== settings.enabled ||
    draft.targetTemperature !== settings.targetTemperature ||
    draft.hysteresis !== settings.hysteresis;

  const update = (patch: Partial<ThermostatSettings>) => {
    setDraft((d) => ({ ...d, ...patch }));
    setMessage(null);
  };

  async function save(event: FormEvent) {
    event.preventDefault();
    setSaving(true);
    try {
      onSaved(await api.saveThermostat(draft));
      setMessage({ text: "Nastawy zapisane", error: false });
    } catch (e) {
      setMessage({ text: (e as Error).message, error: true });
    } finally {
      setSaving(false);
    }
  }

  return (
    <section className="panel" aria-labelledby="thermostat-title">
      <h2 id="thermostat-title" className="panel-title">Termostat</h2>
      <form className="thermostat" onSubmit={save}>
        <label className="toggle">
          <input type="checkbox" checked={draft.enabled} onChange={(e) => update({ enabled: e.target.checked })} />
          Steruj grzałką automatycznie
        </label>
        <Stepper label="Temperatura zadana" value={draft.targetTemperature} step={0.5}
          min={TARGET_MIN} max={TARGET_MAX} onChange={(v) => update({ targetTemperature: v })} />
        <Stepper label="Histereza" value={draft.hysteresis} step={0.1}
          min={0.1} max={HYSTERESIS_MAX} onChange={(v) => update({ hysteresis: v })} />
        <div className="form-actions">
          <button type="submit" className="button" disabled={!changed || saving}>
            {saving ? "Zapisywanie…" : "Zapisz nastawy"}
          </button>
          {message && (
            <span className={message.error ? "form-message warning" : "form-message"} role="status">
              {message.text}
            </span>
          )}
        </div>
      </form>
    </section>
  );
}
