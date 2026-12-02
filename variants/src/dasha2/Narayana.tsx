import { Pause, Play } from "lucide-react";
import { useEffect, useState } from "react";
import { Extras } from "../dasha/Extras";
import { BIRTH, NARAYANA, yearsLabel } from "../dasha/systems";
import { Card, Frame, Label, Rung, RungList, Scrub, fullDate, running } from "./kit";
import { NOW, at } from "./data";

const END = NARAYANA[NARAYANA.length - 1].end;

/** Narayana: twelve floors, width is years. Press play and the token climbs through a life. */
export function Narayana2() {
  const [t, setT] = useState(NOW);
  const [play, setPlay] = useState(false);

  useEffect(() => {
    if (!play) return;
    const id = setInterval(() => {
      setT((v) => {
        if (v >= END - 6) {
          setPlay(false);
          return END - 1;
        }
        return v + 5;
      });
    }, 90);
    return () => clearInterval(id);
  }, [play]);

  const cur = at(NARAYANA, t);
  const age = Math.floor((t - BIRTH) / 12);

  return (
    <Frame title="Narayana">
      <Card>
        <div className="flex items-center dgap-9">
          <button
            type="button"
            onClick={() => {
              if (t >= END - 6) setT(BIRTH);
              setPlay(!play);
            }}
            className="press flex dsz-44 items-center justify-center bg-ink text-paper"
            style={{ borderRadius: play ? "calc(14px * var(--rs))" : "calc(22px * var(--rs))", transition: "border-radius 200ms" }}
            aria-label={play ? "Pause" : "Play"}
          >
            {play ? <Pause size={18} /> : <Play size={18} />}
          </button>
          <div className="min-w-0 flex-1">
            <div className="text-[19px] font-semibold tracking-[-0.5px] tnum">{fullDate(t)}</div>
            <div className="text-[10.5px] text-muted tnum">Age {age} - {cur.label}</div>
          </div>
        </div>
        <div className="dmt-11">
          <Scrub min={BIRTH} max={END - 1} value={t} onChange={setT} left={fullDate(BIRTH)} right={fullDate(END)} />
        </div>
      </Card>
      <Label>Floors</Label>
      <div className="flex flex-col gap-[3px]">
        {[...NARAYANA].reverse().map((s) => {
          const on = running(s, t);
          const done = t >= s.end;
          const fill = on ? (t - s.start) / (s.end - s.start) : done ? 1 : 0;
          return (
            <div key={s.key} className="relative flex h-[30px] items-center">
              <span className={`absolute left-0 w-[58px] text-[10.5px] ${on ? "font-semibold" : "text-muted"}`}>{s.label.slice(0, 5)}</span>
              <div className="relative ml-[58px] h-full flex-1">
                <div className="h-full rounded-md bg-chip" style={{ width: `${(s.years / 12) * 100}%`, borderRadius: "calc(8px * var(--rs))" }}>
                  <div className="h-full" style={{ width: `${fill * 100}%`, background: on ? "var(--ink)" : "var(--muted)", opacity: on ? 1 : 0.35, borderRadius: "calc(8px * var(--rs))", transition: "width 90ms linear" }} />
                </div>
                <span className="absolute top-1/2 -translate-y-1/2 text-[10px] text-muted tnum" style={{ left: `calc(${(s.years / 12) * 100}% + 6px)` }}>{s.years}y</span>
              </div>
            </div>
          );
        })}
      </div>
      <Label>Now</Label>
      <RungList>
        <Rung seg={cur} t={t} />
        <div className="dpx-13 dpy-9 text-[11px] text-muted tnum">{yearsLabel(cur.end - t)} left</div>
      </RungList>
      <Extras id="narayana" sel={cur.label} />
    </Frame>
  );
}
