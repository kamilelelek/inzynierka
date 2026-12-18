import { useEffect, useState } from "react";

// Aktualny czas odświeżany co intervalMs, do napisów typu "2 min temu".
export function useNow(intervalMs = 1000) {
  const [now, setNow] = useState(() => Date.now());
  useEffect(() => {
    const id = setInterval(() => setNow(Date.now()), intervalMs);
    return () => clearInterval(id);
  }, [intervalMs]);
  return now;
}
