import { Brain, ChevronDown, Wrench } from "lucide-react";
import { useState } from "react";
import { LabShell } from "../lab/Kit";
import { rs } from "../lib/rs";
import { PROVIDERS } from "./data";

/** AI models: every provider as a connected card; open one to see its models and what each can do. */
export function Providers() {
  const [open, setOpen] = useState("antigravity");
  const [off, setOff] = useState<string[]>([]);
  return (
    <LabShell title="AI models">
      <div className="flex flex-col gap-[3px]">
        {PROVIDERS.map((p, i) => {
          const on = open === p.id;
          const disabled = off.includes(p.id);
          const r = (a: boolean) => (a ? rs(22) : rs(8));
          return (
            <div key={p.id} className="hair overflow-hidden bg-card" style={{ borderRadius: `${r(i === 0)} ${r(i === 0)} ${r(i === PROVIDERS.length - 1)} ${r(i === PROVIDERS.length - 1)}` }}>
              <div className="flex items-center dgap-9 dp-11">
                <button type="button" onClick={() => setOpen(on ? "" : p.id)} className="press flex min-w-0 flex-1 items-center dgap-9 text-left">
                  <span className="flex dsz-36 shrink-0 items-center justify-center bg-ink font-grotesk text-[12px] font-bold text-paper" style={{ borderRadius: rs(14), opacity: disabled ? 0.35 : 1 }}>{p.name.slice(0, 2)}</span>
                  <span className="min-w-0 flex-1">
                    <span className="block truncate text-[13px] font-semibold">{p.name}</span>
                    <span className="block truncate text-[10px] text-muted">{p.sub}</span>
                  </span>
                  <span className="text-[11px] text-muted tnum">{p.models.length}</span>
                  <ChevronDown size={15} className="text-muted transition-transform" style={{ transform: on ? "rotate(180deg)" : "none" }} />
                </button>
                <button type="button" onClick={() => setOff((o) => (disabled ? o.filter((x) => x !== p.id) : [...o, p.id]))} aria-label="Toggle" className="relative h-[24px] w-[42px] shrink-0 rounded-full transition-colors" style={{ background: disabled ? "var(--chip)" : "var(--ink)" }}>
                  <span className="absolute top-[3px] size-[18px] rounded-full bg-paper transition-all" style={{ left: disabled ? 3 : 21 }} />
                </button>
              </div>
              {on && (
                <div className="rise flex flex-col border-t border-line">
                  {p.models.map((m) => (
                    <div key={m.id} className="flex items-center dgap-7 dpx-13 dpy-9">
                      <span className="min-w-0 flex-1 truncate text-[12px]">{m.name}</span>
                      {m.think && <Brain size={13} className="text-muted" />}
                      {m.tools === "native" && <Wrench size={13} className="text-muted" />}
                      <span className="w-9 text-right text-[10px] text-muted tnum">{m.ctx}</span>
                    </div>
                  ))}
                </div>
              )}
            </div>
          );
        })}
      </div>
    </LabShell>
  );
}
