import { useEffect, useRef, useState, type ReactNode } from "react";
import { rs } from "../lib/rs";

type Props = {
  open: boolean;
  onClose: () => void;
  label: string;
  /** Pin to the viewport instead of the nearest positioned ancestor. */
  fixed?: boolean;
  header?: ReactNode;
  footer?: ReactNode;
  children: ReactNode;
};

const DISMISS_DISTANCE = 96;
const DISMISS_VELOCITY = 0.7;

/**
 * Modal bottom sheet. Mounts hidden, slides up on the next frame, follows the finger from the
 * grip, and leaves by sliding down. A downward fling or a long drag dismisses; anything shorter
 * springs back. Escape and the scrim dismiss too.
 */
export function Sheet({ open, onClose, label, fixed = false, header, footer, children }: Props) {
  const [mounted, setMounted] = useState(open);
  const [shown, setShown] = useState(false);
  const [drag, setDrag] = useState(0);
  const [held, setHeld] = useState(false);
  const origin = useRef<{ y: number; t: number } | null>(null);

  useEffect(() => {
    if (open) {
      setMounted(true);
      setDrag(0);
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
    const onKey = (e: KeyboardEvent) => e.key === "Escape" && onClose();
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [open, onClose]);

  if (!mounted) return null;

  const down = (e: React.PointerEvent) => {
    origin.current = { y: e.clientY, t: performance.now() };
    setHeld(true);
    (e.currentTarget as HTMLElement).setPointerCapture(e.pointerId);
  };
  const move = (e: React.PointerEvent) => {
    if (!origin.current) return;
    const dy = e.clientY - origin.current.y;
    setDrag(dy > 0 ? dy : dy / 6);
  };
  const up = (e: React.PointerEvent) => {
    if (!origin.current) return;
    const dy = e.clientY - origin.current.y;
    const v = dy / Math.max(1, performance.now() - origin.current.t);
    origin.current = null;
    setHeld(false);
    if (dy > DISMISS_DISTANCE || v > DISMISS_VELOCITY) onClose();
    else setDrag(0);
  };

  const y = shown ? drag : 0;
  const scrim = shown ? Math.max(0.15, 1 - drag / 420) : 0;

  return (
    <div className={`${fixed ? "fixed" : "absolute"} inset-0 z-50 flex items-end`} role="dialog" aria-modal="true" aria-label={label}>
      <button
        type="button"
        aria-label="Close"
        onClick={onClose}
        className="absolute inset-0 bg-black/55"
        style={{ opacity: scrim, transition: held ? "none" : "opacity 260ms cubic-bezier(0.2,0,0,1)" }}
      />
      <div
        className="relative flex max-h-[90%] w-full flex-col bg-sheet"
        style={{
          borderRadius: `${rs(28)} ${rs(28)} 0 0`,
          transform: shown ? `translateY(${y}px)` : "translateY(105%)",
          transition: held ? "none" : "transform 380ms cubic-bezier(0.2,0,0,1)",
          paddingBottom: "max(12px, env(safe-area-inset-bottom))",
        }}
      >
        <div
          className="flex shrink-0 cursor-grab touch-none flex-col items-center dpt-8 active:cursor-grabbing"
          onPointerDown={down}
          onPointerMove={move}
          onPointerUp={up}
          onPointerCancel={up}
        >
          <div className="h-1 w-9 rounded-full bg-muted/55 transition-[width,background-color]" style={{ width: held ? 48 : 36 }} />
          {header && <div className="w-full">{header}</div>}
        </div>
        <div className="noscroll min-h-0 flex-1 overflow-y-auto dpx-10 dpb-8">{children}</div>
        {footer && <div className="shrink-0 dpx-10 dpt-4">{footer}</div>}
      </div>
    </div>
  );
}
