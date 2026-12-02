import { Search, X } from "lucide-react";
import { useEffect, useRef, useState, type ReactNode } from "react";

type Props = {
  title: string;
  query: string;
  onQuery: (q: string) => void;
  placeholder: string;
  hasResults?: boolean;
  openInitially?: boolean;
  trailing?: ReactNode;
  className?: string;
};

/**
 * Web port of JyotishMorphSearch (itself a port of Stormy's OroMorphTitleSearch).
 * At rest: the title and a 48px search button, with a dot when a query is active.
 * Searching: the button grows leftwards over the title into a full-width pill.
 * Leaving the field collapses it again, unless the query matches nothing.
 */
export function MorphSearch({ title, query, onQuery, placeholder, hasResults = true, openInitially = false, trailing, className }: Props) {
  const [open, setOpen] = useState(openInitially);
  const input = useRef<HTMLInputElement>(null);

  useEffect(() => {
    if (open) input.current?.focus({ preventScroll: true });
  }, [open]);

  // Zero matches keep the field open above the empty state.
  const pinned = query.trim().length > 0 && !hasResults;
  const expanded = open || pinned;

  return (
    <div className={`relative flex h-12 items-center ${className ?? ""}`}>
      <div
        className="min-w-0 flex-1 truncate font-grotesk text-[19px] font-semibold tracking-[-0.3px] text-ink transition-all duration-300"
        style={{ opacity: expanded ? 0 : 1, transform: expanded ? "translateX(-14px)" : "none" }}
      >
        {title}
      </div>
      <div
        className="absolute inset-y-0 right-0 flex items-center overflow-hidden rounded-full bg-chip"
        style={{
          width: expanded ? (trailing ? "calc(100% - 0px)" : "100%") : 48,
          transition: "width 340ms cubic-bezier(0.2, 0.9, 0.25, 1.05)",
        }}
        onClick={() => setOpen(true)}
      >
        <Search className="ml-[13px] size-[22px] shrink-0 text-ink" strokeWidth={1.8} />
        <input
          ref={input}
          value={query}
          tabIndex={expanded ? 0 : -1}
          onChange={(e) => onQuery(e.target.value)}
          onBlur={() => {
            if (hasResults || query.trim() === "") setOpen(false);
          }}
          onKeyDown={(e) => {
            if (e.key === "Enter") input.current?.blur();
          }}
          placeholder={placeholder}
          enterKeyHint="search"
          className="min-w-0 flex-1 bg-transparent pl-2.5 pr-2 text-[15px] text-ink outline-none placeholder:text-muted"
          style={{ opacity: expanded ? 1 : 0, transition: "opacity 200ms 100ms" }}
        />
        {query && expanded && (
          <button
            type="button"
            aria-label="Clear search"
            onMouseDown={(e) => e.preventDefault()}
            onClick={(e) => {
              e.stopPropagation();
              onQuery("");
              input.current?.focus();
            }}
            className="mr-1.5 flex size-[34px] shrink-0 items-center justify-center rounded-full"
          >
            <X className="size-[18px] text-muted" />
          </button>
        )}
        {query && !expanded && <span className="absolute right-[9px] top-[9px] size-2 rounded-full bg-ink" />}
      </div>
      {trailing && !expanded && <div className="relative z-10 ml-2 flex items-center gap-2" style={{ marginRight: 56 }}>{trailing}</div>}
    </div>
  );
}
