import { ACTIVE_YOGAS, LIFE_AREAS } from "../data";
import { Eyebrow, Meter, Section, verdict } from "./ui";

/** G. Daily feed: six life areas scored, the yogas awake today, one remedy. */
export function Feed() {
  const sorted = [...LIFE_AREAS].sort((a, b) => b.score - a.score);
  return (
    <div className="flex flex-col dgap-16 dpb-25">
      <Section title="Life areas">
        <div className="grid grid-cols-2 gap-[var(--gap)]">
          {LIFE_AREAS.map((a, i) => (
            <button key={a.label} type="button" className="press rise hair r-card bg-card dp-11 text-left" style={{ animationDelay: `${i * 40}ms` }}>
              <div className="flex items-baseline justify-between">
                <span className="text-[11.5px] font-medium">{a.label}</span>
                <span className="font-grotesk text-[17px] font-bold leading-5 tnum">{a.score}</span>
              </div>
              <div className="dmt-9">
                <Meter value={a.score} tone={verdict(a.score)} />
              </div>
              <div className="dmt-7 text-[10px] leading-4 text-muted">{a.note}</div>
            </button>
          ))}
        </div>
      </Section>

      <Section title="Yogas today">
        <div className="flex flex-wrap dgap-7">
          {ACTIVE_YOGAS.map((y, i) => (
            <span key={y} className={`r-pill dpx-11 dpy-7 text-[11px] font-medium ${i === 0 ? "bg-pos-wash text-ink" : "bg-chip text-ink"}`}>
              {y}
            </span>
          ))}
        </div>
      </Section>

      <section className="dpx-13">
        <div className="r-lg bg-ink dp-16 text-paper">
          <Eyebrow className="!text-paper/60">Remedy</Eyebrow>
          <div className="dmt-7 text-[17px] font-semibold leading-6 tracking-[-0.3px]">Saturday, Saturn</div>
          <div className="dmt-4 text-[11.5px] text-paper/75">Om Sham Shanaishcharaya Namah, 108 times</div>
          <button type="button" className="press dmt-13 dh-36 r-pill bg-paper dpx-20 text-[11.5px] font-medium text-ink">
            Open remedies
          </button>
        </div>
      </section>

      <Section title="Strongest">
        <div className="hair r-card overflow-hidden bg-card">
          {sorted.slice(0, 3).map((a, i) => (
            <div key={a.label} className={`flex items-center dgap-9 dpx-13 dpy-9 ${i < 2 ? "border-b border-line" : ""}`}>
              <span className="flex size-7 items-center justify-center rounded-full bg-chip text-[10px] font-semibold tnum">{i + 1}</span>
              <span className="flex-1 text-[11.5px] font-medium">{a.label}</span>
              <span className="text-[11px] text-body tnum">{a.score}</span>
            </div>
          ))}
        </div>
      </Section>
    </div>
  );
}
