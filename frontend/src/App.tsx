import { Devices } from "./components/Devices";
import { History } from "./components/History";
import { Motion } from "./components/Motion";
import { RoomClimate } from "./components/RoomClimate";
import { StatusBar } from "./components/StatusBar";
import { Thermostat } from "./components/Thermostat";
import { useHome } from "./live/useHome";
import { useNow } from "./useNow";

export default function App() {
  const { state, applyThermostat } = useHome();
  const now = useNow();
  const heating = state.devices.some((d) => d.type === "HEATER" && d.state === "ON");

  return (
    <div className="page">
      <StatusBar connection={state.connection} hub={state.hub} now={now} />

      {!state.loaded ? (
        <p className={state.loadError ? "banner warning" : "banner"} role={state.loadError ? "alert" : "status"}>
          {state.loadError ?? "Wczytywanie stanu pokoju…"}
        </p>
      ) : (
        <main className="layout">
          <div className="primary">
            <RoomClimate climate={state.climate} thermostat={state.thermostat} heating={heating} now={now} />
            <History liveReadings={state.liveReadings} thermostat={state.thermostat} />
          </div>
          <div className="controls">
            <Devices devices={state.devices} hubOnline={state.hub?.online ?? false}
              thermostatEnabled={state.thermostat?.enabled ?? false} now={now} />
            {state.thermostat && <Thermostat settings={state.thermostat} onSaved={applyThermostat} />}
            <Motion events={state.motion} now={now} />
          </div>
        </main>
      )}
    </div>
  );
}
