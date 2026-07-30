"use client";

import { useEffect, useState } from "react";
import { api, CaseResponse, errorMessage } from "@/lib/api";
import { caseStatusMeta, formatLocalDate } from "@/lib/format";
import Link from "next/link";

/**
 * §4 POC: "Card per assigned intern: name, start date, progress bar, blockers, onboarding date,
 * own prep steps."
 *
 * The POC role previously had no route at all beyond Dashboard — and the POC dashboard branch never
 * rendered, so a supervisor logging in saw a single link to a dead page. GET /api/cases scopes POC
 * to assigned cases via cases.poc_user_id, which is only true since that column started being
 * populated; before then this list would have been empty for everyone.
 */
export default function MyInternsPage() {
  const [cases, setCases] = useState<CaseResponse[]>([]);
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    api.get<{ content: CaseResponse[] }>("/api/cases?size=100")
      .then((res) => setCases(res.content))
      .catch((e) => setError(errorMessage(e, "Could not load your interns")))
      .finally(() => setLoading(false));
  }, []);

  if (loading) return <div className="p-6 sm:p-10 text-marta-slate-500">Loading…</div>;

  return (
    <div className="p-6 sm:p-10">
      <h1 className="font-archivo font-extrabold text-2xl mb-1">My Interns</h1>
      <p className="text-sm text-marta-slate-500 mb-6">
        Progress for the interns you supervise. Documents and personal details stay with HR (§3.1).
      </p>

      {error && (
        <div className="bg-red-50 border border-red-200 text-marta-red text-sm p-3 rounded-xl mb-4">{error}</div>
      )}

      {cases.length === 0 ? (
        <div className="bg-white border border-marta-slate-200 rounded-2xl px-6 py-10 text-center text-sm text-marta-slate-400">
          No interns are assigned to you yet.
        </div>
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          {cases.map((c) => {
            const status = caseStatusMeta(c.status);
            const outstanding = c.readiness?.blockers.length ?? 0;
            return (
              <Link key={c.id} href={`/progress/${c.id}`}
                className="bg-white border border-marta-slate-200 rounded-2xl p-5 hover:border-marta-blue transition-colors">
                <div className="flex items-start justify-between gap-3 mb-2">
                  <div className="font-semibold">{c.internName}</div>
                  <span className={`text-[11px] font-bold px-2.5 py-0.5 rounded-md shrink-0 ${status.className}`}>
                    {status.label}
                  </span>
                </div>
                <div className="text-xs text-marta-slate-500 mb-3">
                  Starts {formatLocalDate(c.internshipStartDate)}
                  {c.department && <> · {c.department}</>}
                </div>
                <div className="h-2 bg-marta-slate-100 rounded-full mb-2">
                  <div className="h-full bg-marta-orange rounded-full"
                       style={{ width: `${c.readiness?.percentComplete ?? 0}%` }} />
                </div>
                {/* A named count, not just a bar — §10 #6. */}
                <div className="text-xs text-marta-slate-600">
                  {c.readiness?.ready
                    ? "Ready for orientation"
                    : `${outstanding} item${outstanding === 1 ? "" : "s"} outstanding`}
                </div>
              </Link>
            );
          })}
        </div>
      )}
    </div>
  );
}
