import { useState } from "react";
import { ProfileSheet } from "../components/ProfileSheet";
import { TopBar } from "../components/TopBar";
import { LabShell } from "./Kit";

/** The profile switcher sheet held open over a quiet page, to judge contrast and shape. */
export function Profiles() {
  const [open, setOpen] = useState(true);
  return (
    <LabShell title="Profile sheet">
      <div className="hair r-lg relative h-[640px] overflow-hidden bg-paper">
        <TopBar onProfile={() => setOpen(true)} />
        <div className="flex flex-col dgap-8 dpx-14 dpt-10">
          <div className="h-28 rounded-[calc(18px*var(--rs))] bg-ink" />
          <div className="dh-60 rounded-[calc(18px*var(--rs))] bg-chip" />
          <div className="dh-60 rounded-[calc(18px*var(--rs))] bg-chip" />
        </div>
        <ProfileSheet open={open} onClose={() => setOpen(false)} />
      </div>
    </LabShell>
  );
}
