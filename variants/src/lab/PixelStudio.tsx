import { useState } from "react";
import { PixelPlanet, type PlanetName } from "../components/PixelPlanet";
import { DASHA_ORDER } from "../data";
import { Card, LabShell, Seg } from "./Kit";

const TONES = [
  { id: "ink", label: "Ink", color: "var(--ink)" },
  { id: "pos", label: "Green", color: "var(--pos)" },
  { id: "warn", label: "Amber", color: "var(--warn)" },
  { id: "neg", label: "Red", color: "var(--neg)" },
];

/** The nine grahas as pixel art. Pick one, resize it, tint it, and let it turn. */
export function PixelStudio() {
  const [sel, setSel] = useState<PlanetName>("Saturn");
  const [size, setSize] = useState(160);
  const [tone, setTone] = useState("ink");
  const [spin, setSpin] = useState(false);
  const color = TONES.find((t) => t.id === tone)!.color;

  return (
    <LabShell title="Pixel studio">
      <Card className="flex items-center justify-center bg-sunken" >
        <div className="flex h-[240px] items-center justify-center" style={{ color }}>
          <div style={{ animation: spin ? "spin 6s linear infinite" : "none" }}>
            <PixelPlanet planet={sel} size={size} color="currentColor" />
          </div>
        </div>
      </Card>
      <div className="grid grid-cols-9 dgap-4">
        {DASHA_ORDER.map((p) => (
          <button key={p} type="button" onClick={() => setSel(p)} className={`press flex aspect-square items-center justify-center rounded-xl transition-colors ${p === sel ? "bg-ink text-paper" : "bg-chip"}`} aria-label={p}>
            <PixelPlanet planet={p} size={24} />
          </button>
        ))}
      </div>
      <Card className="flex flex-col dgap-10">
        <input type="range" min={48} max={200} value={size} onChange={(e) => setSize(Number(e.target.value))} aria-label="Size" />
        <Seg value={tone} onChange={setTone} small options={TONES.map((t) => ({ value: t.id, label: t.label }))} />
        <Seg value={spin} onChange={setSpin} small options={[{ value: false, label: "Still" }, { value: true, label: "Turn" }]} />
      </Card>
    </LabShell>
  );
}
