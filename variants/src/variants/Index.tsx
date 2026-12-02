import { useState } from "react";
import { MorphSearch } from "../components/MorphSearch";
import { FEATURES, GROUPS, type Group } from "../data";
import { Eyebrow, FeatureRow } from "./ui";

/** D. Index: one search, six groups, every tool one tap away. */
export function Index() {
  const [q, setQ] = useState("");
  const [group, setGroup] = useState<Group | "All">("All");
  const needle = q.trim().toLowerCase();
  const matches = FEATURES.filter(
    (f) => (group === "All" || f.group === group) && (!needle || f.title.toLowerCase().includes(needle)),
  );
  const shown = GROUPS.filter((g) => matches.some((f) => f.group === g));

  return (
    <div className="flex flex-col gap-4 pb-8">
      <div className="px-4">
        <MorphSearch title="Chart analysis" query={q} onQuery={setQ} placeholder={`Search ${FEATURES.length} tools`} hasResults={matches.length > 0} />
      </div>

      <div className="noscroll flex gap-1.5 overflow-x-auto px-4">
        {(["All", ...GROUPS] as const).map((g) => {
          const on = g === group;
          return (
            <button
              key={g}
              type="button"
              onClick={() => setGroup(g)}
              className={`press h-9 shrink-0 rounded-full px-4 text-[13px] font-medium transition-colors ${on ? "bg-ink text-paper" : "bg-chip text-ink"}`}
            >
              {g}
            </button>
          );
        })}
      </div>

      {matches.length === 0 && <div className="px-4 text-[14px] font-medium">Nothing matches "{q}".</div>}

      {shown.map((g) => {
        const rows = matches.filter((f) => f.group === g);
        return (
          <section key={g} className="rise px-4">
            <div className="mb-2 flex items-center justify-between">
              <Eyebrow>{g}</Eyebrow>
              <span className="flex h-6 min-w-6 items-center justify-center rounded-full bg-chip px-2 text-[12px] font-medium tnum">{rows.length}</span>
            </div>
            <div className="hair r-card overflow-hidden bg-card">
              {rows.map((f, i) => (
                <FeatureRow key={f.id} feature={f} last={i === rows.length - 1} />
              ))}
            </div>
          </section>
        );
      })}
    </div>
  );
}
