import { X } from "lucide-react";
import { useCallback, useEffect, useRef, useState, type ReactNode } from "react";
import { rs } from "../lib/rs";

type Props = {
  open: boolean;
  onClose: () => void;
  label: string;
  /** Pin to the viewport instead of the nearest positioned ancestor. */
  fixed?: boolean;
  /** Shows the title row with a tonal close button. */
  title?: string;
  header?: ReactNode;
  footer?: ReactNode;
  children: ReactNode;
};

const PEEK = "62%";
const FULL = "calc(100% - 10px)";
const CLOSE_DISTANCE = 110;
const EXPAND_DISTANCE = 44;
const FLING = 0.6;

/**
 * Modal bottom sheet, Material 3 Expressive.
 * Two detents: a peek that hugs its content up to 62%, and a full height reached by pulling the
 * handle up (or tapping it). The corners relax at full height, the handle thickens while held,
 * the sheet enters on a spring with a little overshoot and leaves on a fast ease-in. Dragging the
 * handle or title row follows the finger one to one; flings and long pulls pick the detent.
 */
export function Sheet({ open, onClose, label, fixed = false, title, header, footer, children }: Props) {
  const [mounted, setMounted] = useState(open);
  const [shown, setShown] = useState(false);
  const [full, setFull] = useState(false);
  const [drag, setDrag] = useState(0);
  const [held, setHeld] = useState(false);
  const [scrolled, setScrolled] = useState(false);
  const origin = useRef<{ y: number; t: number; moved: boolean } | null>(null);
  const body = useRef<HTMLDivElement>(null);

  useEffect(() => {
    if (open) {
      setMounted(true);
      setDrag(0);
      setFull(false);
      let raf2 = 0;
      const raf1 = requestAnimationFrame(() => {
        raf2 = requestAnimationFrame(() => setShown(true));
      });
      return () => {
        cancelAnimationFrame(raf1);
        cancelAnimationFrame(raf2);
      };
    }
    setShown(false);
    const t = window.setTimeout(() => setMounted(false), 300);
    return () => window.clearTimeout(t);
  }, [open]);

  useEffect(() => {
    if (!open) return;
    const onKey = (e: KeyboardEvent) => {
      if (e.key !== "Escape") return;
      if (full) setFull(false);
      else onClose();
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [open, onClose, full]);

  const onScroll = useCallback(() => setScrolled((body.current?.scrollTop ?? 0) > 2), []);

  if (!mounted) return null;

  const down = (e: React.PointerEvent) => {
    origin.current = { y: e.clientY, t: performance.now(), moved: false };
    setHeld(true);
    (e.currentTarget as HTMLElement).setPointerCapture(e.pointerId);
  };
  const move = (e: React.PointerEvent) => {
    if (!origin.current) return;
    const dy = e.clientY - origin.current.y;
    if (Math.abs(dy) > 3) origin.current.moved = true;
    // Up is resisted at full height, down always follows.
    setDrag(dy > 0 ? dy : full ? dy / 7 : Math.max(dy, -140) / 3);
  };
  const up = (e: React.PointerEvent) => {
    const o = origin.current;
    if (!o) return;
    const dy = e.clientY - o.y;
    const v = dy / Math.max(1, performance.now() - o.t);
    origin.current = null;
    setHeld(false);
    setDrag(0);
    if (!o.moved) {
      setFull((f) => !f);
      return;
    }
    if (dy < -EXPAND_DISTANCE || v < -FLING) setFull(true);
    else if (full && (dy > CLOSE_DISTANCE || v > FLING)) {
      if (v > FLING * 1.6 || dy > CLOSE_DISTANCE * 2) onClose();
      else setFull(false);
    } else if (!full && (dy > CLOSE_DISTANCE || v > FLING)) onClose();
  };

  const lift = shown ? drag : 0;
  const scrim = shown ? Math.max(0.2, 1 - Math.max(drag, 0) / 460) : 0;
  const radius = full ? rs(18) : rs(30);

  return (
    <div className={`${fixed ? "fixed" : "absolute"} inset-0 z-50 flex items-end`} role="dialog" aria-modal="true" aria-label={label}>
      <button
        type="button"
        aria-label="Close"
        tabIndex={-1}
        onClick={onClose}
        className="absolute inset-0 bg-black/45"
        style={{ opacity: scrim, transition: held ? "none" : "opacity 280ms cubic-bezier(0.2,0,0,1)" }}
      />
      <div
        className="relative flex w-full flex-col overflow-hidden bg-sheet"
        style={{
          maxHeight: full ? FULL : PEEK,
          borderRadius: `${radius} ${radius} 0 0`,
          transform: shown ? `translateY(${lift}px)` : "translateY(104%)",
          transition: held
            ? "none"
            : shown
              ? "transform 480ms cubic-bezier(0.3,1.25,0.5,1), max-height 440ms cubic-bezier(0.3,1.15,0.5,1), border-radius 300ms cubic-bezier(0.2,0,0,1)"
              : "transform 260ms cubic-bezier(0.4,0,1,1)",
          paddingBottom: "max(10px, env(safe-area-inset-bottom))",
        }}
      >
        <div className="shrink-0 cursor-grab touch-none select-none active:cursor-grabbing" onPointerDown={down} onPointerMove={move} onPointerUp={up} onPointerCancel={up}>
          <div className="flex h-6 items-center justify-center">
            <div
              className="rounded-full bg-muted/60"
              style={{
                width: held ? 44 : 32,
                height: held ? 6 : 4,
                transition: "width 180ms cubic-bezier(0.2,0,0,1), height 180ms cubic-bezier(0.2,0,0,1)",
              }}
            />
          </div>
          {title && (
            <div className="flex items-center justify-between dpx-16 dpb-8">
              <span className="text-[16px] font-semibold tracking-[-0.2px]">{title}</span>
              <button
                type="button"
                aria-label="Close"
                onPointerDown={(e) => e.stopPropagation()}
                onClick={onClose}
                className="press flex dsz-32 items-center justify-center bg-item text-ink"
                style={{ borderRadius: rs(12) }}
              >
                <X size={16} strokeWidth={2.2} />
              </button>
            </div>
          )}
          {header && <div className="w-full">{header}</div>}
        </div>
        <div
          ref={body}
          onScroll={onScroll}
          className="sheet-body noscroll min-h-0 flex-1 overflow-y-auto overscroll-contain dpx-10 dpb-8"
          style={{ borderTop: scrolled ? "1px solid var(--line)" : "1px solid transparent", transition: "border-color 160ms" }}
        >
          {children}
        </div>
        {footer && <div className="shrink-0 dpx-10 dpt-6">{footer}</div>}
      </div>
    </div>
  );
}
