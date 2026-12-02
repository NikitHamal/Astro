import { Extras } from "./Extras";
import { useMemo, useState } from "react";
import { Dial } from "./Dial";
import { Card, Label, Pair, Shell, fullDate } from "./Kit";
import { RowCard } from "./Rows";
import { CHARA, CHARA_ITEMS, NOW, at, divide, yearsLabel } from "./systems";

/** Sign dial: twelve equal slices, running backwards for an even-sign lagna. */
export function Chara() {
  const now = at(CHARA, NOW);
  const [sel, setSel] = useState(now.key);
  const seg = CHARA.find((s) => s.key === sel) ?? now;
  const subs = useMemo(() => divide(seg, CHARA_ITEMS), [seg]);

  return (
    <Shell title="Chara Dasha">
      <Card className="dpy-16">
        <Dial
          items={CHARA.map((s) => ({ key: s.key, label: s.label, weight: 1, sub: `${s.years}y` }))}
          sel={seg.key}
          cur={now.key}
          onSel={setSel}
          center={
            <>
              <div className="text-[15.5px] font-semibold leading-5">{seg.label}</div>
              <div className="text-[11px] text-muted tnum">{seg.years} years</div>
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
      <div key={seg.key} className="rise">
        <RowCard segs={subs} span={seg.end - seg.start} />
      </div>
      <Extras id="chara" sel={seg.key} />
    </Shell>
  );
}
