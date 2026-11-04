import { useEffect, useRef, useState } from "react";
import { createPortal } from "react-dom";
import { formatTime } from "@/lib/format-time";

const KEY = "tminus-digits";

function digitsToMs(d: string) {
  const p = d.padStart(6, "0");
  const h = Number(p.slice(0, 2)), m = Number(p.slice(2, 4)), s = Number(p.slice(4, 6));
  return (h * 3600 + m * 60 + s) * 1000;
}

export function Clock() {
  const [digits, setDigits] = useState("");
  const [floating, setFloating] = useState(false);
  const [pip, setPip] = useState<Window | null>(null);
  const canvasRef = useRef<HTMLCanvasElement | null>(null);

  useEffect(() => {
    const v = localStorage.getItem(KEY);
    if (v) setDigits(v);
  }, []);
  useEffect(() => { localStorage.setItem(KEY, digits); }, [digits]);

  const press = (k: string) => setDigits((d) => (d + k).replace(/^0+/, "").slice(-6));
  const back = () => setDigits((d) => d.slice(0, -1));
  const preset = (min: number) => {
    const h = Math.floor(min / 60), m = min % 60;
    setDigits(`${h}${String(m).padStart(2, "0")}00`.replace(/^0+/, ""));
  };

  const float = async () => {
    // eslint-disable-next-line @typescript-eslint/no-explicit-any
    const dpip = (window as any).documentPictureInPicture;
    if (dpip) {
      try {
        const w: Window = await dpip.requestWindow({ width: 420, height: 110 });
        document.querySelectorAll('link[rel="stylesheet"], style').forEach((n) => w.document.head.appendChild(n.cloneNode(true)));
        w.document.documentElement.className = "dark";
        w.document.body.className = "pip-body";
        w.addEventListener("pagehide", () => { setPip(null); setFloating(false); });
        setPip(w);
      } catch { /* fall back */ }
    } else if (document.pictureInPictureEnabled) {
      try {
        const c = document.createElement("canvas"); c.width = 480; c.height = 80;
        canvasRef.current = c;
        drawClock(c, formatTime(digitsToMs(digits)));
        const v = document.createElement("video");
        v.muted = true; v.playsInline = true;
        v.srcObject = c.captureStream(30);
        await v.play();
        await v.requestPictureInPicture();
        v.addEventListener("leavepictureinpicture", () => { canvasRef.current = null; });
      } catch { canvasRef.current = null; }
    }
    setFloating(true);
  };

  const p = digits.padStart(6, "0");
  const duration = Math.max(1000, digitsToMs(digits));

  if (floating) {
    const view = <FloatClock duration={duration} canvasRef={canvasRef} onExit={() => { if (document.pictureInPictureElement) document.exitPictureInPicture(); canvasRef.current = null; pip?.close(); setPip(null); setFloating(false); }} />;
    if (pip) return (
      <main className="flex min-h-screen items-center justify-center bg-background">
        {createPortal(view, pip.document.body)}
        <button className="ctl" onClick={() => { pip.close(); }}>Close float</button>
      </main>
    );
    return <div className="float-full">{view}</div>;
  }

  const keys = ["1", "2", "3", "4", "5", "6", "7", "8", "9", "00", "0"];
  return (
    <main className="home">
      <h1 className="home-title">T-Minus</h1>
      <div className="home-time">{p.slice(0, 2)}:{p.slice(2, 4)}:{p.slice(4, 6)}</div>
      <div className="presets">
        {[1, 5, 10, 15].map((m) => <button key={m} className="chip" onClick={() => preset(m)}>{m}m</button>)}
      </div>
      <div className="keypad">
        {keys.map((k) => <button key={k} className="key" onClick={() => press(k)}>{k}</button>)}
        <button className="key" onClick={back} aria-label="Delete">⌫</button>
      </div>
      <button className="float-btn" onClick={float} disabled={!digits}>Float</button>
    </main>
  );
}

function drawClock(c: HTMLCanvasElement, text: string) {
  const g = c.getContext("2d")!;
  g.fillStyle = "#000"; g.fillRect(0, 0, c.width, c.height);
  g.fillStyle = "#fff"; g.font = "40px Orbitron, sans-serif";
  g.textAlign = "center"; g.textBaseline = "middle";
  g.fillText(text, c.width / 2, c.height / 2);
}

function FloatClock({ duration, onExit, canvasRef }: { duration: number; onExit: () => void; canvasRef?: { current: HTMLCanvasElement | null } }) {
  const [running, setRunning] = useState(false);
  const [elapsed, setElapsed] = useState(0);
  const startRef = useRef(0);
  const baseRef = useRef(0);
  const tapRef = useRef<ReturnType<typeof setTimeout> | null>(null);
  const holdRef = useRef<ReturnType<typeof setTimeout> | null>(null);
  const runRef = useRef(false);

  useEffect(() => {
    if (!running) return;
    let raf = 0;
    const tick = () => { setElapsed(baseRef.current + performance.now() - startRef.current); raf = requestAnimationFrame(tick); };
    raf = requestAnimationFrame(tick);
    return () => cancelAnimationFrame(raf);
  }, [running]);

  const toggle = () => {
    if (runRef.current) { baseRef.current += performance.now() - startRef.current; runRef.current = false; setRunning(false); }
    else { startRef.current = performance.now(); runRef.current = true; setRunning(true); }
  };
  const reset = () => { runRef.current = false; setRunning(false); baseRef.current = 0; setElapsed(0); };

  const onTap = () => {
    if (tapRef.current) { clearTimeout(tapRef.current); tapRef.current = null; reset(); return; }
    tapRef.current = setTimeout(() => { tapRef.current = null; toggle(); }, 250);
  };

  const text = formatTime(duration - elapsed);
  useEffect(() => { if (canvasRef?.current) drawClock(canvasRef.current, text); }, [text, canvasRef]);

  return (
    <div
      className="float-clock"
      onClick={onTap}
      onPointerDown={() => { holdRef.current = setTimeout(onExit, 900); }}
      onPointerUp={() => holdRef.current && clearTimeout(holdRef.current)}
      onPointerLeave={() => holdRef.current && clearTimeout(holdRef.current)}
      onContextMenu={(e) => e.preventDefault()}
    >
      {text}
    </div>
  );
}
