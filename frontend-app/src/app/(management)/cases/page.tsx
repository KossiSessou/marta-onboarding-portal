"use client";

import { useEffect, useState } from "react";
import { api, CaseResponse } from "@/lib/api";
import { useAuth } from "@/lib/auth-context";
import Link from "next/link";

export default function CasesPage() {
  const { can } = useAuth();
  const [cases, setCases] = useState<CaseResponse[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    api.get<{ content: CaseResponse[] }>("/api/cases?size=100")
      .then((res) => setCases(res.content))
      .catch(console.error)
      .finally(() => setLoading(false));
  }, []);

  if (loading) return <div className="p-10 text-marta-slate-500">Loading cases...</div>;

  const phaseColors: Record<string, string> = {
    Documents: "bg-blue-50 text-marta-blue",
    "Tech Prep": "bg-amber-50 text-marta-yellow",
    Orientation: "bg-purple-50 text-marta-purple",
    Complete: "bg-green-50 text-marta-green",
  };

  return (
    <div className="p-10">
      <div className="flex items-center justify-between mb-5">
        <div>
          <div className="font-archivo font-extrabold text-2xl">Cases</div>
          <div className="text-sm text-marta-slate-500 mt-0.5">{cases.length} active onboarding cases</div>
        </div>
        {can("CASE_CREATE") && (
          <button className="bg-marta-blue hover:bg-marta-blue-dark text-white font-bold text-sm px-5 py-2.5 rounded-lg transition-colors">
            + New case
          </button>
        )}
      </div>

      <div className="bg-white border border-marta-slate-200 rounded-2xl overflow-hidden">
        <div className="grid grid-cols-[130px_1.4fr_1fr_110px_150px_130px] gap-3 px-6 py-3 bg-marta-slate-50 border-b border-marta-slate-200 text-[11px] font-bold tracking-wide uppercase text-marta-slate-400">
          <div>Case #</div>
          <div>Intern</div>
          <div>Cohort</div>
          <div>Status</div>
          <div>Priority</div>
          <div>Progress</div>
        </div>
        {cases.map((c) => {
          const initials = c.internName.split(" ").map((n) => n[0]).join("").toUpperCase();
          const progress = c.totalTasks > 0 ? Math.round((c.completedTasks / c.totalTasks) * 100) : 0;
          return (
            <Link
              key={c.id}
              href={`/cases/${c.id}`}
              className="grid grid-cols-[130px_1.4fr_1fr_110px_150px_130px] gap-3 px-6 py-4 border-b border-marta-slate-100 items-center text-sm hover:bg-marta-slate-50 transition-colors"
            >
              <div className="font-archivo font-bold text-marta-blue">{c.caseNumber}</div>
              <div className="flex items-center gap-2.5">
                <div className="w-8 h-8 rounded-full bg-marta-slate-100 text-marta-blue flex items-center justify-center text-xs font-bold">{initials}</div>
                <div className="font-semibold text-marta-slate-900">{c.internName}</div>
              </div>
              <div className="text-marta-slate-600">{c.cohortName}</div>
              <div>
                <span className={`text-[11px] font-bold px-2.5 py-1 rounded-md ${phaseColors[c.status] || "bg-slate-50 text-marta-slate-500"}`}>
                  {c.status}
                </span>
              </div>
              <div>
                <span className={`text-xs font-semibold ${c.priority === "HIGH" || c.priority === "URGENT" ? "text-marta-red" : "text-marta-slate-600"}`}>
                  {c.priority}
                </span>
              </div>
              <div>
                <div className="text-xs font-semibold text-marta-slate-600">{progress}%</div>
                <div className="h-1.5 bg-marta-slate-100 rounded-full mt-1">
                  <div className="h-full bg-marta-blue rounded-full" style={{ width: `${progress}%` }} />
                </div>
              </div>
            </Link>
          );
        })}
        {cases.length === 0 && (
          <div className="px-6 py-10 text-center text-sm text-marta-slate-400">No cases found</div>
        )}
      </div>
    </div>
  );
}
