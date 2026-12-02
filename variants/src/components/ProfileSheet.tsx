import { Check, ChevronRight, Download, Pencil, Plus, Share2, Trash2, UserX } from "lucide-react";
import { useMemo, useState } from "react";
import { PROFILES, TONES, type Profile } from "../profiles";
import { joined, rs } from "../lib/rs";
import { MorphSearch } from "./MorphSearch";
import { Sheet } from "./Sheet";

const tone = (p: Profile) => TONES[PROFILES.findIndex((x) => x.id === p.id) % TONES.length];

function Actions({ onDelete, canDelete }: { onDelete: () => void; canDelete: boolean }) {
  const [shared, setShared] = useState(false);
  const items = [
    { Icon: Pencil, label: "Edit", run: () => {} },
    { Icon: shared ? Check : Share2, label: shared ? "Copied" : "Share", run: () => { setShared(true); window.setTimeout(() => setShared(false), 1400); } },
    { Icon: Trash2, label: "Delete", run: onDelete, off: !canDelete },
  ];
  return (
    <div className="flex gap-[3px]">
      {items.map(({ Icon, label, run, off }, i) => (
        <button
          key={label}
          type="button"
          disabled={off}
          onClick={run}
          className="press flex dh-32 flex-1 items-center justify-center dgap-6 bg-black/10 text-[11px] font-medium disabled:opacity-35"
          style={{ borderRadius: joined(i, items.length, 18, 6) }}
        >
          <Icon size={15} />
          {label}
        </button>
      ))}
    </div>
  );
}

/**
 * Profile switcher, Material 3 Expressive. The sheet is a darker surface than the page so the
 * raised cards read; the chosen profile is the inverted hero with its details and actions, the
 * rest stack beneath as connected rows. Picking one swaps it into the hero.
 */
export function ProfileSheet({ open, onClose, fixed = false }: { open: boolean; onClose: () => void; fixed?: boolean }) {
  const [list, setList] = useState<Profile[]>(PROFILES);
  const [active, setActive] = useState("nh");
  const [q, setQ] = useState("");

  const current = list.find((p) => p.id === active) ?? list[0];
  const others = useMemo(
    () => list.filter((p) => p.id !== current?.id && p.name.toLowerCase().includes(q.trim().toLowerCase())),
    [list, current, q],
  );
  const remove = () => {
    const rest = list.filter((p) => p.id !== current.id);
    setList(rest);
    setActive(rest[0].id);
  };

  return (
    <Sheet
      open={open}
      onClose={onClose}
      label="Profiles"
      fixed={fixed}
      header={
        <div className="dpx-16 dpt-4 dpb-4">
          <MorphSearch title="Profiles" query={q} onQuery={setQ} placeholder="Search profiles" hasResults={others.length > 0} />
        </div>
      }
      footer={
        <div className="flex gap-[3px]">
          <button type="button" className="press flex dh-40 flex-1 items-center justify-center dgap-7 bg-ink text-[12.5px] font-medium text-paper" style={{ borderRadius: joined(0, 2, 22, 7) }}>
            <Plus size={16} strokeWidth={2.4} />
            New profile
          </button>
          <button type="button" className="press flex dh-40 w-14 items-center justify-center bg-item text-ink" style={{ borderRadius: joined(1, 2, 22, 7) }} aria-label="Import">
            <Download size={16} />
          </button>
        </div>
      }
    >
      <div className="flex flex-col dgap-7">
        {current && (
          <div key={current.id} className="rise flex flex-col dgap-7 dp-9" style={{ borderRadius: rs(24), background: "var(--hero)", color: "var(--hero-ink)" }}>
            <div className="flex items-center dgap-9">
              <span className="flex dsz-40 shrink-0 items-center justify-center text-[13.5px] font-semibold" style={{ borderRadius: rs(18), background: "var(--hero-ink)", color: "var(--hero)" }}>
                {current.initials}
              </span>
              <span className="min-w-0 flex-1">
                <span className="block truncate text-[13.5px] font-semibold leading-5">{current.name}</span>
                <span className="block truncate text-[10px] opacity-70 tnum">
                  {current.born} · {current.place}
                </span>
              </span>
              <span className="flex size-7 items-center justify-center rounded-full" style={{ background: "var(--hero-ink)", color: "var(--hero)" }}>
                <Check size={15} strokeWidth={2.8} />
              </span>
            </div>
            <div className="flex gap-[3px]">
              {[["Sun", current.sun], ["Moon", current.moon], ["Asc", current.asc]].map(([k, v], i) => (
                <div key={k} className="min-w-0 flex-1 bg-black/10 dpy-6 text-center" style={{ borderRadius: joined(i, 3, 18, 6) }}>
                  <div className="text-[10px] opacity-65">{k}</div>
                  <div className="text-[11px] font-medium">{v}</div>
                </div>
              ))}
            </div>
            <Actions onDelete={remove} canDelete={list.length > 1} />
          </div>
        )}

        {others.length > 0 ? (
          <div className="flex flex-col gap-[3px]">
            {others.map((p, i) => {
              const t = tone(p);
              return (
                <button
                  key={p.id}
                  type="button"
                  onClick={() => setActive(p.id)}
                  className="press flex w-full items-center dgap-9 bg-item dp-7 text-left text-ink"
                  style={{ borderRadius: joined(i, others.length, 20, 7) }}
                >
                  <span className="flex dsz-36 shrink-0 items-center justify-center text-[11.5px] font-semibold" style={{ borderRadius: rs(14), background: t.bg, color: t.fg }}>
                    {p.initials}
                  </span>
                  <span className="min-w-0 flex-1">
                    <span className="block truncate text-[12.5px] font-medium leading-5">{p.name}</span>
                    <span className="block truncate text-[10px] text-muted tnum">
                      {p.sun} / {p.moon} / {p.asc}
                    </span>
                  </span>
                  <ChevronRight size={14} className="text-muted" />
                </button>
              );
            })}
          </div>
        ) : (
          <div className="flex flex-col items-center dgap-6 bg-item dpy-16 text-muted" style={{ borderRadius: rs(20) }}>
            <UserX size={20} />
            <span className="text-[11px]">No profile named "{q}"</span>
          </div>
        )}
      </div>
    </Sheet>
  );
}
