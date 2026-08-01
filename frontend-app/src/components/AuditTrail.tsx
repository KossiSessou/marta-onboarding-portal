"use client";

import { useEffect, useState } from "react";
import { api, AuditLogResponse, PageResponse, errorMessage } from "@/lib/api";
import { formatInstant } from "@/lib/format";

/**
 * The append-only trail (BR-11), rendered.
 *
 * GET /api/audit existed with no consumer, so every audit row written since V13 was invisible.
 * §3 grants "View audit log" to HR and ADMIN.
 *
 * Scoped to a case when `caseId` is given, which is the question people actually ask — "what
 * happened to this intern's case?" — rather than the global firehose.
 */
export default function AuditTrail({ caseId }: { caseId?: string }) {
  const [entries, setEntries] = useState<AuditLogResponse[]>([]);
  const [loaded, setLoaded] = useState(false);
  const [error, setError] = useState("");

  useEffect(() => {
    let cancelled = false;
    (async () => {
      try {
        const query = caseId ? `?caseId=${caseId}&size=100` : "?size=100";
        const res = await api.get<PageResponse<AuditLogResponse>>(`/api/audit${query}`);
        if (!cancelled) setEntries(res.content);
      } catch (e) {
        if (!cancelled) setError(errorMessage(e, "Could not load the audit trail"));
      } finally {
        if (!cancelled) setLoaded(true);
      }
    })();
    return () => { cancelled = true; };
  }, [caseId]);

  if (!loaded) return <div className="text-sm text-marta-slate-500">Loading history…</div>;

  if (error) {
    return <div className="bg-red-50 border border-red-200 text-marta-red text-sm p-3 rounded-xl">{error}</div>;
  }

  if (entries.length === 0) {
    return (
      <div className="bg-white border border-marta-slate-200 rounded-2xl px-6 py-10 text-center text-sm text-marta-slate-400">
        Nothing recorded yet.
      </div>
    );
  }

  return (
    <div className="bg-white border border-marta-slate-200 rounded-2xl overflow-x-auto">
      <div className="grid grid-cols-[150px_1fr_140px] gap-3 px-5 py-3 min-w-[40rem] bg-marta-slate-50 border-b border-marta-slate-200 text-[11px] font-bold tracking-wide uppercase text-marta-slate-400">
        <div>When</div>
        <div>What happened</div>
        <div>Who</div>
      </div>

      <ul>
        {entries.map((e) => (
          <li key={e.id}
            className="grid grid-cols-[150px_1fr_140px] gap-3 px-5 py-3 min-w-[40rem] border-b border-marta-slate-100 last:border-b-0 items-start text-sm">
            <time className="text-xs text-marta-slate-500">
              {formatInstant(e.occurredAt, { month: "short", day: "numeric", hour: "numeric", minute: "2-digit" })}
            </time>
            <div>
              <div>{e.summary}</div>
              {/* The action code is the stable identifier; the summary is prose. */}
              <div className="text-[11px] text-marta-slate-400 mt-0.5 font-mono">{e.action}</div>
            </div>
            <div className="text-xs text-marta-slate-600">
              {/* A null actor means a scheduled job, not an unknown person. */}
              {e.actorEmail ? (
                <>
                  <span className="block truncate">{e.actorEmail}</span>
                  {e.actorRole && (
                    <span className="text-[11px] text-marta-slate-400">{e.actorRole.replace("_", " ")}</span>
                  )}
                </>
              ) : (
                <span className="italic text-marta-slate-400">system</span>
              )}
            </div>
          </li>
        ))}
      </ul>
    </div>
  );
}
