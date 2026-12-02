import { ArrowUpRight } from "lucide-react";
import { useState } from "react";
import { go } from "../lib/nav";
import { Badge, Dock, Frame, Label, Rung, RungList, progress } from "./kit";
import { NOW, SYSTEMS, at } from "./data";
import { BIRTH, SIGN_NAMES } from "../dasha/systems";

const EXTRA = [
  { id: "shoola", title: "Shoola" },
  { id: "drig", title: "Drig" },
  { id: "sudarshana", title: "Sudarshana" },
  { id: "sandhi", title: "Sandhi" },
];

/** Dashas hub: a dock of every running system, the chosen one opens as a three-rung ladder. */
export function Hub2() {
  const [sel, setSel] = useState("vimshottari");
  const sys = SYSTEMS.find((s) => s.id === sel)!;
  const now = at(sys.segs, NOW);
  const idx = sys.segs.indexOf(now);
  const ladder = [now, sys.segs[idx + 1], sys.segs[idx + 2]].filter(Boolean);
  const age = Math.floor((NOW - BIRTH) / 12);

  return (
    <Frame title="Dashas" trail={null}>
      <Dock
        items={SYSTEMS.map((s) => {
          const c = at(s.segs, NOW);
          return { key: s.id, label: s.title, weight: 0.3 + progress(c), planet: c.planet, sub: `${Math.round(progress(c) * 100)}%` };
        })}
        sel={sel}
        onSel={setSel}
        height={74}
      />
      <div key={sel} className="rise flex flex-col" style={{ gap: "var(--gap)" }}>
        <RungList>
          {ladder.map((s) => (
            <Rung key={s.key + s.start} seg={s} />
          ))}
        </RungList>
        <button
          type="button"
          onClick={() => go("dasha2", sel)}
          className="press flex h-[46px] items-center justify-center gap-2 bg-ink text-[13px] font-medium text-paper"
          style={{ borderRadius: "calc(23px * var(--rs))" }}
        >
          Open {sys.title}
          <ArrowUpRight size={16} />
        </button>
      </div>
      <Label>More</Label>
      <div className="grid grid-cols-2 gap-[3px]">
        {EXTRA.map((e, i) => (
          <button
            key={e.id}
            type="button"
            onClick={() => go("dasha2", e.id)}
            className="press hair flex items-center dgap-9 bg-card dp-11 text-left"
            style={{ borderRadius: `calc(${i === 0 ? 22 : 8}px * var(--rs)) calc(${i === 1 ? 22 : 8}px * var(--rs)) calc(${i === 3 ? 22 : 8}px * var(--rs)) calc(${i === 2 ? 22 : 8}px * var(--rs))` }}
          >
            <Badge seg={{ label: e.title }} size={30} />
            <div className="min-w-0">
              <div className="truncate text-[13px] font-semibold">{e.title}</div>
              <div className="text-[10px] text-muted tnum">{e.id === "sudarshana" ? `Age ${age + 1}` : e.id === "drig" ? SIGN_NAMES[0] : e.id === "shoola" ? "Gemini" : "Ketu antar"}</div>
            </div>
          </button>
        ))}
      </div>
    </Frame>
  );
}
