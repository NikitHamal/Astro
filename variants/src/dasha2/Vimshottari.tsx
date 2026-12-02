import { ChevronDown, ChevronRight } from "lucide-react";
import { Fragment, useMemo, useState } from "react";
import type { PlanetName } from "../components/PixelPlanet";
import { DASHA_ORDER, DASHA_YEARS } from "../data";
import { Badge, Card, Dock, Facts, Frame, Label, Rung, RungList, Scrub, fullDate } from "./kit";
import { LIFE_END, LIFE_START, MAHAS, NOW, kids, within } from "./data";
import { yearsLabel } from "../dasha/systems";
import { Extras } from "../dasha/Extras";

/** Vimshottari as a ladder you climb: maha, antar, pratyantar open in place; the dock lights every period of one graha. */
export function Vimshottari2() {
  const [t, setT] = useState(NOW);
  const [focus, setFocus] = useState<PlanetName | "">("");
  const [mi, setMi] = useState(() => MAHAS.findIndex((m) => NOW >= m.start && NOW < m.end));
  const [ai, setAi] = useState<number | null>(null);

  const tm = within(MAHAS, t);
  const ta = within(kids(tm), t);
  const tp = within(kids(ta), t);
  const antars = useMemo(() => kids(MAHAS[mi]), [mi]);

  return (
    <Frame title="Vimshottari">
      <Card>
        <div className="flex items-center justify-between">
          <div className="text-[19px] font-semibold tracking-[-0.5px] tnum">{fullDate(t)}</div>
          <button type="button" onClick={() => setT(NOW)} className="press r-pill bg-chip dpx-11 dpy-6 text-[11px] font-medium">
            Today
          </button>
        </div>
        <div className="dmt-9 flex dgap-6">
          {[tm, ta, tp].map((s, i) => (
            <div key={i} className={`flex min-w-0 flex-1 items-center dgap-6 rounded-xl dp-7 ${i === 0 ? "bg-ink text-paper" : "bg-chip"}`}>
              <Badge seg={s} size={i === 0 ? 26 : 22} inv={i === 0} />
              <div className="min-w-0">
                <div className="truncate text-[11.5px] font-semibold leading-4">{s.label}</div>
                <div className={`text-[9.5px] ${i === 0 ? "text-paper/65" : "text-muted"}`}>{["Maha", "Antar", "Praty"][i]}</div>
              </div>
            </div>
          ))}
        </div>
        <div className="dmt-11">
          <Scrub min={LIFE_START} max={LIFE_END - 1} value={t} onChange={setT} left={fullDate(LIFE_START)} right={fullDate(LIFE_END)} />
        </div>
      </Card>

      <Dock
        items={DASHA_ORDER.map((p) => ({ key: p, label: p, weight: DASHA_YEARS[p], planet: p, sub: `${DASHA_YEARS[p]}y` }))}
        sel={focus}
        cur={tm.planet}
        onSel={(k) => setFocus(k === focus ? "" : (k as PlanetName))}
        height={64}
      />

      <Label>Life ladder</Label>
      <RungList>
        {MAHAS.map((m, i) => {
          const open = i === mi;
          return (
            <Fragment key={m.key}>
              <Rung
                seg={m}
                t={t}
                open={open || focus === m.planet}
                onClick={() => {
                  setMi(i);
                  setAi(null);
                }}
                trail={open ? <ChevronDown size={14} className="text-muted" /> : <ChevronRight size={14} className="text-muted" />}
              />
              {open &&
                antars.map((a, j) => (
                  <Fragment key={a.key}>
                    <Rung
                      seg={a}
                      t={t}
                      depth={1}
                      open={ai === j || focus === a.planet}
                      onClick={() => setAi(ai === j ? null : j)}
                      trail={<span className="text-[10.5px] text-muted tnum">{yearsLabel(a.end - a.start)}</span>}
                    />
                    {ai === j && kids(a).map((p) => <Rung key={p.key} seg={p} t={t} depth={2} open={focus === p.planet} />)}
                  </Fragment>
                ))}
            </Fragment>
          );
        })}
      </RungList>
      <Facts items={[["Maha", yearsLabel(MAHAS[mi].end - MAHAS[mi].start)], ["Starts", fullDate(MAHAS[mi].start)], ["Ends", fullDate(MAHAS[mi].end)]]} />
      <Extras id="vimshottari" sel={MAHAS[mi].label} />
    </Frame>
  );
}
