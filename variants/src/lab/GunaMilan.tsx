import { ArrowLeftRight, Check, ChevronDown, Flame, HeartHandshake, Info, Moon, Orbit, ShieldAlert, ShieldCheck, Sparkles, Leaf, Star, UserRound, X } from "lucide-react";
import { useEffect, useMemo, useState, type ReactNode } from "react";
import { Sheet } from "../components/Sheet";
import { PROFILES } from "../profiles";
import { joined, rs } from "../lib/rs";
import { Card, Label, LabShell, Seg } from "./Kit";
import { RASHI, compute, ord, person, type Manglik, type Person, type Result } from "./guna/data";
import { DoshaPanels, NakshatraPanels } from "./guna/Panels";

export type Tone = "pos" | "warn" | "neg";
export const toneOf = (v: number): Tone => (v >= 0.66 ? "pos" : v >= 0.33 ? "warn" : "neg");
export const wash = (t: Tone) => `var(--${t}-wash)`;
export const col = (t: Tone) => `var(--${t})`;

/** Count a number up from zero so the score lands rather than appears. */
function useCount(target: number, ms = 1000) {
  const [v, setV] = useState(0);
  useEffect(() => {
    const t0 = performance.now();
    let raf = 0;
    const tick = (now: number) => {
      const p = Math.min(1, (now - t0) / ms);
      setV(target * (1 - Math.pow(1 - p, 3)));
      if (p < 1) raf = requestAnimationFrame(tick);
    };
    raf = requestAnimationFrame(tick);
    return () => cancelAnimationFrame(raf);
  }, [target, ms]);
  return v;
}

export function Chip({ tone, children }: { tone: Tone | "ink"; children: ReactNode }) {
  return (
    <span
      className="flex dh-22 shrink-0 items-center r-pill dpx-9 text-[10.5px] font-medium"
      style={tone === "ink" ? { background: "var(--ink)", color: "var(--bg)" } : { background: wash(tone), color: col(tone) }}
    >
      {children}
    </span>
  );
}

export function Sect({ icon: Icon, title, right, children, tone }: { icon: typeof Star; title: string; right?: ReactNode; children?: ReactNode; tone?: Tone }) {
  return (
    <Card>
      <div className="flex items-center dgap-9">
        <span className="flex dsz-32 shrink-0 items-center justify-center" style={{ borderRadius: rs(12), background: tone ? wash(tone) : "var(--chip)", color: tone ? col(tone) : "var(--ink)" }}>
          <Icon size={16} strokeWidth={1.9} />
        </span>
        <span className="min-w-0 flex-1 truncate text-[13px] font-semibold">{title}</span>
        {right}
      </div>
      {children && <div className="dmt-9">{children}</div>}
    </Card>
  );
}

/** Eight arcs, each as long as the koota is worth, filling in order. */
function Ring({ r }: { r: Result }) {
  const total = useCount(r.total);
  const [on, setOn] = useState(false);
  useEffect(() => {
    const t = window.setTimeout(() => setOn(true), 60);
    return () => window.clearTimeout(t);
  }, []);
  const R = 72;
  const GAP = 0.018;
  let acc = 0;
  const arcs = r.kootas.map((k) => {
    const s = acc / 36;
    acc += k.max;
    const e = acc / 36;
    const a0 = (s + GAP / 2) * Math.PI * 2 - Math.PI / 2;
    const a1 = (e - GAP / 2) * Math.PI * 2 - Math.PI / 2;
    const d = `M${Math.cos(a0) * R},${Math.sin(a0) * R}A${R},${R} 0 ${a1 - a0 > Math.PI ? 1 : 0} 1 ${Math.cos(a1) * R},${Math.sin(a1) * R}`;
    return { k, d };
  });
  const tone = toneOf(r.total / 36);
  return (
    <div className="relative mx-auto size-[184px]">
      <svg viewBox="-90 -90 180 180" className="size-full">
        {arcs.map(({ k, d }, i) => (
          <g key={k.key}>
            <path d={d} fill="none" stroke="var(--chip)" strokeWidth={11} strokeLinecap="round" pathLength={1} />
            <path
              d={d} fill="none" stroke={col(toneOf(k.pts / k.max))} strokeWidth={11} strokeLinecap="round" pathLength={1}
              style={{ strokeDasharray: `${on ? Math.max(k.pts / k.max, 0.001) : 0.001} 1`, transition: `stroke-dasharray 900ms cubic-bezier(0.2,0,0,1) ${i * 90}ms` }}
            />
          </g>
        ))}
      </svg>
      <div className="absolute inset-0 flex flex-col items-center justify-center">
        <div className="text-[34px] font-semibold leading-none tracking-[-1.5px] tnum">
          {total.toFixed(total % 1 && r.total % 1 ? 1 : 0)}
          <span className="text-[15px] font-medium text-muted tracking-normal">/36</span>
        </div>
        <div className="dmt-5"><Chip tone={tone}>{r.verdict}</Chip></div>
      </div>
    </div>
  );
}

function Avatar({ p, side, onPick, tone }: { p: Person | null; side: string; onPick: () => void; tone: Tone }) {
  return (
    <button type="button" onClick={onPick} className="press hair relative min-w-0 flex-1 bg-card dp-9 text-left" style={{ borderRadius: rs(18) }}>
      <div className="font-grotesk text-[10px] font-medium caps text-muted">{side}</div>
      <div className="dmt-5 flex items-center dgap-7">
        <span className="flex dsz-34 shrink-0 items-center justify-center text-[12px] font-semibold" style={{ borderRadius: rs(12), background: p ? wash(tone) : "var(--chip)", color: p ? col(tone) : "var(--muted)" }}>
          {p ? p.initials : <UserRound size={16} />}
        </span>
        <span className="min-w-0">
          <span className="block truncate text-[12.5px] font-medium">{p ? p.name : "Select"}</span>
          <span className="block truncate text-[10.5px] text-muted">{p ? `${p.rashiName}, ${p.nakName}` : "Tap to choose"}</span>
        </span>
      </div>
    </button>
  );
}

function Bars({ r }: { r: Result }) {
  const [open, setOpen] = useState<string | null>(null);
  const [on, setOn] = useState(false);
  useEffect(() => {
    const t = window.setTimeout(() => setOn(true), 50);
    return () => window.clearTimeout(t);
  }, []);
  return (
    <div className="flex flex-col dgap-3">
      {r.kootas.map((k, i) => {
        const t = toneOf(k.pts / k.max);
        const isOpen = open === k.key;
        return (
          <div key={k.key} className="bg-card" style={{ borderRadius: joined(i, r.kootas.length, 18, 7), border: "1px solid var(--line)" }}>
            <button type="button" onClick={() => setOpen(isOpen ? null : k.key)} className="press flex w-full items-center dgap-9 dp-9 text-left">
              <span className="flex dsz-30 shrink-0 items-center justify-center text-[11px] font-bold tnum" style={{ borderRadius: rs(10), background: wash(t), color: col(t) }}>{k.max}</span>
              <span className="min-w-0 flex-1">
                <span className="flex items-baseline justify-between">
                  <span className="text-[12.5px] font-medium">{k.name}</span>
                  <span className="text-[11px] font-semibold tnum" style={{ color: col(t) }}>{k.pts}<span className="text-muted">/{k.max}</span></span>
                </span>
                <span className="dmt-4 block h-[5px] overflow-hidden rounded-full bg-chip">
                  <span className="block h-full rounded-full" style={{ width: on ? `${(k.pts / k.max) * 100}%` : 0, background: col(t), transition: `width 800ms cubic-bezier(0.2,0,0,1) ${i * 70}ms` }} />
                </span>
              </span>
              <ChevronDown size={15} className="shrink-0 text-muted transition-transform duration-300" style={{ transform: isOpen ? "rotate(180deg)" : "none" }} />
            </button>
            <div className="grid transition-[grid-template-rows] duration-300" style={{ gridTemplateRows: isOpen ? "1fr" : "0fr" }}>
              <div className="overflow-hidden">
                <div className="dpx-9 dpb-9">
                  <div className="flex dgap-3">
                    {[["Bride", k.bride], ["Groom", k.groom]].map(([l, v], j) => (
                      <div key={l} className="min-w-0 flex-1 bg-chip dpx-9 dpy-6" style={{ borderRadius: joined(j, 2, 12, 5) }}>
                        <div className="text-[10px] text-muted">{l}</div>
                        <div className="truncate text-[12px] font-medium">{v}</div>
                      </div>
                    ))}
                  </div>
                  <div className="dmt-7 text-[11.5px] leading-[17px] text-body">{k.area}. {k.note}</div>
                </div>
              </div>
            </div>
          </div>
        );
      })}
    </div>
  );
}

const TABS = ["Overview", "Gunas", "Doshas", "Nakshatra", "Remedies"] as const;
type TabKey = (typeof TABS)[number];

function Overview({ r, b, g }: { r: Result; b: Person; g: Person }) {
  const rows: [string, string, string][] = [["Moon sign", b.rashiName, g.rashiName], ["Nakshatra", b.nakName, g.nakName], ["Pada", String(b.pada), String(g.pada)]];
  return (
    <div className="flex flex-col" style={{ gap: "var(--gap)" }}>
      <Sect icon={Sparkles} title="Guna distribution" right={<span className="text-[11px] font-semibold tnum">{r.total}/36</span>}>
        <Bars r={r} />
      </Sect>
      <Sect icon={Moon} title="Profile comparison">
        <div className="grid grid-cols-[1fr_1fr_1fr] dgap-3 text-[11.5px]">
          <span />
          <span className="dpb-3 text-center font-grotesk text-[10px] caps text-muted">{b.name.split(" ")[0]}</span>
          <span className="dpb-3 text-center font-grotesk text-[10px] caps text-muted">{g.name.split(" ")[0]}</span>
          {rows.map(([k, x, y], i) => (
            <div key={k} className="contents">
              <span className="flex items-center bg-chip dpx-9 text-muted" style={{ borderRadius: joined(0, 3, 12, 5) }}>{k}</span>
              <span className="bg-chip dpy-7 text-center font-medium" style={{ borderRadius: rs(5) }}>{x}</span>
              <span className="bg-chip dpy-7 text-center font-medium" style={{ borderRadius: joined(2, 3, 12, 5) }}>{y}</span>
              {i === 99 && null}
            </div>
          ))}
        </div>
      </Sect>
      <Sect icon={Info} title="Key considerations">
        <ul className="flex flex-col dgap-5">
          {r.considerations.map((c) => (
            <li key={c} className="flex items-start dgap-7 text-[12px] leading-[18px] text-body">
              <span className="dmt-6 size-[5px] shrink-0 rounded-full bg-ink" />
              {c}
            </li>
          ))}
        </ul>
      </Sect>
    </div>
  );
}

function Gunas({ r }: { r: Result }) {
  const stats: [string, string, Tone][] = [["Favorable", String(r.favorable), "pos"], ["Needs attention", String(r.attention), r.attention ? "warn" : "pos"], ["Total", `${r.total}/36`, toneOf(r.total / 36)]];
  return (
    <div className="flex flex-col" style={{ gap: "var(--gap)" }}>
      <div className="flex dgap-3">
        {stats.map(([l, v, t], i) => (
          <div key={l} className="min-w-0 flex-1 dpx-9 dpy-9 text-center" style={{ background: wash(t), color: col(t), borderRadius: joined(i, 3, 18, 7) }}>
            <div className="text-[18px] font-semibold leading-6 tracking-[-0.5px] tnum">{v}</div>
            <div className="truncate text-[10.5px] opacity-80">{l}</div>
          </div>
        ))}
      </div>
      <Bars r={r} />
    </div>
  );
}

function Remedies({ r }: { r: Result }) {
  return (
    <div className="flex flex-col" style={{ gap: "var(--gap)" }}>
      <Sect icon={Leaf} title="Suggested remedies" tone="pos">
        <ol className="flex flex-col dgap-3">
          {r.remedies.map((x, i) => (
            <li key={x} className="rise flex items-start dgap-9 bg-chip dp-9" style={{ borderRadius: joined(i, r.remedies.length, 16, 6), animationDelay: `${i * 60}ms` }}>
              <span className="flex dsz-22 shrink-0 items-center justify-center rounded-full bg-ink text-[10.5px] font-bold text-paper tnum">{i + 1}</span>
              <span className="text-[12px] leading-[18px]">{x}</span>
            </li>
          ))}
        </ol>
      </Sect>
      <div className="flex items-start dgap-8 dp-11 text-[11.5px] leading-[17px]" style={{ background: "var(--warn-wash)", color: "var(--warn)", borderRadius: rs(16) }}>
        <Info size={15} className="dmt-2 shrink-0" />
        Remedies are traditional suggestions. They support a decision; they do not replace one.
      </div>
    </div>
  );
}

export function GunaMilan() {
  const [bride, setBride] = useState<string | null>("ah");
  const [groom, setGroom] = useState<string | null>("nh");
  const [pick, setPick] = useState<"bride" | "groom" | null>(null);
  const [tab, setTab] = useState<TabKey>("Overview");

  const r = useMemo(() => (bride && groom ? compute(bride, groom) : null), [bride, groom]);
  const b = bride ? person(bride) : null;
  const g = groom ? person(groom) : null;

  const insights: [string, string, Tone, typeof Flame][] = r
    ? [
        ["Manglik", r.manglik.level === "clear" ? "Clear" : r.manglik.level === "balanced" ? "Balanced" : "Caution", r.manglik.level === "caution" ? "warn" : "pos", Flame],
        ["Marriage core", `${Math.round(((r.kootas[5].pts + r.kootas[6].pts + r.kootas[7].pts) / 21) * 100)}%`, toneOf((r.kootas[5].pts + r.kootas[6].pts + r.kootas[7].pts) / 21), HeartHandshake],
        ["Daily life", `${Math.round(((r.total - r.kootas[5].pts - r.kootas[6].pts - r.kootas[7].pts) / 15) * 100)}%`, toneOf((r.total - r.kootas[5].pts - r.kootas[6].pts - r.kootas[7].pts) / 15), Orbit],
        ["Nadi", r.nadi.present ? "Present" : "Absent", r.nadi.present ? "neg" : "pos", r.nadi.present ? ShieldAlert : ShieldCheck],
        ["Bhakoot", r.bhakoot.present ? "Attention" : "Clear", r.bhakoot.present ? "warn" : "pos", r.bhakoot.present ? ShieldAlert : ShieldCheck],
        ["Gunas", `${r.total}/36`, toneOf(r.total / 36), Star],
      ]
    : [];

  const swap = () => {
    setBride(groom);
    setGroom(bride);
  };

  return (
    <LabShell title="Guna Milan">
      <div className="flex items-stretch dgap-4">
        <Avatar p={b} side="Bride" tone="neg" onPick={() => setPick("bride")} />
        <button type="button" onClick={swap} disabled={!b && !g} aria-label="Swap" className="press -mx-[2px] z-10 flex dsz-34 shrink-0 items-center justify-center self-center rounded-full bg-ink text-paper disabled:opacity-40">
          <ArrowLeftRight size={15} />
        </button>
        <Avatar p={g} side="Groom" tone="pos" onPick={() => setPick("groom")} />
      </div>

      {r && b && g ? (
        <>
          <Card className="rise">
            <Ring key={`${bride}-${groom}`} r={r} />
            <div className="dmt-10 grid grid-cols-3 dgap-3">
              {insights.map(([l, v, t, Icon], i) => (
                <div key={l} className="min-w-0 dpx-7 dpy-8" style={{ background: wash(t), color: col(t), borderRadius: rs(i === 0 ? 16 : i === 2 ? 16 : 7) }}>
                  <Icon size={14} />
                  <div className="dmt-3 truncate text-[12px] font-semibold">{v}</div>
                  <div className="truncate text-[10px] opacity-75">{l}</div>
                </div>
              ))}
            </div>
          </Card>
          <Seg small value={tab} onChange={setTab} options={TABS.map((t) => ({ value: t, label: t }))} />
          <div key={`${tab}-${bride}-${groom}`} className="rise">
            {tab === "Overview" && <Overview r={r} b={b} g={g} />}
            {tab === "Gunas" && <Gunas r={r} />}
            {tab === "Doshas" && <DoshaPanels r={r} b={b} g={g} />}
            {tab === "Nakshatra" && <NakshatraPanels r={r} b={b} g={g} />}
            {tab === "Remedies" && <Remedies r={r} />}
          </div>
        </>
      ) : (
        <Card className="flex flex-col items-center dgap-6 dpy-26 text-center">
          <HeartHandshake size={26} className="text-muted" />
          <div className="text-[14px] font-semibold">Select both profiles</div>
          <div className="flex dgap-3">
            {[["bride", bride] as const, ["groom", groom] as const].map(([s, v], i) => (
              <button key={s} type="button" onClick={() => setPick(s)} className="press dh-34 bg-ink dpx-14 text-[12px] font-medium capitalize text-paper" style={{ borderRadius: joined(i, 2, 17, 6), opacity: v ? 0.45 : 1 }}>
                {v ? `${s} chosen` : `Pick ${s}`}
              </button>
            ))}
          </div>
        </Card>
      )}

      <Sheet open={pick !== null} onClose={() => setPick(null)} label="Select profile" title={pick === "bride" ? "Select bride" : "Select groom"}>
        <div className="flex flex-col dgap-3 dpb-4">
          <Label right={<span className="normal-case tracking-normal">{PROFILES.length} charts</span>}>Charts available</Label>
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
                onClick={() => {
                  (pick === "bride" ? setBride : setGroom)(p.id);
                  setPick(null);
                }}
                className={`press flex items-center dgap-9 dp-9 text-left disabled:opacity-35 ${sel ? "bg-ink text-paper" : "bg-item"}`}
                style={{ borderRadius: joined(i, PROFILES.length, 20, 7) }}
              >
                <span className={`flex dsz-36 shrink-0 items-center justify-center text-[12px] font-semibold ${sel ? "bg-paper text-ink" : "bg-chip"}`} style={{ borderRadius: rs(13) }}>{p.initials}</span>
                <span className="min-w-0 flex-1">
                  <span className="block truncate text-[13px] font-medium">{p.name}</span>
                  <span className={`block truncate text-[10.5px] ${sel ? "text-paper/65" : "text-muted"}`}>{RASHI[pr.rashi]} Moon, {pr.nakName}</span>
                </span>
                {sel && <Check size={16} strokeWidth={2.6} />}
              </button>
            );
          })}
          {(pick === "bride" ? bride : groom) && (
            <button
              type="button"
              onClick={() => {
                (pick === "bride" ? setBride : setGroom)(null);
                setPick(null);
              }}
              className="press flex dh-38 items-center justify-center dgap-6 bg-chip text-[12px] font-medium"
              style={{ borderRadius: rs(16), marginTop: 4 }}
            >
              <X size={15} />
              Clear selection
            </button>
          )}
        </div>
      </Sheet>
    </LabShell>
  );
}

export type { Manglik };
export { ord };
