import type { MotionEvent } from "../api/types";
import { formatAgo, formatDuration, formatMoment } from "../format";

interface Props {
  events: MotionEvent[];
  now: number;
}

interface Episode {
  start: string;
  end: string | null;
}

// Hub wysyła początek (motion=true) i koniec ruchu (motion=false); lista jest od najnowszego.
function toEpisodes(events: MotionEvent[]): Episode[] {
  const episodes: Episode[] = [];
  let laterEnd: string | null = null;
  for (const e of events) {
    if (e.motion) {
      episodes.push({ start: e.detectedAt, end: laterEnd });
      laterEnd = null;
    } else {
      laterEnd = e.detectedAt;
    }
  }
  return episodes;
}

export function Motion({ events, now }: Props) {
  const episodes = toEpisodes(events).slice(0, 8);
  const ongoing = episodes[0] && !episodes[0].end;

  return (
    <section className="panel" aria-labelledby="motion-title">
      <h2 id="motion-title" className="panel-title">Ruch</h2>
      {episodes.length === 0 ? (
        <p className="muted">Czujnik nie wykrył jeszcze ruchu.</p>
      ) : (
        <>
          <p className="motion-now" data-active={ongoing}>
            {ongoing ? "Ktoś jest w pokoju" : `Ostatni ruch ${formatAgo(episodes[0].end ?? episodes[0].start, now)}`}
          </p>
          <ol className="motion-list">
            {episodes.map((ep) => (
              <li key={ep.start}>
                <time dateTime={ep.start}>{formatMoment(ep.start, now)}</time>
                <span className="muted">
                  {ep.end ? formatDuration(new Date(ep.end).getTime() - new Date(ep.start).getTime()) : "trwa"}
                </span>
              </li>
            ))}
          </ol>
        </>
      )}
    </section>
  );
}
