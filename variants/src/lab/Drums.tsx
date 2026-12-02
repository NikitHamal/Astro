import { useEffect, useRef, useState } from "react";
import { Card, LabShell } from "./Kit";

const ITEM = 44;

/** One drum: scroll-snapped list, the centred row is the value. */
function Drum({ items, index, onIndex, width }: { items: string[]; index: number; onIndex: (i: number) => void; width: string }) {
  const ref = useRef<HTMLDivElement>(null);
  const timer = useRef(0);

  useEffect(() => {
    const el = ref.current;
    if (el && Math.abs(el.scrollTop - index * ITEM) > 2) el.scrollTo({ top: index * ITEM });
  }, [index]);

  return (
    <div className="relative" style={{ width, height: ITEM * 5 }}>
      <div className="pointer-events-none absolute inset-x-0 top-1/2 z-10 -translate-y-1/2 rounded-2xl bg-ink/[0.07]" style={{ height: ITEM }} />
      <div
        ref={ref}
        className="noscroll h-full snap-y snap-mandatory overflow-y-auto"
        style={{ paddingBlock: ITEM * 2 }}
        onScroll={(e) => {
          const top = e.currentTarget.scrollTop;
          window.clearTimeout(timer.current);
          timer.current = window.setTimeout(() => {
            const i = Math.max(0, Math.min(items.length - 1, Math.round(top / ITEM)));
            if (i !== index) {
              navigator.vibrate?.(6);
              onIndex(i);
            }
          }, 70);
        }}
      >
        {items.map((it, i) => {
          const d = Math.abs(i - index);
          return (
            <div key={it} className="flex snap-center items-center justify-center text-[15.5px] tnum transition-all duration-150" style={{ height: ITEM, opacity: d === 0 ? 1 : d === 1 ? 0.45 : 0.2, fontWeight: d === 0 ? 600 : 400, transform: `scale(${d === 0 ? 1 : 0.9})` }}>
              {it}
            </div>
          );
        })}
      </div>
    </div>
  );
}

const pad = (n: number) => String(n).padStart(2, "0");
const MONTHS = ["Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"];
const YEARS = Array.from({ length: 100 }, (_, i) => String(1940 + i));

export function Drums() {
  const [d, setD] = useState(11);
  const [m, setM] = useState(5);
  const [y, setY] = useState(59);
  const [hh, setHh] = useState(6);
  const [mm, setMm] = useState(42);
  const [ap, setAp] = useState(0);

  return (
    <LabShell title="Birth moment">
      <Card className="flex flex-col items-center dgap-4">
        <div className="dmb-7 text-[20.5px] font-semibold tracking-[-0.5px] tnum">
          {d + 1} {MONTHS[m]} {YEARS[y]}
        </div>
        <div className="flex w-full justify-center dgap-4">
          <Drum items={Array.from({ length: 31 }, (_, i) => pad(i + 1))} index={d} onIndex={setD} width="22%" />
          <Drum items={MONTHS} index={m} onIndex={setM} width="26%" />
          <Drum items={YEARS} index={y} onIndex={setY} width="30%" />
        </div>
      </Card>
      <Card className="flex flex-col items-center dgap-4">
        <div className="dmb-7 text-[20.5px] font-semibold tracking-[-0.5px] tnum">
          {hh + 1}:{pad(mm)} {ap === 0 ? "AM" : "PM"}
        </div>
        <div className="flex w-full justify-center dgap-4">
          <Drum items={Array.from({ length: 12 }, (_, i) => pad(i + 1))} index={hh} onIndex={setHh} width="26%" />
          <Drum items={Array.from({ length: 60 }, (_, i) => pad(i))} index={mm} onIndex={setMm} width="26%" />
          <Drum items={["AM", "PM"]} index={ap} onIndex={setAp} width="22%" />
        </div>
      </Card>
    </LabShell>
  );
}
