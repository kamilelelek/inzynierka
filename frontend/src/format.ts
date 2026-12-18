const decimal = new Intl.NumberFormat("pl-PL", { minimumFractionDigits: 1, maximumFractionDigits: 1 });
const time = new Intl.DateTimeFormat("pl-PL", { hour: "2-digit", minute: "2-digit" });
const timeSeconds = new Intl.DateTimeFormat("pl-PL", { hour: "2-digit", minute: "2-digit", second: "2-digit" });
const dayTime = new Intl.DateTimeFormat("pl-PL", { day: "numeric", month: "short", hour: "2-digit", minute: "2-digit" });

export const formatNumber = (value: number) => decimal.format(value);
export const formatTemp = (value: number) => `${decimal.format(value)} °C`;
export const formatTime = (iso: string) => time.format(new Date(iso));
export const formatTimeSeconds = (iso: string) => timeSeconds.format(new Date(iso));

// Godzina, a dla dni innych niż dzisiejszy także data.
export function formatMoment(iso: string, now: number) {
  const date = new Date(iso);
  return date.toDateString() === new Date(now).toDateString() ? time.format(date) : dayTime.format(date);
}

export function formatDuration(ms: number) {
  const s = Math.max(0, Math.round(ms / 1000));
  if (s < 60) return `${s} s`;
  const min = Math.floor(s / 60);
  if (min < 60) return s % 60 ? `${min} min ${s % 60} s` : `${min} min`;
  const h = Math.floor(min / 60);
  return min % 60 ? `${h} h ${min % 60} min` : `${h} h`;
}

export function formatAgo(iso: string, now: number) {
  const ms = now - new Date(iso).getTime();
  return ms < 5000 ? "przed chwilą" : `${formatDuration(ms)} temu`;
}
