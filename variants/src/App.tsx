import { SlidersHorizontal, X } from "lucide-react";
import { useCallback, useEffect, useState } from "react";
import { Controls, DEFAULTS, type Settings } from "./Controls";
import { TimelineCard } from "./components/TimelineCard";
import { TopBar } from "./components/TopBar";
import { VARIANTS } from "./variants/registry";

const STORE = "jyotish-variants-v1";

function load(): Settings {
  try {
    return { ...DEFAULTS, ...JSON.parse(localStorage.getItem(STORE) ?? "{}") };
  } catch {
    return DEFAULTS;
  }
}

const fromHash = () => {
  const id = window.location.hash.replace("#", "");
  return VARIANTS.some((v) => v.id === id) ? id : VARIANTS[0].id;
};

/** The locked top (bar and timeline card) over whichever bottom is chosen. */
function Screen({ s, variantId }: { s: Settings; variantId: string }) {
  const v = VARIANTS.find((x) => x.id === variantId) ?? VARIANTS[0];
  return (
    <div className="flex min-h-full flex-col">
      <div className="sticky top-0 z-20 bg-paper pt-[env(safe-area-inset-top)]">
        <TopBar />
      </div>
      <div className="pt-2">
        <TimelineCard planet={s.planet} ratio={s.ratio} dark={s.dark} />
      </div>
      <div className="pt-5" key={v.id}>
        <v.Component planet={s.planet} dark={s.dark} />
      </div>
    </div>
  );
}

export default function App() {
  const [s, setS] = useState<Settings>(load);
  const [variantId, setVariantId] = useState(fromHash);
  const [sheet, setSheet] = useState(false);

  const set = useCallback((patch: Partial<Settings>) => setS((prev) => ({ ...prev, ...patch })), []);

  useEffect(() => {
    document.documentElement.classList.toggle("dark", s.dark);
    document.documentElement.style.setProperty("--rs", String(s.corners));
    document.documentElement.style.setProperty("--gap", `${s.gap}px`);
    document.querySelector('meta[name="theme-color"]')?.setAttribute("content", s.dark ? "#0E0E16" : "#F7F7F7");
    localStorage.setItem(STORE, JSON.stringify(s));
  }, [s]);

  useEffect(() => {
    const onHash = () => setVariantId(fromHash());
    window.addEventListener("hashchange", onHash);
    return () => window.removeEventListener("hashchange", onHash);
  }, []);

  const pick = (id: string) => {
    window.location.hash = id;
    setVariantId(id);
  };
  const current = VARIANTS.find((v) => v.id === variantId) ?? VARIANTS[0];

  return (
    <div className="flex h-full bg-paper text-ink">
      {/* Gallery panel, wide screens only */}
      <aside className="hidden w-[340px] shrink-0 flex-col gap-6 overflow-y-auto border-r border-line p-6 lg:flex">
        <div>
          <div className="font-grotesk text-[11px] font-medium caps text-muted">JyotishSakha</div>
          <h1 className="mt-1 text-[24px] font-semibold tracking-[-0.4px]">Home variants</h1>
        </div>
        <nav className="flex flex-col gap-1.5">
          {VARIANTS.map((v) => {
            const on = v.id === variantId;
            return (
              <button
                key={v.id}
                type="button"
                onClick={() => pick(v.id)}
                className={`press flex items-center gap-3 rounded-2xl p-2.5 text-left transition-colors ${on ? "bg-ink text-paper" : "bg-chip text-ink"}`}
              >
                <span className={`flex size-9 shrink-0 items-center justify-center rounded-xl font-grotesk text-[14px] font-bold ${on ? "bg-paper text-ink" : "bg-card"}`}>
                  {v.letter}
                </span>
                <span className="min-w-0">
                  <span className="block text-[14px] font-medium">{v.name}</span>
                  <span className={`block truncate text-[12px] ${on ? "text-paper/65" : "text-muted"}`}>{v.blurb}</span>
                </span>
              </button>
            );
          })}
        </nav>
        <Controls s={s} set={set} />
      </aside>

      {/* Device */}
      <main className="relative flex min-w-0 flex-1 items-start justify-center lg:items-center lg:bg-sunken">
        <div className="h-full w-full overflow-y-auto bg-paper pb-28 lg:h-[844px] lg:max-h-[calc(100%-32px)] lg:w-[390px] lg:rounded-[44px] lg:border lg:border-line lg:pb-8">
          <Screen s={s} variantId={variantId} />
        </div>
      </main>

      {/* Gallery dock, phones and tablets */}
      <div className="fixed inset-x-3 bottom-3 z-30 flex items-center gap-2 lg:hidden" style={{ marginBottom: "env(safe-area-inset-bottom)" }}>
        <nav className="noscroll flex h-14 min-w-0 flex-1 items-center gap-1.5 overflow-x-auto rounded-full bg-ink p-1.5">
          {VARIANTS.map((v) => {
            const on = v.id === variantId;
            return (
              <button
                key={v.id}
                type="button"
                onClick={() => pick(v.id)}
                className={`flex h-11 shrink-0 items-center gap-2 rounded-full pl-1.5 pr-4 text-[13px] font-medium transition-colors ${on ? "bg-paper text-ink" : "text-paper/80"}`}
                aria-label={`Variant ${v.letter}, ${v.name}`}
              >
                <span className={`flex size-8 items-center justify-center rounded-full font-grotesk text-[13px] font-bold ${on ? "bg-ink text-paper" : "bg-paper/15"}`}>
                  {v.letter}
                </span>
                {v.name}
              </button>
            );
          })}
        </nav>
        <button
          type="button"
          onClick={() => setSheet(true)}
          className="press flex size-14 shrink-0 items-center justify-center rounded-full bg-ink text-paper"
          aria-label="Customize"
        >
          <SlidersHorizontal size={22} />
        </button>
      </div>

      {sheet && (
        <div className="fixed inset-0 z-40 lg:hidden" role="dialog" aria-label={`Customize ${current.name}`}>
          <button type="button" className="absolute inset-0 bg-black/40" onClick={() => setSheet(false)} aria-label="Close" />
          <div className="sheet absolute inset-x-0 bottom-0 max-h-[85%] overflow-y-auto rounded-t-[28px] bg-card p-5 pb-8">
            <div className="mb-4 flex items-center justify-between">
              <div className="text-[20px] font-semibold tracking-[-0.3px]">Customize</div>
              <button type="button" onClick={() => setSheet(false)} className="flex size-10 items-center justify-center rounded-full bg-chip" aria-label="Close">
                <X size={18} />
              </button>
            </div>
            <Controls s={s} set={set} />
          </div>
        </div>
      )}
    </div>
  );
}
