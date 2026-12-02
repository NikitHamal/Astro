import { Extras } from "./Extras";
import { useMemo, useState } from "react";
import { PixelPlanet, type PlanetName } from "../components/PixelPlanet";
import { DASHA_YEARS, START_MONTH, subPeriods, type Period } from "../data";
import { Card, Label, Shell, fullDate } from "./Kit";
import { RowCard } from "./Rows";
import { BIRTH, NOW, type Seg } from "./systems";
import { rs } from "../lib/rs";

const FIRST = START_MONTH - 34 * 12;
const SEQ: PlanetName[] = ["Rahu", "Jupiter", "Saturn", "Mercury", "Ketu", "Venus"];

function life(): Seg[] {
  let cursor = FIRST;
  return SEQ.map((planet) => {
    const end = planet === "Saturn" ? cursor + DASHA_YEARS[planet] * 12 - 3 : cursor + DASHA_YEARS[planet] * 12;
    const seg: Seg = { key: planet, label: planet, years: DASHA_YEARS[planet], planet, start: cursor, end };
    cursor = end;
    return seg;
  });
}

const toSeg = (p: Period): Seg => ({ key: p.planet, label: p.planet, years: DASHA_YEARS[p.planet], planet: p.planet, start: p.start, end: p.end });
const children = (s: Seg): Seg[] => subPeriods({ planet: s.planet!, start: s.start, end: s.end }).map(toSeg);
const within = (list: Seg[], t: number) => list.find((x) => t >= x.start && t < x.end) ?? list[0];

export function Vimshottari() {
  const mahas = useMemo(life, []);
  const [t, setT] = useState(NOW);
  const [mi, setMi] = useState(mahas.findIndex((m) => NOW >= m.start && NOW < m.end));
  const [ai, setAi] = useState<number | null>(null);

  const maha = mahas[mi];
  const antars = useMemo(() => children(maha), [maha]);
  const antar = ai === null ? null : antars[ai];
  const praty = useMemo(() => (antar ? children(antar) : []), [antar]);

  const tm = within(mahas, t);
  const ta = within(children(tm), t);
  const tp = within(children(ta), t);
  const end = FIRST + 120 * 12;

  return (
    <Shell title="Vimshottari">
      <Card>
        <div className="flex items-center justify-between">
          <div className="text-[17px] font-semibold tracking-[-0.4px] tnum">{fullDate(t)}</div>
          <button
            type="button"
            onClick={() => {
              setT(NOW);
              setMi(mahas.findIndex((m) => NOW >= m.start && NOW < m.end));
              setAi(null);
            }}
            className="press dh-29 r-pill bg-chip dpx-13 text-[11px] font-medium"
          >
            Today
          </button>
        </div>
        <div className="dmt-9 flex gap-[3px]">
          {[tm, ta, tp].map((s, i) => (
            <div
              key={i}
              className="flex min-w-0 flex-1 flex-col items-center dgap-4 bg-chip dpy-7"
              style={{ borderRadius: `${rs(i === 0 ? 20 : 8)} ${rs(i === 2 ? 20 : 8)} ${rs(i === 2 ? 20 : 8)} ${rs(i === 0 ? 20 : 8)}` }}
            >
              <PixelPlanet planet={s.planet!} size={27} />
              <div className="text-[11.5px] font-medium leading-4">{s.label}</div>
              <div className="text-[10px] text-muted">{["Maha", "Antar", "Pratyantar"][i]}</div>
            </div>
          ))}
        </div>
        <input
          type="range"
          min={BIRTH}
          max={end}
          step={1}
          value={t}
          onChange={(e) => setT(Number(e.target.value))}
          className="dmt-7"
          aria-label="Time travel"
        />
        <div className="flex justify-between text-[10px] text-muted tnum">
          <span>{fullDate(BIRTH)}</span>
          <span>{fullDate(end)}</span>
        </div>
      </Card>

      <div>
        <Label>Life</Label>
        <div className="flex h-[68px] gap-[3px]">
          {mahas.map((m, i) => {
            const on = i === mi;
            const start = Math.max(m.start, BIRTH);
            const run = NOW >= m.start && NOW < m.end;
            return (
              <button
                key={m.key}
                type="button"
                onClick={() => {
                  setMi(i);
                  setAi(null);
                  setT(Math.max(m.start, BIRTH));
                }}
                className={`press relative flex min-w-0 flex-col items-center justify-center dgap-2 transition-colors ${on ? "bg-ink text-paper" : "bg-chip text-ink"}`}
                style={{ flex: m.end - start, borderRadius: rs(on ? 18 : 10) }}
              >
                <PixelPlanet planet={m.planet!} size={22} />
                <span className="text-[9.5px] font-medium">{m.label.slice(0, 3)}</span>
                {run && <span className={`absolute bottom-1 h-[3px] w-5 rounded-full ${on ? "bg-paper" : "bg-ink"}`} />}
              </button>
            );
          })}
        </div>
      </div>

      <div className="flex items-center dgap-6">
        <button type="button" onClick={() => setAi(null)} className={`dh-29 r-pill dpx-13 text-[11px] font-medium ${antar ? "bg-chip" : "bg-ink text-paper"}`}>
          {maha.label} antars
        </button>
        {antar && <span className="dh-29 r-pill bg-ink dpx-13 text-[11px] font-medium leading-8 text-paper">{antar.label} pratyantars</span>}
      </div>

      <div key={`${mi}-${ai}`} className="rise">
        {antar ? (
          <RowCard segs={praty} span={antar.end - antar.start} />
        ) : (
          <RowCard segs={antars} span={maha.end - maha.start} onPick={(s) => setAi(antars.indexOf(s))} />
        )}
      </div>
      <Extras id="vimshottari" sel={maha.label} />
    </Shell>
  );
}
