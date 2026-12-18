# Frontend

Dashboard pokoju: temperatura i wilgotność na żywo, historia odczytów, ruch, sterowanie światłem, grzałką i termostatem.
React 19 + TypeScript + Vite.

## Uruchomienie

Wymaga działającego backendu (domyślnie `http://localhost:8090`).

```bash
npm install
npm run dev
```

Strona działa pod `http://localhost:5173`. Ten adres jest domyślnie dopuszczony w CORS backendu.

## Konfiguracja

Adres backendu ustawia `VITE_API_URL` w pliku `.env` (wzór: `.env.example`).

## Skąd biorą się dane

- Po otwarciu strony i po każdym ponownym połączeniu: REST (`/api/...`), czyli aktualny stan z bazy.
- Potem: WebSocket (STOMP, `/ws`), czyli każdy nowy odczyt, zmiana stanu urządzenia, ruch, status huba i nastawy termostatu.
