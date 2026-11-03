/** remaining = target - now. Positive => T-, zero/negative => T+ */
export function formatTime(remainingMs: number): string {
  const sign = remainingMs > 0 ? "-" : "+";
  const abs = Math.abs(remainingMs);
  // Round up while counting down so T-00:00:00.00 only shows at zero
  const cs = remainingMs > 0 ? Math.ceil(abs / 10) : Math.floor(abs / 10);
  const h = Math.floor(cs / 360000);
  const m = Math.floor((cs % 360000) / 6000);
  const s = Math.floor((cs % 6000) / 100);
  const c = cs % 100;
  const p = (n: number) => String(n).padStart(2, "0");
  return `T${sign}${p(h)}:${p(m)}:${p(s)}.${p(c)}`;
}
