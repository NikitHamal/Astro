import { ArrowUp, Check, ChevronDown, ChevronRight, Loader, RotateCcw, Sparkles } from "lucide-react";
import { useEffect, useRef, useState } from "react";
import { rs } from "../lib/rs";
import { ModelSheet } from "./ModelSheet";
import { ALL_MODELS, DEFAULT_MODEL } from "./data";

type Step = { kind: "think" | "tool"; label: string; detail?: string; ms: number };
const STEPS: Step[] = [
  { kind: "think", label: "Reading the chart", ms: 1100 },
  { kind: "tool", label: "get_chart_snapshot", detail: "Pisces lagna, 9 planets, 12 houses", ms: 900 },
  { kind: "tool", label: "get_house_analysis", detail: "7th house, Virgo, lord Mercury", ms: 900 },
  { kind: "tool", label: "get_divisional_chart", detail: "D9 navamsa", ms: 900 },
  { kind: "tool", label: "get_dasha_timeline", detail: "Vimshottari, Yogini, Chara", ms: 1000 },
  { kind: "tool", label: "get_yoga_summary", detail: "Dosha and yoga scan", ms: 800 },
  { kind: "think", label: "Weighing timing against practicality", ms: 1200 },
];
const ANSWER = [
  "Your seventh house falls in Virgo, ruled by Mercury, which sits in Scorpio in the ninth. Partnership comes through shared belief, travel or a teacher, and it asks you to judge with the head before the heart.",
  "Ketu in Virgo touches the house of marriage, so the first strong attachment can feel distant or karmic. The navamsa shows Venus in a friendly sign, which protects the long run and rewards patience.",
  "The window between 2027 and 2029 is the one to watch. Jupiter's return to the seventh house in the Venus sub period opens a clean path to commitment, provided you do not rush the first offer.",
];

/** Chat with an interleaved timeline: thought and tool steps stack above the reply, then fold into a single worked-for row. */
export function ChatDemo() {
  const [modelId, setModelId] = useState(DEFAULT_MODEL.id);
  const [effort, setEffort] = useState("XHigh");
  const [sheet, setSheet] = useState(false);
  const [shown, setShown] = useState(0);
  const [done, setDone] = useState(false);
  const [open, setOpen] = useState(false);
  const [words, setWords] = useState(0);
  const run = useRef(0);
  const model = ALL_MODELS.find((m) => m.id === modelId) ?? DEFAULT_MODEL;
  const text = ANSWER.join("\n\n");
  const total = text.split(" ").length;

  const play = () => {
    run.current += 1;
    const id = run.current;
    setShown(0); setDone(false); setOpen(false); setWords(0);
    let i = 0;
    const next = () => {
      if (run.current !== id) return;
      if (i < STEPS.length) {
        const s = STEPS[i++];
        setShown(i);
        window.setTimeout(next, s.ms);
      } else {
        setDone(true);
        let w = 0;
        const tick = () => {
          if (run.current !== id) return;
          w += 2;
          setWords(w);
          if (w < total) window.setTimeout(tick, 40);
        };
        tick();
      }
    };
    next();
  };
  useEffect(() => { play(); return () => { run.current += 1; }; }, []);

  const rail = (list: Step[], live: boolean) => (
    <div className="relative flex flex-col dgap-7 dpl-13">
      <span className="absolute bottom-2 left-[5px] top-2 w-px bg-line" />
      {list.map((s, i) => {
        const active = live && i === list.length - 1;
        return (
          <div key={i} className="rise relative flex items-start dgap-7">
            <span className="absolute -left-[13px] top-[5px] flex size-[11px] items-center justify-center rounded-full bg-paper">
              {active ? <Loader size={11} className="animate-spin text-ink" /> : <Check size={11} strokeWidth={3} className="text-muted" />}
            </span>
            <div className="min-w-0">
              <div className={`${s.kind === "tool" ? "font-grotesk" : ""} truncate text-[11.5px] ${active ? "font-medium text-ink" : "text-body"}`}>{s.label}</div>
              {s.detail && <div className="truncate text-[10px] text-muted">{s.detail}</div>}
            </div>
          </div>
        );
      })}
    </div>
  );

  return (
    <div className="relative flex h-full min-h-[640px] flex-col bg-paper">
      <header className="sticky top-0 z-10 flex items-center justify-between bg-paper dpx-13 pt-[calc(env(safe-area-inset-top)+10px)] dpb-7">
        <div className="text-[17px] font-semibold tracking-[-0.4px]">Astrologer</div>
        <button type="button" onClick={play} className="press flex dsz-36 items-center justify-center r-pill bg-chip" aria-label="Replay"><RotateCcw size={16} /></button>
      </header>

      <div className="flex flex-1 flex-col dgap-16 overflow-y-auto dpx-13 dpb-16">
        <div className="self-end bg-chip dpx-13 dpy-9 text-[13px]" style={{ borderRadius: `${rs(20)} ${rs(20)} ${rs(6)} ${rs(20)}`, maxWidth: "82%" }}>
          Tell me about my love and marriage, deeply.
        </div>

        <div className="flex flex-col dgap-9">
          {done ? (
            <button type="button" onClick={() => setOpen(!open)} className="press flex w-fit items-center dgap-6 text-[11.5px] text-muted">
              {open ? <ChevronDown size={14} /> : <ChevronRight size={14} />}
              Worked for 18s, {STEPS.filter((s) => s.kind === "tool").length} tools
            </button>
          ) : (
            <div className="flex items-center dgap-6 text-[11.5px] font-medium"><Sparkles size={14} />Working</div>
          )}
          {(!done || open) && rail(STEPS.slice(0, shown), !done)}
          {done && (
            <div className="flex flex-col dgap-9 text-[13.5px] leading-[21px]">
              {text.split(" ").slice(0, words).join(" ").split("\n\n").map((p, i) => (
                <p key={i}>{p}</p>
              ))}
            </div>
          )}
        </div>
      </div>

      <div className="dpx-13 dpb-13">
        <div className="hair flex flex-col dgap-7 bg-card dp-9" style={{ borderRadius: rs(26) }}>
          <div className="dpx-4 text-[13px] text-muted">Ask about this chart</div>
          <div className="flex items-center justify-between">
            <button type="button" onClick={() => setSheet(true)} className="press flex dh-32 min-w-0 items-center dgap-6 bg-chip dpx-11 text-[11px] font-medium" style={{ borderRadius: rs(16) }}>
              <span className="truncate">{model.name}</span>
              <ChevronDown size={13} />
            </button>
            <span className="flex dsz-36 items-center justify-center bg-ink text-paper" style={{ borderRadius: rs(18) }}><ArrowUp size={17} /></span>
          </div>
        </div>
      </div>

      <ModelSheet open={sheet} onClose={() => setSheet(false)} value={modelId} onPick={setModelId} effort={effort} onEffort={setEffort} />
    </div>
  );
}
