import { useEffect, useRef, useState } from "react";
import { LabShell } from "../lab/Kit";
import { rs } from "../lib/rs";

/** Abhijit dash: a marker sweeps the day; tap as it crosses the glowing window. The window narrows as you chain hits. */
export function Abhijit() {
  const [pos, setPos] = useState(0);
  const [run, setRun] = useState(false);
  const [streak, setStreak] = useState(0);
  const [best, setBest] = useState(0);
  const [msg, setMsg] = useState("Tap when the marker is inside the window");
  const [win, setWin] = useState({ c: 0.5, w: 0.2 });
  const dir = useRef(1);
  const speed = 0.55 + Math.min(streak, 10) * 0.07;

  useEffect(() => {
    if (!run) return;
    let raf = 0;
    let last = performance.now();
    const tick = (t: number) => {
      const dt = (t - last) / 1000;
      last = t;
      setPos((p) => {
        let n = p + dir.current * speed * dt;
        if (n > 1) { n = 1; dir.current = -1; }
        if (n < 0) { n = 0; dir.current = 1; }
        return n;
      });
      raf = requestAnimationFrame(tick);
    };
    raf = requestAnimationFrame(tick);
    return () => cancelAnimationFrame(raf);
  }, [run, speed]);

  const press = () => {
    if (!run) {
      setRun(true);
      setMsg("Go");
      return;
    }
    const hit = Math.abs(pos - win.c) <= win.w / 2;
    if (hit) {
      const s = streak + 1;
      setStreak(s);
      setBest((b) => Math.max(b, s));
      const w = Math.max(0.07, 0.2 - s * 0.012);
      setWin({ w, c: 0.12 + Math.random() * 0.76 });
      setMsg(Math.abs(pos - win.c) < win.w / 6 ? "Exact" : "In the window");
    } else {
      setStreak(0);
      setWin({ c: 0.12 + Math.random() * 0.76, w: 0.2 });
      setMsg("Missed, the window moved");
    }
  };

  return (
    <LabShell title="Abhijit dash">
      <div className="hair r-lg bg-card dp-16">
        <div className="relative h-[84px] overflow-hidden bg-chip" style={{ borderRadius: rs(22) }}>
          <div
            className="absolute inset-y-0 transition-all duration-300"
            style={{ left: `${(win.c - win.w / 2) * 100}%`, width: `${win.w * 100}%`, background: "var(--hero)" }}
          />
          <div className="absolute inset-y-[10px] w-[6px] bg-ink" style={{ left: `calc(${pos * 100}% - 3px)`, borderRadius: rs(3) }} />
        </div>
        <div className="dmt-13 flex items-end justify-between">
          <div>
            <div className="font-grotesk text-[44px] font-semibold tnum leading-none">{streak}</div>
            <div className="text-[10.5px] text-muted">In a row</div>
          </div>
          <div className="text-right">
            <div className="font-grotesk text-[22px] font-semibold tnum leading-none">{best}</div>
            <div className="text-[10.5px] text-muted">Best</div>
          </div>
        </div>
      </div>
      <div className="text-center text-[13px] font-medium">{msg}</div>
      <button type="button" onPointerDown={press} className="press h-[64px] w-full select-none bg-ink text-[15px] font-semibold text-paper" style={{ borderRadius: rs(32) }}>
        {run ? "Strike" : "Start"}
      </button>
    </LabShell>
  );
}
