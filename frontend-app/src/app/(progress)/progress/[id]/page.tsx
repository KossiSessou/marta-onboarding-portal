"use client";

import { useEffect, useState } from "react";
import { useParams } from "next/navigation";
import { api, CaseProgressResponse, errorMessage } from "@/lib/api";
import { caseStatusMeta, formatInstant, formatLocalDate, ownerLabel } from "@/lib/format";
import BlockerList from "@/components/BlockerList";

/**
 * §10 #5: "Any role can open a case and see, in one screen, exactly which step the intern is on and
 * who is holding it up."
 *
 * Reads /api/cases/{id}/progress, which is gated on CASE_VIEW_PROGRESS and returns no document
 * contents, form contents, or PII (§3.1). Service Desk sees every case; POC sees assigned ones.
 */
export default function CaseProgressPage() {
  const { id } = useParams();
  const [data, setData] = useState<CaseProgressResponse | null>(null);
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    if (!id) return;
    api.get<CaseProgressResponse>(`/api/cases/${id}/progress`)
      .then(setData)
      .catch((e) => setError(errorMessage(e, "Could not load this case")))
      .finally(() => setLoading(false));
  }, [id]);

  if (loading) return <div className="p-6 sm:p-10 text-marta-slate-500">Loading…</div>;

  if (error || !data) {
    return (
      <div className="p-6 sm:p-10">
        <div className="bg-red-50 border border-red-200 text-marta-red text-sm p-4 rounded-xl">
          {error || "Case not found"}
        </div>
      </div>
    );
  }

  const status = caseStatusMeta(data.status);

  return (
    <div className="p-6 sm:p-10 max-w-4xl">
      <header className="mb-6">
        <div className="flex flex-wrap items-center gap-3">
          <h1 className="font-archivo font-extrabold text-2xl">{data.internName}</h1>
          <span className={`text-xs font-bold px-3 py-1 rounded-lg ${status.className}`}>
            {status.label}
          </span>
        </div>
        <div className="text-sm text-marta-slate-500 mt-1">
          {data.caseNumber}
          {data.department && <> · {data.department}</>}
          <> · starts {formatLocalDate(data.internshipStartDate)}</>
          {data.pocName && <> · supervisor {data.pocName}</>}
        </div>
      </header>

      <section className="mb-6">
        <h2 className="font-archivo font-bold text-base mb-3">Readiness</h2>
        <BlockerList readiness={data.readiness} />
      </section>

      <section className="mb-6">
        <h2 className="font-archivo font-bold text-base mb-3">Onboarding date</h2>
        <div className="bg-white border border-marta-slate-200 rounded-2xl px-5 py-4 text-sm">
          {data.onboardingDate ? (
            <>
              {formatLocalDate(data.onboardingDate, { weekday: "long", month: "long", day: "numeric" })}
              {data.onboardingLocation && (
                <span className="text-marta-slate-500"> · {data.onboardingLocation}</span>
              )}
            </>
          ) : (
            <span className="text-marta-slate-400">Not selected yet</span>
          )}
        </div>
      </section>

      <section>
        <h2 className="font-archivo font-bold text-base mb-3">Steps</h2>
        <div className="bg-white border border-marta-slate-200 rounded-2xl overflow-hidden">
          {data.steps.map((s) => (
            <div key={s.id} className={`flex flex-wrap items-center gap-3 px-5 py-3 border-b border-marta-slate-100 last:border-b-0 ${s.overdue ? "bg-red-50/30" : ""}`}>
              <span className={`w-5 h-5 rounded-full flex items-center justify-center text-xs shrink-0 ${
                s.status === "COMPLETED" ? "bg-marta-green text-white" :
                s.waived ? "bg-marta-slate-300 text-white" :
                s.status === "IN_PROGRESS" ? "bg-marta-blue text-white" :
                "border-2 border-marta-slate-300"
              }`} aria-hidden="true">
                {s.status === "COMPLETED" ? "✓" : s.waived ? "–" : ""}
              </span>

              <div className="flex-1 min-w-[12rem]">
                <div className={`text-sm ${s.status === "COMPLETED" ? "text-marta-slate-400" : ""}`}>
                  {s.title}
                </div>
                {s.notes && <div className="text-xs text-marta-slate-500 italic mt-0.5">{s.notes}</div>}
              </div>

              {/* The answer to "who is holding it up". */}
              <span className="text-[11px] font-semibold px-2 py-0.5 rounded bg-marta-slate-100 text-marta-slate-600">
                {ownerLabel(s.ownerRole)}
              </span>

              {s.waived && (
                <span className="text-[11px] font-bold px-2 py-0.5 rounded bg-amber-50 text-marta-yellow">Waived</span>
              )}

              <span className={`text-xs whitespace-nowrap ${s.overdue ? "font-bold text-marta-red" : "text-marta-slate-500"}`}>
                {s.dueDate ? formatInstant(s.dueDate, { month: "short", day: "numeric" }) : "—"}
              </span>

              <span className="text-[11px] font-bold px-2.5 py-0.5 rounded-md bg-slate-50 text-marta-slate-600">
                {s.status.replace("_", " ").toLowerCase()}
              </span>
            </div>
          ))}
          {data.steps.length === 0 && (
            <div className="px-5 py-8 text-center text-sm text-marta-slate-400">No steps recorded</div>
          )}
        </div>
      </section>
    </div>
  );
}
