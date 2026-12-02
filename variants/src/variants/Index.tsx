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
    <div className="flex flex-col dgap-13 dpb-25">
      <div className="dpx-13">
        <MorphSearch title="Chart analysis" query={q} onQuery={setQ} placeholder={`Search ${FEATURES.length} tools`} hasResults={matches.length > 0} />
      </div>

      <div className="noscroll flex dgap-6 overflow-x-auto dpx-13">
        {(["All", ...GROUPS] as const).map((g) => {
          const on = g === group;
          return (
            <button
              key={g}
              type="button"
              onClick={() => setGroup(g)}
              className={`press dh-29 shrink-0 r-pill dpx-13 text-[11px] font-medium transition-colors ${on ? "bg-ink text-paper" : "bg-chip text-ink"}`}
            >
              {g}
            </button>
          );
        })}
      </div>

      {matches.length === 0 && <div className="dpx-13 text-[11.5px] font-medium">Nothing matches "{q}".</div>}

      {shown.map((g) => {
        const rows = matches.filter((f) => f.group === g);
        return (
          <section key={g} className="rise dpx-13">
            <div className="dmb-7 flex items-center justify-between">
              <Eyebrow>{g}</Eyebrow>
              <span className="flex h-6 min-w-6 items-center justify-center r-pill bg-chip dpx-7 text-[10px] font-medium tnum">{rows.length}</span>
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
