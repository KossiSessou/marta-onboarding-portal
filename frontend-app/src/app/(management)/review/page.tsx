"use client";

import { useEffect, useMemo, useState } from "react";
import Link from "next/link";
import { api, DocumentResponse, errorMessage } from "@/lib/api";
import { formatInstant } from "@/lib/format";
import DocumentRow from "@/components/DocumentRow";

/**
 * §4 HR: "document review queue."
 *
 * GET /api/documents/awaiting-review existed with no consumer, so HR had to hunt case by case to
 * find work. This is the difference between searching and working a queue.
 *
 * Grouped by intern, oldest first — a document that has been waiting four days matters more than
 * one uploaded this morning, and grouping keeps a single intern's three documents together so they
 * get one decision session rather than three.
 */
export default function ReviewQueuePage() {
  const [docs, setDocs] = useState<DocumentResponse[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    let cancelled = false;
    (async () => {
      try {
        const data = await api.get<DocumentResponse[]>("/api/documents/awaiting-review");
        if (!cancelled) setDocs(data);
      } catch (e) {
        if (!cancelled) setError(errorMessage(e, "Could not load the review queue"));
      } finally {
        if (!cancelled) setLoading(false);
      }
    })();
    return () => { cancelled = true; };
  }, []);

  const groups = useMemo(() => {
    const byIntern = new Map<string, DocumentResponse[]>();
    for (const d of docs) {
      const key = d.internName ?? "Unknown";
      if (!byIntern.has(key)) byIntern.set(key, []);
      byIntern.get(key)!.push(d);
    }
    // Oldest submission first, so nothing sits at the bottom indefinitely.
    return [...byIntern.entries()].sort(([, a], [, b]) =>
      (a[0]?.createdAt ?? "").localeCompare(b[0]?.createdAt ?? ""));
  }, [docs]);

  /** A reviewed document leaves the queue — it is no longer awaiting a decision. */
  function onReviewed(updated: DocumentResponse) {
    setDocs((prev) =>
      updated.status === "UNDER_REVIEW"
        ? prev.map((d) => (d.id === updated.id ? updated : d))
        : prev.filter((d) => d.id !== updated.id));
  }

  if (loading) return <div className="p-6 sm:p-10 text-marta-slate-500">Loading review queue…</div>;

  return (
    <div className="p-6 sm:p-10">
      <header className="mb-6">
        <h1 className="font-archivo font-extrabold text-2xl">Review Queue</h1>
        <p className="text-sm text-marta-slate-500 mt-0.5">
          {docs.length === 0
            ? "Nothing waiting on you."
            : `${docs.length} document${docs.length === 1 ? "" : "s"} awaiting a decision, oldest first.`}
        </p>
      </header>

      {error && (
        <div className="bg-red-50 border border-red-200 text-marta-red text-sm p-3 rounded-xl mb-4 flex items-start justify-between gap-3">
          <span>{error}</span>
          <button onClick={() => setError("")} aria-label="Dismiss" className="font-bold">×</button>
        </div>
      )}

      {groups.length === 0 ? (
        /* An empty queue is good news, and should read that way (P6). */
        <div className="bg-white border border-marta-slate-200 rounded-2xl px-6 py-12 text-center">
          <p className="text-sm font-semibold text-marta-slate-700">The queue is clear.</p>
          <p className="text-sm text-marta-slate-500 mt-1">
            New uploads will appear here as interns submit them.
          </p>
        </div>
      ) : (
        <div className="space-y-5">
          {groups.map(([internName, items]) => (
            <section key={internName} className="bg-white border border-marta-slate-200 rounded-2xl overflow-hidden">
              <header className="flex flex-wrap items-center justify-between gap-3 px-5 py-3 bg-marta-slate-50 border-b border-marta-slate-200">
                <h2 className="font-semibold text-sm">{internName}</h2>
                <div className="flex items-center gap-3 text-[11px] text-marta-slate-500">
                  <span>Submitted {formatInstant(items[0]?.createdAt)}</span>
                  {items[0]?.caseId && (
                    <Link href={`/cases/${items[0].caseId}`} className="font-bold text-marta-blue hover:underline">
                      Open case
                    </Link>
                  )}
                </div>
              </header>

              {items.map((d) => (
                <DocumentRow
                  key={d.id}
                  doc={d}
                  canUpload={false}
                  canReview
                  onChanged={onReviewed}
                  onError={setError}
                />
              ))}
            </section>
          ))}
        </div>
      )}
    </div>
  );
}
