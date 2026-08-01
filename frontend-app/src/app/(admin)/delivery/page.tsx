"use client";

import { useEffect, useState } from "react";
import { api, DeliveryLogResponse, NotificationStatus, PageResponse, errorMessage } from "@/lib/api";
import { formatInstant } from "@/lib/format";

/**
 * §4 Admin: "notification delivery log."
 *
 * Defaults to FAILED, because that is the only reason to open this screen. A failed notification was
 * previously invisible to everyone — swallowed with a log line — so nobody could tell an activation
 * email had never arrived.
 */

const FILTERS: { key: NotificationStatus | "ALL"; label: string }[] = [
  { key: "FAILED", label: "Failed" },
  { key: "PENDING", label: "Queued" },
  { key: "SENT", label: "Sent" },
  { key: "ALL", label: "All" },
];

const STATUS_STYLE: Record<NotificationStatus, string> = {
  FAILED: "bg-red-50 text-marta-red",
  PENDING: "bg-amber-50 text-marta-yellow",
  SENT: "bg-green-50 text-marta-green",
  SUPPRESSED: "bg-slate-50 text-marta-slate-500",
};

export default function DeliveryLogPage() {
  const [rows, setRows] = useState<DeliveryLogResponse[]>([]);
  const [filter, setFilter] = useState<NotificationStatus | "ALL">("FAILED");
  const [loadedFilter, setLoadedFilter] = useState<string | null>(null);
  const [error, setError] = useState("");

  useEffect(() => {
    let cancelled = false;
    (async () => {
      try {
        const query = filter === "ALL" ? "" : `?status=${filter}`;
        const res = await api.get<PageResponse<DeliveryLogResponse>>(
          `/api/notifications/delivery-log${query}`
        );
        if (!cancelled) setRows(res.content);
      } catch (e) {
        if (!cancelled) setError(errorMessage(e, "Could not load the delivery log"));
      } finally {
        if (!cancelled) setLoadedFilter(filter);
      }
    })();
    return () => { cancelled = true; };
  }, [filter]);

  const cols = "grid-cols-[1.4fr_1fr_110px_80px_150px]";

  return (
    <div className="p-6 sm:p-10">
      <header className="mb-5">
        <h1 className="font-archivo font-extrabold text-2xl">Delivery Log</h1>
        <p className="text-sm text-marta-slate-500 mt-0.5">
          Outgoing notifications and what happened to them. Failed messages have exhausted their
          retries and will not be resent automatically.
        </p>
      </header>

      <div className="flex flex-wrap gap-2 mb-4">
        {FILTERS.map((f) => (
          <button
            key={f.key}
            onClick={() => setFilter(f.key)}
            aria-pressed={filter === f.key}
            className={`text-xs font-bold px-3 py-1.5 rounded-lg border cursor-pointer ${
              filter === f.key
                ? "bg-marta-blue text-white border-marta-blue"
                : "bg-white text-marta-slate-600 border-marta-slate-200 hover:border-marta-blue"
            }`}
          >
            {f.label}
          </button>
        ))}
      </div>

      {error && (
        <div className="bg-red-50 border border-red-200 text-marta-red text-sm p-3 rounded-xl mb-4">{error}</div>
      )}

      {loadedFilter !== filter ? (
        <div className="text-marta-slate-500">Loading…</div>
      ) : rows.length === 0 ? (
        <div className="bg-white border border-marta-slate-200 rounded-2xl px-6 py-10 text-center text-sm text-marta-slate-400">
          {filter === "FAILED"
            ? "No failed deliveries. Everything queued has gone out."
            : "Nothing to show for this filter."}
        </div>
      ) : (
        <div className="bg-white border border-marta-slate-200 rounded-2xl overflow-x-auto">
          <div className={`grid ${cols} gap-3 px-5 py-3 min-w-[48rem] bg-marta-slate-50 border-b border-marta-slate-200 text-[11px] font-bold tracking-wide uppercase text-marta-slate-400`}>
            <div>Recipient</div>
            <div>Notification</div>
            <div>Status</div>
            <div>Tries</div>
            <div>When</div>
          </div>

          <ul>
            {rows.map((r) => (
              <li key={r.id}
                className={`grid ${cols} gap-3 px-5 py-3 min-w-[48rem] border-b border-marta-slate-100 last:border-b-0 items-start text-sm`}>
                <div className="min-w-0">
                  <div className="font-semibold truncate">{r.recipientName ?? r.recipientEmail}</div>
                  <div className="text-[11px] text-marta-slate-400 truncate">{r.recipientEmail}</div>
                </div>
                <div className="min-w-0">
                  <div className="truncate">{r.title}</div>
                  <div className="text-[11px] text-marta-slate-400 font-mono truncate">
                    {r.category} · {r.channel}
                  </div>
                </div>
                <div>
                  <span className={`text-[11px] font-bold px-2.5 py-0.5 rounded-md ${STATUS_STYLE[r.status]}`}>
                    {r.status.toLowerCase()}
                  </span>
                </div>
                <div className="text-xs text-marta-slate-600">{r.attemptCount}</div>
                <div className="text-xs text-marta-slate-500">
                  {formatInstant(r.sentAt ?? r.createdAt, { month: "short", day: "numeric", hour: "numeric", minute: "2-digit" })}
                </div>
                {/* The error is the whole reason to look — full width, not truncated. */}
                {r.lastError && (
                  <p className="col-span-full text-[11px] text-marta-red font-mono bg-red-50 rounded px-2 py-1 mt-1 break-all">
                    {r.lastError}
                  </p>
                )}
              </li>
            ))}
          </ul>
        </div>
      )}
    </div>
  );
}
