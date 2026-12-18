import { useEffect, useReducer } from "react";
import { Client } from "@stomp/stompjs";
import { api, WS_URL } from "../api/client";
import type { ClimateReading, Device, HubStatus, MotionEvent, ThermostatSettings } from "../api/types";

export type Connection = "connecting" | "live" | "offline";

export interface HomeState {
  connection: Connection;
  // Błąd pobrania stanu z REST; komunikat jest gotowy do pokazania.
  loadError: string | null;
  loaded: boolean;
  climate: ClimateReading | null;
  // Odczyty, które przyszły na żywo od otwarcia strony (dopisywane do wykresu historii).
  liveReadings: ClimateReading[];
  devices: Device[];
  hub: HubStatus | null;
  thermostat: ThermostatSettings | null;
  // Od najnowszego
  motion: MotionEvent[];
}

interface Snapshot {
  climate: ClimateReading | null;
  devices: Device[];
  hub: HubStatus;
  thermostat: ThermostatSettings;
  motion: MotionEvent[];
}

type Action =
  | { type: "connection"; connection: Connection }
  | { type: "snapshot"; snapshot: Snapshot }
  | { type: "loadError"; message: string }
  | { type: "climate"; reading: ClimateReading }
  | { type: "device"; device: Device }
  | { type: "hub"; hub: HubStatus }
  | { type: "motion"; event: MotionEvent }
  | { type: "thermostat"; settings: ThermostatSettings };

const MOTION_LIMIT = 30;
const LIVE_READINGS_LIMIT = 5000;

const initialState: HomeState = {
  connection: "connecting",
  loadError: null,
  loaded: false,
  climate: null,
  liveReadings: [],
  devices: [],
  hub: null,
  thermostat: null,
  motion: [],
};

const newer = (a: ClimateReading | null, b: ClimateReading | null) =>
  !a ? b : !b ? a : a.measuredAt >= b.measuredAt ? a : b;

function reducer(state: HomeState, action: Action): HomeState {
  switch (action.type) {
    case "connection":
      return { ...state, connection: action.connection };
    case "snapshot":
      return {
        ...state,
        ...action.snapshot,
        // Odczyt z WebSocketu mógł przyjść przed odpowiedzią REST: zostaje nowszy.
        climate: newer(state.climate, action.snapshot.climate),
        loaded: true,
        loadError: null,
      };
    case "loadError":
      return { ...state, loadError: action.message };
    case "climate":
      return {
        ...state,
        climate: newer(state.climate, action.reading),
        liveReadings: [...state.liveReadings, action.reading].slice(-LIVE_READINGS_LIMIT),
      };
    case "device":
      return {
        ...state,
        devices: state.devices.map((d) => (d.code === action.device.code ? action.device : d)),
      };
    case "hub":
      return { ...state, hub: action.hub };
    case "motion":
      return { ...state, motion: [action.event, ...state.motion].slice(0, MOTION_LIMIT) };
    case "thermostat":
      return { ...state, thermostat: action.settings };
  }
}

async function loadSnapshot(): Promise<Snapshot> {
  const [climate, devices, hub, thermostat, motion] = await Promise.all([
    api.latestClimate(),
    api.devices(),
    api.hubStatus(),
    api.thermostat(),
    api.motionEvents(MOTION_LIMIT),
  ]);
  return { climate, devices, hub, thermostat, motion };
}

// Stan pokoju: najpierw REST (stan z bazy), potem zmiany na żywo przez STOMP.
// Po każdym ponownym połączeniu stan jest pobierany od nowa, bo w przerwie mogły przepaść zmiany.
export function useHome() {
  const [state, dispatch] = useReducer(reducer, initialState);

  useEffect(() => {
    const refresh = () =>
      loadSnapshot()
        .then((snapshot) => dispatch({ type: "snapshot", snapshot }))
        .catch((e: Error) => dispatch({ type: "loadError", message: e.message }));

    const client = new Client({
      brokerURL: WS_URL,
      reconnectDelay: 3000,
      onConnect: () => {
        dispatch({ type: "connection", connection: "live" });
        const on = <T,>(topic: string, handle: (payload: T) => void) =>
          client.subscribe(topic, (message) => handle(JSON.parse(message.body) as T));
        on<ClimateReading>("/topic/climate", (reading) => dispatch({ type: "climate", reading }));
        on<Device>("/topic/devices", (device) => dispatch({ type: "device", device }));
        on<HubStatus>("/topic/hub", (hub) => dispatch({ type: "hub", hub }));
        on<MotionEvent>("/topic/motion", (event) => dispatch({ type: "motion", event }));
        on<ThermostatSettings>("/topic/thermostat", (settings) => dispatch({ type: "thermostat", settings }));
        refresh();
      },
      onWebSocketClose: () => dispatch({ type: "connection", connection: "offline" }),
    });

    // Gdy backend nie działa, WebSocket nie powie dlaczego; REST da czytelny komunikat.
    refresh();
    client.activate();
    return () => {
      void client.deactivate();
    };
  }, []);

  return {
    state,
    // Odpowiedź PUT pokazujemy od razu, nie czekając na push z /topic/thermostat.
    applyThermostat: (settings: ThermostatSettings) => dispatch({ type: "thermostat", settings }),
  };
}
