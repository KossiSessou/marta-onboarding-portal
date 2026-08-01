"use client";

import { Suspense, useEffect, useMemo, useState } from "react";
import { useSearchParams } from "next/navigation";
import { api, CaseResponse, errorMessage } from "@/lib/api";
import { useAuth } from "@/lib/auth-context";
import { caseStatusMeta, formatLocalDate } from "@/lib/format";
import NewCaseDialog from "./NewCaseDialog";
import Link from "next/link";

/** Server-side scope. ACTIVE is the default because it is what HR works on daily. */
const SCOPES = [
  { key: "ACTIVE", label: "Active" },
  { key: "COMPLETE", label: "Completed" },
  { key: "WITHDRAWN", label: "Withdrawn" },
  { key: "ALL", label: "All" },
] as const;

/** Client-side lenses over the fetched scope, reachable from the dashboard counters. */
type Lens = "none" | "overdue" | "ready";

/**
 * useSearchParams needs a Suspense boundary — see
 * node_modules/next/dist/docs/01-app/03-api-reference/04-functions/use-search-params.md.
 */
export default function CasesPage() {
  return (
    <Suspense fallback={<div className="p-6 sm:p-10 text-marta-slate-500">Loading cases…</div>}>
      <CasesView />
    </Suspense>
  );
}

function CasesView() {
  const { can } = useAuth();
  const params = useSearchParams();

  const [cases, setCases] = useState<CaseResponse[]>([]);
  const [loadedScope, setLoadedScope] = useState<string | null>(null);
  const [error, setError] = useState("");
  const [scope, setScope] = useState<string>("ACTIVE");
  // Opened directly by the dashboard's primary action.
  const [showNew, setShowNew] = useState(params.get("new") === "1");

  const lens: Lens = (params.get("filter") as Lens) ?? "none";

  useEffect(() => {
    let cancelled = false;
    (async () => {
      try {
        const res = await api.get<{ content: CaseResponse[] }>(`/api/cases?size=100&status=${scope}`);
        if (!cancelled) setCases(res.content);
      } catch (e) {
        if (!cancelled) setError(errorMessage(e, "Could not load cases"));
      } finally {
        if (!cancelled) setLoadedScope(scope);
      }
    })();
    return () => { cancelled = true; };
  }, [scope]);

  const visible = useMemo(() => {
    if (lens === "overdue") {
      return cases.filter((c) => c.readiness?.blockers.some((b) => b.overdue));
    }
    if (lens === "ready") {
      return cases.filter((c) => c.readiness?.ready);
    }
    return cases;
  }, [cases, lens]);

  const cols = "grid-cols-[120px_1.3fr_1fr_110px_130px_90px_110px]";

  return (
    <div className="p-6 sm:p-10">
      <div className="flex flex-wrap items-start justify-between gap-3 mb-5">
        <div>
          <h1 className="font-archivo font-extrabold text-2xl">Cases</h1>
          <p className="text-sm text-marta-slate-500 mt-0.5">
            {visible.length} case{visible.length === 1 ? "" : "s"}
            {lens === "overdue" && " with overdue items"}
            {lens === "ready" && " ready for orientation"}
          </p>
        </div>
        {can("CASE_CREATE") && (
          <button
            onClick={() => setShowNew(true)}
            className="bg-marta-orange hover:bg-marta-orange-dark text-white font-bold text-sm px-5 py-2.5 rounded-lg cursor-pointer"
          >
            Record acceptance
          </button>
        )}
      </div>

      {/* Scope tabs. Completed and withdrawn cases were previously unreachable entirely. */}
      <div className="flex flex-wrap gap-2 mb-4">
        {SCOPES.map((s) => (
          <button
            key={s.key}
            onClick={() => setScope(s.key)}
            aria-pressed={scope === s.key}
            className={`text-xs font-bold px-3 py-1.5 rounded-lg border cursor-pointer ${
              scope === s.key
                ? "bg-marta-blue text-white border-marta-blue"
                : "bg-white text-marta-slate-600 border-marta-slate-200 hover:border-marta-blue"
            }`}
          >
            {s.label}
          </button>
        ))}
        {lens !== "none" && (
          <Link href="/cases"
            className="text-xs font-semibold px-3 py-1.5 rounded-lg text-marta-blue hover:underline self-center">
            Clear filter
          </Link>
        )}
      </div>

      {error && (
        <div className="bg-red-50 border border-red-200 text-marta-red text-sm p-3 rounded-xl mb-4 flex items-start justify-between gap-3">
          <span>{error}</span>
          <button onClick={() => setError("")} aria-label="Dismiss" className="font-bold">×</button>
        </div>
      )}

      {loadedScope !== scope ? (
        <div className="text-marta-slate-500">Loading cases…</div>
      ) : (
        <div className="bg-white border border-marta-slate-200 rounded-2xl overflow-x-auto">
          <div className={`grid ${cols} gap-3 px-6 py-3 min-w-[52rem] bg-marta-slate-50 border-b border-marta-slate-200 text-[11px] font-bold tracking-wide uppercase text-marta-slate-400`}>
            <div>Case #</div>
            <div>Intern</div>
            <div>Department</div>
            <div>Start Date</div>
            <div>Phase</div>
            <div>Docs</div>
            <div>Readiness</div>
          </div>

          {visible.map((c) => {
            const initials = c.internName.split(" ").map((n) => n[0]).join("").toUpperCase();
            const status = caseStatusMeta(c.status);
            const outstanding = c.readiness?.blockers.length ?? 0;
            const overdue = c.readiness?.blockers.some((b) => b.overdue) ?? false;
            return (
              <Link
                key={c.id}
                href={`/cases/${c.id}`}
                className={`grid ${cols} gap-3 px-6 py-4 min-w-[52rem] border-b border-marta-slate-100 items-center text-sm hover:bg-marta-slate-50 transition-colors`}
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
                {/* Named, and flagged when something is late (P2, P3). */}
                <div className={`text-xs font-semibold ${
                  c.readiness?.ready ? "text-marta-green" : overdue ? "text-marta-red" : "text-marta-slate-600"
                }`}>
                  {c.readiness?.ready ? "Ready" : `${outstanding} left${overdue ? " · late" : ""}`}
                </div>
              </Link>
            );
          })}

          {visible.length === 0 && (
            <div className="px-6 py-10 text-center text-sm text-marta-slate-400">
              {lens !== "none"
                ? "Nothing matches this filter."
                : scope === "ACTIVE"
                  ? "No active cases. Record an offer acceptance to start one."
                  : "No cases in this category."}
            </div>
          )}
        </div>
      )}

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
