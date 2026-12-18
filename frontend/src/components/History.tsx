import { useEffect, useRef, useState } from "react";
import { api } from "../api/client";
import type { ClimateReading, ThermostatSettings } from "../api/types";
import { formatTemp, formatTime } from "../format";

const RANGES = [
  { label: "1 h", hours: 1 },
  { label: "6 h", hours: 6 },
  { label: "24 h", hours: 24 },
] as const;

// Przy odczycie co 10 s doba to ~8600 punktów; wykres uśrednia je do tylu przedziałów.
const MAX_POINTS = 240;
const HEIGHT = 180;
const PAD = { top: 12, right: 8, bottom: 8, left: 8 };

interface Point {
  t: number;
  temperature: number;
}

function downsample(readings: ClimateReading[], from: number, to: number): Point[] {
  const width = (to - from) / MAX_POINTS;
  const buckets = new Map<number, { sum: number; count: number }>();
  for (const r of readings) {
    const t = new Date(r.measuredAt).getTime();
    if (t < from || t > to) continue;
    const key = Math.min(MAX_POINTS - 1, Math.floor((t - from) / width));
    const bucket = buckets.get(key) ?? { sum: 0, count: 0 };
    bucket.sum += r.temperature;
    bucket.count += 1;
    buckets.set(key, bucket);
  }
  return [...buckets.entries()]
    .sort(([a], [b]) => a - b)
    .map(([key, b]) => ({ t: from + (key + 0.5) * width, temperature: b.sum / b.count }));
}

interface Props {
  liveReadings: ClimateReading[];
  thermostat: ThermostatSettings | null;
}

export function History({ liveReadings, thermostat }: Props) {
  const [hours, setHours] = useState<number>(1);
  const [loaded, setLoaded] = useState<{ hours: number; to: number; readings: ClimateReading[] } | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [width, setWidth] = useState(600);
  const chartRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    let cancelled = false;
    const to = new Date();
    api
      .climateHistory(new Date(to.getTime() - hours * 3_600_000), to)
      .then((readings) => !cancelled && setLoaded({ hours, to: to.getTime(), readings }))
      .catch((e: Error) => !cancelled && setError(e.message));
    return () => {
      cancelled = true;
    };
  }, [hours]);

  useEffect(() => {
    const el = chartRef.current;
    if (!el) return;
    const observer = new ResizeObserver(([entry]) => setWidth(entry.contentRect.width));
    observer.observe(el);
    return () => observer.disconnect();
  }, []);

  const loading = !loaded || loaded.hours !== hours;
  // Historia z bazy plus odczyty, które przyszły na żywo po jej pobraniu.
  const fresh = loaded ? liveReadings.filter((r) => new Date(r.measuredAt).getTime() > loaded.to) : [];
  const last = fresh.at(-1);
  const to = Math.max(loaded?.to ?? 0, last ? new Date(last.measuredAt).getTime() : 0);
  const from = to - hours * 3_600_000;
  const points = loaded ? downsample([...loaded.readings, ...fresh], from, to) : [];

  const temps = points.map((p) => p.temperature);
  const band = thermostat?.enabled
    ? [thermostat.targetTemperature - thermostat.hysteresis / 2, thermostat.targetTemperature + thermostat.hysteresis / 2]
    : null;
  const yMin = Math.floor(Math.min(...temps, ...(band ?? [])) - 0.5);
  const yMax = Math.ceil(Math.max(...temps, ...(band ?? [])) + 0.5);
  const x = (t: number) => PAD.left + ((t - from) / (to - from)) * (width - PAD.left - PAD.right);
  const y = (v: number) => PAD.top + ((yMax - v) / (yMax - yMin)) * (HEIGHT - PAD.top - PAD.bottom);
  const path = points.map((p, i) => `${i ? "L" : "M"}${x(p.t).toFixed(1)},${y(p.temperature).toFixed(1)}`).join("");

  const min = points.reduce<Point | null>((m, p) => (!m || p.temperature < m.temperature ? p : m), null);
  const max = points.reduce<Point | null>((m, p) => (!m || p.temperature > m.temperature ? p : m), null);
  const at = (p: Point) => formatTime(new Date(p.t).toISOString());

  return (
    <section className="history" aria-labelledby="history-title">
      <div className="history-head">
        <h2 id="history-title" className="panel-title">Temperatura w czasie</h2>
        <div className="ranges" role="group" aria-label="Zakres wykresu">
          {RANGES.map((r) => (
            <button key={r.hours} type="button" className="range" aria-pressed={hours === r.hours}
              onClick={() => { setHours(r.hours); setError(null); }}>
              {r.label}
            </button>
          ))}
        </div>
      </div>

      <div className="chart" ref={chartRef} data-loading={loading}>
        {points.length > 1 && (
          <svg width={width} height={HEIGHT} role="img"
            aria-label={`Temperatura z ostatnich ${hours} h, od ${formatTemp(min!.temperature)} do ${formatTemp(max!.temperature)}`}>
            {band && (
              <rect className="chart-band" x={PAD.left} width={width - PAD.left - PAD.right}
                y={y(band[1])} height={y(band[0]) - y(band[1])} />
            )}
            {[yMin, yMax].map((v) => (
              <g key={v}>
                <line className="chart-grid" x1={PAD.left} x2={width - PAD.right} y1={y(v)} y2={y(v)} />
                <text className="chart-axis" x={PAD.left + 2} y={y(v) + (v === yMax ? 12 : -4)}>{v}°</text>
              </g>
            ))}
            <path className="chart-line" d={path} />
          </svg>
        )}
      </div>
      {loaded && (
        <div className="chart-times" aria-hidden="true">
          <span>{formatTime(new Date(from).toISOString())}</span>
          <span>{formatTime(new Date(to).toISOString())}</span>
        </div>
      )}

      <p className="history-summary" role={error ? "alert" : undefined}>
        {error
          ? error
          : loading
            ? "Wczytywanie odczytów…"
            : min && max
              ? `Najniżej ${formatTemp(min.temperature)} o ${at(min)}, najwyżej ${formatTemp(max.temperature)} o ${at(max)}.`
              : `Brak odczytów z ostatnich ${hours} h. Hub zapisuje je co 10 s, gdy działa czujnik.`}
      </p>
    </section>
  );
}
