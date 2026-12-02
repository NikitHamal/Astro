import { ArrowUpRight } from "lucide-react";
import { useState } from "react";
import { MorphSearch } from "../components/MorphSearch";
import { FEATURES, PANCHANG, feat } from "../data";
import { Badge, Eyebrow, FeatureRow, Section } from "./ui";

/** A. Bento: today in one strip, then six tools at different weights. */
export function Bento() {
  const [q, setQ] = useState("");
  const matches = q.trim() ? FEATURES.filter((f) => f.title.toLowerCase().includes(q.trim().toLowerCase())) : [];
  const tile = "press relative flex flex-col justify-between dp-13 text-left";
  const wide = feat("chart");
  const tall = feat("predictions");

  return (
    <div className="flex flex-col dgap-16 dpb-25">
      <Section title="Today">
        <div className="hair r-card flex items-stretch bg-card">
          <div className="flex-1 dp-13">
            <div className="text-[17px] font-semibold leading-6 tracking-[-0.3px]">{PANCHANG.vara}</div>
            <div className="dmt-2 text-[11px] text-body">{PANCHANG.tithi}</div>
          </div>
          <div className="dmy-10 w-px bg-line" />
          <div className="flex-1 dp-13">
            <Eyebrow>Nakshatra</Eyebrow>
            <div className="dmt-4 text-[12.5px] font-medium">{PANCHANG.nakshatra}</div>
          </div>
          <div className="dmy-10 w-px bg-line" />
          <div className="flex-1 dp-13">
            <Eyebrow>Yoga</Eyebrow>
            <div className="dmt-4 text-[12.5px] font-medium">{PANCHANG.yoga}</div>
          </div>
        </div>
      </Section>

      <Section title="Start here">
        <div className="grid grid-cols-2 gap-[var(--gap)]">
          <button type="button" className={`${tile} hair r-lg col-span-2 h-[132px] bg-card`}>
            <div className="flex items-start justify-between">
              <Badge icon={wide.icon} size={40} />
              <ArrowUpRight size={18} className="text-muted" />
            </div>
            <div>
              <div className="text-[14.5px] font-semibold tracking-[-0.2px]">{wide.title}</div>
              <div className="dmt-2 text-[11px] text-body">Pisces rising</div>
            </div>
          </button>
          <button type="button" className={`${tile} r-lg row-span-2 bg-ink text-paper`}>
            <span className="flex dsz-36 items-center justify-center rounded-2xl bg-paper text-ink">
              <tall.icon size={20} strokeWidth={1.8} />
            </span>
            <div className="text-[14.5px] font-semibold tracking-[-0.2px]">{tall.title}</div>
          </button>
          {["yogas", "transits"].map((id) => {
            const f = feat(id);
            return (
              <button key={id} type="button" className={`${tile} hair r-card h-[104px] bg-card`}>
                <Badge icon={f.icon} size={32} />
                <div className="text-[11.5px] font-medium">{f.title}</div>
              </button>
            );
          })}
          {["matchmaking", "remedies"].map((id, i) => {
            const f = feat(id);
            return (
              <button
                key={id}
                type="button"
                className={`${tile} r-card h-[104px] ${i === 0 ? "bg-chip" : "hair bg-card"}`}
              >
                <Badge icon={f.icon} size={32} inverted={i === 0} />
                <div className="text-[11.5px] font-medium">{f.title}</div>
              </button>
            );
          })}
        </div>
      </Section>

      <section className="dpx-13">
        <MorphSearch title="All tools" query={q} onQuery={setQ} placeholder={`Search ${FEATURES.length} tools`} hasResults={matches.length > 0} />
        {q.trim() && (
          <div className="hair r-card dmt-9 overflow-hidden bg-card">
            {matches.length === 0 ? (
              <div className="dp-13 text-[11.5px] font-medium">Nothing matches "{q}".</div>
            ) : (
              matches.map((f, i) => <FeatureRow key={f.id} feature={f} last={i === matches.length - 1} />)
            )}
          </div>
        )}
      </section>
    </div>
  );
}
