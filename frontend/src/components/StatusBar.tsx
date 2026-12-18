import type { HubStatus } from "../api/types";
import type { Connection } from "../live/useHome";
import { formatAgo } from "../format";

interface Props {
  connection: Connection;
  hub: HubStatus | null;
  now: number;
}

// Dwa niezależne połączenia: przeglądarka z backendem (WebSocket) i hub z backendem (MQTT).
export function StatusBar({ connection, hub, now }: Props) {
  const serverText =
    connection === "live" ? "Dane na żywo" : connection === "connecting" ? "Łączenie z serwerem" : "Brak połączenia z serwerem, ponawiam";

  return (
    <header className="status-bar">
      <h1 className="room-name">Pokój</h1>
      <ul className="status-list">
        <li className="status" data-state={connection === "live" ? "ok" : "warn"}>
          {serverText}
        </li>
        {hub && (
          <li className="status" data-state={hub.online ? "ok" : "warn"}>
            {hub.online ? "Hub połączony" : "Hub offline"}
            {hub.since && <span className="status-since">, {formatAgo(hub.since, now).replace(" temu", "")}</span>}
          </li>
        )}
      </ul>
    </header>
  );
}
