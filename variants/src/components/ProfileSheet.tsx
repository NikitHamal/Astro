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
          className="press flex dh-36 flex-1 items-center justify-center dgap-6 bg-paper/14 text-[12px] font-medium disabled:opacity-35"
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
        <div className="dpx-18 dpt-4 dpb-4">
          <MorphSearch title="Profiles" query={q} onQuery={setQ} placeholder="Search profiles" hasResults={others.length > 0} />
        </div>
      }
      footer={
        <div className="flex gap-[3px]">
          <button type="button" className="press flex dh-44 flex-1 items-center justify-center dgap-8 bg-ink text-[14px] font-medium text-paper" style={{ borderRadius: joined(0, 2, 22, 7) }}>
            <Plus size={18} strokeWidth={2.4} />
            New profile
          </button>
          <button type="button" className="press flex dh-44 w-14 items-center justify-center bg-item text-ink" style={{ borderRadius: joined(1, 2, 22, 7) }} aria-label="Import">
            <Download size={18} />
          </button>
        </div>
      }
    >
      <div className="flex flex-col dgap-8">
        {current && (
          <div key={current.id} className="rise flex flex-col dgap-8 bg-ink dp-10 text-paper" style={{ borderRadius: rs(24) }}>
            <div className="flex items-center dgap-10">
              <span className="flex dsz-44 shrink-0 items-center justify-center bg-paper text-[15px] font-semibold text-ink" style={{ borderRadius: rs(18) }}>
                {current.initials}
              </span>
              <span className="min-w-0 flex-1">
                <span className="block truncate text-[15px] font-semibold leading-5">{current.name}</span>
                <span className="block truncate text-[11px] text-paper/65 tnum">
                  {current.born} · {current.place}
                </span>
              </span>
              <span className="flex size-7 items-center justify-center rounded-full bg-paper text-ink">
                <Check size={15} strokeWidth={2.8} />
              </span>
            </div>
            <div className="flex gap-[3px]">
              {[["Sun", current.sun], ["Moon", current.moon], ["Asc", current.asc]].map(([k, v], i) => (
                <div key={k} className="min-w-0 flex-1 bg-paper/14 dpy-6 text-center" style={{ borderRadius: joined(i, 3, 18, 6) }}>
                  <div className="text-[10px] text-paper/60">{k}</div>
                  <div className="text-[12px] font-medium">{v}</div>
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
                  className="press flex w-full items-center dgap-10 bg-item dp-8 text-left text-ink"
                  style={{ borderRadius: joined(i, others.length, 20, 7) }}
                >
                  <span className="flex dsz-40 shrink-0 items-center justify-center text-[13px] font-semibold" style={{ borderRadius: rs(14), background: t.bg, color: t.fg }}>
                    {p.initials}
                  </span>
                  <span className="min-w-0 flex-1">
                    <span className="block truncate text-[14px] font-medium leading-5">{p.name}</span>
                    <span className="block truncate text-[11px] text-muted tnum">
                      {p.sun} / {p.moon} / {p.asc}
                    </span>
                  </span>
                  <ChevronRight size={16} className="text-muted" />
                </button>
              );
            })}
          </div>
        ) : (
          <div className="flex flex-col items-center dgap-6 bg-item dpy-18 text-muted" style={{ borderRadius: rs(20) }}>
            <UserX size={22} />
            <span className="text-[12px]">No profile named "{q}"</span>
          </div>
        )}
      </div>
    </Sheet>
  );
}
