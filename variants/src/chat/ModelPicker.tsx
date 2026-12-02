import { useState } from "react";
import { LabShell } from "../lab/Kit";
import { rs } from "../lib/rs";
import { ModelSheet } from "./ModelSheet";
import { ALL_MODELS, DEFAULT_MODEL } from "./data";

/** The selector sheet on its own, open by default so it can be judged in isolation. */
export function ModelPicker() {
  const [open, setOpen] = useState(true);
  const [id, setId] = useState(DEFAULT_MODEL.id);
  const [effort, setEffort] = useState("High");
  const m = ALL_MODELS.find((x) => x.id === id) ?? DEFAULT_MODEL;
  return (
    <LabShell title="Model selector">
      <button type="button" onClick={() => setOpen(true)} className="press hair flex items-center justify-between bg-card dp-13 text-left" style={{ borderRadius: rs(22) }}>
        <span>
          <span className="block text-[10px] text-muted">{m.provider.name}</span>
          <span className="block text-[15px] font-semibold tracking-[-0.3px]">{m.name}</span>
        </span>
        <span className="text-[11px] text-muted">{effort}</span>
      </button>
      <ModelSheet open={open} onClose={() => setOpen(false)} value={id} onPick={setId} effort={effort} onEffort={setEffort} />
    </LabShell>
  );
}
