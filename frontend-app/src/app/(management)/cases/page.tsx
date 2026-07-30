"use client";

import { useEffect, useState } from "react";
import { api, CaseResponse } from "@/lib/api";
import { useAuth } from "@/lib/auth-context";
import { caseStatusMeta, formatLocalDate } from "@/lib/format";
import NewCaseDialog from "./NewCaseDialog";
import Link from "next/link";

export default function CasesPage() {
  const { can } = useAuth();
  const [cases, setCases] = useState<CaseResponse[]>([]);
  const [loading, setLoading] = useState(true);
  const [showNew, setShowNew] = useState(false);

  useEffect(() => {
    api.get<{ content: CaseResponse[] }>("/api/cases?size=100")
      .then((res) => setCases(res.content))
      .catch(console.error)
      .finally(() => setLoading(false));
  }, []);

  if (loading) return <div className="p-6 sm:p-10 text-marta-slate-500">Loading cases...</div>;

  return (
    <div className="p-6 sm:p-10">
      <div className="flex items-center justify-between mb-5">
        <div>
          <h1 className="font-archivo font-extrabold text-2xl">Cases</h1>
          <div className="text-sm text-marta-slate-500 mt-0.5">{cases.length} active onboarding cases</div>
        </div>
        {can("CASE_CREATE") && (
          <button
            onClick={() => setShowNew(true)}
            className="bg-marta-blue hover:bg-marta-blue-dark text-white font-bold text-sm px-5 py-2.5 rounded-lg transition-colors cursor-pointer"
          >
            + Record acceptance
          </button>
        )}
      </div>

      <div className="bg-white border border-marta-slate-200 rounded-2xl overflow-x-auto">
        {/* §4 HR case table: Intern / Department / Start Date / Phase / Docs / Steps */}
        <div className="grid grid-cols-[120px_1.3fr_1fr_110px_130px_90px_90px] gap-3 px-6 py-3 min-w-[52rem] bg-marta-slate-50 border-b border-marta-slate-200 text-[11px] font-bold tracking-wide uppercase text-marta-slate-400">
          <div>Case #</div>
          <div>Intern</div>
          <div>Department</div>
          <div>Start Date</div>
          <div>Phase</div>
          <div>Docs</div>
          <div>Steps</div>
        </div>
        {cases.map((c) => {
          const initials = c.internName.split(" ").map((n) => n[0]).join("").toUpperCase();
          const status = caseStatusMeta(c.status);
          return (
            <Link
              key={c.id}
              href={`/cases/${c.id}`}
              className="grid grid-cols-[120px_1.3fr_1fr_110px_130px_90px_90px] gap-3 px-6 py-4 min-w-[52rem] border-b border-marta-slate-100 items-center text-sm hover:bg-marta-slate-50 transition-colors"
            >
              <div className="font-archivo font-bold text-marta-blue">{c.caseNumber}</div>
              <div className="flex items-center gap-2.5">
                <div className="w-8 h-8 rounded-full bg-marta-slate-100 text-marta-blue flex items-center justify-center text-xs font-bold shrink-0">{initials}</div>
                <div className="font-semibold text-marta-slate-900 truncate">{c.internName}</div>
              </div>
              <div className="text-marta-slate-600 truncate">{c.department || "—"}</div>
              {/* Date-only value: formatLocalDate avoids the UTC off-by-one day. */}
              <div className="text-marta-slate-600">{formatLocalDate(c.internshipStartDate)}</div>
              <div>
                <span className={`text-[11px] font-bold px-2.5 py-1 rounded-md ${status.className}`}>
                  {status.label}
                </span>
              </div>
              <div className="text-xs text-marta-slate-600">{c.approvedDocuments}/{c.totalDocuments}</div>
              <div className="text-xs text-marta-slate-600">{c.completedTasks}/{c.totalTasks}</div>
            </Link>
          );
        })}
        {cases.length === 0 && (
          <div className="px-6 py-10 text-center text-sm text-marta-slate-400">
            No active cases. Record an offer acceptance to start one.
          </div>
        )}
      </div>

      {showNew && (
        <NewCaseDialog
          onClose={() => setShowNew(false)}
          onCreated={(created) => {
            setCases((prev) => [created, ...prev]);
            setShowNew(false);
          }}
        />
      )}
    </div>
  );
}
