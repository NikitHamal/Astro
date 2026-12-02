import { Layers } from "lucide-react";
import { useRef, useState } from "react";
import { PixelPlanet, type PlanetName } from "../components/PixelPlanet";
import { Sheet } from "../components/Sheet";
import { PLACEMENTS, type Placement } from "../data";
import { rs } from "../lib/rs";
import { Chip, col, toneOf, wash, type Tone } from "./GunaMilan";
import { LabShell, Seg } from "./Kit";

const DIGNITY: Record<string, string> = {
  Sun: "Friendly", Moon: "Own sign", Mars: "Exalted", Mercury: "Debilitated", Jupiter: "Neutral",
  Venus: "Friendly", Saturn: "Own sign", Rahu: "Neutral", Ketu: "Friendly",
};
const DIG_TONE: Record<string, Tone> = { Exalted: "pos", "Own sign": "pos", Friendly: "pos", Neutral: "warn", Debilitated: "neg" };

type Info = { element: string; nature: string; body: string; work: string; rep: string; deity: string; req: number; rupas: [number, number, number, number, number, number] | null };
const INFO: Record<string, Info> = {
  Sun: { element: "Fire", nature: "Malefic, Sattvic", body: "Heart, bones, right eye", work: "Government, leadership, medicine", rep: "Soul, father, authority, vitality", deity: "Agni", req: 6.5, rupas: [1.9, 0.9, 1.6, 0.7, 0.9, 0.4] },
  Moon: { element: "Water", nature: "Benefic, Sattvic", body: "Mind, stomach, left eye", work: "Nursing, hospitality, public work", rep: "Mind, mother, emotions, home", deity: "Varuna", req: 6, rupas: [1.7, 0.6, 1.9, 0.8, 1.0, 0.3] },
  Mars: { element: "Fire", nature: "Malefic, Tamasic", body: "Blood, muscles, marrow", work: "Military, surgery, engineering", rep: "Energy, siblings, courage, land", deity: "Kartikeya", req: 5, rupas: [1.8, 0.4, 1.1, 0.9, 0.5, 0.6] },
  Mercury: { element: "Earth", nature: "Neutral, Rajasic", body: "Nerves, skin, speech", work: "Writing, trade, teaching", rep: "Intellect, communication, commerce", deity: "Vishnu", req: 7, rupas: [0.7, 0.8, 1.7, 0.6, 0.8, 0.2] },
  Jupiter: { element: "Ether", nature: "Benefic, Sattvic", body: "Liver, fat, thighs", work: "Teaching, law, counsel", rep: "Wisdom, children, fortune, dharma", deity: "Indra", req: 6.5, rupas: [1.6, 1.0, 1.5, 0.5, 0.7, 0.8] },
  Venus: { element: "Water", nature: "Benefic, Rajasic", body: "Kidneys, face, reproduction", work: "Arts, design, diplomacy", rep: "Love, spouse, comfort, beauty", deity: "Shachi", req: 5.5, rupas: [1.9, 0.5, 1.4, 0.8, 0.8, 0.3] },
  Saturn: { element: "Air", nature: "Malefic, Tamasic", body: "Bones, joints, teeth", work: "Mining, agriculture, labour", rep: "Discipline, karma, delay, longevity", deity: "Brahma", req: 5, rupas: [2.0, 0.7, 1.2, 0.9, 0.2, 0.4] },
  Rahu: { element: "Air", nature: "Malefic, Tamasic", body: "Skin, nerves, breath", work: "Technology, foreign trade, research", rep: "Ambition, obsession, foreign lands", deity: "Durga", req: 0, rupas: null },
  Ketu: { element: "Fire", nature: "Malefic, Tamasic", body: "Spine, immune system", work: "Occult, healing, code", rep: "Detachment, moksha, past karma", deity: "Ganesha", req: 0, rupas: null },
};
const BALA = ["Sthana", "Dig", "Kala", "Chesta", "Naisargika", "Drik"] as const;
const TABS = ["Position", "Nature", "Strength", "Insights"] as const;
type TabKey = (typeof TABS)[number];

/** A collectible card that leans toward the pointer, with a glare that follows. */
function Tilt({ p, i, on, onTurn, onOpen }: { p: Placement; i: number; on: boolean; onTurn: () => void; onOpen: () => void }) {
  const ref = useRef<HTMLButtonElement>(null);
  const [glare, setGlare] = useState<{ x: number; y: number } | null>(null);
  const dig = DIGNITY[p.planet];
  const t = DIG_TONE[dig];
  const move = (e: React.PointerEvent) => {
    const el = ref.current;
    if (!el) return;
    const b = el.getBoundingClientRect();
    const x = (e.clientX - b.left) / b.width - 0.5;
    const y = (e.clientY - b.top) / b.height - 0.5;
    el.style.transform = `perspective(700px) rotateX(${-y * 14}deg) rotateY(${x * 14}deg) scale(1.03)`;
    setGlare({ x: (x + 0.5) * 100, y: (y + 0.5) * 100 });
  };
  const leave = () => {
    if (ref.current) ref.current.style.transform = "";
    setGlare(null);
  };
  return (
    <button
      ref={ref}
      type="button"
      onClick={onTurn}
      onPointerMove={move}
      onPointerLeave={leave}
      className="rise aspect-[3/4] text-left [perspective:700px]"
      style={{ transition: "transform 220ms cubic-bezier(0.2,0,0,1)", animationDelay: `${i * 45}ms`, animationFillMode: "backwards" }}
      aria-label={p.planet}
    >
      <div className="flip relative size-full" style={{ transform: on ? "rotateY(180deg)" : "none" }}>
        <div className="face hair absolute inset-0 flex flex-col items-center justify-between overflow-hidden bg-card dp-9" style={{ borderRadius: rs(18) }}>
          <div className="flex w-full items-center justify-between font-grotesk text-[10px] font-bold text-muted tnum">
            <span>{String(i + 1).padStart(2, "0")}</span>
            {p.retro && <span style={{ color: "var(--warn)" }}>R</span>}
          </div>
          <PixelPlanet planet={p.planet} size={50} />
          <div className="text-center">
            <div className="text-[12px] font-semibold">{p.planet}</div>
            <div className="dmt-2 mx-auto h-[3px] w-6 rounded-full" style={{ background: col(t) }} />
          </div>
          {glare && <span className="pointer-events-none absolute inset-0 bg-white/10" style={{ maskImage: `radial-gradient(circle at ${glare.x}% ${glare.y}%, #000 0, transparent 55%)`, WebkitMaskImage: `radial-gradient(circle at ${glare.x}% ${glare.y}%, #000 0, transparent 55%)` }} />}
        </div>
        <div className="face absolute inset-0 flex flex-col justify-between bg-ink dp-9 text-paper" style={{ borderRadius: rs(18), transform: "rotateY(180deg)" }}>
          <div>
            <div className="text-[12px] font-semibold">{p.sign}</div>
            <div className="text-[10px] text-paper/65 tnum">{p.deg.toFixed(1)}° House {p.house}</div>
          </div>
          <div className="text-[10px] leading-4 text-paper/70">
            {dig}
            <br />
            {p.nakshatra}
          </div>
          <span
            role="button"
            tabIndex={0}
            onClick={(e) => {
              e.stopPropagation();
              onOpen();
            }}
            className="flex dh-24 items-center justify-center bg-paper text-[10.5px] font-medium text-ink"
            style={{ borderRadius: rs(12) }}
          >
            Details
          </span>
        </div>
      </div>
    </button>
  );
}

const Row = ({ k, v, last }: { k: string; v: React.ReactNode; last?: boolean }) => (
  <div className={`flex items-start justify-between dgap-10 dpy-8 ${last ? "" : "border-b border-line"}`}>
    <span className="shrink-0 text-[11.5px] text-muted">{k}</span>
    <span className="text-right text-[12px] font-medium">{v}</span>
  </div>
);

function Detail({ p }: { p: Placement }) {
  const [tab, setTab] = useState<TabKey>("Position");
  const inf = INFO[p.planet];
  const dig = DIGNITY[p.planet];
  const total = inf.rupas ? inf.rupas.reduce((a, b) => a + b, 0) : 0;
  const pct = inf.req ? Math.round((total / inf.req) * 100) : 0;
  const t = toneOf(Math.min(1, pct / 120));
  const insights: [string, string, Tone][] = [];
  if (dig === "Exalted") insights.push(["Exalted", `${p.planet} is at its peak here. Its significations deliver with ease.`, "pos"]);
  if (dig === "Own sign") insights.push(["Own sign", `${p.planet} is at home and steady. Results are reliable and lasting.`, "pos"]);
  if (dig === "Debilitated") insights.push(["Debilitated", `${p.planet} is under strain. Its themes ask for deliberate effort.`, "neg"]);
  if (p.retro) insights.push(["Retrograde", `${p.planet} works inward. Expect delay, review and a second pass.`, "warn"]);
  if (inf.req) insights.push([pct >= 100 ? "Strong planet" : "Weak planet", pct >= 100 ? `${pct}% of the required strength. It can carry what it promises.` : `${pct}% of the required strength. It needs support from dasha and remedies.`, pct >= 100 ? "pos" : "warn"]);
  if (!insights.length) insights.push(["Steady", `${p.planet} sits without strong dignity either way. House and aspects decide the result.`, "warn"]);
  return (
    <div className="flex flex-col dgap-8 dpb-4">
      <div className="flex items-center dgap-10 bg-ink dp-10 text-paper" style={{ borderRadius: rs(22) }}>
        <span className="flex dsz-50 items-center justify-center bg-paper text-ink" style={{ borderRadius: rs(18) }}>
          <PixelPlanet planet={p.planet as PlanetName} size={34} />
        </span>
        <span className="min-w-0 flex-1">
          <span className="block text-[17px] font-semibold leading-6 tracking-[-0.3px]">{p.planet}</span>
          <span className="block text-[11px] text-paper/65">{p.sign} {p.deg.toFixed(1)}°, House {p.house}</span>
        </span>
        <span className="flex dh-22 items-center r-pill bg-paper/15 dpx-9 text-[10.5px] font-medium">{dig}</span>
      </div>
      <Seg small value={tab} onChange={setTab} options={TABS.map((x) => ({ value: x, label: x }))} />
      <div key={tab} className="rise bg-card dpx-11 dpy-3" style={{ borderRadius: rs(18), border: "1px solid var(--line)" }}>
        {tab === "Position" && (
          <>
            <Row k="Zodiac sign" v={p.sign} />
            <Row k="Degree" v={`${Math.floor(p.deg)}° ${Math.round((p.deg % 1) * 60)}′`} />
            <Row k="House" v={ordinal(p.house)} />
            <Row k="Nakshatra" v={p.nakshatra} />
            <Row k="Nakshatra deity" v={inf.deity} />
            <Row k="Motion" v={p.retro ? "Retrograde" : "Direct"} />
            <Row k="Dignity" v={dig} last />
          </>
        )}
        {tab === "Nature" && (
          <>
            <Row k="Nature" v={inf.nature} />
            <Row k="Element" v={inf.element} />
            <Row k="Represents" v={inf.rep} />
            <Row k="Body parts" v={inf.body} />
            <Row k="Professions" v={inf.work} last />
          </>
        )}
        {tab === "Strength" && (
          <div className="dpy-8">
            {inf.rupas ? (
              <>
                <div className="flex items-baseline justify-between">
                  <span className="text-[11.5px] text-muted">Overall</span>
                  <span className="text-[13px] font-semibold tnum" style={{ color: col(t) }}>{pct}% <span className="text-[10.5px] font-normal text-muted">of required</span></span>
                </div>
                <div className="dmt-8 flex flex-col dgap-6">
                  {BALA.map((b, i) => (
                    <div key={b} className="flex items-center dgap-8 text-[11.5px]">
                      <span className="w-[74px] shrink-0 text-muted">{b}</span>
                      <span className="h-[6px] flex-1 overflow-hidden rounded-full bg-chip">
                        <span className="block h-full rounded-full bg-ink" style={{ width: `${Math.min(100, (inf.rupas![i] / 2.2) * 100)}%`, animation: "grow 700ms cubic-bezier(0.2,0,0,1) both", animationDelay: `${i * 60}ms`, transformOrigin: "left" }} />
                      </span>
                      <span className="w-7 text-right font-medium tnum">{inf.rupas![i].toFixed(1)}</span>
                    </div>
                  ))}
                </div>
                <div className="dmt-8 text-[10.5px] text-muted tnum">{total.toFixed(1)} rupas of {inf.req} required</div>
              </>
            ) : (
              <div className="dpy-6 text-[12px] text-muted">Shadbala does not apply to the shadow planets.</div>
            )}
          </div>
        )}
        {tab === "Insights" && (
          <div className="flex flex-col dgap-6 dpy-8">
            {insights.map(([h, b, tn]) => (
              <div key={h} className="dp-9" style={{ background: wash(tn), color: col(tn), borderRadius: rs(14) }}>
                <div className="text-[12px] font-semibold">{h}</div>
                <div className="text-[11.5px] leading-[17px] opacity-90">{b}</div>
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
}

const ordinal = (n: number) => `${n}${["th", "st", "nd", "rd"][n % 10 > 3 || [11, 12, 13].includes(n) ? 0 : n % 10]}`;

/** Nine collectible cards. Tilt with the pointer, tap to turn, open one for the full reading. */
export function GrahaCards() {
  const [flipped, setFlipped] = useState<Set<string>>(new Set());
  const [open, setOpen] = useState<Placement | null>(null);
  const [shown, setShown] = useState<Placement | null>(null);
  const toggle = (k: string) =>
    setFlipped((prev) => {
      const next = new Set(prev);
      if (next.has(k)) next.delete(k);
      else next.add(k);
      return next;
    });
  const all = flipped.size === PLACEMENTS.length;

  return (
    <LabShell
      title="Graha cards"
      trail={
        <button type="button" onClick={() => setFlipped(all ? new Set() : new Set(PLACEMENTS.map((p) => p.planet)))} className="press flex dh-32 items-center dgap-5 r-pill bg-chip dpx-12 text-[11px] font-medium">
          <Layers size={14} />
          {all ? "Reset" : "Flip all"}
        </button>
      }
    >
      <div className="grid grid-cols-3 dgap-7">
        {PLACEMENTS.map((p, i) => (
          <Tilt key={p.planet} p={p} i={i} on={flipped.has(p.planet)} onTurn={() => toggle(p.planet)} onOpen={() => { setShown(p); setOpen(p); }} />
        ))}
      </div>
      <div className="flex dgap-4 overflow-x-auto noscroll">
        {[["Exalted", "pos"], ["Own sign", "pos"], ["Friendly", "pos"], ["Neutral", "warn"], ["Debilitated", "neg"]].map(([l, t]) => (
          <Chip key={l} tone={t as Tone}>{l}</Chip>
        ))}
      </div>
      <Sheet open={open !== null} onClose={() => setOpen(null)} label="Graha details" title="Graha details">
        {shown && <Detail p={shown} />}
      </Sheet>
    </LabShell>
  );
}
