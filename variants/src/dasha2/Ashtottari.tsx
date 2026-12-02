import { useMemo, useState } from "react";
import { Extras } from "../dasha/Extras";
import { ASHT, ASHT_ITEMS, divide, yearsLabel } from "../dasha/systems";
import { Dock, Facts, Frame, Label, Rung, RungList, fullDate } from "./kit";
import { NOW, at } from "./data";

/** Ashtottari: a dock where bar height is years; the chosen graha opens its antar ladder below. */
export function Ashtottari2() {
  const now = at(ASHT, NOW);
  const [sel, setSel] = useState(now.key);
  const seg = ASHT.find((s) => s.key === sel)!;
  const subs = useMemo(() => divide(seg, ASHT_ITEMS), [seg]);

  return (
    <Frame title="Ashtottari">
      <Dock items={ASHT.map((s) => ({ key: s.key, label: s.label, weight: s.years, planet: s.planet, sub: `${s.years}y` }))} sel={sel} cur={now.key} onSel={setSel} height={150} />
      <Facts items={[["Starts", fullDate(seg.start)], ["Ends", fullDate(seg.end)], ["Length", yearsLabel(seg.end - seg.start)]]} />
      <Label>{seg.label} antars</Label>
      <div key={sel} className="rise">
        <RungList>
          {subs.map((s) => (
            <Rung key={s.key} seg={s} />
          ))}
        </RungList>
      </div>
      <Extras id="ashtottari" sel={sel} />
    </Frame>
  );
}
