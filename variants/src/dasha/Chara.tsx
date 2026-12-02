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
      <Card className="py-5">
        <Dial
          items={CHARA.map((s) => ({ key: s.key, label: s.label, weight: 1, sub: `${s.years}y` }))}
          sel={seg.key}
          cur={now.key}
          onSel={setSel}
          center={
            <>
              <div className="text-[19px] font-semibold leading-6">{seg.label}</div>
              <div className="text-[13px] text-muted tnum">{seg.years} years</div>
            </>
          }
        />
        <div className="mt-4 flex gap-1.5">
          <Pair k="Starts" v={fullDate(seg.start)} />
          <Pair k="Ends" v={fullDate(seg.end)} />
          <Pair k="Length" v={yearsLabel(seg.end - seg.start)} />
        </div>
      </Card>
      <Label>{seg.label} antars</Label>
      <div key={seg.key} className="rise">
        <RowCard segs={subs} span={seg.end - seg.start} />
      </div>
    </Shell>
  );
}
