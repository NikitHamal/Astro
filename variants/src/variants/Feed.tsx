import { ACTIVE_YOGAS, LIFE_AREAS } from "../data";
import { Eyebrow, Meter, Section, verdict } from "./ui";

/** G. Daily feed: six life areas scored, the yogas awake today, one remedy. */
export function Feed() {
  const sorted = [...LIFE_AREAS].sort((a, b) => b.score - a.score);
  return (
    <div className="flex flex-col gap-5 pb-8">
      <Section title="Life areas">
        <div className="grid grid-cols-2 gap-[var(--gap)]">
          {LIFE_AREAS.map((a, i) => (
            <button key={a.label} type="button" className="press rise hair r-card bg-card p-3.5 text-left" style={{ animationDelay: `${i * 40}ms` }}>
              <div className="flex items-baseline justify-between">
                <span className="text-[14px] font-medium">{a.label}</span>
                <span className="font-grotesk text-[22px] font-bold leading-6 tnum">{a.score}</span>
              </div>
              <div className="mt-3">
                <Meter value={a.score} tone={verdict(a.score)} />
              </div>
              <div className="mt-2 text-[12px] leading-4 text-muted">{a.note}</div>
            </button>
          ))}
        </div>
      </Section>

      <Section title="Yogas today">
        <div className="flex flex-wrap gap-2">
          {ACTIVE_YOGAS.map((y, i) => (
            <span key={y} className={`rounded-full px-3.5 py-2 text-[13px] font-medium ${i === 0 ? "bg-pos-wash text-ink" : "bg-chip text-ink"}`}>
              {y}
            </span>
          ))}
        </div>
      </Section>

      <section className="px-4">
        <div className="r-lg bg-ink p-5 text-paper">
          <Eyebrow className="!text-paper/60">Remedy</Eyebrow>
          <div className="mt-2 text-[22px] font-semibold leading-7 tracking-[-0.3px]">Saturday, Saturn</div>
          <div className="mt-1 text-[14px] text-paper/75">Om Sham Shanaishcharaya Namah, 108 times</div>
          <button type="button" className="press mt-4 h-11 rounded-full bg-paper px-6 text-[14px] font-medium text-ink">
            Open remedies
          </button>
        </div>
      </section>

      <Section title="Strongest">
        <div className="hair r-card overflow-hidden bg-card">
          {sorted.slice(0, 3).map((a, i) => (
            <div key={a.label} className={`flex items-center gap-3 px-4 py-3 ${i < 2 ? "border-b border-line" : ""}`}>
              <span className="flex size-7 items-center justify-center rounded-full bg-chip text-[12px] font-semibold tnum">{i + 1}</span>
              <span className="flex-1 text-[14px] font-medium">{a.label}</span>
              <span className="text-[13px] text-body tnum">{a.score}</span>
            </div>
          ))}
        </div>
      </Section>
    </div>
  );
}
