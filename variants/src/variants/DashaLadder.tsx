import { PixelPlanet } from "../components/PixelPlanet";
import { START_MONTH, monthLabel, subPeriods, totalMonths, type Period } from "../data";
import { Section, type VariantProps } from "./ui";

const NOW_RATIO = 80 / 225;

function Bar({ p, from, to, now }: { p: Period; from: number; to: number; now: number }) {
  const span = to - from;
  const l = ((p.start - from) / span) * 100;
  const w = ((p.end - p.start) / span) * 100;
  const live = now >= p.start && now < p.end;
  return (
    <div className="relative h-2 w-full rounded-full bg-chip">
      <div
        className="absolute top-0 h-2 rounded-full"
        style={{ left: `${l}%`, width: `${w}%`, background: live ? "var(--ink)" : "var(--muted)", opacity: live ? 1 : 0.5 }}
      />
    </div>
  );
}

/** F. Dasha ladder: maha, antar and pratyantar as three rungs you can read at once. */
export function DashaLadder({ planet }: VariantProps) {
  const start = START_MONTH;
  const end = start + totalMonths(planet);
  const now = start + Math.round((end - start) * NOW_RATIO);
  const maha: Period = { planet, start, end };
  const antars = subPeriods(maha);
  const curAntar = antars.find((a) => now >= a.start && now < a.end) ?? antars[0];
  const pratyantars = subPeriods(curAntar);
  const curPraty = pratyantars.find((a) => now >= a.start && now < a.end) ?? pratyantars[0];

  return (
    <div className="flex flex-col dgap-16 dpb-25">
      <Section title="Now">
        <div className="hair r-lg overflow-hidden bg-card">
          {[
            ["Maha", planet],
            ["Antar", curAntar.planet],
            ["Pratyantar", curPraty.planet],
          ].map(([k, p], i) => (
            <div key={k} className={`flex items-center dgap-9 dpx-13 dpy-11 ${i < 2 ? "border-b border-line" : ""}`} style={{ paddingLeft: 16 + i * 14 }}>
              <PixelPlanet planet={p as typeof planet} size={27} />
              <div className="flex-1">
                <div className="text-[12.5px] font-medium leading-5">{p}</div>
                <div className="text-[10px] text-muted">{k}</div>
              </div>
              <div className="text-[11px] text-body tnum">
                {monthLabel(Math.floor(i === 0 ? maha.start : i === 1 ? curAntar.start : curPraty.start))}
              </div>
            </div>
          ))}
        </div>
      </Section>

      <Section title={`${planet} antardashas`}>
        <div className="hair r-card overflow-hidden bg-card">
          {antars.map((a, i) => {
            const live = a === curAntar;
            return (
              <div key={a.planet} className={`dpx-13 dpy-9 ${i < antars.length - 1 ? "border-b border-line" : ""} ${live ? "bg-chip" : ""}`}>
                <div className="dmb-7 flex items-center dgap-7">
                  <PixelPlanet planet={a.planet} size={20} />
                  <span className={`flex-1 text-[11.5px] ${live ? "font-semibold" : "font-medium"}`}>{a.planet}</span>
                  <span className="text-[10px] text-body tnum">
                    {monthLabel(Math.floor(a.start))} - {monthLabel(Math.floor(a.end))}
                  </span>
                </div>
                <Bar p={a} from={maha.start} to={maha.end} now={now} />
              </div>
            );
          })}
        </div>
      </Section>

      <Section title={`${curAntar.planet} pratyantars`}>
        <div className="hair r-card bg-card dp-13">
          <div className="flex dh-32 gap-[3px]">
            {pratyantars.map((p) => {
              const live = p === curPraty;
              return (
                <div
                  key={p.planet}
                  className={`flex min-w-0 items-end justify-center rounded-md dpb-4 text-[9.5px] font-medium ${live ? "bg-ink text-paper" : "bg-chip text-muted"}`}
                  style={{ flex: p.end - p.start }}
                >
                  {p.planet.slice(0, 2)}
                </div>
              );
            })}
          </div>
        </div>
      </Section>
    </div>
  );
}
