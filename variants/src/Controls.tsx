import { Moon, RotateCcw, Sun } from "lucide-react";
import type { ReactNode } from "react";
import { PixelPlanet, type PlanetName } from "./components/PixelPlanet";
import { DASHA_ORDER } from "./data";
import { joined, rs } from "./lib/rs";

export type Settings = {
  dark: boolean;
  corners: number;
  gap: number;
  planet: PlanetName;
  ratio: number;
};

export const DEFAULTS: Settings = { dark: false, corners: 0.6, gap: 10, planet: "Saturn", ratio: 80 / 225 };

/** Density drives padding and gaps (--d) and control heights (--dh). */
export const densityVars = (gap: number) => ({ d: gap / 10, dh: 1 + (gap - 10) * 0.025 });

function Group({ label, right, children }: { label: string; right?: ReactNode; children: ReactNode }) {
  return (
    <div>
      <div className="dmb-6 flex items-center justify-between font-grotesk text-[10px] font-medium caps text-muted">
        <span>{label}</span>
        {right}
      </div>
      {children}
    </div>
  );
}

type Opt<T> = { value: T; label: string; glyph: ReactNode };

/** A connected row of option tiles; the chosen one inverts and rounds out fully. */
function Tiles<T extends number | boolean>({ value, options, onChange }: { value: T; options: Opt<T>[]; onChange: (v: T) => void }) {
  return (
    <div className="flex gap-[3px]">
      {options.map((o, i) => {
        const on = o.value === value;
        return (
          <button
            key={String(o.value)}
            type="button"
            aria-pressed={on}
            onClick={() => onChange(o.value)}
            className={`press flex flex-1 flex-col items-center dgap-4 dpy-7 text-[10px] font-medium transition-[background-color,border-radius,color] duration-200 ${on ? "bg-ink text-paper" : "bg-chip text-ink"}`}
            style={{ borderRadius: on ? rs(16) : joined(i, options.length, 16, 6) }}
          >
            {o.glyph}
            {o.label}
          </button>
        );
      })}
    </div>
  );
}

/** One quarter of a rounded frame: shows what the corner scale does. */
const Corner = ({ c }: { c: number }) => {
  const r = Math.min(17, 12 * c);
  return (
    <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.4" strokeLinecap="round">
      <path d={`M3 22V${3 + r}A${r} ${r} 0 0 1 ${3 + r} 3H22`} style={{ transition: "d 200ms" }} />
    </svg>
  );
};

/** Three bars whose spacing is the density. */
const Bars = ({ g }: { g: number }) => (
  <svg width="24" height="24" viewBox="0 0 24 24" fill="currentColor">
    {[-1, 0, 1].map((n) => (
      <rect key={n} x="3" y={10 + n * (3.5 + g)} width="18" height="3.5" rx="1.75" />
    ))}
  </svg>
);

const Half = ({ dark }: { dark: boolean }) => (
  <span className="flex size-6 items-center justify-center rounded-full" style={{ background: dark ? "#0e0e16" : "#f7f7f7", border: "1.5px solid currentColor" }}>
    {dark ? <Moon size={12} color="#fbfbfb" /> : <Sun size={12} color="#141414" />}
  </span>
);

/** Everything that can be bent: theme, corner scale, density, and the timeline card's inputs. */
export function Controls({ s, set, onReset }: { s: Settings; set: (patch: Partial<Settings>) => void; onReset?: () => void }) {
  return (
    <div className="flex flex-col dgap-11">
      <Group
        label="Appearance"
        right={
          onReset && (
            <button type="button" onClick={onReset} className="press flex items-center dgap-4 text-[10px] normal-case tracking-normal text-ink">
              <RotateCcw size={12} />
              Reset
            </button>
          )
        }
      >
        <Tiles
          value={s.dark}
          onChange={(dark) => set({ dark })}
          options={[
            { value: false, label: "Light", glyph: <Half dark={false} /> },
            { value: true, label: "Dark", glyph: <Half dark /> },
          ]}
        />
      </Group>
      <Group label="Corners">
        <Tiles
          value={s.corners}
          onChange={(corners) => set({ corners })}
          options={[
            { value: 0.6, label: "Tight", glyph: <Corner c={0.6} /> },
            { value: 1, label: "Expressive", glyph: <Corner c={1} /> },
            { value: 1.3, label: "Round", glyph: <Corner c={1.3} /> },
          ]}
        />
      </Group>
      <Group label="Density">
        <Tiles
          value={s.gap}
          onChange={(gap) => set({ gap })}
          options={[
            { value: 7, label: "Compact", glyph: <Bars g={0.5} /> },
            { value: 10, label: "Cozy", glyph: <Bars g={2} /> },
            { value: 14, label: "Roomy", glyph: <Bars g={3.4} /> },
          ]}
        />
      </Group>
      <Group label="Maha dasha" right={<span className="tnum normal-case tracking-normal text-ink">{Math.floor(s.ratio * 100)}%</span>}>
        <div className="noscroll -mx-1 flex dgap-4 overflow-x-auto px-1 pb-1">
          {DASHA_ORDER.map((p) => {
            const on = p === s.planet;
            return (
              <button
                key={p}
                type="button"
                onClick={() => set({ planet: p })}
                className={`press flex dsz-40 shrink-0 flex-col items-center justify-center gap-0.5 transition-[background-color,border-radius] duration-200 ${on ? "bg-ink text-paper" : "bg-chip text-ink"}`}
                style={{ borderRadius: rs(on ? 18 : 12) }}
              >
                <PixelPlanet planet={p} size={20} />
                <span className="text-[9px] font-medium">{p}</span>
              </button>
            );
          })}
        </div>
        <input
          type="range"
          min={0}
          max={100}
          step={0.5}
          value={Math.round(s.ratio * 1000) / 10}
          onChange={(e) => set({ ratio: Number(e.target.value) / 100 })}
          aria-label="Elapsed share"
        />
      </Group>
    </div>
  );
}
