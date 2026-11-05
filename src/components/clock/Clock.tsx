import { useEffect, useRef, useState } from "react";
import { createPortal } from "react-dom";
import { Pause, Play, RotateCcw, X } from "lucide-react";
import { Button } from "@/components/ui/button";
import { formatTime } from "@/lib/format-time";

const KEY = "tminus-digits";

type PipWindowApi = { requestWindow: (options: { width: number; height: number }) => Promise<Window> };

function digitsToMs(d: string) {
  const p = d.padStart(6, "0");
  return (Number(p.slice(0, 2)) * 3600 + Number(p.slice(2, 4)) * 60 + Number(p.slice(4, 6))) * 1000;
}

export function Clock() {
  const [digits, setDigits] = useState("");
  const [loaded, setLoaded] = useState(false);
  const [floating, setFloating] = useState(false);
  const [opening, setOpening] = useState(false);
  const [pip, setPip] = useState<Window | null>(null);
  const [error, setError] = useState("");
  const [duration, setDuration] = useState(0);
  const [running, setRunning] = useState(false);
  const [elapsed, setElapsed] = useState(0);
  const startRef = useRef(0);
  const baseRef = useRef(0);
  const runRef = useRef(false);
  const mediaRef = useRef<{ canvas: HTMLCanvasElement; video: HTMLVideoElement; stream: MediaStream } | null>(null);
  const windowRef = useRef<Window | null>(null);
  const tapRef = useRef<ReturnType<typeof setTimeout> | null>(null);
  const holdRef = useRef<ReturnType<typeof setTimeout> | null>(null);
  const heldRef = useRef(false);
  const openingRef = useRef(false);

  useEffect(() => {
    try {
      const v = localStorage.getItem(KEY);
      if (v) setDigits(v.replace(/\D/g, "").slice(-6));
    } catch { /* Time entry still works when browser storage is unavailable. */ }
    setLoaded(true);
    return () => {
      windowRef.current?.close();
      mediaRef.current?.stream.getTracks().forEach((track) => track.stop());
      if (tapRef.current) clearTimeout(tapRef.current);
      if (holdRef.current) clearTimeout(holdRef.current);
    };
  }, []);
  useEffect(() => {
    if (loaded) {
      try { localStorage.setItem(KEY, digits); } catch { /* Storage is optional. */ }
    }
  }, [digits, loaded]);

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

  const reset = () => {
    if (tapRef.current) clearTimeout(tapRef.current);
    tapRef.current = null;
    runRef.current = false;
    setRunning(false);
    baseRef.current = 0;
    setElapsed(0);
  };
  const toggle = () => {
    if (tapRef.current) clearTimeout(tapRef.current);
    tapRef.current = null;
    if (runRef.current) {
      baseRef.current += performance.now() - startRef.current;
      setElapsed(baseRef.current);
      runRef.current = false;
      setRunning(false);
    } else {
      startRef.current = performance.now();
      runRef.current = true;
      setRunning(true);
    }
  };
  const closeFloat = () => {
    reset();
    if (holdRef.current) clearTimeout(holdRef.current);
    holdRef.current = null;
    const external = windowRef.current;
    windowRef.current = null;
    external?.close();
    if (document.pictureInPictureElement) void document.exitPictureInPicture().catch(() => {});
    mediaRef.current?.stream.getTracks().forEach((track) => track.stop());
    mediaRef.current = null;
    setPip(null);
    setFloating(false);
  };
  const onTap = () => {
    if (heldRef.current) { heldRef.current = false; return; }
    if (tapRef.current) { reset(); return; }
    tapRef.current = setTimeout(() => { tapRef.current = null; toggle(); }, 250);
  };

  const text = formatTime(duration - elapsed);
  useEffect(() => {
    const canvas = mediaRef.current?.canvas;
    if (canvas) drawClock(canvas, text);
  }, [text]);

  const float = async () => {
    if (openingRef.current || floating || !digitsToMs(digits)) return;
    openingRef.current = true;
    setError("");
    setOpening(true);
    const target = digitsToMs(digits);
    reset();
    setDuration(target);
    const dpip = (window as Window & { documentPictureInPicture?: PipWindowApi }).documentPictureInPicture;
    try {
      if (dpip) {
        const w = await dpip.requestWindow({ width: 420, height: 110 });
        prepareWindow(w);
        w.addEventListener("pagehide", closeFloat, { once: true });
        windowRef.current = w;
        setPip(w);
      } else if (document.pictureInPictureEnabled && "requestPictureInPicture" in HTMLVideoElement.prototype) {
        const canvas = document.createElement("canvas");
        canvas.width = 480; canvas.height = 80;
        drawClock(canvas, formatTime(target));
        const video = document.createElement("video");
        video.muted = true; video.playsInline = true;
        const stream = canvas.captureStream(30);
        video.srcObject = stream;
        mediaRef.current = { canvas, video, stream };
        video.addEventListener("leavepictureinpicture", closeFloat, { once: true });
        await video.play();
        await video.requestPictureInPicture();
      } else {
        const w = window.open("", "tminus-clock", "popup=yes,width=420,height=110,top=0,left=0");
        if (!w) throw new Error("Window blocked");
        prepareWindow(w);
        w.addEventListener("pagehide", closeFloat, { once: true });
        windowRef.current = w;
        setPip(w);
      }
      setFloating(true);
    } catch {
      mediaRef.current?.stream.getTracks().forEach((track) => track.stop());
      mediaRef.current = null;
      setError("Unable to open a floating window. Allow pop-ups or use Chrome or Edge on desktop.");
    } finally { openingRef.current = false; setOpening(false); }
  };

  const press = (k: string) => setDigits((d) => (d + k).replace(/^0+/, "").slice(-6));
  const preset = (min: number) => setDigits(`${Math.floor(min / 60)}${String(min % 60).padStart(2, "0")}00`.replace(/^0+/, ""));
  const p = digits.padStart(6, "0");
  const keys = ["1", "2", "3", "4", "5", "6", "7", "8", "9", "00", "0"];

  return (
    <main className="home">
      <h1 className="home-title">T-Minus</h1>
      <output className="home-time" aria-label="Countdown duration">{p.slice(0, 2)}:{p.slice(2, 4)}:{p.slice(4, 6)}</output>
      <div className="presets">
        {[1, 5, 10, 15].map((m) => <Button variant="ghost" key={m} className="chip" onClick={() => preset(m)}>{m}m</Button>)}
      </div>
      <div className="keypad">
        {keys.map((k) => <Button variant="ghost" key={k} className="key h-auto" onClick={() => press(k)}>{k}</Button>)}
        <Button variant="ghost" className="key h-auto" onClick={() => setDigits((d) => d.slice(0, -1))} aria-label="Delete">⌫</Button>
      </div>
      <Button variant="outline" className="float-btn h-auto" onClick={float} disabled={!digitsToMs(digits) || opening || floating}>{opening ? "Opening…" : "Float"}</Button>
      {error && <p role="alert" className="text-sm text-muted-foreground text-center">{error}</p>}
      {floating && <div className="flex items-center gap-3">
        <Button variant="ghost" size="icon" aria-label={running ? "Pause" : "Start"} title={running ? "Pause" : "Start"} onClick={toggle}>{running ? <Pause /> : <Play />}</Button>
        <Button variant="ghost" size="icon" aria-label="Reset" title="Reset" onClick={reset}><RotateCcw /></Button>
        <Button variant="ghost" size="icon" aria-label="Close float" title="Close float" onClick={closeFloat}><X /></Button>
      </div>}
      {pip && createPortal(
        <div className="float-clock" role="button" tabIndex={0} aria-label="Countdown clock" onClick={onTap}
          onKeyDown={(e) => { if (e.key === "Enter" || e.key === " ") { e.preventDefault(); toggle(); } }}
          onPointerDown={() => {
            heldRef.current = false;
            if (holdRef.current) clearTimeout(holdRef.current);
            holdRef.current = setTimeout(() => { heldRef.current = true; closeFloat(); }, 900);
          }}
          onPointerUp={() => { if (holdRef.current) clearTimeout(holdRef.current); }}
          onPointerLeave={() => { if (holdRef.current) clearTimeout(holdRef.current); }}
          onPointerCancel={() => { if (holdRef.current) clearTimeout(holdRef.current); }}
          onContextMenu={(e) => e.preventDefault()}>{text}</div>, pip.document.body)}
    </main>
  );
}

function prepareWindow(w: Window) {
  w.document.title = "T-Minus — Floating Clock";
  document.querySelectorAll('link[rel="stylesheet"], style').forEach((n) => w.document.head.appendChild(n.cloneNode(true)));
  w.document.documentElement.className = "dark";
  w.document.body.className = "pip-body";
}

function drawClock(c: HTMLCanvasElement, text: string) {
  const g = c.getContext("2d");
  if (!g) return;
  const tokens = getComputedStyle(document.documentElement);
  g.fillStyle = tokens.getPropertyValue("--background").trim();
  g.fillRect(0, 0, c.width, c.height);
  g.fillStyle = tokens.getPropertyValue("--foreground").trim();
  g.font = "20px Orbitron, sans-serif";
  g.textAlign = "center"; g.textBaseline = "middle";
  g.fillText(text, c.width / 2, c.height / 2);
}
