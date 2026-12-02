import { useState } from "react";
import { MorphSearch } from "../components/MorphSearch";
import { PixelPlanet } from "../components/PixelPlanet";
import { FEATURES } from "../data";
import { PLACEMENTS } from "../data";
import { Card, Label, LabShell } from "./Kit";

const CITIES = ["Kathmandu", "Pokhara", "Lalitpur", "Biratnagar", "Birgunj", "Dharan", "Butwal", "Hetauda", "Janakpur", "Nepalgunj"];

/** The one reusable search: title at rest, a pill that grows over it when used. Three hosts, one component. */
export function SearchLab() {
  const [a, setA] = useState("");
  const [b, setB] = useState("");
  const [c, setC] = useState("Ka");
  const feats = FEATURES.filter((f) => f.title.toLowerCase().includes(a.toLowerCase()));
  const grahas = PLACEMENTS.filter((p) => `${p.planet} ${p.nakshatra}`.toLowerCase().includes(b.toLowerCase()));
  const cities = CITIES.filter((x) => x.toLowerCase().includes(c.toLowerCase()));

  return (
    <LabShell title="Search">
      <Label>Features</Label>
      <Card>
        <MorphSearch title="Tools" query={a} onQuery={setA} placeholder="Search tools" hasResults={feats.length > 0} />
        <div className="dmt-9 flex flex-wrap dgap-6">
          {feats.slice(0, 10).map((f) => (
            <span key={f.id} className="flex items-center dgap-6 r-pill bg-chip dpx-9 dpy-6 text-[11px] font-medium">
              <f.icon size={14} /> {f.title}
            </span>
          ))}
          {feats.length === 0 && <span className="dpy-7 text-[11.5px] text-muted">Nothing matches</span>}
        </div>
      </Card>

      <Label>Grahas</Label>
      <Card>
        <MorphSearch title="Grahas" query={b} onQuery={setB} placeholder="Planet or nakshatra" hasResults={grahas.length > 0} />
        <div className="dmt-9 flex flex-col">
          {grahas.map((p) => (
            <div key={p.planet} className="flex items-center dgap-9 border-t border-line dpy-7 first:border-t-0">
              <PixelPlanet planet={p.planet} size={23} />
              <span className="flex-1 text-[11.5px] font-medium">{p.planet}</span>
              <span className="text-[11px] text-muted">{p.nakshatra}</span>
            </div>
          ))}
        </div>
      </Card>

      <Label>Open, with a query</Label>
      <Card>
        <MorphSearch title="Birth place" query={c} onQuery={setC} placeholder="Search city" hasResults={cities.length > 0} openInitially />
        <div className="dmt-9 flex flex-col">
          {cities.map((x) => (
            <div key={x} className="border-t border-line dpy-7 text-[12.5px] first:border-t-0">
              {x}
            </div>
          ))}
        </div>
      </Card>
    </LabShell>
  );
}
