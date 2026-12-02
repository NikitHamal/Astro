import { useState } from "react";
import { Card, Label, Pair, Seg } from "./Kit";
import { EXTRAS, type Block } from "./extras";

const tone = (t?: "pos" | "neg" | "warn") => ({
  background: t === "pos" ? "var(--pos-wash)" : t === "neg" ? "var(--neg-wash)" : t === "warn" ? "var(--warn-wash)" : "var(--chip)",
  color: t === "pos" ? "var(--pos)" : t === "neg" ? "var(--neg)" : t === "warn" ? "var(--warn)" : "var(--ink)",
});

function View({ block }: { block: Block }) {
  switch (block.t) {
    case "pairs":
      return (
        <div className="flex flex-wrap dgap-6">
          {block.items.map(([k, v]) => (
            <div key={k} className="min-w-[30%] flex-1">
              <Pair k={k} v={v} />
            </div>
          ))}
        </div>
      );
    case "text":
      return (
        <Card>
          {block.title && <div className="text-[13.5px] font-semibold leading-5">{block.title}</div>}
          <p className={`text-[12.5px] leading-[19px] text-body ${block.title ? "dmt-4" : ""}`}>{block.body}</p>
        </Card>
      );
    case "rows":
      return (
        <div>
          {block.title && <Label>{block.title}</Label>}
          <Card pad={false} className="overflow-hidden">
            {block.rows.map((r, i) => (
              <div key={r.k} className={`flex items-center dgap-9 dpx-13 dpy-9 ${i < block.rows.length - 1 ? "border-b border-line" : ""}`}>
                <div className="min-w-0 flex-1">
                  <div className="text-[12.5px] font-medium">{r.k}</div>
                  {r.sub && <div className="text-[10px] text-muted">{r.sub}</div>}
                </div>
                {r.v && (
                  <span className="r-pill dpx-7 dpy-4 text-[10px] font-medium tnum" style={tone(r.tone)}>
                    {r.v}
                  </span>
                )}
              </div>
            ))}
          </Card>
        </div>
      );
    case "meter":
      return (
        <div>
          {block.title && <Label>{block.title}</Label>}
          <Card>
            <div className="flex flex-col dgap-9">
              {block.rows.map((r) => (
                <div key={r.k}>
                  <div className="flex justify-between text-[11px]">
                    <span className="font-medium">{r.k}</span>
                    <span className="text-muted tnum">{r.v}</span>
                  </div>
                  <div className="dmt-4 h-1.5 overflow-hidden rounded-full bg-chip">
                    <div className="h-full rounded-full transition-[width] duration-500" style={{ width: `${r.v}%`, background: r.tone ? tone(r.tone).color : "var(--ink)" }} />
                  </div>
                </div>
              ))}
            </div>
          </Card>
        </div>
      );
    case "chips":
      return (
        <div>
          <Label>{block.title}</Label>
          <div className="flex flex-wrap dgap-4">
            {block.items.map((c) => (
              <span key={c} className="r-pill dpx-9 dpy-4 text-[11px] font-medium" style={tone(block.tone)}>
                {c}
              </span>
            ))}
          </div>
        </div>
      );
  }
}

/** Reading tabs that sit under a dasha screen: the app's own sections, driven by what is chosen above. */
export function Extras({ id, sel }: { id: string; sel: string }) {
  const tabs = EXTRAS[id];
  const [tab, setTab] = useState(0);
  if (!tabs) return null;
  const cur = tabs[Math.min(tab, tabs.length - 1)];
  return (
    <>
      <Seg value={tab} onChange={setTab} small options={tabs.map((t, i) => ({ value: i, label: t.label }))} />
      <div key={`${cur.label}-${sel}`} className="rise flex flex-col" style={{ gap: "var(--gap)" }}>
        {cur.blocks(sel).map((b, i) => (
          <View key={i} block={b} />
        ))}
      </div>
    </>
  );
}
