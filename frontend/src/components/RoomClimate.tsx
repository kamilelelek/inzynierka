import type { ClimateReading, ThermostatSettings } from "../api/types";
import { formatAgo, formatNumber, formatTimeSeconds } from "../format";
import { ThermoScale } from "./ThermoScale";

// Hub czyta DHT22 co 10 s; starszy odczyt oznacza problem z czujnikiem albo hubem (jak w backendzie: 40 s).
const STALE_AFTER_MS = 40_000;

interface Props {
  climate: ClimateReading | null;
  thermostat: ThermostatSettings | null;
  heating: boolean;
  now: number;
}

export function RoomClimate({ climate, thermostat, heating, now }: Props) {
  if (!climate) {
    return (
      <section className="climate" aria-labelledby="climate-title">
        <h2 id="climate-title" className="visually-hidden">Temperatura</h2>
        <p className="climate-empty">
          Hub nie przysłał jeszcze żadnego odczytu. Pierwszy pojawi się tutaj kilka sekund po uruchomieniu huba.
        </p>
      </section>
    );
  }

  const stale = now - new Date(climate.measuredAt).getTime() > STALE_AFTER_MS;
  const [whole, fraction] = formatNumber(climate.temperature).split(",");

  return (
    <section className="climate" aria-labelledby="climate-title">
      <h2 id="climate-title" className="visually-hidden">Temperatura</h2>
      <p className="climate-reading" data-stale={stale}>
        <span className="temp">
          <span className="temp-whole">{whole}</span>
          <span className="temp-fraction">,{fraction}</span>
          <span className="temp-unit">°C</span>
        </span>
        <span className="humidity">wilgotność {formatNumber(climate.humidity)} %</span>
      </p>
      <ThermoScale temperature={climate.temperature} thermostat={thermostat} heating={heating} />
      <p className={stale ? "climate-age warning" : "climate-age"} role={stale ? "alert" : undefined}>
        {stale
          ? `Brak nowych odczytów od ${formatAgo(climate.measuredAt, now).replace(" temu", "")}. Sprawdź hub i czujnik.`
          : `Odczyt z ${formatTimeSeconds(climate.measuredAt)}`}
      </p>
    </section>
  );
}
