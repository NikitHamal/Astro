import { useMemo, useState } from "react";
import { PixelPlanet } from "../components/PixelPlanet";
import { Extras } from "../dasha/Extras";
import { YOGINI, YOGINI_ITEMS, divide, yearsLabel } from "../dasha/systems";
import { Dock, Facts, Frame, Label, Rung, RungList, Wheel, fullDate } from "./kit";
import { NOW, at } from "./data";

/** Yogini: drag the needle round the eight-slice wheel; the antars follow beneath as a dock. */
export function Yogini2() {
  const now = at(YOGINI, NOW);
  const [sel, setSel] = useState(now.key);
  const seg = YOGINI.find((s) => s.key === sel)!;
  const subs = useMemo(() => divide(seg, YOGINI_ITEMS), [seg]);
  const [sub, setSub] = useState(subs[0].key);
  const cur = subs.find((s) => s.key === sub) ?? subs[0];

  return (
    <Frame title="Yogini">
      <div className="hair r-lg bg-card dp-9">
        <Wheel
          items={YOGINI.map((s) => ({ key: s.key, label: s.label, weight: s.years, sub: `${s.years}y` }))}
          sel={sel}
          cur={now.key}
          onSel={(k) => {
            setSel(k);
            setSub(divide(YOGINI.find((s) => s.key === k)!, YOGINI_ITEMS)[0].key);
          }}
          center={
            <>
              <PixelPlanet planet={seg.planet!} size={34} />
              <div className="dmt-4 text-[14px] font-semibold leading-5">{seg.label}</div>
              <div className="text-[10px] text-muted tnum">{yearsLabel(seg.end - seg.start)}</div>
            </>
          }
        />
      </div>
      <Facts items={[["Starts", fullDate(seg.start)], ["Ends", fullDate(seg.end)], ["Lord", seg.planet!]]} />
      <Label>{seg.label} antars</Label>
      <div key={sel} className="rise flex flex-col" style={{ gap: "var(--gap)" }}>
        <Dock items={subs.map((s) => ({ key: s.key, label: s.label, weight: s.end - s.start, planet: s.planet, sub: yearsLabel(s.end - s.start) }))} sel={sub} cur={at(subs, NOW).key} onSel={setSub} height={60} />
        <RungList>
          <Rung seg={cur} depth={0} />
        </RungList>
      </div>
      <Extras id="yogini" sel={sel} />
    </Frame>
  );
}
