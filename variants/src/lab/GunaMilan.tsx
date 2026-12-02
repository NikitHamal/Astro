import { ArrowLeftRight, Check, ChevronDown, Flame, HeartHandshake, Info, Leaf, ShieldAlert, ShieldCheck, Sparkles, X } from "lucide-react";
import { useEffect, useMemo, useState } from "react";
import { PixelPlanet } from "../components/PixelPlanet";
import { Sheet } from "../components/Sheet";
import { PROFILES } from "../profiles";
import { joined, rs } from "../lib/rs";
import { Label, LabShell, Seg } from "./Kit";
import { RASHI, compute, ord, person, type Manglik, type Person, type Result } from "./guna/data";
import { DoshaPanels, NakshatraPanels } from "./guna/Panels";
import { Chip, Sect, col, toneOf, useCount, wash, type Tone } from "./guna/ui";

export { Chip, Sect, col, toneOf, wash };
export type { Tone };

const TABS = ["Gunas", "Doshas", "Stars", "Remedies"] as const;
type TabKey = (typeof TABS)[number];

/** One side of the pair: pixel graha for the Moon's nakshatra lord, name, and star. */
function Side({ p, label, onPick, align }: { p: Person | null; label: string; onPick: () => void; align: "left" | "right" }) {
  return (
    <button type="button" onClick={onPick} className={`press flex min-w-0 flex-1 flex-col dgap-5 ${align === "right" ? "items-end text-right" : "items-start text-left"}`}>
      <span className="font-grotesk text-[9.5px] font-medium caps text-paper/55">{label}</span>
      <span className="flex dsz-46 items-center justify-center bg-paper/10" style={{ borderRadius: rs(14) }}>
        {p ? <PixelPlanet planet={p.lord as never} size={30} /> : <span className="text-[18px] text-paper/50">+</span>}
      </span>
      <span className="w-full min-w-0">
        <span className="block truncate text-[13px] font-semibold">{p ? p.name.split(" ")[0] : "Select"}</span>
        <span className="block truncate text-[10.5px] text-paper/60">{p ? `${p.nakName} ${p.pada}` : "Tap to choose"}</span>
      </span>
    </button>
  );
}

/** 36 tiles, one per guna point, grouped by koota. Earned tiles light up in order. */
function Ledger({ r, focus }: { r: Result; focus: string | null }) {
  const [on, setOn] = useState(false);
  useEffect(() => {
    const t = window.setTimeout(() => setOn(true), 80);
    return () => window.clearTimeout(t);
  }, []);
  const cells: { key: string; earned: boolean; i: number }[] = [];
  r.kootas.forEach((k) => {
    for (let j = 0; j < k.max; j++) cells.push({ key: k.key, earned: j < Math.round(k.pts), i: cells.length });
  });
  return (
    <div className="grid grid-cols-[repeat(18,minmax(0,1fr))] gap-[3px]" aria-hidden>
      {cells.map((c) => {
        const dim = focus !== null && focus !== c.key;
        return (
          <span
            key={c.i}
            className="aspect-[3/4] transition-[background-color,opacity,transform] duration-500"
            style={{
              borderRadius: rs(5),
              background: on && c.earned ? "var(--bg)" : "color-mix(in srgb, var(--bg) 16%, transparent)",
              opacity: dim ? 0.28 : 1,
              transform: on ? "none" : "scaleY(0.4)",
              transitionDelay: on ? `${c.i * 18}ms, 0ms, ${c.i * 18}ms` : "0ms",
            }}
          />
        );
      })}
    </div>
  );
}

function Hero({ r, b, g, onPick, onSwap, focus }: { r: Result; b: Person | null; g: Person | null; onPick: (s: "bride" | "groom") => void; onSwap: () => void; focus: string | null }) {
  const total = useCount(r.total, 1100);
  const t = toneOf(r.total / 36);
  return (
    <div className="rise overflow-hidden bg-ink text-paper dp-13" style={{ borderRadius: rs(20) }}>
      <div className="flex items-center dgap-9">
        <Side p={b} label="Bride" onPick={() => onPick("bride")} align="left" />
        <div className="flex shrink-0 flex-col items-center dgap-4">
          <span className="h-[18px] w-px bg-paper/25" />
          <button type="button" onClick={onSwap} aria-label="Swap" className="press flex dsz-34 items-center justify-center bg-paper text-ink" style={{ borderRadius: rs(12) }}>
            <ArrowLeftRight size={15} />
          </button>
          <span className="h-[18px] w-px bg-paper/25" />
        </div>
        <Side p={g} label="Groom" onPick={() => onPick("groom")} align="right" />
      </div>
      <div className="dmt-13 flex items-end justify-between">
        <div className="flex items-baseline dgap-4">
          <span className="font-grotesk text-[52px] font-semibold leading-[52px] tracking-[-2px] tnum">{Math.round(total)}</span>
          <span className="text-[15px] text-paper/55 tnum">/ 36</span>
        </div>
        <span className="dh-26 flex items-center dpx-10 text-[11.5px] font-semibold" style={{ borderRadius: rs(10), background: wash(t), color: col(t) }}>
          {r.verdict}
        </span>
      </div>
      <div className="dmt-11">
        <Ledger key={`${b?.id}-${g?.id}`} r={r} focus={focus} />
      </div>
    </div>
  );
}

function Signals({ r }: { r: Result }) {
  const core = (r.kootas[5].pts + r.kootas[6].pts + r.kootas[7].pts) / 21;
  const items: [string, string, Tone, typeof Flame][] = [
    ["Manglik", r.manglik.level === "clear" ? "Clear" : r.manglik.level === "balanced" ? "Balanced" : "Caution", r.manglik.level === "caution" ? "warn" : "pos", Flame],
    ["Nadi", r.nadi.present ? "Present" : "Clear", r.nadi.present ? "neg" : "pos", r.nadi.present ? ShieldAlert : ShieldCheck],
    ["Bhakoot", r.bhakoot.present ? "Strained" : "Clear", r.bhakoot.present ? "warn" : "pos", r.bhakoot.present ? ShieldAlert : ShieldCheck],
    ["Core", `${Math.round(core * 100)}%`, toneOf(core), HeartHandshake],
  ];
  return (
    <div className="grid grid-cols-4 gap-[3px]">
      {items.map(([l, v, t, Icon], i) => (
        <div key={l} className="min-w-0 dpx-8 dpy-9" style={{ background: wash(t), color: col(t), borderRadius: joined(i, 4, 14, 5) }}>
          <Icon size={14} />
          <div className="dmt-5 truncate text-[12.5px] font-semibold">{v}</div>
          <div className="truncate text-[10px] opacity-75">{l}</div>
        </div>
      ))}
    </div>
  );
}

function Gunas({ r, focus, setFocus }: { r: Result; focus: string | null; setFocus: (k: string | null) => void }) {
  const [on, setOn] = useState(false);
  useEffect(() => {
    const t = window.setTimeout(() => setOn(true), 50);
    return () => window.clearTimeout(t);
  }, []);
  const best = [...r.kootas].sort((a, b) => b.pts / b.max - a.pts / a.max)[0];
  const weak = [...r.kootas].sort((a, b) => a.pts / a.max - b.pts / b.max)[0];
  return (
    <div className="flex flex-col" style={{ gap: "var(--gap)" }}>
      <div className="flex dgap-3">
        {[["Strongest", best, "pos"], ["Weakest", weak, toneOf(weak.pts / weak.max)]].map(([l, k, t], i) => (
          <div key={l as string} className="min-w-0 flex-1 dpx-10 dpy-9" style={{ background: wash(t as Tone), color: col(t as Tone), borderRadius: joined(i, 2, 14, 5) }}>
            <div className="text-[10px] opacity-75">{l as string}</div>
            <div className="truncate text-[13px] font-semibold">
              {(k as Result["kootas"][number]).name} <span className="tnum">{(k as Result["kootas"][number]).pts}/{(k as Result["kootas"][number]).max}</span>
            </div>
          </div>
        ))}
      </div>
      <div className="flex flex-col gap-[3px]">
        {r.kootas.map((k, i) => {
          const t = toneOf(k.pts / k.max);
          const open = focus === k.key;
          return (
            <div key={k.key} className="hair bg-card" style={{ borderRadius: joined(i, r.kootas.length, 14, 5) }}>
              <button type="button" onClick={() => setFocus(open ? null : k.key)} className="press flex w-full items-center dgap-9 dp-9 text-left">
                <span className="flex dsz-34 shrink-0 flex-col items-center justify-center font-grotesk text-[13px] font-semibold leading-4 tnum" style={{ borderRadius: rs(10), background: wash(t), color: col(t) }}>
                  {k.pts}
                  <span className="text-[8.5px] font-medium opacity-70">of {k.max}</span>
                </span>
                <span className="min-w-0 flex-1">
                  <span className="flex items-baseline justify-between dgap-6">
                    <span className="truncate text-[13px] font-medium">{k.name}</span>
                    <span className="shrink-0 text-[10.5px] text-muted">{k.area}</span>
                  </span>
                  <span className="dmt-5 flex gap-[2px]">
                    {Array.from({ length: k.max }, (_, j) => (
                      <span
                        key={j}
                        className="h-[5px] flex-1 transition-[background-color] duration-500"
                        style={{ borderRadius: rs(3), background: on && j < Math.round(k.pts) ? col(t) : "var(--chip)", transitionDelay: `${i * 60 + j * 25}ms` }}
                      />
                    ))}
                  </span>
                </span>
                <ChevronDown size={15} className="shrink-0 text-muted transition-transform duration-300" style={{ transform: open ? "rotate(180deg)" : "none" }} />
              </button>
              <div className="grid transition-[grid-template-rows] duration-300" style={{ gridTemplateRows: open ? "1fr" : "0fr" }}>
                <div className="overflow-hidden">
                  <div className="dpx-9 dpb-9">
                    <div className="flex items-stretch dgap-3">
                      {[["Bride", k.bride], ["Groom", k.groom]].map(([l, v], j) => (
                        <div key={l} className="min-w-0 flex-1 bg-chip dpx-9 dpy-6" style={{ borderRadius: joined(j, 2, 10, 4) }}>
                          <div className="text-[10px] text-muted">{l}</div>
                          <div className="truncate text-[12.5px] font-medium">{v}</div>
                        </div>
                      ))}
                    </div>
                    <div className="dmt-7 text-[11.5px] leading-[17px] text-body">{k.note}</div>
                  </div>
                </div>
              </div>
            </div>
          );
        })}
      </div>
      <Sect icon={Info} title="Considerations">
        <ul className="flex flex-col dgap-5">
          {r.considerations.map((c) => (
            <li key={c} className="flex items-start dgap-7 text-[12px] leading-[18px] text-body">
              <span className="dmt-6 size-[5px] shrink-0 bg-ink" style={{ borderRadius: 1 }} />
              {c}
            </li>
          ))}
        </ul>
      </Sect>
    </div>
  );
}

function Remedies({ r }: { r: Result }) {
  return (
    <div className="flex flex-col" style={{ gap: "var(--gap)" }}>
      <Sect icon={Leaf} title="Suggested remedies" tone="pos">
        <ol className="flex flex-col gap-[3px]">
          {r.remedies.map((x, i) => (
            <li key={x} className="rise flex items-start dgap-9 bg-chip dp-9" style={{ borderRadius: joined(i, r.remedies.length, 12, 4), animationDelay: `${i * 60}ms` }}>
              <span className="flex dsz-22 shrink-0 items-center justify-center bg-ink text-[10.5px] font-bold text-paper tnum" style={{ borderRadius: rs(8) }}>{i + 1}</span>
              <span className="text-[12px] leading-[18px]">{x}</span>
            </li>
          ))}
        </ol>
      </Sect>
      <div className="flex items-start dgap-8 dp-11 text-[11.5px] leading-[17px]" style={{ background: "var(--warn-wash)", color: "var(--warn)", borderRadius: rs(14) }}>
        <Info size={15} className="dmt-2 shrink-0" />
        Remedies support a decision; they do not replace one.
      </div>
    </div>
  );
}

export function GunaMilan() {
  const [bride, setBride] = useState<string | null>("ah");
  const [groom, setGroom] = useState<string | null>("nh");
  const [pick, setPick] = useState<"bride" | "groom" | null>(null);
  const [tab, setTab] = useState<TabKey>("Gunas");
  const [focus, setFocus] = useState<string | null>(null);

  const r = useMemo(() => (bride && groom ? compute(bride, groom) : null), [bride, groom]);
  const b = bride ? person(bride) : null;
  const g = groom ? person(groom) : null;

  const swap = () => {
    setBride(groom);
    setGroom(bride);
  };
  const choose = (id: string | null) => {
    (pick === "bride" ? setBride : setGroom)(id);
    setPick(null);
    setFocus(null);
  };

  return (
    <LabShell title="Guna Milan">
      {r && b && g ? (
        <>
          <Hero r={r} b={b} g={g} onPick={setPick} onSwap={swap} focus={focus} />
          <Signals r={r} />
          <Seg small value={tab} onChange={setTab} options={TABS.map((t) => ({ value: t, label: t }))} />
          <div key={`${tab}-${bride}-${groom}`} className="rise">
            {tab === "Gunas" && <Gunas r={r} focus={focus} setFocus={setFocus} />}
            {tab === "Doshas" && <DoshaPanels r={r} b={b} g={g} />}
            {tab === "Stars" && <NakshatraPanels r={r} b={b} g={g} />}
            {tab === "Remedies" && <Remedies r={r} />}
          </div>
        </>
      ) : (
        <div className="hair flex flex-col items-center dgap-9 bg-card dpy-26 text-center" style={{ borderRadius: rs(16) }}>
          <Sparkles size={24} className="text-muted" />
          <div className="text-[14px] font-semibold">Pick both charts</div>
          <div className="flex dgap-3">
            {(["bride", "groom"] as const).map((s, i) => (
              <button key={s} type="button" onClick={() => setPick(s)} className="press dh-34 bg-ink dpx-14 text-[12px] font-medium capitalize text-paper" style={{ borderRadius: joined(i, 2, 12, 4), opacity: (s === "bride" ? bride : groom) ? 0.45 : 1 }}>
                {s}
              </button>
            ))}
          </div>
        </div>
      )}

      <Sheet open={pick !== null} onClose={() => setPick(null)} label="Select profile" title={pick === "bride" ? "Bride" : "Groom"}>
        <div className="flex flex-col gap-[3px] dpb-4">
          <Label>Charts</Label>
          {PROFILES.map((p, i) => {
            const mine = pick === "bride" ? bride : groom;
            const other = pick === "bride" ? groom : bride;
            const sel = p.id === mine;
            const pr = person(p.id);
            return (
              <button
                key={p.id}
                type="button"
                disabled={p.id === other}
                onClick={() => choose(p.id)}
                className={`press flex items-center dgap-9 dp-9 text-left disabled:opacity-35 ${sel ? "bg-ink text-paper" : "bg-item"}`}
                style={{ borderRadius: joined(i, PROFILES.length, 14, 4) }}
              >
                <span className={`flex dsz-36 shrink-0 items-center justify-center ${sel ? "bg-paper/15" : "bg-chip"}`} style={{ borderRadius: rs(11) }}>
                  <PixelPlanet planet={pr.lord as never} size={24} />
                </span>
                <span className="min-w-0 flex-1">
                  <span className="block truncate text-[13px] font-medium">{p.name}</span>
                  <span className={`block truncate text-[10.5px] ${sel ? "text-paper/65" : "text-muted"}`}>{RASHI[pr.rashi]}, {pr.nakName}</span>
                </span>
                {sel && <Check size={16} strokeWidth={2.6} />}
              </button>
            );
          })}
          {(pick === "bride" ? bride : groom) && (
            <button type="button" onClick={() => choose(null)} className="press flex dh-38 items-center justify-center dgap-6 bg-chip text-[12px] font-medium" style={{ borderRadius: rs(12), marginTop: 4 }}>
              <X size={15} />
              Clear
            </button>
          )}
        </div>
      </Sheet>
    </LabShell>
  );
}

export type { Manglik };
export { ord };
