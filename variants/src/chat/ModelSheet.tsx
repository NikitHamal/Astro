import { Brain, Check, Search, Wrench } from "lucide-react";
import { useMemo, useState } from "react";
import { Sheet } from "../components/Sheet";
import { joined, rs } from "../lib/rs";
import { ALL_MODELS, PROVIDERS } from "./data";

export const EFFORTS = ["Low", "Medium", "High", "XHigh"];

/** Model selector sheet: search, effort, then models grouped under their provider. */
export function ModelSheet({ open, onClose, value, onPick, effort, onEffort, fixed }: { open: boolean; onClose: () => void; value: string; onPick: (id: string) => void; effort: string; onEffort: (e: string) => void; fixed?: boolean }) {
  const [q, setQ] = useState("");
  const groups = useMemo(
    () =>
      PROVIDERS.map((p) => ({ p, models: p.models.filter((m) => `${m.name} ${p.name}`.toLowerCase().includes(q.trim().toLowerCase())) })).filter((g) => g.models.length),
    [q],
  );
  const cur = ALL_MODELS.find((m) => m.id === value);

  return (
    <Sheet
      open={open}
      onClose={onClose}
      label="Models"
      fixed={fixed}
      title="Model"
      header={
        <div className="flex flex-col dgap-7 dpx-16 dpb-7">
          <label className="flex dh-40 items-center dgap-7 bg-item dpx-13" style={{ borderRadius: rs(20) }}>
            <Search size={16} className="text-muted" />
            <input value={q} onChange={(e) => setQ(e.target.value)} placeholder="Search models" className="min-w-0 flex-1 bg-transparent text-[13px] outline-none placeholder:text-muted" />
          </label>
          {cur?.think && (
            <div className="flex gap-[3px]">
              {EFFORTS.map((e, i) => {
                const on = e === effort;
                return (
                  <button key={e} type="button" onClick={() => onEffort(e)} className={`press flex dh-32 flex-1 items-center justify-center text-[11px] font-medium ${on ? "bg-ink text-paper" : "bg-item text-ink"}`} style={{ borderRadius: on ? rs(16) : joined(i, EFFORTS.length, 16, 6) }}>
                    {e}
                  </button>
                );
              })}
            </div>
          )}
        </div>
      }
    >
      <div className="flex flex-col dgap-13">
        {groups.map(({ p, models }) => (
          <section key={p.id}>
            <div className="dmb-6 dpx-4">
              <div className="text-[12px] font-semibold">{p.name}</div>
              <div className="text-[10px] text-muted">{p.sub}</div>
            </div>
            <div className="flex flex-col gap-[3px]">
              {models.map((m, i) => {
                const on = m.id === value;
                return (
                  <button key={m.id} type="button" onClick={() => { onPick(m.id); onClose(); }} className={`press flex w-full items-center dgap-9 dp-9 text-left ${on ? "bg-ink text-paper" : "bg-item text-ink"}`} style={{ borderRadius: joined(i, models.length, 20, 7) }}>
                    <span className="min-w-0 flex-1">
                      <span className="block truncate text-[12.5px] font-medium">{m.name}</span>
                      <span className={`flex items-center dgap-6 text-[10px] ${on ? "text-paper/65" : "text-muted"}`}>
                        {m.think && <Brain size={11} />}
                        {m.tools === "native" && <Wrench size={11} />}
                        <span className="tnum">{m.ctx}</span>
                      </span>
                    </span>
                    {on && <Check size={16} strokeWidth={2.6} />}
                  </button>
                );
              })}
            </div>
          </section>
        ))}
      </div>
    </Sheet>
  );
}
