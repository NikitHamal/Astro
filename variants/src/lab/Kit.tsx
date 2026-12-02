import type { ReactNode } from "react";
import { Shell } from "../dasha/Kit";
import { parseHash } from "../lib/nav";

export { Card, Label, Pair, Seg } from "../dasha/Kit";

/** Lab screens share the dasha chrome but go back to the lab's first screen. */
export function LabShell({ title, trail, children }: { title: string; trail?: ReactNode; children: ReactNode }) {
  return (
    <Shell title={title} trail={trail} back={[parseHash().space || "lab", ""]}>
      {children}
    </Shell>
  );
}
