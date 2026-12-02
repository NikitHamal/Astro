import { SlidersHorizontal } from "lucide-react";
import { useCallback, useEffect, useState } from "react";
import { Controls, DEFAULTS, densityVars, type Settings } from "./Controls";
import { Sheet } from "./components/Sheet";
import { ProfileSheet } from "./components/ProfileSheet";
import { TimelineCard } from "./components/TimelineCard";
import { TopBar } from "./components/TopBar";
import { go } from "./lib/nav";
import { SPACES, resolve } from "./variants/registry";
import { rs } from "./lib/rs";

const STORE = "jyotish-variants-v3";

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
    const { d, dh } = densityVars(s.gap);
    document.documentElement.style.setProperty("--gap", `${s.gap}px`);
    document.documentElement.style.setProperty("--d", String(d));
    document.documentElement.style.setProperty("--dh", String(dh));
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
      <aside className="hidden w-[340px] shrink-0 flex-col dgap-18 overflow-y-auto border-r border-line dp-22 lg:flex">
        <div>
          <div className="font-grotesk text-[10px] font-medium caps text-muted">JyotishSakha</div>
          <h1 className="dmt-4 text-[21px] font-semibold tracking-[-0.4px]">Design gallery</h1>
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
                className={`flex dh-40 flex-1 items-center justify-center dgap-6 text-[12px] font-medium transition-[background-color,border-radius] ${on ? "bg-ink text-paper" : "bg-chip text-ink"}`}
                style={{ borderRadius: on ? 22 : `${rs(i === 0 ? 22 : 8)} ${rs(last ? 22 : 8)} ${rs(last ? 22 : 8)} ${rs(i === 0 ? 22 : 8)}` }}
              >
                <sp.icon size={16} />
                {sp.name}
              </button>
            );
          })}
        </div>
        <nav className="flex flex-col dgap-6">
          {space.items.map((v) => {
            const on = v.id === item.id;
            return (
              <button
                key={v.id}
                type="button"
                onClick={() => go(space.id, v.id)}
                className={`press flex items-center dgap-10 rounded-2xl dp-8 text-left transition-colors ${on ? "bg-ink text-paper" : "bg-chip text-ink"}`}
              >
                <span className={`flex dsz-32 shrink-0 items-center justify-center rounded-xl font-grotesk text-[12px] font-bold ${on ? "bg-paper text-ink" : "bg-card"}`}>{v.letter}</span>
                <span className="min-w-0">
                  <span className="block text-[13px] font-medium">{v.name}</span>
                  <span className={`block truncate text-[11px] ${on ? "text-paper/65" : "text-muted"}`}>{v.blurb}</span>
                </span>
              </button>
            );
          })}
        </nav>
        <Controls s={s} set={set} onReset={() => set(DEFAULTS)} />
      </aside>

      {/* Device */}
      <main className="relative flex min-w-0 flex-1 items-start justify-center lg:items-center lg:bg-sunken">
        <div className="relative h-full w-full overflow-hidden bg-paper lg:h-[844px] lg:max-h-[calc(100%-32px)] lg:w-[390px] lg:rounded-[calc(44px*var(--rs))] lg:border lg:border-line">
          <div className="h-full overflow-y-auto pb-[132px] lg:dpb-28" id="device">
            {space.locked ? (
              <div className="flex min-h-full flex-col">
                <div className="sticky top-0 z-20 bg-paper pt-[env(safe-area-inset-top)]">
                  <TopBar onProfile={() => setProfiles(true)} />
                </div>
                <div className="dpt-8">
                  <TimelineCard planet={s.planet} ratio={s.ratio} dark={s.dark} />
                </div>
                <div className="dpt-18" key={item.id}>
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
      <div className="fixed inset-x-3 bottom-3 z-30 flex flex-col dgap-6 lg:hidden" style={{ marginBottom: "env(safe-area-inset-bottom)" }}>
        <div className="flex items-center dgap-8">
          <div className="flex dh-40 min-w-0 flex-1 gap-[3px] rounded-full bg-ink dp-4">
            {live.map((sp) => {
              const on = sp.id === space.id;
              return (
                <button
                  key={sp.id}
                  type="button"
                  onClick={() => go(sp.id, sp.items[0].id)}
                  className={`flex flex-1 items-center justify-center dgap-6 r-pill text-[12px] font-medium transition-colors ${on ? "bg-paper text-ink" : "text-paper/80"}`}
                >
                  <sp.icon size={15} />
                  {sp.name}
                </button>
              );
            })}
          </div>
          <button type="button" onClick={() => setSheet(true)} className="press flex dsz-40 shrink-0 items-center justify-center r-pill bg-ink text-paper" aria-label="Customize">
            <SlidersHorizontal size={20} />
          </button>
        </div>
        <nav className="noscroll flex dh-52 items-center dgap-6 overflow-x-auto rounded-full bg-ink dp-6">
          {space.items.map((v) => {
            const on = v.id === item.id;
            return (
              <button
                key={v.id}
                type="button"
                onClick={() => go(space.id, v.id)}
                className={`flex dh-40 shrink-0 items-center dgap-8 r-pill dpl-6 dpr-14 text-[12px] font-medium transition-colors ${on ? "bg-paper text-ink" : "text-paper/80"}`}
                aria-label={`${v.name}`}
              >
                <span className={`flex size-8 items-center justify-center rounded-full font-grotesk text-[11px] font-bold ${on ? "bg-ink text-paper" : "bg-paper/15"}`}>{v.letter}</span>
                {v.name}
              </button>
            );
          })}
        </nav>
      </div>

      <Sheet open={sheet} onClose={() => setSheet(false)} label="Customize" fixed>
        <div className="dpt-4 dpb-6">
          <div className="dpx-4 dpb-10 text-[17px] font-semibold tracking-[-0.2px]">Customize</div>
          <div className="bg-item dp-10" style={{ borderRadius: rs(22) }}>
            <Controls s={s} set={set} onReset={() => set(DEFAULTS)} />
          </div>
        </div>
      </Sheet>
    </div>
  );
}
