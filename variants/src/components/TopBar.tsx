import { ChevronDown, Sparkles } from "lucide-react";
import { PROFILE } from "../data";

/** The mark: an ink disc, a four-point star above, a smile below. */
function Mark({ size = 40 }: { size?: number }) {
  return (
    <svg width={size} height={size} viewBox="0 0 40 40" aria-label="JyotishSakha">
      <circle cx="20" cy="20" r="20" fill="var(--ink)" />
      <path
        d="M20 4.5c.9 4.1 2.3 5.5 6.4 6.4-4.1.9-5.5 2.3-6.4 6.4-.9-4.1-2.3-5.5-6.4-6.4 4.1-.9 5.5-2.3 6.4-6.4Z"
        fill="var(--bg)"
      />
      <path d="M8.5 22.5h23a11.5 11.5 0 0 1-23 0Z" fill="var(--bg)" />
    </svg>
  );
}

/**
 * Locked top bar. The mark on the left; the profile switcher and the assistant
 * on the right as one connected pair: round outside, tight where they meet.
 */
export function TopBar({ onProfile }: { onProfile?: () => void }) {
  return (
    <header className="flex items-center justify-between px-4 py-2">
      <Mark />
      <div className="flex gap-[3px]">
        <button
          type="button"
          onClick={onProfile}
          className="pill-profile flex h-12 items-center bg-chip pl-[5px] pr-3"
          aria-label={`Profile ${PROFILE.name}`}
        >
          <span className="flex size-[38px] items-center justify-center rounded-full bg-ink text-[15px] font-medium text-paper">
            {PROFILE.initials}
          </span>
          <span className="ml-2.5 max-w-[112px] truncate text-[15px] font-medium text-ink">{PROFILE.name}</span>
          <ChevronDown className="ml-1.5 size-[18px] text-ink" strokeWidth={2.2} />
        </button>
        <button
          type="button"
          className="pill-ai flex h-12 w-[52px] items-center justify-center bg-ink text-paper"
          aria-label="Assistant"
        >
          <Sparkles className="size-[22px]" fill="currentColor" strokeWidth={1.5} />
        </button>
      </div>
    </header>
  );
}
