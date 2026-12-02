import { Moon, Sun } from "lucide-react";
import { PixelPlanet, type PlanetName } from "./components/PixelPlanet";
import { DASHA_ORDER } from "./data";

export type Settings = {
  dark: boolean;
  corners: number;
  gap: number;
  planet: PlanetName;
  ratio: number;
};

export const DEFAULTS: Settings = { dark: false, corners: 1, gap: 12, planet: "Saturn", ratio: 80 / 225 };

function Group({ label, children }: { label: string; children: React.ReactNode }) {
  return (
    <div>
      <div className="mb-2 font-grotesk text-[11px] font-medium caps text-muted">{label}</div>
      {children}
    </div>
  );
}

function Segment<T extends number | boolean>({
  value,
  options,
  onChange,
}: {
  value: T;
  options: { value: T; label: React.ReactNode }[];
  onChange: (v: T) => void;
}) {
  return (
    <div className="flex gap-[3px]">
      {options.map((o, i) => {
        const on = o.value === value;
        const first = i === 0;
        const last = i === options.length - 1;
        return (
          <button
            key={String(o.value)}
            type="button"
            onClick={() => onChange(o.value)}
            className={`flex h-11 flex-1 items-center justify-center gap-1.5 text-[13px] font-medium transition-colors ${on ? "bg-ink text-paper" : "bg-chip text-ink"}`}
            style={{ borderRadius: `${first ? 22 : 8}px ${last ? 22 : 8}px ${last ? 22 : 8}px ${first ? 22 : 8}px` }}
          >
            {o.label}
          </button>
        );
      })}
    </div>
  );
}

/** Everything that can be bent: theme, corner scale, density, and the timeline card's inputs. */
export function Controls({ s, set }: { s: Settings; set: (patch: Partial<Settings>) => void }) {
  return (
    <div className="flex flex-col gap-5">
      <Group label="Theme">
        <Segment
          value={s.dark}
          onChange={(dark) => set({ dark })}
          options={[
            { value: false, label: <><Sun size={15} /> Light</> },
            { value: true, label: <><Moon size={15} /> Dark</> },
          ]}
        />
      </Group>
      <Group label="Corners">
        <Segment
          value={s.corners}
          onChange={(corners) => set({ corners })}
          options={[
            { value: 0.6, label: "Tight" },
            { value: 1, label: "Expressive" },
            { value: 1.3, label: "Round" },
          ]}
        />
      </Group>
      <Group label="Density">
        <Segment
          value={s.gap}
          onChange={(gap) => set({ gap })}
          options={[
            { value: 8, label: "Compact" },
            { value: 12, label: "Cozy" },
            { value: 16, label: "Roomy" },
          ]}
        />
      </Group>
      <Group label="Maha dasha">
        <div className="noscroll -mx-1 flex gap-1.5 overflow-x-auto px-1 pb-1">
          {DASHA_ORDER.map((p) => {
            const on = p === s.planet;
            return (
              <button
                key={p}
                type="button"
                onClick={() => set({ planet: p })}
                className={`flex h-[60px] w-[60px] shrink-0 flex-col items-center justify-center gap-0.5 rounded-2xl transition-colors ${on ? "bg-ink text-paper" : "bg-chip text-ink"}`}
              >
                <PixelPlanet planet={p} size={26} />
                <span className="text-[10px] font-medium">{p}</span>
              </button>
            );
          })}
        </div>
        <div className="mt-2 flex items-center gap-3">
          <input
            type="range"
            min={0}
            max={100}
            step={0.5}
            value={Math.round(s.ratio * 1000) / 10}
            onChange={(e) => set({ ratio: Number(e.target.value) / 100 })}
            aria-label="Elapsed share"
          />
          <span className="w-10 text-right text-[13px] font-medium tnum">{Math.floor(s.ratio * 100)}%</span>
        </div>
      </Group>
    </div>
  );
}
