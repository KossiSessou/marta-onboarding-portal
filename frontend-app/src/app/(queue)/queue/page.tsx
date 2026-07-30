"use client";

import { useEffect, useMemo, useState } from "react";
import { api, TaskResponse, errorMessage } from "@/lib/api";
import { useAuth } from "@/lib/auth-context";
import { formatInstant, ownerLabel } from "@/lib/format";
import Link from "next/link";

/**
 * §4 Service Desk: "One flat queue: Intern, Step, Due Date, Status. Inline status change, notes
 * field, bulk mark-complete. Grouped by intern, overdue pinned to top."
 *
 * What this replaces:
 *  - The endpoint returned every task in the system, so the queue held HR's badge steps and the
 *    interns' document chores too. It is scoped by owner_role server-side now.
 *  - A `notes` state variable was declared and never rendered, and there was no column to store
 *    notes in anyway.
 *  - Every write 403'd (Service Desk was neither HR nor case-assigned) while the UI wrote
 *    COMPLETED into local state regardless — so ten steps looked done and silently reverted on
 *    refresh. Writes are applied from the server response now, and failures are shown.
 *  - "Blocked" in the dropdown was not a TaskStatus value and failed deserialization every time.
 */

const STATUSES = ["NOT_STARTED", "IN_PROGRESS", "BLOCKED", "COMPLETED"] as const;

const STATUS_LABEL: Record<string, string> = {
  NOT_STARTED: "Not started",
  IN_PROGRESS: "In progress",
  BLOCKED: "Blocked",
  COMPLETED: "Completed",
};

function statusStyle(s: string) {
  switch (s) {
    case "COMPLETED": return "bg-green-50 text-marta-green";
    case "IN_PROGRESS": return "bg-blue-50 text-marta-blue";
    case "BLOCKED": return "bg-amber-50 text-marta-yellow";
    default: return "bg-marta-slate-100 text-marta-slate-600";
  }
}

function isOverdue(t: TaskResponse) {
  return t.status !== "COMPLETED" && !!t.dueDate && new Date(t.dueDate) < new Date();
}

export default function QueuePage() {
  const { can } = useAuth();
  const [tasks, setTasks] = useState<TaskResponse[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [busy, setBusy] = useState<Set<string>>(new Set());
  const [selected, setSelected] = useState<Set<string>>(new Set());
  const [noteDrafts, setNoteDrafts] = useState<Record<string, string>>({});
  const [openNote, setOpenNote] = useState<string | null>(null);

  const editable = can("TASK_UPDATE");

  useEffect(() => {
    Promise.all([
      api.get<TaskResponse[]>("/api/tasks/overdue"),
      api.get<TaskResponse[]>("/api/tasks/upcoming?days=60"),
    ])
      .then(([overdue, upcoming]) => {
        const seen = new Set(overdue.map((t) => t.id));
        setTasks([...overdue, ...upcoming.filter((t) => !seen.has(t.id))]);
      })
      .catch((e) => setError(errorMessage(e, "Could not load the queue")))
      .finally(() => setLoading(false));
  }, []);

  /** Overdue first, then by due date — and grouped by intern within each block (§4). */
  const groups = useMemo(() => {
    const byIntern = new Map<string, TaskResponse[]>();
    for (const t of tasks) {
      const key = t.internName ?? "Unassigned";
      if (!byIntern.has(key)) byIntern.set(key, []);
      byIntern.get(key)!.push(t);
    }
    for (const list of byIntern.values()) {
      list.sort((a, b) => (a.dueDate ?? "").localeCompare(b.dueDate ?? ""));
    }
    return [...byIntern.entries()].sort(([, a], [, b]) => {
      const aOverdue = a.some(isOverdue) ? 0 : 1;
      const bOverdue = b.some(isOverdue) ? 0 : 1;
      if (aOverdue !== bOverdue) return aOverdue - bOverdue;
      return (a[0]?.dueDate ?? "").localeCompare(b[0]?.dueDate ?? "");
    });
  }, [tasks]);

  function applyServerState(updated: TaskResponse) {
    setTasks((prev) => prev.map((t) => (t.id === updated.id ? updated : t)));
  }

  function withBusy(id: string, on: boolean) {
    setBusy((prev) => {
      const next = new Set(prev);
      if (on) next.add(id);
      else next.delete(id);
      return next;
    });
  }

  /** Only reflects what the server actually accepted. */
  async function patchTask(id: string, body: Record<string, unknown>) {
    setError("");
    withBusy(id, true);
    try {
      applyServerState(await api.patch<TaskResponse>(`/api/tasks/${id}`, body));
    } catch (e) {
      setError(errorMessage(e, "Could not update that step"));
    } finally {
      withBusy(id, false);
    }
  }

  async function bulkComplete() {
    const ids = [...selected];
    setError("");
    const failures: string[] = [];

    const results = await Promise.allSettled(
      ids.map((id) => api.patch<TaskResponse>(`/api/tasks/${id}`, { status: "COMPLETED" }))
    );

    results.forEach((r, i) => {
      if (r.status === "fulfilled") applyServerState(r.value);
      else failures.push(ids[i]);
    });

    setSelected(new Set(failures));
    if (failures.length > 0) {
      setError(`${failures.length} of ${ids.length} step(s) could not be completed.`);
    }
  }

  async function saveNote(id: string) {
    await patchTask(id, { notes: noteDrafts[id] ?? "" });
    setOpenNote(null);
  }

  function toggle(id: string) {
    setSelected((prev) => {
      const next = new Set(prev);
      if (next.has(id)) next.delete(id);
      else next.add(id);
      return next;
    });
  }

  if (loading) return <div className="p-6 sm:p-10 text-marta-slate-500">Loading queue…</div>;

  const overdueCount = tasks.filter(isOverdue).length;

  return (
    <div className="p-6 sm:p-10">
      <div className="flex flex-wrap items-center justify-between gap-3 mb-5">
        <div>
          <h1 className="font-archivo font-extrabold text-2xl">Setup Queue</h1>
          <div className="text-sm text-marta-slate-500 mt-0.5">
            {tasks.length} open step{tasks.length === 1 ? "" : "s"}
            {overdueCount > 0 && <> · <span className="text-marta-red font-semibold">{overdueCount} overdue</span></>}
          </div>
        </div>
        {selected.size > 0 && editable && (
          <button onClick={bulkComplete}
            className="bg-marta-green text-white text-xs font-bold px-4 py-2 rounded-lg cursor-pointer">
            Mark {selected.size} complete
          </button>
        )}
      </div>

      {error && (
        <div className="bg-red-50 border border-red-200 text-marta-red text-sm p-3 rounded-xl mb-4 flex items-start justify-between gap-3">
          <span>{error}</span>
          <button onClick={() => setError("")} aria-label="Dismiss" className="font-bold">×</button>
        </div>
      )}

      {groups.length === 0 && (
        <div className="bg-white border border-marta-slate-200 rounded-2xl px-6 py-10 text-center text-sm text-marta-slate-400">
          Nothing in your queue.
        </div>
      )}

      <div className="space-y-5">
        {groups.map(([internName, steps]) => (
          <section key={internName} className="bg-white border border-marta-slate-200 rounded-2xl overflow-hidden">
            <header className="flex items-center justify-between gap-3 px-5 py-3 bg-marta-slate-50 border-b border-marta-slate-200">
              <div className="font-semibold text-sm">{internName}</div>
              <div className="text-[11px] text-marta-slate-500">
                {steps[0]?.caseNumber}
                {steps.some(isOverdue) && (
                  <span className="ml-2 font-bold text-marta-red">Overdue</span>
                )}
              </div>
            </header>

            <ul>
              {steps.map((t) => (
                <li key={t.id} className={`border-b border-marta-slate-100 last:border-b-0 ${isOverdue(t) ? "bg-red-50/30" : ""}`}>
                  <div className="flex flex-wrap items-center gap-3 px-5 py-3">
                    {editable && (
                      <input
                        type="checkbox" checked={selected.has(t.id)} onChange={() => toggle(t.id)}
                        aria-label={`Select ${t.title}`}
                        className="w-4 h-4 rounded border-marta-slate-300 accent-marta-blue"
                      />
                    )}

                    <div className="flex-1 min-w-[12rem]">
                      <div className="text-sm font-medium">{t.title}</div>
                      {t.notes && <div className="text-xs text-marta-slate-500 mt-0.5 italic">{t.notes}</div>}
                    </div>

                    <span className="text-[11px] font-semibold px-2 py-0.5 rounded bg-marta-slate-100 text-marta-slate-600">
                      {ownerLabel(t.ownerRole)}
                    </span>

                    <span className={`text-xs whitespace-nowrap ${isOverdue(t) ? "font-bold text-marta-red" : "text-marta-slate-500"}`}>
                      {t.dueDate ? formatInstant(t.dueDate, { month: "short", day: "numeric" }) : "—"}
                    </span>

                    <select
                      value={t.status}
                      onChange={(e) => patchTask(t.id, { status: e.target.value })}
                      disabled={!editable || busy.has(t.id)}
                      aria-label={`Status for ${t.title}`}
                      className={`text-[11px] font-bold px-2.5 py-1 rounded-md border-0 cursor-pointer disabled:opacity-50 ${statusStyle(t.status)}`}
                    >
                      {STATUSES.map((s) => (
                        <option key={s} value={s}>{STATUS_LABEL[s]}</option>
                      ))}
                    </select>

                    {editable && (
                      <button
                        onClick={() => {
                          setOpenNote(openNote === t.id ? null : t.id);
                          setNoteDrafts((d) => ({ ...d, [t.id]: d[t.id] ?? t.notes ?? "" }));
                        }}
                        className="text-xs font-semibold text-marta-blue hover:underline cursor-pointer"
                      >
                        {t.notes ? "Edit note" : "Add note"}
                      </button>
                    )}

                    {/*
                      Real navigation, and to the progress view — /cases/{id} requires
                      CASE_VIEW_DETAIL, so every row here used to dead-end in a 404.
                    */}
                    <Link href={`/progress/${t.caseId}`} className="text-xs text-marta-blue font-bold hover:underline">
                      View
                    </Link>
                  </div>

                  {openNote === t.id && (
                    <div className="px-5 pb-3 flex flex-wrap gap-2">
                      <input
                        type="text"
                        value={noteDrafts[t.id] ?? ""}
                        onChange={(e) => setNoteDrafts((d) => ({ ...d, [t.id]: e.target.value }))}
                        placeholder="e.g. ServiceNow REQ0012345 raised"
                        className="flex-1 min-w-[14rem] px-3 py-1.5 border border-marta-slate-200 rounded-lg text-sm"
                      />
                      <button onClick={() => saveNote(t.id)} disabled={busy.has(t.id)}
                        className="text-xs font-bold px-3 py-1.5 rounded-lg bg-marta-blue text-white disabled:opacity-50">
                        Save
                      </button>
                      <button onClick={() => setOpenNote(null)}
                        className="text-xs font-semibold px-3 py-1.5 rounded-lg text-marta-slate-600">
                        Cancel
                      </button>
                    </div>
                  )}
                </li>
              ))}
            </ul>
          </section>
        ))}
      </div>
    </div>
  );
}
