import { useCallback, useEffect, useRef, useState } from "react";
import { createPortal } from "react-dom";
import { formatTime } from "@/lib/format-time";

const KEY = "tminus-duration";

export function Clock() {
  const [duration, setDuration] = useState(180000);
  const [running, setRunning] = useState(false);
  const [elapsed, setElapsed] = useState(0);
  const [editing, setEditing] = useState(false);
  const [idle, setIdle] = useState(false);
  const [pip, setPip] = useState<Window | null>(null);
  const [pipOk, setPipOk] = useState(false);
  const startRef = useRef(0);
  const baseRef = useRef(0);

  useEffect(() => {
    const v = Number(localStorage.getItem(KEY));
    if (v > 0) setDuration(v);
    setPipOk("documentPictureInPicture" in window);
  }, []);

  useEffect(() => {
    if (!running) return;
    let raf = 0;
    const tick = () => {
      setElapsed(baseRef.current + performance.now() - startRef.current);
      raf = requestAnimationFrame(tick);
    };
    raf = requestAnimationFrame(tick);
    return () => cancelAnimationFrame(raf);
  }, [running]);

  useEffect(() => {
    let t: ReturnType<typeof setTimeout>;
    const wake = () => {
      setIdle(false);
      clearTimeout(t);
      t = setTimeout(() => setIdle(true), 2500);
    };
    wake();
    window.addEventListener("pointermove", wake);
    window.addEventListener("pointerdown", wake);
    return () => {
      clearTimeout(t);
      window.removeEventListener("pointermove", wake);
      window.removeEventListener("pointerdown", wake);
    };
  }, []);

  const toggle = useCallback(() => {
    if (editing) return;
    if (running) {
      baseRef.current += performance.now() - startRef.current;
      setRunning(false);
    } else {
      startRef.current = performance.now();
      setRunning(true);
    }
  }, [running, editing]);

  const reset = () => {
    setRunning(false);
    baseRef.current = 0;
    setElapsed(0);
  };

  const popOut = async () => {
    // eslint-disable-next-line @typescript-eslint/no-explicit-any
    const dpip = (window as any).documentPictureInPicture;
    const w: Window = await dpip.requestWindow({ width: 520, height: 120 });
    document.querySelectorAll('link[rel="stylesheet"], style').forEach((n) =>
      w.document.head.appendChild(n.cloneNode(true)),
    );
    w.document.body.className = "pip-body";
    w.addEventListener("pagehide", () => setPip(null));
    setPip(w);
  };

  const text = formatTime(duration - elapsed);
  const display = (
    <button onClick={toggle} onDoubleClick={() => setEditing(true)} className="clock-digits" aria-label="Start or pause countdown">
      {text}
    </button>
  );

  return (
    <main className="flex min-h-screen flex-col items-center justify-center bg-background px-4">
      {pip ? createPortal(<div className="pip-wrap" onClick={toggle}>{display}</div>, pip.document.body) : display}
      {pip && <p className="mt-4 text-sm text-muted-foreground">Clock is floating in its own window.</p>}

      {editing && (
        <EditForm
          duration={duration}
          onSave={(ms) => {
            setDuration(ms);
            localStorage.setItem(KEY, String(ms));
            reset();
            setEditing(false);
          }}
          onCancel={() => setEditing(false)}
        />
      )}

      <div className={`controls ${idle && !editing ? "controls-hidden" : ""}`}>
        <button className="ctl" onClick={toggle}>{running ? "Pause" : "Start"}</button>
        <button className="ctl" onClick={reset}>Reset</button>
        <button className="ctl" onClick={() => { setRunning(false); setEditing(true); }}>Edit</button>
        {pipOk && !pip && <button className="ctl" onClick={popOut}>Pop out</button>}
      </div>
    </main>
  );
}

function EditForm({ duration, onSave, onCancel }: { duration: number; onSave: (ms: number) => void; onCancel: () => void }) {
  const t = Math.floor(duration / 1000);
  const [h, setH] = useState(Math.floor(t / 3600));
  const [m, setM] = useState(Math.floor((t % 3600) / 60));
  const [s, setS] = useState(t % 60);
  const field = (v: number, set: (n: number) => void, label: string, max: number) => (
    <label className="flex flex-col items-center gap-1 text-xs tracking-widest text-muted-foreground">
      <input type="number" min={0} max={max} value={v} onChange={(e) => set(Math.max(0, Math.min(max, Number(e.target.value) || 0)))} className="edit-input" />
      {label}
    </label>
  );
  return (
    <form
      className="mt-8 flex flex-col items-center gap-4"
      onSubmit={(e) => {
        e.preventDefault();
        onSave(Math.max(1000, (h * 3600 + m * 60 + s) * 1000));
      }}
    >
      <div className="flex gap-3">
        {field(h, setH, "HRS", 99)}
        {field(m, setM, "MIN", 59)}
        {field(s, setS, "SEC", 59)}
      </div>
      <div className="flex gap-3">
        <button type="submit" className="ctl">Set</button>
        <button type="button" className="ctl" onClick={onCancel}>Cancel</button>
      </div>
    </form>
  );
}
