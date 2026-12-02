import { useState } from "react";
import { Extras } from "../dasha/Extras";
import { BIRTH, SHOOLA, SHOOLA_SIGNS } from "../dasha/systems";
import { Frame, Label, Rung, RungList, Scrub, Card, fullDate } from "./kit";
import { NOW } from "./data";

/** Shoola: a life as 108 squares, nine to a sign. Afflicted signs wash red; drag the age and the squares fill. */
export function Shoola2() {
  const maxAge = 107;
  const [age, setAge] = useState(Math.floor((NOW - BIRTH) / 12));
  const [sel, setSel] = useState(Math.floor(age / 9));
  const seg = SHOOLA[sel];
  const bad = SHOOLA_SIGNS.includes(seg.label);

  return (
    <Frame title="Shoola">
      <Card>
        <div className="flex items-baseline justify-between">
          <div className="text-[19px] font-semibold tracking-[-0.5px] tnum">Age {age}</div>
          <div className="text-[11px] text-muted">{SHOOLA[Math.floor(age / 9)].label}</div>
        </div>
        <div className="dmt-11 flex flex-col gap-[3px]">
          {SHOOLA.map((s, r) => {
            const hot = SHOOLA_SIGNS.includes(s.label);
            return (
              <button key={s.key} type="button" onClick={() => setSel(r)} className="press flex items-center gap-[6px]">
                <span className={`w-[34px] text-left text-[9.5px] ${r === sel ? "font-bold text-ink" : "text-muted"}`}>{s.label.slice(0, 3)}</span>
                <span className="grid flex-1 grid-cols-9 gap-[3px]">
                  {Array.from({ length: 9 }, (_, c) => {
                    const a = r * 9 + c;
                    const past = a < age;
                    const here = a === age;
                    return (
                      <span
                        key={c}
                        className="h-[17px]"
                        style={{
                          borderRadius: "calc(5px * var(--rs))",
                          background: here ? "var(--ink)" : past ? (hot ? "var(--neg)" : "var(--muted)") : hot ? "var(--neg-wash)" : "var(--chip)",
                          opacity: past && !here ? 0.5 : 1,
                          outline: r === sel && !here ? "1.5px solid var(--line)" : "none",
                          transition: "background 200ms",
                        }}
                      />
                    );
                  })}
                </span>
              </button>
            );
          })}
        </div>
        <div className="dmt-11">
          <Scrub min={0} max={maxAge} value={age} onChange={(v) => { setAge(v); setSel(Math.floor(v / 9)); }} left="0" right="108" />
        </div>
      </Card>
      <Label>{seg.label}</Label>
      <RungList>
        <Rung seg={seg} trail={<span className="text-[10.5px] tnum" style={{ color: bad ? "var(--neg)" : "var(--pos)" }}>{bad ? "Afflicted" : "Clear"}</span>} />
        <div className="dpx-13 dpy-9 text-[11px] text-muted tnum">{fullDate(seg.start)} - {fullDate(seg.end)}</div>
      </RungList>
      <Extras id="shoola" sel={seg.label} />
    </Frame>
  );
}
