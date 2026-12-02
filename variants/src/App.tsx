import { SlidersHorizontal, X } from "lucide-react";
import { useCallback, useEffect, useState } from "react";
import { Controls, DEFAULTS, type Settings } from "./Controls";
import { ProfileSheet } from "./components/ProfileSheet";
import { TimelineCard } from "./components/TimelineCard";
import { TopBar } from "./components/TopBar";
import { go } from "./lib/nav";
import { SPACES, resolve } from "./variants/registry";

const STORE = "jyotish-variants-v2";

function load(): Settings {
  try {
    return { ...DEFAULTS, ...JSON.parse(localStorage.getItem(STORE) ?? "{}") };
  } catch {
    return DEFAULTS;
  }
}

export default function App() {
  const [s, setS] = useState<Settings>(load);
  const [route, setRoute] = useState(resolve);
  const [sheet, setSheet] = useState(false);
  const [profiles, setProfiles] = useState(false);

  const set = useCallback((patch: Partial<Settings>) => setS((prev) => ({ ...prev, ...patch })), []);
  const { space, item } = route;

  useEffect(() => {
    document.documentElement.classList.toggle("dark", s.dark);
    document.documentElement.style.setProperty("--rs", String(s.corners));
    document.documentElement.style.setProperty("--gap", `${s.gap}px`);
    document.querySelector('meta[name="theme-color"]')?.setAttribute("content", s.dark ? "#0E0E16" : "#F7F7F7");
    localStorage.setItem(STORE, JSON.stringify(s));
  }, [s]);

  useEffect(() => {
    const onHash = () => {
      setRoute(resolve());
      setProfiles(false);
    };
    window.addEventListener("hashchange", onHash);
    return () => window.removeEventListener("hashchange", onHash);
  }, []);

  useEffect(() => {
    document.title = `${item.name} - JyotishSakha`;
  }, [item]);

  const live = SPACES.filter((x) => x.items.length > 0);
  const Body = item.Component;

  return (
    <div className="flex h-full bg-paper text-ink">
      {/* Gallery panel, wide screens only */}
      <aside className="hidden w-[340px] shrink-0 flex-col gap-5 overflow-y-auto border-r border-line p-6 lg:flex">
        <div>
          <div className="font-grotesk text-[11px] font-medium caps text-muted">JyotishSakha</div>
          <h1 className="mt-1 text-[24px] font-semibold tracking-[-0.4px]">Design gallery</h1>
        </div>
        <div className="flex gap-[3px]">
          {live.map((sp, i) => {
            const on = sp.id === space.id;
            const last = i === live.length - 1;
            return (
              <button
                key={sp.id}
                type="button"
                onClick={() => go(sp.id, sp.items[0].id)}
                className={`flex h-11 flex-1 items-center justify-center gap-1.5 text-[13px] font-medium transition-[background-color,border-radius] ${on ? "bg-ink text-paper" : "bg-chip text-ink"}`}
                style={{ borderRadius: on ? 22 : `${i === 0 ? 22 : 8}px ${last ? 22 : 8}px ${last ? 22 : 8}px ${i === 0 ? 22 : 8}px` }}
              >
                <sp.icon size={16} />
                {sp.name}
              </button>
            );
          })}
        </div>
        <nav className="flex flex-col gap-1.5">
          {space.items.map((v) => {
            const on = v.id === item.id;
            return (
              <button
                key={v.id}
                type="button"
                onClick={() => go(space.id, v.id)}
                className={`press flex items-center gap-3 rounded-2xl p-2.5 text-left transition-colors ${on ? "bg-ink text-paper" : "bg-chip text-ink"}`}
              >
                <span className={`flex size-9 shrink-0 items-center justify-center rounded-xl font-grotesk text-[13px] font-bold ${on ? "bg-paper text-ink" : "bg-card"}`}>{v.letter}</span>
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
        <div className="relative h-full w-full overflow-hidden bg-paper lg:h-[844px] lg:max-h-[calc(100%-32px)] lg:w-[390px] lg:rounded-[44px] lg:border lg:border-line">
          <div className="h-full overflow-y-auto pb-[132px] lg:pb-8" id="device">
            {space.locked ? (
              <div className="flex min-h-full flex-col">
                <div className="sticky top-0 z-20 bg-paper pt-[env(safe-area-inset-top)]">
                  <TopBar onProfile={() => setProfiles(true)} />
                </div>
                <div className="pt-2">
                  <TimelineCard planet={s.planet} ratio={s.ratio} dark={s.dark} />
                </div>
                <div className="pt-5" key={item.id}>
                  <Body planet={s.planet} dark={s.dark} />
                </div>
              </div>
            ) : (
              <div key={`${space.id}-${item.id}`} className="rise">
                <Body planet={s.planet} dark={s.dark} />
              </div>
            )}
          </div>
          <ProfileSheet open={profiles} onClose={() => setProfiles(false)} />
        </div>
      </main>

      {/* Gallery dock, phones and tablets */}
      <div className="fixed inset-x-3 bottom-3 z-30 flex flex-col gap-1.5 lg:hidden" style={{ marginBottom: "env(safe-area-inset-bottom)" }}>
        <div className="flex items-center gap-2">
          <div className="flex h-11 min-w-0 flex-1 gap-[3px] rounded-full bg-ink p-1">
            {live.map((sp) => {
              const on = sp.id === space.id;
              return (
                <button
                  key={sp.id}
                  type="button"
                  onClick={() => go(sp.id, sp.items[0].id)}
                  className={`flex flex-1 items-center justify-center gap-1.5 rounded-full text-[13px] font-medium transition-colors ${on ? "bg-paper text-ink" : "text-paper/80"}`}
                >
                  <sp.icon size={15} />
                  {sp.name}
                </button>
              );
            })}
          </div>
          <button type="button" onClick={() => setSheet(true)} className="press flex size-11 shrink-0 items-center justify-center rounded-full bg-ink text-paper" aria-label="Customize">
            <SlidersHorizontal size={20} />
          </button>
        </div>
        <nav className="noscroll flex h-14 items-center gap-1.5 overflow-x-auto rounded-full bg-ink p-1.5">
          {space.items.map((v) => {
            const on = v.id === item.id;
            return (
              <button
                key={v.id}
                type="button"
                onClick={() => go(space.id, v.id)}
                className={`flex h-11 shrink-0 items-center gap-2 rounded-full pl-1.5 pr-4 text-[13px] font-medium transition-colors ${on ? "bg-paper text-ink" : "text-paper/80"}`}
                aria-label={`${v.name}`}
              >
                <span className={`flex size-8 items-center justify-center rounded-full font-grotesk text-[12px] font-bold ${on ? "bg-ink text-paper" : "bg-paper/15"}`}>{v.letter}</span>
                {v.name}
              </button>
            );
          })}
        </nav>
      </div>

      {sheet && (
        <div className="fixed inset-0 z-40 lg:hidden" role="dialog" aria-label={`Customize ${item.name}`}>
          <button type="button" className="fade absolute inset-0 bg-black/40" onClick={() => setSheet(false)} aria-label="Close" />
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
