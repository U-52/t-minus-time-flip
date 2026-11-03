/** remaining = target - now. Positive => T-, zero/negative => T+. Shows tenths. */
export function formatTime(remainingMs: number): string {
  const sign = remainingMs > 0 ? "-" : "+";
  const abs = Math.abs(remainingMs);
  const ds = remainingMs > 0 ? Math.ceil(abs / 100) : Math.floor(abs / 100);
  const h = Math.floor(ds / 36000);
  const m = Math.floor((ds % 36000) / 600);
  const s = Math.floor((ds % 600) / 10);
  const p = (n: number) => String(n).padStart(2, "0");
  return `T${sign}${p(h)}:${p(m)}:${p(s)}.${ds % 10}`;
}
