import { useEffect, useState } from "react";
import { FEATURES, PANCHANG, WINDOWS, type Window } from "../data";
import { Badge, Eyebrow, Section } from "./ui";

const FROM = 4 * 60;
const TO = 20 * 60;
const toMin = (t: string) => Number(t.slice(0, 2)) * 60 + Number(t.slice(3));
const pos = (m: number) => `${((m - FROM) / (TO - FROM)) * 100}%`;
const tone: Record<Window["tone"], string> = { pos: "bg-pos", neg: "bg-neg", warn: "bg-warn" };

/** B. Today rail: the day as a bar, the windows as rows, the five limbs beneath. */
export function TodayRail() {
  const [now, setNow] = useState(() => new Date());
  useEffect(() => {
    const id = setInterval(() => setNow(new Date()), 30000);
    return () => clearInterval(id);
  }, []);
  const m = Math.min(TO, Math.max(FROM, now.getHours() * 60 + now.getMinutes()));
  const active = WINDOWS.find((w) => m >= toMin(w.from) && m <= toMin(w.to));

  return (
    <div className="flex flex-col dgap-16 dpb-25">
      <Section title={PANCHANG.vara}>
        <div className="hair r-lg bg-card dp-13">
          <div className="relative dh-32">
            <div className="absolute inset-x-0 top-4 h-2 rounded-full bg-chip" />
            {WINDOWS.map((w) => (
              <div
                key={w.label}
                className={`absolute top-4 h-2 rounded-full ${tone[w.tone]}`}
                style={{ left: pos(toMin(w.from)), width: `calc(${pos(toMin(w.to))} - ${pos(toMin(w.from))})` }}
              />
            ))}
            <div className="absolute top-0 dh-32 w-0.5 bg-ink" style={{ left: pos(m) }}>
              <span className="absolute -left-[3px] -top-1 size-2 rounded-full bg-ink" />
            </div>
          </div>
          <div className="dmt-4 flex justify-between text-[10px] text-muted tnum">
            <span>{PANCHANG.sunrise}</span>
            <span>{PANCHANG.sunset}</span>
          </div>
          <div className="dmt-9 text-[12.5px] font-medium">{active ? `${active.label} now` : "No window now"}</div>
        </div>
      </Section>

      <Section title="Windows">
        <div className="hair r-card overflow-hidden bg-card">
          {WINDOWS.map((w, i) => (
            <div key={w.label} className={`flex items-center dgap-9 dpx-13 dpy-9 ${i < WINDOWS.length - 1 ? "border-b border-line" : ""}`}>
              <span className={`size-2.5 rounded-full ${tone[w.tone]}`} />
              <span className="flex-1 text-[11.5px] font-medium">{w.label}</span>
              <span className="text-[11px] text-body tnum">
                {w.from} - {w.to}
              </span>
            </div>
          ))}
        </div>
      </Section>

      <Section title="Panchanga">
        <div className="grid grid-cols-2 gap-[var(--gap)]">
          {[
            ["Tithi", PANCHANG.tithi],
            ["Nakshatra", PANCHANG.nakshatra],
            ["Yoga", PANCHANG.yoga],
            ["Karana", PANCHANG.karana],
          ].map(([k, v]) => (
            <div key={k} className="hair r-card bg-card dp-11">
              <Eyebrow>{k}</Eyebrow>
              <div className="dmt-4 text-[12.5px] font-medium leading-5">{v}</div>
            </div>
          ))}
        </div>
      </Section>

      <div className="noscroll flex dgap-7 overflow-x-auto dpx-13">
        {FEATURES.filter((f) => ["muhurta", "transits", "prashna", "panchang"].includes(f.id)).map((f) => (
          <button key={f.id} type="button" className="press hair flex shrink-0 items-center dgap-7 r-pill bg-card dpy-6 dpl-6 dpr-13">
            <Badge icon={f.icon} size={29} />
            <span className="text-[11.5px] font-medium">{f.title}</span>
          </button>
        ))}
      </div>
    </div>
  );
}
