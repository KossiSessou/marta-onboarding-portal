"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { api, CaseResponse, errorMessage } from "@/lib/api";
import { caseStatusMeta, formatLocalDate } from "@/lib/format";

/**
 * Case list for roles holding the wide progress grant (§3.1).
 *
 * §3.1 argues this explicitly: "Service Desk cannot answer 'is this intern ready?' if they can only
 * see cases they happen to hold a task on." They could reach /progress/{id} — but only by clicking a
 * row in their own queue, so any case without a Service Desk step was invisible. The wide grant was
 * argued for and never delivered.
 *
 * Rows link to the progress view, not the case detail: no documents, no PII.
 */
export default function ProgressCaseListPage() {
  const [cases, setCases] = useState<CaseResponse[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    let cancelled = false;
    (async () => {
      try {
        const res = await api.get<{ content: CaseResponse[] }>("/api/cases?size=100");
        if (!cancelled) setCases(res.content);
      } catch (e) {
        if (!cancelled) setError(errorMessage(e, "Could not load cases"));
      } finally {
        if (!cancelled) setLoading(false);
      }
    })();
    return () => { cancelled = true; };
  }, []);

  if (loading) return <div className="p-6 sm:p-10 text-marta-slate-500">Loading cases…</div>;

  return (
    <div className="p-6 sm:p-10">
      <header className="mb-6">
        <h1 className="font-archivo font-extrabold text-2xl">Cases</h1>
        <p className="text-sm text-marta-slate-500 mt-0.5">
          Where every intern is in the process. Documents and personal details stay with HR.
        </p>
      </header>

      {error && (
        <div className="bg-red-50 border border-red-200 text-marta-red text-sm p-3 rounded-xl mb-4">{error}</div>
      )}

      {cases.length === 0 ? (
        <div className="bg-white border border-marta-slate-200 rounded-2xl px-6 py-10 text-center text-sm text-marta-slate-400">
          No active cases.
        </div>
      ) : (
        <div className="bg-white border border-marta-slate-200 rounded-2xl overflow-x-auto">
          <div className="grid grid-cols-[120px_1.3fr_1fr_110px_130px_110px] gap-3 px-6 py-3 min-w-[46rem] bg-marta-slate-50 border-b border-marta-slate-200 text-[11px] font-bold tracking-wide uppercase text-marta-slate-400">
            <div>Case #</div>
            <div>Intern</div>
            <div>Department</div>
            <div>Start Date</div>
            <div>Phase</div>
            <div>Readiness</div>
          </div>

          {cases.map((c) => {
            const status = caseStatusMeta(c.status);
            const outstanding = c.readiness?.blockers.length ?? 0;
            return (
              <Link
                key={c.id}
                href={`/progress/${c.id}`}
                className="grid grid-cols-[120px_1.3fr_1fr_110px_130px_110px] gap-3 px-6 py-4 min-w-[46rem] border-b border-marta-slate-100 items-center text-sm hover:bg-marta-slate-50 transition-colors"
              >
                <div className="font-archivo font-bold text-marta-blue">{c.caseNumber}</div>
                <div className="font-semibold text-marta-slate-900 truncate">{c.internName}</div>
                <div className="text-marta-slate-600 truncate">{c.department || "—"}</div>
                <div className="text-marta-slate-600">{formatLocalDate(c.internshipStartDate)}</div>
                <div>
                  <span className={`text-[11px] font-bold px-2.5 py-1 rounded-md ${status.className}`}>
                    {status.label}
                  </span>
                </div>
                {/* Named, not a percentage (P2). */}
                <div className={`text-xs font-semibold ${c.readiness?.ready ? "text-marta-green" : "text-marta-slate-600"}`}>
                  {c.readiness?.ready ? "Ready" : `${outstanding} left`}
                </div>
              </Link>
            );
          })}
        </div>
      )}
    </div>
  );
}
