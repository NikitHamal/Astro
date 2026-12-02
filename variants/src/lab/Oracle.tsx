import { Hand, Shuffle } from "lucide-react";
import { useCallback, useEffect, useMemo, useRef, useState } from "react";
import { PixelPlanet } from "../components/PixelPlanet";
import { rs } from "../lib/rs";
import { DECK } from "./deck";
import { drawQuote, type Quote } from "./quotes";
import { Card, LabShell } from "./Kit";

/* ---------- geometry ---------- */
const N = 14; // cards in the stack
const W = 164;
const H = 230;
const STAGE = 430;
const DS = 0.62; // deck scale: cards are laid out at full size so the drawn card is never upscaled
const DECK_CY = STAGE - 22 - (H * DS) / 2;
const HOME_CY = H / 2 + 10;
const LIFT = HOME_CY - DECK_CY; // pose.y of the drawn card
const PERSPECTIVE = 900;

type Pose = { x: number; y: number; r: number; s: number };
type Stop = { p: Pose; at: number; ease?: string };

const tr = (p: Pose) => `translate3d(${p.x}px,${p.y}px,0) rotate(${p.r}deg) scale(${p.s})`;
const flipTr = (deg: number) => `perspective(${PERSPECTIVE}px) rotateY(${deg}deg)`;
const rest = (k: number): Pose => ({ x: 0, y: -k * 0.9, r: Math.sin(k * 12.9898) * 1.7, s: DS });
const REDUCE = typeof matchMedia !== "undefined" && matchMedia("(prefers-reduced-motion: reduce)").matches;
const OUT = "cubic-bezier(0.2,0,0,1)";
const SOFT = "cubic-bezier(0.3,0,0.2,1)";

type Phase = "idle" | "shuffling" | "drawing" | "shown" | "returning";
type Spark = { id: number; dx: number; dy: number; size: number; delay: number };

const pad = (n: number) => String(n + 1).padStart(2, "0");

/** The front of a card: 27 ticks around the graha, the drawn nakshatra lit. */
function Front({ pick }: { pick: number }) {
  const [name, planet, deity] = DECK[pick];
  return (
    <>
      <div className="flex items-center justify-between font-grotesk text-[10px] font-bold text-muted tnum">
        <span>{pad(pick)}</span>
        <span>27</span>
      </div>
      <div className="relative flex flex-1 items-center justify-center">
        <svg viewBox="-60 -60 120 120" className="absolute size-[132px]" aria-hidden>
          {DECK.map((_, i) => {
            const a = (i / 27) * Math.PI * 2 - Math.PI / 2;
            const on = i === pick;
            const r1 = on ? 46 : 50;
            return (
              <line
                key={i}
                x1={Math.cos(a) * r1}
                y1={Math.sin(a) * r1}
                x2={Math.cos(a) * 56}
                y2={Math.sin(a) * 56}
                stroke={on ? "var(--ink)" : "var(--line)"}
                strokeWidth={on ? 3 : 1.6}
                strokeLinecap="round"
              />
            );
          })}
        </svg>
        <PixelPlanet planet={planet} size={58} />
      </div>
      <div className="text-center">
        <div className="text-[16px] font-semibold leading-5 tracking-[-0.3px]">{name}</div>
        <div className="text-[10.5px] text-muted">
          {planet} / {deity}
        </div>
      </div>
      <span key={pick} className="sheen pointer-events-none absolute inset-y-0 w-1/3 bg-white/35" />
    </>
  );
}

/** The back: a ring of 27 ticks around the crescent. */
function Back() {
  return (
    <div className="absolute inset-[7px] flex items-center justify-center border border-paper/25" style={{ borderRadius: rs(18) }}>
      <svg viewBox="-60 -60 120 120" className="size-[120px]" aria-hidden>
        {DECK.map((_, i) => {
          const a = (i / 27) * Math.PI * 2 - Math.PI / 2;
          return <line key={i} x1={Math.cos(a) * 49} y1={Math.sin(a) * 49} x2={Math.cos(a) * 56} y2={Math.sin(a) * 56} stroke="var(--bg)" strokeOpacity={i % 9 === 0 ? 0.9 : 0.35} strokeWidth={i % 9 === 0 ? 3 : 1.6} strokeLinecap="round" />;
        })}
        <circle r="38" fill="none" stroke="var(--bg)" strokeOpacity="0.3" strokeWidth="1.2" />
        <path d="M0-22c1.6 7 4 9.4 11 11-7 1.6-9.4 4-11 11-1.6-7-4-9.4-11-11 7-1.6 9.4-4 11-11Z" fill="var(--bg)" />
        <path d="M-17 8h34a17 17 0 0 1-34 0Z" fill="var(--bg)" />
      </svg>
    </div>
  );
}

/**
 * Draw a card. A choreographed sequence built on the Web Animations API: two riffle shuffles
 * (split, then interleave one card at a time), a cut, the draw (lift, arc, overshoot, settle)
 * with a perspective flip and a sheen across the face, then rings and sparks on landing. Pulling
 * the top card up draws straight from the deck; tapping the deck or the button does the full ritual.
 */
export function Oracle() {
  const els = useRef<(HTMLDivElement | null)[]>([]);
  const flips = useRef<(HTMLDivElement | null)[]>([]);
  const flipDeg = useRef<number[]>(Array(N).fill(0));
  const poses = useRef<Pose[]>(Array.from({ length: N }, (_, k) => rest(k)));
  const order = useRef<number[]>(Array.from({ length: N }, (_, k) => k));
  const busy = useRef(false);
  const alive = useRef(true);
  const drag = useRef<{ x: number; y: number; moved: boolean } | null>(null);
  const last = useRef(-1);

  const [phase, setPhase] = useState<Phase>("idle");
  const [drawn, setDrawn] = useState<{ id: number; pick: number } | null>(null);
  const drawnRef = useRef(drawn);
  drawnRef.current = drawn;
  const [burst, setBurst] = useState<{ key: number; sparks: Spark[] } | null>(null);
  const [typed, setTyped] = useState("");
  const [history, setHistory] = useState<number[]>([]);

  useEffect(() => {
    alive.current = true;
    applyZ();
    return () => {
      alive.current = false;
    };
  }, []);

  const applyZ = () => order.current.forEach((id, z) => els.current[id] && (els.current[id]!.style.zIndex = String(z + 1)));

  /** Animate card `id` through stops to `to`, then bake the end pose into its style. */
  const fly = useCallback(async (id: number, to: Pose, ms: number, o: { via?: Stop[]; ease?: string; delay?: number } = {}) => {
    const el = els.current[id];
    if (!el || !alive.current) return;
    const from = poses.current[id];
    const stops = [{ p: from, at: 0 } as Stop, ...(o.via ?? []), { p: to, at: 1 } as Stop];
    poses.current[id] = to;
    const a = el.animate(
      stops.map((s) => ({ transform: tr(s.p), offset: s.at, easing: s.ease ?? o.ease ?? SOFT })),
      { duration: REDUCE ? 1 : ms, delay: REDUCE ? 0 : o.delay ?? 0, easing: "linear", fill: "both" },
    );
    try {
      await a.finished;
    } catch {
      return;
    }
    el.style.transform = tr(to);
    a.cancel();
  }, []);

  const turn = useCallback(async (id: number, deg: number, ms: number, delay = 0) => {
    const el = flips.current[id];
    if (!el || !alive.current) return;
    const from = flipDeg.current[id];
    flipDeg.current[id] = deg;
    const a = el.animate(
      [{ transform: flipTr(from) }, { transform: flipTr((from + deg) / 2), offset: 0.5 }, { transform: flipTr(deg) }],
      { duration: REDUCE ? 1 : ms, delay: REDUCE ? 0 : delay, easing: "cubic-bezier(0.45,0,0.2,1)", fill: "both" },
    );
    try {
      await a.finished;
    } catch {
      return;
    }
    el.style.transform = flipTr(deg);
    a.cancel();
  }, []);

  const riffle = useCallback(
    async (spread: number) => {
      const o = order.current;
      const half = o.length >> 1;
      const A = o.slice(0, half);
      const B = o.slice(half);
      const apart = (id: number, k: number, side: number): Promise<void> =>
        fly(id, { x: side * spread, y: -k * 0.9 - 6, r: side * (7 + (k % 3)), s: DS }, 280, { ease: "cubic-bezier(0.2,0.9,0.3,1.15)", delay: k * 9 });
      await Promise.all([...A.map((id, k) => apart(id, k, -1)), ...B.map((id, k) => apart(id, k, 1))]);
      navigator.vibrate?.(8);
      await new Promise((r) => setTimeout(r, REDUCE ? 0 : 70));
      const merged: number[] = [];
      for (let k = 0; k < half; k++) merged.push(A[k], B[k]);
      order.current = merged;
      applyZ();
      await Promise.all(
        merged.map((id, n) => {
          const from = poses.current[id];
          return fly(id, rest(n), 250, {
            delay: n * 30,
            via: [{ p: { x: from.x * 0.35, y: rest(n).y - 38 - (n % 4) * 3, r: from.r * 0.3, s: DS * 1.03 }, at: 0.5, ease: "cubic-bezier(0.4,0,0.6,1)" }],
            ease: "cubic-bezier(0.3,0,0.8,0.6)",
          });
        }),
      );
      navigator.vibrate?.([6, 20, 6]);
    },
    [fly],
  );

  const cut = useCallback(async () => {
    const o = order.current;
    const top = o.slice(-5);
    await Promise.all(top.map((id, k) => fly(id, { x: 104, y: -k * 1.2 - 14, r: 9, s: DS }, 220, { ease: OUT, delay: k * 14 })));
    order.current = [...top, ...o.slice(0, -5)];
    applyZ();
    await Promise.all(order.current.map((id, n) => fly(id, rest(n), 300, { ease: "cubic-bezier(0.3,1.2,0.5,1)", delay: n < 5 ? n * 16 : 0 })));
  }, [fly]);

  const shuffle = useCallback(async () => {
    await riffle(64);
    if (!alive.current) return;
    await riffle(82);
    if (!alive.current) return;
    await cut();
  }, [riffle, cut]);

  const putBack = useCallback(async () => {
    const d = drawnRef.current;
    if (!d) return;
    setTyped("");
    setPhase("returning");
    const top = order.current[N - 1];
    await Promise.all([
      turn(top, 0, 480),
      fly(top, rest(N - 1), 520, { ease: SOFT, via: [{ p: { x: -28, y: LIFT * 0.45, r: -8, s: 0.82 }, at: 0.45 }] }),
    ]);
    setDrawn(null);
  }, [fly, turn]);

  const draw = useCallback(
    async (pulled = false) => {
      const id = order.current[N - 1];
      let pick = Math.floor(Math.random() * DECK.length);
      if (pick === last.current) pick = (pick + 7) % DECK.length;
      last.current = pick;
      setDrawn({ id, pick });
      setPhase("drawing");
      if (!pulled) await fly(id, { x: 0, y: poses.current[id].y - 36, r: -3, s: DS * 1.07 }, 190, { ease: OUT });
      const from = poses.current[id];
      const flight = fly(id, { x: 0, y: LIFT, r: 0, s: 1 }, 760, {
        via: [
          { p: { x: 38, y: from.y + (LIFT - from.y) * 0.55 - 34, r: 8, s: 0.86 }, at: 0.4, ease: "cubic-bezier(0.2,0.7,0.3,1)" },
          { p: { x: -3, y: LIFT - 12, r: -1.8, s: 1.045 }, at: 0.74, ease: "cubic-bezier(0.4,0,0.3,1)" },
        ],
        ease: "cubic-bezier(0.3,0,0.3,1)",
      });
      await turn(id, 180, 600, 120);
      navigator.vibrate?.(14);
      if (alive.current) {
        setBurst({
          key: Date.now(),
          sparks: Array.from({ length: 12 }, (_, i) => {
            const a = (i / 12) * Math.PI * 2 + Math.random() * 0.4;
            const d = 100 + Math.random() * 60;
            return { id: i, dx: Math.cos(a) * d, dy: Math.sin(a) * d * 0.8, size: 8 + Math.random() * 8, delay: Math.random() * 90 };
          }),
        });
        setHistory((h) => [pick, ...h].slice(0, 6));
      }
      await flight;
      setPhase("shown");
    },
    [fly, turn],
  );

  const ritual = useCallback(async () => {
    if (busy.current) return;
    busy.current = true;
    try {
      if (drawnRef.current) await putBack();
      setPhase("shuffling");
      await shuffle();
      await draw();
    } finally {
      busy.current = false;
    }
  }, [putBack, shuffle, draw]);

  const reshuffle = useCallback(async () => {
    if (busy.current) return;
    busy.current = true;
    try {
      if (drawnRef.current) await putBack();
      setPhase("shuffling");
      await shuffle();
      setPhase("idle");
    } finally {
      busy.current = false;
    }
  }, [putBack, shuffle]);

  /* ---------- pull the top card to draw ---------- */
  const topEl = () => els.current[order.current[N - 1]];
  const onDown = (e: React.PointerEvent) => {
    if (busy.current || phase !== "idle") return;
    drag.current = { x: e.clientX, y: e.clientY, moved: false };
    (e.currentTarget as HTMLElement).setPointerCapture(e.pointerId);
  };
  const onMove = (e: React.PointerEvent) => {
    const d = drag.current;
    const el = topEl();
    if (!d || !el) return;
    const dx = e.clientX - d.x;
    const dy = Math.min(0, e.clientY - d.y);
    if (Math.abs(dx) + Math.abs(dy) > 5) d.moved = true;
    const id = order.current[N - 1];
    const p: Pose = { x: dx * 0.5, y: rest(N - 1).y + dy, r: dx * 0.06, s: DS + Math.min(-dy, 160) / 160 * 0.12 };
    poses.current[id] = p;
    el.style.transform = tr(p);
  };
  const onUp = async (e: React.PointerEvent) => {
    const d = drag.current;
    drag.current = null;
    if (!d) return;
    const dy = e.clientY - d.y;
    const id = order.current[N - 1];
    if (!d.moved) {
      ritual();
    } else if (dy < -72) {
      if (busy.current) return;
      busy.current = true;
      try {
        await draw(true);
      } finally {
        busy.current = false;
      }
    } else {
      await fly(id, rest(N - 1), 380, { ease: "cubic-bezier(0.3,1.4,0.5,1)" });
    }
  };

  /* ---------- typewriter ---------- */
  const quote: Quote | null = useMemo(() => (drawn ? drawQuote(DECK[drawn.pick][0], DECK[drawn.pick][1], drawn.pick) : null), [drawn?.id]);
  useEffect(() => {
    if (phase !== "shown" || !drawn || !quote) return;
    const msg = quote.text;
    let i = 0;
    const t = window.setInterval(() => {
      i += 1;
      setTyped(msg.slice(0, i));
      if (i >= msg.length) window.clearInterval(t);
    }, 14);
    return () => window.clearInterval(t);
  }, [phase, drawn, quote]);

  const working = phase === "shuffling" || phase === "drawing" || phase === "returning";
  const c = drawn ? DECK[drawn.pick] : null;

  return (
    <LabShell title="Daily card">
      <Card className="relative overflow-hidden dp-0">
        <div
          className="relative mx-auto w-full touch-none select-none"
          style={{ height: STAGE, cursor: phase === "idle" ? "grab" : "default" }}
          onPointerDown={onDown}
          onPointerMove={onMove}
          onPointerUp={onUp}
          onPointerCancel={onUp}
        >
          {burst && (
            <div key={burst.key} className="pointer-events-none absolute left-1/2 z-[40]" style={{ top: HOME_CY }}>
              {[0, 1].map((i) => (
                <span key={i} className="ring absolute rounded-full border border-ink/40" style={{ width: 120, height: 120, left: -60, top: -60, animationDelay: `${i * 160}ms` }} />
              ))}
              {burst.sparks.map((s) => (
                <svg
                  key={s.id}
                  className="spark absolute"
                  width={s.size}
                  height={s.size}
                  viewBox="0 0 20 20"
                  style={{ left: -s.size / 2, top: -s.size / 2, ["--dx" as string]: `${s.dx}px`, ["--dy" as string]: `${s.dy}px`, animationDelay: `${s.delay}ms` }}
                >
                  <path d="M10 0c.8 6 4 9.2 10 10-6 .8-9.2 4-10 10-.8-6-4-9.2-10-10 6-.8 9.2-4 10-10Z" fill="var(--ink)" />
                </svg>
              ))}
            </div>
          )}

          {Array.from({ length: N }, (_, id) => {
            const isDrawn = drawn?.id === id;
            return (
              <div
                key={id}
                ref={(el) => {
                  els.current[id] = el;
                  if (el && !el.style.transform) el.style.transform = tr(poses.current[id]);
                }}
                className="absolute left-1/2 will-change-transform"
                style={{ width: W, height: H, marginLeft: -W / 2, top: DECK_CY - H / 2, zIndex: id + 1 }}
              >
                <div ref={(el) => void (flips.current[id] = el)} className="relative size-full" style={{ transformStyle: "preserve-3d", transform: flipTr(flipDeg.current[id]) }}>
                  <div className="face absolute inset-0 bg-ink" style={{ borderRadius: rs(22) }}>
                    <Back />
                  </div>
                  <div
                    className="face hair absolute inset-0 flex flex-col overflow-hidden bg-card dp-12"
                    style={{ borderRadius: rs(22), transform: "rotateY(180deg)" }}
                  >
                    {isDrawn && drawn && <Front pick={drawn.pick} />}
                  </div>
                </div>
              </div>
            );
          })}
        </div>

        <div className="flex flex-col items-center dgap-8 dpx-16 dpb-14">
          <div className="flex min-h-[96px] max-w-[310px] flex-col items-center justify-start dgap-6 text-center">
            <div className="text-[13.5px] font-medium leading-[20px]">{phase === "shown" || typed ? typed : ""}</div>
            {drawn && quote && typed.length >= quote.text.length && <div className="rise font-grotesk text-[10px] font-medium caps text-muted">{quote.by}</div>}
          </div>
          <div className="flex w-full dgap-3">
            <button
              type="button"
              onClick={ritual}
              disabled={working}
              className="press flex dh-42 flex-1 items-center justify-center dgap-8 bg-ink text-[13px] font-medium text-paper transition-opacity disabled:opacity-60"
              style={{ borderRadius: `${rs(20)} ${rs(7)} ${rs(7)} ${rs(20)}` }}
            >
              <Hand size={17} />
              {history.length === 0 ? "Draw a card" : "Draw again"}
            </button>
            <button
              type="button"
              onClick={reshuffle}
              disabled={working}
              aria-label="Shuffle"
              className="press flex dh-42 w-[52px] items-center justify-center bg-chip text-ink transition-opacity disabled:opacity-60"
              style={{ borderRadius: `${rs(7)} ${rs(20)} ${rs(20)} ${rs(7)}` }}
            >
              <Shuffle size={17} style={{ animation: phase === "shuffling" ? "spin 900ms linear infinite" : undefined }} />
            </button>
          </div>
          {history.length > 0 && (
            <div className="noscroll flex w-full dgap-4 overflow-x-auto">
              {history.map((h, i) => (
                <span key={`${h}-${i}`} className={`rise flex shrink-0 items-center dgap-5 r-pill dpx-9 dh-26 text-[10.5px] font-medium ${i === 0 ? "bg-ink text-paper" : "bg-chip text-ink"}`}>
                  <PixelPlanet planet={DECK[h][1]} size={13} />
                  {DECK[h][0]}
                </span>
              ))}
            </div>
          )}
          {c && phase === "shown" && <span className="sr-only">{c[0]}</span>}
        </div>
      </Card>
    </LabShell>
  );
}
