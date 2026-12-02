import { Check, Download, Pencil, Plus, Share2, Trash2 } from "lucide-react";
import { useState } from "react";
import { PROFILES, TONES } from "../profiles";
import { MorphSearch } from "./MorphSearch";

/**
 * Profile switcher sheet, Material 3 Expressive. The sheet is a darker surface than the page so the
 * profile cards read as raised; the chosen card inverts and opens its actions in place.
 */
export function ProfileSheet({ open, onClose }: { open: boolean; onClose: () => void }) {
  const [active, setActive] = useState("nh");
  const [q, setQ] = useState("");
  if (!open) return null;

  const list = PROFILES.filter((p) => p.name.toLowerCase().includes(q.trim().toLowerCase()));
  const big = 28;

  return (
    <div className="absolute inset-0 z-50 flex items-end" role="dialog" aria-label="Profiles">
      <button type="button" className="fade absolute inset-0 bg-black/55" onClick={onClose} aria-label="Close" />
      <div className="sheet relative flex max-h-[88%] w-full flex-col rounded-t-[32px] bg-sheet px-3 pb-[max(20px,env(safe-area-inset-bottom))] pt-2.5">
        <div className="mx-auto mb-3 h-1 w-8 rounded-full bg-muted/60" />
        <div className="px-2 pb-3">
          <MorphSearch title="Profiles" query={q} onQuery={setQ} placeholder="Search profiles" hasResults={list.length > 0} />
        </div>

        <div className="noscroll flex min-h-0 flex-col gap-[3px] overflow-y-auto">
          {list.map((p, i) => {
            const on = p.id === active;
            const tone = TONES[PROFILES.indexOf(p)];
            const first = i === 0;
            const last = i === list.length - 1;
            return (
              <div
                key={p.id}
                className={`overflow-hidden transition-[background-color,border-radius] duration-300 ${on ? "bg-ink text-paper" : "bg-item text-ink"}`}
                style={{ borderRadius: on ? big : `${first ? big : 10}px ${first ? big : 10}px ${last ? big : 10}px ${last ? big : 10}px` }}
              >
                <button type="button" onClick={() => setActive(p.id)} className="press flex w-full items-center gap-3 p-3 text-left">
                  <span
                    className="flex size-12 shrink-0 items-center justify-center text-[16px] font-semibold transition-[border-radius] duration-300"
                    style={{ borderRadius: on ? 24 : 16, background: on ? "var(--bg)" : tone.bg, color: on ? "var(--ink)" : tone.fg }}
                  >
                    {p.initials}
                  </span>
                  <span className="min-w-0 flex-1">
                    <span className="block truncate text-[16px] font-semibold leading-5">{p.name}</span>
                    <span className={`mt-0.5 block truncate text-[13px] tnum ${on ? "text-paper/70" : "text-muted"}`}>
                      {p.sun} / {p.moon} / {p.asc}
                    </span>
                  </span>
                  {on && (
                    <span className="flex size-8 items-center justify-center rounded-full bg-paper text-ink">
                      <Check size={18} strokeWidth={2.6} />
                    </span>
                  )}
                </button>
                <div className="grid transition-[grid-template-rows] duration-300" style={{ gridTemplateRows: on ? "1fr" : "0fr" }}>
                  <div className="overflow-hidden">
                    <div className="flex gap-[3px] px-3 pb-3">
                      {[
                        [Pencil, "Edit"],
                        [Share2, "Share"],
                        [Trash2, "Delete"],
                      ].map(([Icon, label], n) => {
                        const I = Icon as typeof Pencil;
                        return (
                          <button
                            key={label as string}
                            type="button"
                            className="press flex h-10 flex-1 items-center justify-center gap-1.5 bg-paper/15 text-[13px] font-medium"
                            style={{ borderRadius: `${n === 0 ? 20 : 8}px ${n === 2 ? 20 : 8}px ${n === 2 ? 20 : 8}px ${n === 0 ? 20 : 8}px` }}
                          >
                            <I size={16} />
                            {label as string}
                          </button>
                        );
                      })}
                    </div>
                  </div>
                </div>
              </div>
            );
          })}
        </div>

        <div className="mt-3 flex gap-[3px]">
          <button type="button" className="press flex h-14 flex-1 items-center justify-center gap-2 bg-ink text-[16px] font-medium text-paper" style={{ borderRadius: "28px 10px 10px 28px" }}>
            <Plus size={20} strokeWidth={2.4} />
            New profile
          </button>
          <button type="button" className="press flex h-14 w-16 items-center justify-center bg-item text-ink" style={{ borderRadius: "10px 28px 28px 10px" }} aria-label="Import">
            <Download size={20} />
          </button>
        </div>
      </div>
    </div>
  );
}
