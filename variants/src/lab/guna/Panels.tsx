import { Activity, CircleDot, Link2Off, Scale, ShieldAlert, ShieldCheck, Star, Sunrise, Telescope, TrendingUp } from "lucide-react";
import { useEffect, useState } from "react";
import { PixelPlanet } from "../../components/PixelPlanet";
import { joined, rs } from "../../lib/rs";
import { Chip, Sect, col, wash, type Tone } from "../GunaMilan";
import { RASHI, ord, type Manglik, type Person, type Result } from "./data";

const gap = { gap: "var(--gap)" };
const first = (p: Person) => p.name.split(" ")[0];

/** Twelve houses in a connected row; the one Mars sits in is lit, the Manglik houses carry a dot. */
function HouseStrip({ m }: { m: Manglik }) {
  return (
    <div className="flex dgap-[2px]">
      {Array.from({ length: 12 }, (_, i) => {
        const h = i + 1;
        const on = h === m.house;
        const sens = [1, 2, 4, 7, 8, 12].includes(h);
        return (
          <div
            key={h}
            className={`relative flex dh-34 min-w-0 flex-1 flex-col items-center justify-center text-[10px] font-semibold transition-[background-color,border-radius,transform] duration-500 tnum ${on ? "bg-ink text-paper" : "bg-chip text-muted"}`}
            style={{ borderRadius: on ? rs(10) : joined(i, 12, 10, 3), transform: on ? "translateY(-3px)" : "none" }}
          >
            {on ? <PixelPlanet planet="Mars" size={14} /> : h}
            {sens && <span className="absolute bottom-[4px] size-[3px] rounded-full" style={{ background: on ? "var(--bg)" : "var(--neg)" }} />}
          </div>
        );
      })}
    </div>
  );
}

function List({ title, items, tone }: { title: string; items: string[]; tone: Tone }) {
  return (
    <div className="dmt-8">
      <div className="dmb-4 font-grotesk text-[10px] font-medium caps text-muted">{title}</div>
      {items.length === 0 ? (
        <div className="text-[11.5px] text-muted">None</div>
      ) : (
        items.map((x) => (
          <div key={x} className="flex items-start dgap-7 dpy-2 text-[12px] leading-[18px]">
            <span className="dmt-7 size-[5px] shrink-0 rounded-full" style={{ background: col(tone) }} />
            {x}
          </div>
        ))
      )}
    </div>
  );
}

function ManglikCard({ p, m, side }: { p: Person; m: Manglik; side: string }) {
  const tone: Tone = !m.is ? "pos" : m.cancelled ? "warn" : "neg";
  return (
    <Sect icon={Telescope} title={`${side}: ${first(p)}`} tone={tone} right={<Chip tone={tone}>{!m.is ? "Not Manglik" : m.cancelled ? "Cancelled" : "Manglik"}</Chip>}>
      <div className="dmb-8 text-[11.5px] text-muted">Mars in the {ord(m.house)} house</div>
      <HouseStrip m={m} />
      <List title="Contributing factors" items={m.factors} tone="neg" />
      <List title="Cancellation factors" items={m.cancel} tone="pos" />
    </Sect>
  );
}

/** Three lanes; each partner's marker sits in the lane of their nadi. */
function Lanes({ names, b, g }: { names: readonly string[]; b: number; g: number }) {
  return (
    <div className="flex flex-col dgap-2">
      {names.map((n, i) => (
        <div key={n} className="flex dh-32 items-center dgap-8 bg-chip dpx-9" style={{ borderRadius: joined(i, names.length, 14, 5) }}>
          <span className="w-[62px] shrink-0 text-[11.5px] font-medium">{n}</span>
          <span className="flex flex-1 justify-end dgap-4">
            {b === i && <span className="flex dsz-22 items-center justify-center rounded-full text-[10px] font-bold" style={{ background: "var(--neg)", color: "var(--bg)" }}>B</span>}
            {g === i && <span className="flex dsz-22 items-center justify-center rounded-full text-[10px] font-bold" style={{ background: "var(--pos)", color: "var(--bg)" }}>G</span>}
          </span>
        </div>
      ))}
    </div>
  );
}

/** Moon signs on a zodiac ring with a chord between the pair. */
function Zodiac({ b, g, bad }: { b: number; g: number; bad: boolean }) {
  const [on, setOn] = useState(false);
  useEffect(() => {
    const t = window.setTimeout(() => setOn(true), 80);
    return () => window.clearTimeout(t);
  }, []);
  const pt = (i: number, r: number) => [Math.cos((i / 12) * Math.PI * 2 - Math.PI / 2) * r, Math.sin((i / 12) * Math.PI * 2 - Math.PI / 2) * r] as const;
  const [bx, by] = pt(b, 52);
  const [gx, gy] = pt(g, 52);
  return (
    <svg viewBox="-80 -74 160 148" className="mx-auto block h-[150px]">
      {RASHI.map((r, i) => {
        const [x, y] = pt(i, 62);
        const isB = i === b;
        const isG = i === g;
        return (
          <g key={r}>
            <text x={x} y={y} textAnchor="middle" dominantBaseline="central" fontSize="8" fontWeight={isB || isG ? 700 : 500} fill={isB || isG ? "var(--ink)" : "var(--muted)"}>{r.slice(0, 3)}</text>
          </g>
        );
      })}
      <circle r="52" fill="none" stroke="var(--line)" strokeWidth="1.2" />
      <line x1={bx} y1={by} x2={gx} y2={gy} stroke={bad ? "var(--neg)" : "var(--pos)"} strokeWidth="2" strokeLinecap="round" pathLength={1} style={{ strokeDasharray: 1, strokeDashoffset: on ? 0 : 1, transition: "stroke-dashoffset 900ms cubic-bezier(0.2,0,0,1)" }} />
      <circle cx={bx} cy={by} r="6" fill="var(--neg)" />
      <text x={bx} y={by} textAnchor="middle" dominantBaseline="central" fontSize="7" fontWeight="700" fill="var(--bg)">B</text>
      <circle cx={gx} cy={gy} r="6" fill="var(--pos)" />
      <text x={gx} y={gy} textAnchor="middle" dominantBaseline="central" fontSize="7" fontWeight="700" fill="var(--bg)">G</text>
    </svg>
  );
}

export function DoshaPanels({ r, b, g }: { r: Result; b: Person; g: Person }) {
  const lvl: Tone = r.manglik.level === "caution" ? "warn" : "pos";
  const nadis = ["Adi", "Madhya", "Antya"] as const;
  return (
    <div className="flex flex-col" style={gap}>
      <Sect icon={r.manglik.level === "caution" ? ShieldAlert : ShieldCheck} title="Manglik dosha analysis" tone={lvl} right={<Chip tone={lvl}>{r.manglik.level === "clear" ? "Clear" : r.manglik.level === "balanced" ? "Balanced" : "Caution"}</Chip>}>
        <div className="text-[12px] leading-[18px]" style={{ color: col(lvl) }}>{r.manglik.text}</div>
      </Sect>
      <ManglikCard p={b} m={r.manglik.bride} side="Bride" />
      <ManglikCard p={g} m={r.manglik.groom} side="Groom" />
      <Sect icon={Activity} title="Nadi dosha" tone={r.nadi.present ? "neg" : "pos"} right={<Chip tone={r.nadi.present ? "neg" : "pos"}>{r.nadi.present ? "Present" : "Absent"}</Chip>}>
        <Lanes names={nadis} b={nadis.indexOf(b.nadi as (typeof nadis)[number])} g={nadis.indexOf(g.nadi as (typeof nadis)[number])} />
        {r.nadi.present && <div className="dmt-8 text-[11.5px] leading-[17px]" style={{ color: "var(--neg)" }}>Both share {b.nadi} nadi. Traditionally this is the most serious dosha: health and children need care, and it is the one to remedy first.</div>}
      </Sect>
      <Sect icon={Scale} title="Bhakoot dosha" tone={r.bhakoot.present ? "warn" : "pos"} right={<Chip tone={r.bhakoot.present ? "warn" : "pos"}>{r.bhakoot.present ? `Present ${r.bhakoot.gap}` : "Absent"}</Chip>}>
        <Zodiac b={b.rashi} g={g.rashi} bad={r.bhakoot.present} />
        <div className="dmt-5 flex dgap-3">
          {[["Bride rashi", b.rashiName], ["Groom rashi", g.rashiName]].map(([k, v], i) => (
            <div key={k} className="min-w-0 flex-1 bg-chip dpx-9 dpy-6" style={{ borderRadius: joined(i, 2, 12, 5) }}>
              <div className="text-[10px] text-muted">{k}</div>
              <div className="truncate text-[12px] font-medium">{v}</div>
            </div>
          ))}
        </div>
      </Sect>
    </div>
  );
}

const Dots = ({ n }: { n: number }) => (
  <span className="flex items-center dgap-3">
    {[1, 2, 3, 4].map((i) => (
      <span key={i} className="size-[7px] rounded-full" style={{ background: i <= n ? "var(--ink)" : "var(--line)" }} />
    ))}
  </span>
);

export function NakshatraPanels({ r, b, g }: { r: Result; b: Person; g: Person }) {
  const rows: [string, (p: Person) => React.ReactNode][] = [
    ["Birth nakshatra", (p) => p.nakName],
    ["Nakshatra lord", (p) => <span className="flex items-center dgap-4"><PixelPlanet planet={p.lord as never} size={14} />{p.lord}</span>],
    ["Pada", (p) => <Dots n={p.pada} />],
    ["Gana", (p) => p.gana],
    ["Yoni", (p) => p.yoni],
  ];
  const rajju = ["Pada", "Kati", "Nabhi", "Kantha", "Siro"] as const;
  return (
    <div className="flex flex-col" style={gap}>
      <Sect icon={Star} title="Nakshatra compatibility">
        <div className="grid grid-cols-[84px_1fr_1fr] dgap-[2px] text-[11.5px]">
          <span />
          {[b, g].map((p, i) => (
            <span key={p.id} className="dpb-3 text-center font-grotesk text-[10px] caps" style={{ color: i === 0 ? "var(--neg)" : "var(--pos)" }}>{first(p)}</span>
          ))}
          {rows.map(([k, f], i) => (
            <div key={k} className="contents">
              <span className="flex items-center bg-chip dpx-8 dpy-8 text-muted" style={{ borderRadius: joined(i, rows.length, 12, 4) }}>{k}</span>
              <span className="flex items-center justify-center bg-chip dpy-8 font-medium" style={{ borderRadius: rs(4) }}>{f(b)}</span>
              <span className="flex items-center justify-center bg-chip dpy-8 font-medium" style={{ borderRadius: joined(i, rows.length, 12, 4) }}>{f(g)}</span>
            </div>
          ))}
        </div>
      </Sect>
      <Sect icon={Activity} title="Rajju matching" tone={r.rajju.conflict ? "neg" : "pos"} right={<Chip tone={r.rajju.conflict ? "neg" : "pos"}>{r.rajju.conflict ? "Conflict" : "Compatible"}</Chip>}>
        <Lanes names={rajju} b={rajju.indexOf(b.rajju as (typeof rajju)[number])} g={rajju.indexOf(g.rajju as (typeof rajju)[number])} />
        <div className="dmt-8 text-[11.5px] leading-[17px] text-body">Rajju ties each star to a part of the body and speaks to the longevity of the marriage. Two stars on the same rajju are the classical conflict.</div>
      </Sect>
      <Sect icon={Link2Off} title="Vedha analysis" tone={r.vedha.present ? "warn" : "pos"} right={<Chip tone={r.vedha.present ? "warn" : "pos"}>{r.vedha.present ? "Present" : "None"}</Chip>}>
        <div className="text-[11.5px] leading-[17px] text-body">Vedha is obstruction: certain pairs of stars block each other's results even when the koota score is high.</div>
      </Sect>
      <Sect icon={Sunrise} title="Stree Deergha">
        <div className="flex dgap-3">
          {[
            { icon: CircleDot, label: "Stree Deergha", value: r.stree.favorable ? "Favorable" : "Short", ok: r.stree.favorable, sub: `${r.stree.count} stars apart` },
            { icon: TrendingUp, label: "Mahendra", value: r.stree.mahendra ? "Beneficial" : "Neutral", ok: r.stree.mahendra, sub: `Count ${r.stree.count}` },
          ].map((f, i) => {
            const t: Tone = f.ok ? "pos" : "warn";
            return (
              <div key={f.label} className="min-w-0 flex-1 dp-10 text-center" style={{ background: wash(t), color: col(t), borderRadius: joined(i, 2, 16, 6) }}>
                <f.icon size={18} className="mx-auto" />
                <div className="dmt-4 text-[10.5px] opacity-75">{f.label}</div>
                <div className="text-[13px] font-semibold">{f.value}</div>
                <div className="text-[10px] opacity-70 tnum">{f.sub}</div>
              </div>
            );
          })}
        </div>
      </Sect>
    </div>
  );
}
