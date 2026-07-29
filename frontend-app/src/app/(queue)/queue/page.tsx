"use client";

import { useEffect, useState } from "react";
import { api, TaskResponse } from "@/lib/api";
import { useAuth } from "@/lib/auth-context";

export default function QueuePage() {
  const { can } = useAuth();
  const [tasks, setTasks] = useState<TaskResponse[]>([]);
  const [selected, setSelected] = useState<Set<string>>(new Set());
  const [loading, setLoading] = useState(true);
  const [filter, setFilter] = useState<"ALL" | "NOT_STARTED" | "IN_PROGRESS" | "COMPLETED">("ALL");
  const [notes, setNotes] = useState<Record<string, string>>({});

  useEffect(() => {
    Promise.all([
      api.get<TaskResponse[]>("/api/tasks/upcoming?days=30").catch(() => []),
      api.get<TaskResponse[]>("/api/tasks/overdue").catch(() => []),
    ])
      .then(([upcoming, overdue]) => {
        const ids = new Set(overdue.map((t) => t.id));
        const merged = [...overdue, ...upcoming.filter((t) => !ids.has(t.id))];
        merged.sort((a, b) => {
          if (!a.dueDate) return 1;
          if (!b.dueDate) return -1;
          return new Date(a.dueDate).getTime() - new Date(b.dueDate).getTime();
        });
        setTasks(merged);
      })
      .finally(() => setLoading(false));
  }, []);

  if (loading) return <div className="p-10 text-marta-slate-500">Loading queue...</div>;

  const filtered = filter === "ALL" ? tasks : tasks.filter((t) => t.status === filter);

  const toggleSelect = (id: string) => {
    const next = new Set(selected);
    if (next.has(id)) next.delete(id);
    else next.add(id);
    setSelected(next);
  };

  const toggleSelectAll = () => {
    if (selected.size === filtered.length) {
      setSelected(new Set());
    } else {
      setSelected(new Set(filtered.map((t) => t.id)));
    }
  };

  const updateStatus = async (taskId: string, status: string) => {
    try {
      await api.patch(`/api/tasks/${taskId}`, { status });
      setTasks((prev) => prev.map((t) => t.id === taskId ? { ...t, status } : t));
    } catch (e) {
      console.error(e);
    }
  };

  const bulkComplete = async () => {
    const toComplete = Array.from(selected);
    await Promise.all(toComplete.map((id) =>
      api.patch(`/api/tasks/${id}`, { status: "COMPLETED" })
    ));
    setTasks((prev) => prev.map((t) => selected.has(t.id) ? { ...t, status: "COMPLETED" } : t));
    setSelected(new Set());
  };

  const statusStyle = (s: string) => {
    switch (s) {
      case "COMPLETED": return "bg-green-50 text-marta-green";
      case "IN_PROGRESS": return "bg-blue-50 text-marta-blue";
      case "BLOCKED": return "bg-amber-50 text-marta-yellow";
      case "OVERDUE": return "bg-red-50 text-marta-red";
      default: return "bg-marta-slate-100 text-marta-slate-600";
    }
  };

  const isOverdue = (t: TaskResponse) => {
    return t.status !== "COMPLETED" && t.dueDate && new Date(t.dueDate) < new Date();
  };

  const overdueCount = tasks.filter(isOverdue).length;
  const notStartedCount = tasks.filter((t) => t.status === "NOT_STARTED").length;

  return (
    <div className="p-10">
      <div className="flex items-center justify-between mb-5">
        <div>
          <div className="font-archivo font-extrabold text-2xl">Service Desk Queue</div>
          <div className="text-sm text-marta-slate-500 mt-0.5">
            {tasks.length} tasks · {overdueCount} overdue · {notStartedCount} pending
          </div>
        </div>
        <div className="flex items-center gap-2">
          {selected.size > 0 && can("TASK_UPDATE") && (
            <button onClick={bulkComplete}
              className="bg-marta-green text-white text-xs font-bold px-4 py-2 rounded-lg cursor-pointer">
              Mark Complete ({selected.size})
            </button>
          )}
        </div>
      </div>

      {/* Filter tabs */}
      <div className="flex gap-2 mb-4">
        {(["ALL", "NOT_STARTED", "IN_PROGRESS", "COMPLETED"] as const).map((f) => {
          const count = f === "ALL" ? tasks.length : tasks.filter((t) => t.status === f).length;
          return (
            <button key={f} onClick={() => setFilter(f)}
              className={`text-xs font-bold px-3 py-1.5 rounded-lg border cursor-pointer ${
                filter === f
                  ? "bg-marta-blue text-white border-marta-blue"
                  : "bg-white text-marta-slate-600 border-marta-slate-200 hover:border-marta-blue"
              }`}>
              {f === "ALL" ? "All" : f === "NOT_STARTED" ? "Pending" : f === "IN_PROGRESS" ? "In Progress" : "Completed"} ({count})
            </button>
          );
        })}
      </div>

      <div className="bg-white border border-marta-slate-200 rounded-2xl overflow-hidden">
        {/* Header */}
        <div className="flex items-center gap-4 px-6 py-3 bg-marta-slate-50 border-b border-marta-slate-200 text-xs font-semibold text-marta-slate-500 uppercase tracking-wider">
          <input type="checkbox" checked={selected.size === filtered.length && filtered.length > 0}
            onChange={toggleSelectAll}
            className="w-4 h-4 rounded border-marta-slate-300 text-marta-blue accent-marta-blue" />
          <div className="w-36">Intern</div>
          <div className="flex-1">Step</div>
          <div className="w-24">Due</div>
          <div className="w-28">Status</div>
          <div className="w-16">Action</div>
        </div>

        {filtered.map((t, i) => (
          <div key={t.id} className={`flex items-center gap-4 px-6 py-4 ${
            i < filtered.length - 1 ? "border-b border-marta-slate-100" : ""
          } ${selected.has(t.id) ? "bg-blue-50/50" : ""} ${isOverdue(t) ? "bg-red-50/30" : ""}`}>
            <input type="checkbox" checked={selected.has(t.id)}
              onChange={() => toggleSelect(t.id)}
              className="w-4 h-4 rounded border-marta-slate-300 text-marta-blue accent-marta-blue" />
            <div className="w-36">
              <div className="text-sm font-semibold truncate">{t.internName || "—"}</div>
              <div className="text-[11px] text-marta-slate-400">{t.caseNumber || ""}</div>
            </div>
            <div className="flex-1">
              <div className="text-sm font-medium">{t.title}</div>
              {t.description && <div className="text-xs text-marta-slate-400 mt-0.5 truncate">{t.description}</div>}
            </div>
            <div className="w-24">
              {t.dueDate ? (
                <span className={`text-xs ${isOverdue(t) ? "font-bold text-marta-red" : "text-marta-slate-500"}`}>
                  {new Date(t.dueDate).toLocaleDateString("en-US", { month: "short", day: "numeric" })}
                </span>
              ) : (
                <span className="text-xs text-marta-slate-300">—</span>
              )}
            </div>
            <div className="w-28">
              <select value={t.status} onChange={(e) => updateStatus(t.id, e.target.value)}
                disabled={!can("TASK_UPDATE")}
                className={`text-[11px] font-bold px-2.5 py-1 rounded-md border-0 cursor-pointer disabled:opacity-50 ${statusStyle(t.status)}`}>
                <option value="NOT_STARTED">Not Started</option>
                <option value="IN_PROGRESS">In Progress</option>
                <option value="BLOCKED">Blocked</option>
                <option value="COMPLETED">Completed</option>
              </select>
            </div>
            <div className="w-16">
              <button onClick={() => {
                const link = document.createElement("a");
                link.href = `/cases/${t.caseId}`;
                link.click();
              }} className="text-xs text-marta-blue font-bold hover:underline cursor-pointer">
                View
              </button>
            </div>
          </div>
        ))}
        {filtered.length === 0 && (
          <div className="px-6 py-10 text-center text-sm text-marta-slate-400">No tasks match filter</div>
        )}
      </div>
    </div>
  );
}
