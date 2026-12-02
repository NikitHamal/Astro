import { useState } from "react";
import { Extras } from "../dasha/Extras";
import { APASAVYA, SAVYA, yearsLabel } from "../dasha/systems";
import { Facts, Frame, Label, Rung, RungList, SegTabs, fullDate } from "./kit";
import { NOW, at } from "./data";

const PTS = [[0, 0], [1, 0], [2, 0], [2, 1], [1, 1], [0, 1], [0, 2], [1, 2], [2, 2]];
const X = (c: number) => 56 + c * 124;
const Y = (r: number) => 52 + r * 100;

/** Kalachakra: a serpentine board of nine stations. Flip the path and the token walks the other way. */
export function Kalachakra2() {
  const [way, setWay] = useState<"savya" | "apasavya">("savya");
  const segs = way === "savya" ? SAVYA : APASAVYA;
  const now = at(segs, NOW);
  const [selIdx, setSelIdx] = useState(segs.indexOf(now));
  const seg = segs[Math.min(selIdx, segs.length - 1)];
  const d = PTS.map(([c, r], i) => `${i ? "L" : "M"}${X(c)},${Y(r)}`).join("");

  return (
    <Frame title="Kalachakra">
      <SegTabs
        value={way}
        onChange={(v) => {
          setWay(v);
          setSelIdx((v === "savya" ? SAVYA : APASAVYA).indexOf(at(v === "savya" ? SAVYA : APASAVYA, NOW)));
        }}
        options={[{ value: "savya", label: "Savya" }, { value: "apasavya", label: "Apasavya" }]}
      />
      <div className="hair r-lg bg-card dp-9">
        <svg viewBox="0 0 360 304" className="block w-full">
          <path d={d} fill="none" stroke="var(--line)" strokeWidth={10} strokeLinecap="round" strokeLinejoin="round" />
          <path d={d} fill="none" stroke="var(--muted)" strokeWidth={1.5} strokeDasharray="3 6" strokeLinecap="round" opacity={0.6} />
          {segs.map((s, i) => {
            const [c, r] = PTS[i];
            const on = i === selIdx;
            const run = s.key === now.key;
            const rad = 15 + s.years * 0.9;
            return (
              <g key={s.key} onClick={() => setSelIdx(i)} className="cursor-pointer">
                <circle cx={X(c)} cy={Y(r)} r={rad} fill={on ? "var(--ink)" : "var(--card)"} stroke={run ? "var(--ink)" : "var(--line)"} strokeWidth={run ? 2.5 : 1.5} style={{ transition: "fill 220ms" }} />
                <text x={X(c)} y={Y(r) - 2} textAnchor="middle" fontSize={11} fontWeight={600} fill={on ? "var(--bg)" : "var(--ink)"}>{s.label.slice(0, 3)}</text>
                <text x={X(c)} y={Y(r) + 11} textAnchor="middle" fontSize={9} fill={on ? "var(--bg)" : "var(--muted)"}>{s.years}y</text>
              </g>
            );
          })}
        </svg>
      </div>
      <Facts items={[["Starts", fullDate(seg.start)], ["Ends", fullDate(seg.end)], ["Length", yearsLabel(seg.end - seg.start)]]} />
      <Label>Stations</Label>
      <RungList>
        {segs.map((s, i) => (
          <Rung key={s.key} seg={s} open={i === selIdx} onClick={() => setSelIdx(i)} />
        ))}
      </RungList>
      <Extras id="kalachakra" sel={seg.label} />
    </Frame>
  );
}
