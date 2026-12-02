import { useMemo, useState } from "react";
import { Extras } from "../dasha/Extras";
import { monthLabel } from "../data";
import { Badge, Card, Frame, Label, RungList, Scrub, fullDate } from "./kit";
import { MAHAS, NOW, kids } from "./data";

type Joint = { at: number; from: string; to: string; fromP: any; toP: any; maha: boolean };

/** Sandhi: the next years as a tide line. Shaded bands are the junctions where one period hands to the next. */
export function Sandhi2() {
  const lo = NOW - 24;
  const hi = NOW + 60;
  const [t, setT] = useState(NOW);
  const joints = useMemo(() => {
    const out: Joint[] = [];
    for (const m of MAHAS) {
      const ks = kids(m);
      ks.forEach((a, i) => {
        const prev = i === 0 ? null : ks[i - 1];
        if (prev && a.start >= lo && a.start <= hi) out.push({ at: a.start, from: prev.label, to: a.label, fromP: prev.planet, toP: a.planet, maha: false });
      });
      const next = MAHAS[MAHAS.indexOf(m) + 1];
      if (next && m.end >= lo && m.end <= hi) out.push({ at: m.end, from: m.label, to: next.label, fromP: m.planet, toP: next.planet, maha: true });
    }
    return out.sort((a, b) => a.at - b.at);
  }, [lo, hi]);

  const pct = (v: number) => ((v - lo) / (hi - lo)) * 100;
  const near = joints.reduce((b, j) => (Math.abs(j.at - t) < Math.abs(b.at - t) ? j : b), joints[0]);
  const gap = near.at - t;

  return (
    <Frame title="Sandhi">
      <Card>
        <div className="flex items-baseline justify-between">
          <div className="text-[19px] font-semibold tracking-[-0.5px] tnum">{fullDate(t)}</div>
          <div className="text-[11px] tnum" style={{ color: Math.abs(gap) < 3 ? "var(--neg)" : "var(--muted)" }}>
            {Math.abs(gap) < 1 ? "In a junction" : gap > 0 ? `${Math.round(gap)}m to ${near.to}` : `${Math.round(-gap)}m since ${near.to}`}
          </div>
        </div>
        <div className="relative dmt-13 h-[74px]">
          <div className="absolute inset-x-0 top-[34px] h-[6px] rounded-full bg-chip" />
          {joints.map((j) => (
            <div key={j.at} className="absolute top-0 h-full" style={{ left: `${pct(j.at - (j.maha ? 3 : 1.5))}%`, width: `${((j.maha ? 6 : 3) / (hi - lo)) * 100}%`, background: j.maha ? "var(--neg-wash)" : "var(--warn-wash)", borderRadius: "calc(8px * var(--rs))" }}>
              <div className="absolute left-1/2 top-[28px] h-[18px] w-[2px] -translate-x-1/2" style={{ background: j.maha ? "var(--neg)" : "var(--warn)" }} />
            </div>
          ))}
          <div className="absolute top-0 h-full w-[2px] bg-ink" style={{ left: `${pct(t)}%`, transition: "left 100ms" }} />
          <div className="absolute top-[27px] size-[20px] -translate-x-1/2 rounded-full border-2 border-ink bg-paper" style={{ left: `${pct(t)}%` }} />
        </div>
        <Scrub min={lo} max={hi} value={t} onChange={setT} left={monthLabel(lo)} right={monthLabel(hi)} />
      </Card>
      <Label>Junctions</Label>
      <RungList>
        {joints.map((j) => (
          <button key={j.at} type="button" onClick={() => setT(Math.round(j.at))} className={`press flex w-full items-center dgap-9 dpx-13 dpy-9 text-left ${j === near ? "bg-chip" : ""}`}>
            <Badge seg={{ label: j.from, planet: j.fromP }} size={24} />
            <span className="text-[11px] text-muted">to</span>
            <Badge seg={{ label: j.to, planet: j.toP }} size={24} />
            <span className="min-w-0 flex-1 truncate text-[12.5px] font-medium">{j.from} to {j.to}</span>
            <span className="text-[10.5px] tnum" style={{ color: j.maha ? "var(--neg)" : "var(--warn)" }}>{fullDate(j.at)}</span>
          </button>
        ))}
      </RungList>
      <Extras id="sandhi" sel="" />
    </Frame>
  );
}
