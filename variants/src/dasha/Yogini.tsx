import { Extras } from "./Extras";
import { useMemo, useState } from "react";
import { PixelPlanet } from "../components/PixelPlanet";
import { Dial } from "./Dial";
import { Card, Label, Pair, Shell, fullDate } from "./Kit";
import { RowCard } from "./Rows";
import { NOW, YOGINI, YOGINI_ITEMS, at, divide, yearsLabel } from "./systems";

export function Yogini() {
  const now = at(YOGINI, NOW);
  const [sel, setSel] = useState(now.key);
  const seg = YOGINI.find((s) => s.key === sel)!;
  const subs = useMemo(() => divide(seg, YOGINI_ITEMS), [seg]);

  return (
    <Shell title="Yogini Dasha">
      <Card className="dpy-16">
        <Dial
          items={YOGINI.map((s) => ({ key: s.key, label: s.label, weight: s.years, sub: `${s.years}y` }))}
          sel={sel}
          cur={now.key}
          onSel={setSel}
          center={
            <>
              <PixelPlanet planet={seg.planet!} size={32} />
              <div className="dmt-4 text-[13.5px] font-semibold leading-5">{seg.label}</div>
              <div className="text-[10px] text-muted">{seg.planet}</div>
            </>
          }
        />
        <div className="dmt-13 flex dgap-6">
          <Pair k="Starts" v={fullDate(seg.start)} />
          <Pair k="Ends" v={fullDate(seg.end)} />
          <Pair k="Length" v={yearsLabel(seg.end - seg.start)} />
        </div>
      </Card>
      <Label>{seg.label} antars</Label>
      <div key={sel} className="rise">
        <RowCard segs={subs} span={seg.end - seg.start} />
      </div>
      <Extras id="yogini" sel={sel} />
    </Shell>
  );
}
