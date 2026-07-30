"use client";

import { Blocker, Readiness } from "@/lib/api";
import { formatLocalDate, ownerLabel } from "@/lib/format";

/**
 * §10 #6: "When a case is not ready, the UI names the specific blockers rather than showing a
 * percentage."
 *
 * This replaces three separate hand-rolled percentages — on the intern hero, the case detail ring,
 * and the case table — each counting something different, and none of them saying what was
 * actually outstanding or who owed it.
 */

const KIND_LABEL: Record<Blocker["kind"], string> = {
  SETUP_STEP: "Step",
  DOCUMENT: "Document",
  FORM: "Form",
  SIGNATURE: "Signature",
  VIDEO: "Video",
  ONBOARDING_DATE: "Date",
};

export default function BlockerList({
  readiness,
  /** Hide the owner chip on the intern's own screen, where every blocker is theirs. */
  showOwner = true,
  readyMessage = "Ready for orientation",
}: {
  readiness: Readiness | undefined;
  showOwner?: boolean;
  readyMessage?: string;
}) {
  if (!readiness) return null;

  if (readiness.ready) {
    return (
      <div className="bg-green-50 border border-green-200 rounded-2xl px-5 py-4 flex items-center gap-3">
        <span className="w-6 h-6 rounded-full bg-marta-green text-white flex items-center justify-center text-xs shrink-0"
              aria-hidden="true">✓</span>
        <div className="text-sm font-semibold text-marta-green">{readyMessage}</div>
      </div>
    );
  }

  const overdueCount = readiness.blockers.filter((b) => b.overdue).length;

  return (
    <div className="bg-white border border-marta-slate-200 rounded-2xl overflow-hidden">
      <div className="px-5 py-3 bg-marta-slate-50 border-b border-marta-slate-200 flex flex-wrap items-baseline justify-between gap-2">
        <div className="text-sm font-semibold">
          {readiness.blockers.length} item{readiness.blockers.length === 1 ? "" : "s"} outstanding
        </div>
        {overdueCount > 0 && (
          <div className="text-xs font-bold text-marta-red">{overdueCount} overdue</div>
        )}
      </div>

      <ul>
        {readiness.blockers.map((b) => (
          <li key={b.code} className={`flex flex-wrap items-center gap-3 px-5 py-3 border-b border-marta-slate-100 last:border-b-0 ${b.overdue ? "bg-red-50/30" : ""}`}>
            {/* Status carries text, not just colour — §7's accessibility floor. */}
            <span className="text-[10px] font-bold uppercase tracking-wide px-1.5 py-0.5 rounded bg-marta-slate-100 text-marta-slate-500 shrink-0">
              {KIND_LABEL[b.kind]}
            </span>

            <span className="flex-1 min-w-[12rem] text-sm">{b.label}</span>

            {showOwner && (
              <span className="text-[11px] font-semibold px-2 py-0.5 rounded bg-marta-slate-100 text-marta-slate-600">
                {ownerLabel(b.owner)}
              </span>
            )}

            {b.dueDate && (
              <span className={`text-xs whitespace-nowrap ${b.overdue ? "font-bold text-marta-red" : "text-marta-slate-500"}`}>
                {b.overdue ? "Overdue " : "Due "}{formatLocalDate(b.dueDate, { month: "short", day: "numeric" })}
              </span>
            )}
          </li>
        ))}
      </ul>
    </div>
  );
}
