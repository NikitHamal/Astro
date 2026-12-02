import { Ban, Crosshair } from "lucide-react";
import { useMemo, useRef, useState } from "react";
import { PixelPlanet, type PlanetName } from "../components/PixelPlanet";
import { joined, rs } from "../lib/rs";
import { Card, Label, LabShell, Seg } from "./Kit";

const DAYS = ["Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"];
const FULL = ["Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"];
const DAY_LORD: PlanetName[] = ["Moon", "Mars", "Mercury", "Jupiter", "Venus", "Saturn", "Sun"];
const CHALDEAN: PlanetName[] = ["Saturn", "Jupiter", "Mars", "Sun", "Venus", "Mercury", "Moon"];
/** Which eighth of the 06:00 to 18:00 day each inauspicious period takes (1 based, Monday first). */
const RAHU = [2, 7, 5, 6, 4, 3, 8];
const YAMA = [4, 3, 2, 1, 7, 6, 5];
const GULIKA = [6, 5, 4, 3, 2, 1, 7];

const ACTS = ["Travel", "Business", "Wedding", "Study", "Home"] as const;
/** How kindly each hora treats each activity: Sun, Moon, Mars, Mercury, Jupiter, Venus, Saturn. */
const WEIGHT: Record<(typeof ACTS)[number], Record<string, number>> = {
  Travel: { Sun: 1, Moon: 6, Mars: -4, Mercury: 7, Jupiter: 8, Venus: 5, Saturn: -7 },
  Business: { Sun: 2, Moon: 4, Mars: 0, Mercury: 9, Jupiter: 8, Venus: 6, Saturn: -3 },
  Wedding: { Sun: -2, Moon: 6, Mars: -7, Mercury: 5, Jupiter: 9, Venus: 9, Saturn: -6 },
  Study: { Sun: 2, Moon: 3, Mars: -3, Mercury: 9, Jupiter: 9, Venus: 3, Saturn: 2 },
  Home: { Sun: 0, Moon: 7, Mars: -3, Mercury: 5, Jupiter: 8, Venus: 7, Saturn: -2 },
};

const N = 48; // half-hour samples across the day
const mins = (i: number) => i * 30;
const hhmm = (m: number) => `${String(Math.floor(m / 60) % 24).padStart(2, "0")}:${String(m % 60).padStart(2, "0")}`;
const slotTime = (i: number) => hhmm(mins(i));
const band = (eighth: number) => [(6 * 60 + (eighth - 1) * 90) / 30, (6 * 60 + eighth * 90) / 30] as const;

const horaOf = (day: number, i: number): PlanetName => {
  const h = Math.floor(mins(i) / 60);
  const off = (((h - 6) % 24) + 24) % 24;
  return CHALDEAN[(CHALDEAN.indexOf(DAY_LORD[day]) + off) % 7];
};

type Span = readonly [number, number];
const zones = (d: number): { name: string; at: Span; hit: number }[] => [
  { name: "Rahu kaal", at: band(RAHU[d]), hit: 38 },
  { name: "Yamaganda", at: band(YAMA[d]), hit: 22 },
  { name: "Gulika", at: band(GULIKA[d]), hit: 16 },
];

function series(day: number, act: (typeof ACTS)[number]) {
  const z = zones(day);
  return Array.from({ length: N }, (_, i) => {
    const m = mins(i);
    let v = 46 + WEIGHT[act][horaOf(day, i)] * 3.2;
    v += m >= 360 && m < 1080 ? 8 : m >= 240 && m < 360 ? 6 : -14;
    if (m >= 696 && m < 744) v += 12; // abhijit
    z.forEach((s) => i >= s.at[0] && i < s.at[1] && (v -= s.hit));
    return Math.max(4, Math.min(100, Math.round(v)));
  });
}

const tone = (v: number) => (v >= 62 ? "var(--pos)" : v <= 30 ? "var(--neg)" : "var(--muted)");
const verdict = (v: number) => (v >= 62 ? "Favourable" : v <= 30 ? "Avoid" : "Acceptable");

/** Top three non-overlapping two-hour windows between 04:00 and 22:00. */
function windows(s: number[]) {
  const all: { at: number; v: number }[] = [];
  for (let i = 8; i <= 44 - 4; i++) all.push({ at: i, v: Math.round((s[i] + s[i + 1] + s[i + 2] + s[i + 3]) / 4) });
  const out: { at: number; v: number }[] = [];
  all.sort((a, b) => b.v - a.v).forEach((w) => out.length < 3 && out.every((o) => Math.abs(o.at - w.at) >= 4) && out.push(w));
  return out;
}

export function MuhurtaHeat() {
  const [act, setAct] = useState<(typeof ACTS)[number]>("Travel");
  const [day, setDay] = useState(3);
  const data = useMemo(() => DAYS.map((_, d) => series(d, act)), [act]);
  const s = data[day];
  const wins = useMemo(() => windows(s), [s]);
  const [cursor, setCursor] = useState<number | null>(null);
  const cur = cursor ?? wins[0].at;
  const box = useRef<HTMLDivElement>(null);
  const z = zones(day);
  const inZone = z.find((x) => cur >= x.at[0] && cur < x.at[1]);
  const hora = horaOf(day, cur);

  const seek = (clientX: number) => {
    const r = box.current!.getBoundingClientRect();
    setCursor(Math.max(0, Math.min(N - 1, Math.floor(((clientX - r.left) / r.width) * N))));
  };

  return (
    <LabShell title="Muhurta">
      <Seg small value={act} onChange={(a) => { setAct(a); setCursor(null); }} options={ACTS.map((a) => ({ value: a, label: a }))} />

      <div className="flex gap-[3px]">
        {DAYS.map((d, i) => {
          const on = i === day;
          const best = Math.max(...data[i]);
          return (
            <button
              key={d}
              type="button"
              onClick={() => { setDay(i); setCursor(null); }}
              className={`press flex min-w-0 flex-1 flex-col items-center dgap-4 dpy-8 transition-[background-color,border-radius] duration-200 ${on ? "bg-ink text-paper" : "bg-chip text-ink"}`}
              style={{ borderRadius: on ? rs(14) : joined(i, 7, 14, 5) }}
            >
              <span className="text-[10px] font-medium opacity-70">{d}</span>
              <PixelPlanet planet={DAY_LORD[i]} size={20} />
              <span className="text-[11px] font-semibold tnum">{best}</span>
            </button>
          );
        })}
      </div>

      <Card className="dpx-11">
        <Label right={<span className="normal-case tracking-normal">{FULL[day]}</span>}>Day tide</Label>
        <div
          ref={box}
          className="relative flex h-[132px] items-end gap-[2px]"
          style={{ touchAction: "pan-y" }}
          onPointerDown={(e) => { e.currentTarget.setPointerCapture(e.pointerId); seek(e.clientX); }}
          onPointerMove={(e) => e.buttons > 0 && seek(e.clientX)}
        >
          {s.map((v, i) => {
            const on = i === cur;
            return (
              <span
                key={i}
                className="flex-1 transition-[height,background-color,opacity] duration-300"
                style={{ height: `${v}%`, borderRadius: `${rs(3)} ${rs(3)} 0 0`, background: on ? "var(--ink)" : tone(v), opacity: on ? 1 : v >= 62 || v <= 30 ? 0.85 : 0.32, transitionDelay: `${i * 6}ms` }}
              />
            );
          })}
          <span className="pointer-events-none absolute inset-y-0 w-px bg-ink transition-[left] duration-150" style={{ left: `${((cur + 0.5) / N) * 100}%` }} />
        </div>
        <div className="dmt-5 flex justify-between text-[9.5px] text-muted tnum">
          {[0, 6, 12, 18, 24].map((h) => <span key={h}>{String(h % 24).padStart(2, "0")}</span>)}
        </div>
        <div className="dmt-7 flex flex-col gap-[3px]">
          {z.map((x) => (
            <div key={x.name} className="relative dh-16 bg-chip" style={{ borderRadius: rs(5) }}>
              <span className="absolute inset-y-0 flex items-center bg-neg-wash dpl-5 text-[9px] font-medium text-neg" style={{ left: `${(x.at[0] / N) * 100}%`, width: `${((x.at[1] - x.at[0]) / N) * 100}%`, borderRadius: rs(5) }}>
                {x.name}
              </span>
            </div>
          ))}
        </div>
      </Card>

      <Card className="flex items-center dgap-11">
        <span className="flex dsz-52 shrink-0 flex-col items-center justify-center font-grotesk text-[20px] font-semibold leading-6 tnum" style={{ background: "var(--chip)", color: tone(s[cur]), borderRadius: rs(14) }}>
          {s[cur]}
        </span>
        <div className="min-w-0 flex-1">
          <div className="text-[13.5px] font-semibold tnum">{slotTime(cur)} to {slotTime(cur + 1)}</div>
          <div className="truncate text-[11px] text-muted">{inZone ? `${inZone.name} falls here` : verdict(s[cur])}</div>
        </div>
        <div className="flex flex-col items-center dgap-2">
          <PixelPlanet planet={hora} size={26} />
          <span className="text-[9.5px] text-muted">{hora} hora</span>
        </div>
      </Card>

      <div>
        <Label>Best windows</Label>
        <div className="flex flex-col gap-[3px]">
          {wins.map((w, i) => {
            const on = cur >= w.at && cur < w.at + 4;
            return (
              <button
                key={w.at}
                type="button"
                onClick={() => setCursor(w.at)}
                className={`press flex items-center dgap-9 dp-9 text-left transition-colors duration-200 ${on ? "bg-ink text-paper" : "hair bg-card"}`}
                style={{ borderRadius: joined(i, wins.length, 14, 5) }}
              >
                <span className={`flex dsz-30 items-center justify-center text-[12px] font-bold tnum ${on ? "bg-paper text-ink" : "bg-chip"}`} style={{ borderRadius: rs(9) }}>{i + 1}</span>
                <span className="min-w-0 flex-1">
                  <span className="block text-[13px] font-medium tnum">{slotTime(w.at)} to {slotTime(w.at + 4)}</span>
                  <span className={`block text-[10.5px] ${on ? "text-paper/65" : "text-muted"}`}>{horaOf(day, w.at)} hora</span>
                </span>
                <span className="text-[13px] font-semibold tnum">{w.v}</span>
                <Crosshair size={15} className={on ? "" : "text-muted"} />
              </button>
            );
          })}
        </div>
      </div>

      <div>
        <Label>Avoid</Label>
        <div className="flex gap-[3px]">
          {z.map((x, i) => (
            <div key={x.name} className="min-w-0 flex-1 bg-neg-wash dpx-9 dpy-9 text-neg" style={{ borderRadius: joined(i, 3, 14, 5) }}>
              <Ban size={13} />
              <div className="dmt-4 truncate text-[11.5px] font-semibold">{x.name}</div>
              <div className="text-[10px] opacity-80 tnum">{slotTime(x.at[0])} to {slotTime(x.at[1])}</div>
            </div>
          ))}
        </div>
      </div>
    </LabShell>
  );
}
