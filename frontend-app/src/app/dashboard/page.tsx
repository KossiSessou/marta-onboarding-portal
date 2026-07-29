"use client";

import { useEffect, useState } from "react";
import { api, DashboardResponse, NotificationResponse } from "@/lib/api";
import { useAuth } from "@/lib/auth-context";

export default function DashboardPage() {
  const { user } = useAuth();
  const [dashboard, setDashboard] = useState<DashboardResponse | null>(null);
  const [notifications, setNotifications] = useState<NotificationResponse[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    if (!user) return;
    Promise.all([
      api.get<DashboardResponse>("/api/dashboard"),
      api.get<NotificationResponse[]>("/api/notifications/unread"),
    ])
      .then(([d, n]) => { setDashboard(d); setNotifications(n); })
      .catch(console.error)
      .finally(() => setLoading(false));
  }, [user]);

  if (loading) return <div className="p-10 text-marta-slate-500">Loading dashboard...</div>;
  if (!dashboard) return <div className="p-10 text-marta-slate-500">Failed to load dashboard</div>;

  const role = user?.role;

  // ── INTERN dashboard ──
  if (role === "INTERN" && "phases" in dashboard) {
    const d = dashboard as any;
    const currentPhaseIdx = d.phases?.findIndex((p: any) => p.status === "IN_PROGRESS") ?? 0;
    const phasePercent = d.phases?.[currentPhaseIdx]?.percentComplete ?? 0;

    return (
      <div>
        {/* Hero */}
        <div className="bg-gradient-to-br from-marta-navy to-marta-blue p-10 text-white">
          <div className="flex items-start justify-between">
            <div>
              <div className="text-sm text-blue-200 font-semibold tracking-wide uppercase">Welcome aboard</div>
              <div className="font-archivo font-extrabold text-3xl mt-1">{d.welcomeMessage || user?.name}</div>
              <div className="text-sm text-blue-100 mt-1">Intern · MARTA Technology</div>
            </div>
            <div className="relative w-11 h-11 rounded-xl bg-white/15 flex items-center justify-center text-lg cursor-pointer">
              🔔
              {d.unreadNotifications > 0 && (
                <span className="absolute -top-1 -right-1 w-5 h-5 bg-marta-orange text-white rounded-full text-[10px] font-bold flex items-center justify-center">
                  {d.unreadNotifications}
                </span>
              )}
            </div>
          </div>
          {/* Phase progress */}
          <div className="mt-8 relative max-w-xl">
            <div className="absolute left-6 right-6 top-[11px] h-1.5 bg-white/20 rounded-full" />
            <div className="absolute left-6 top-[11px] h-1.5 bg-marta-orange rounded-full transition-all" style={{ width: `${Math.min(phasePercent, 100)}%` }} />
            <div className="flex justify-between relative">
              {d.phases?.map((phase: any, i: number) => (
                <div key={phase.label} className="text-center w-24">
                  <div className={`w-6 h-6 rounded-full mx-auto border-4 ${
                    i < currentPhaseIdx ? "bg-marta-green border-white" :
                    i === currentPhaseIdx ? "bg-marta-orange border-white shadow-[0_0_0_2px_#F5821F]" :
                    "bg-marta-navy-dark border-white/50"
                  }`} />
                  <div className={`text-xs mt-2 font-semibold ${i <= currentPhaseIdx ? "text-white" : "text-blue-200"}`}>{phase.label}</div>
                </div>
              ))}
            </div>
          </div>
        </div>
        <div className="p-10">
          <div className="flex gap-5 mb-5">
            {/* Documents */}
            <div className="bg-white rounded-2xl p-5 shadow-sm">
              <div className="font-archivo font-bold text-base mb-2">Documents</div>
              <div className="text-2xl font-archivo font-extrabold">{d.documents?.received ?? 0}/{d.documents?.total ?? 0}</div>
              <div className="text-xs text-marta-slate-500 mt-1">received</div>
            </div>
            {/* Upcoming tasks */}
            <div className="bg-white rounded-2xl p-5 flex-1 shadow-sm">
              <div className="font-archivo font-bold text-base mb-3">Upcoming Tasks</div>
              {d.upcomingTasks?.length > 0 ? (
                <div className="space-y-2">
                  {d.upcomingTasks.map((t: any, i: number) => (
                    <div key={i} className="flex items-center justify-between text-sm">
                      <span className="font-semibold">{t.title}</span>
                      <span className="text-marta-slate-500 text-xs">{t.dueDate}</span>
                      <span className={`text-[11px] font-bold px-2.5 py-0.5 rounded-md ${
                        t.status === "COMPLETED" ? "bg-green-50 text-marta-green" :
                        t.status === "IN_PROGRESS" ? "bg-blue-50 text-marta-blue" :
                        "bg-slate-50 text-marta-slate-500"
                      }`}>{t.status?.replace("_", " ")}</span>
                    </div>
                  ))}
                </div>
              ) : <div className="text-sm text-marta-slate-400">No upcoming tasks</div>}
            </div>
          </div>
        </div>
      </div>
    );
  }

  // ── HR / ADMIN dashboard ──
  if ("activeCases" in dashboard && "recentCases" in dashboard) {
    const d = dashboard as any;
    return (
      <div className="p-10">
        <div className="font-archivo font-extrabold text-2xl mb-6">HR Dashboard</div>
        <div className="grid grid-cols-4 gap-4 mb-6">
          {[
            { label: "Active Cases", value: d.activeCases, color: "bg-marta-blue" },
            { label: "Awaiting Approval", value: d.internsAwaitingApproval, color: "bg-marta-orange" },
            { label: "Orientation Today", value: d.orientationScheduledToday, color: "bg-marta-purple" },
            { label: "Tasks Needing Attention", value: d.tasksNeedingAttention, color: "bg-marta-red" },
          ].map((card) => (
            <div key={card.label} className="bg-white rounded-2xl p-5 shadow-sm">
              <div className="text-sm text-marta-slate-500">{card.label}</div>
              <div className="font-archivo font-extrabold text-3xl mt-1">{card.value}</div>
            </div>
          ))}
        </div>
        {d.recentCases?.length > 0 && (
          <div className="bg-white rounded-2xl p-5 shadow-sm mb-5">
            <div className="font-archivo font-bold text-base mb-3">Recent Cases</div>
            <div className="space-y-2">
              {d.recentCases.map((c: any, i: number) => (
                <div key={i} className="flex items-center justify-between text-sm">
                  <span className="font-semibold text-marta-blue">{c.caseNumber}</span>
                  <span className="flex-1 ml-3">{c.internName}</span>
                  <span className="text-marta-slate-600">{c.title}</span>
                  <span className={`text-[11px] font-bold px-2.5 py-0.5 rounded-md ml-3 ${
                    c.status === "COMPLETED" ? "bg-green-50 text-marta-green" : "bg-blue-50 text-marta-blue"
                  }`}>{c.status}</span>
                </div>
              ))}
            </div>
          </div>
        )}
      </div>
    );
  }

  // ── POC dashboard ──
  if ("interns" in dashboard && "cohortName" in dashboard) {
    const d = dashboard as any;
    return (
      <div className="p-10">
        <div className="font-archivo font-extrabold text-2xl mb-1">POC Dashboard</div>
        <div className="text-sm text-marta-slate-500 mb-6">{d.cohortName} · {d.activeCases} active cases</div>
        {d.interns?.length > 0 && (
          <div className="grid grid-cols-2 gap-4">
            {d.interns.map((intern: any, i: number) => (
              <div key={i} className="bg-white rounded-2xl p-5 shadow-sm">
                <div className="flex items-center justify-between mb-2">
                  <div className="font-semibold">{intern.name}</div>
                  <span className="text-xs text-marta-slate-500">{intern.currentPhase}</span>
                </div>
                <div className="h-2 bg-marta-slate-100 rounded-full mb-2">
                  <div className="h-full bg-marta-orange rounded-full" style={{ width: `${intern.phasePercent}%` }} />
                </div>
                <div className="text-xs text-marta-slate-500">{intern.pendingTasks} pending tasks · {intern.pendingDocuments} pending docs</div>
              </div>
            ))}
          </div>
        )}
      </div>
    );
  }

  // ── Service Desk dashboard ──
  if ("openCases" in dashboard && "urgentCases" in dashboard) {
    const d = dashboard as any;
    return (
      <div className="p-10">
        <div className="font-archivo font-extrabold text-2xl mb-6">Service Desk Dashboard</div>
        <div className="grid grid-cols-4 gap-4">
          {[
            { label: "Open Cases", value: d.openCases },
            { label: "In Progress", value: d.inProgressCases },
            { label: "Urgent", value: d.urgentCases },
            { label: "Total", value: d.totalCases },
          ].map((card) => (
            <div key={card.label} className="bg-white rounded-2xl p-5 shadow-sm">
              <div className="text-sm text-marta-slate-500">{card.label}</div>
              <div className="font-archivo font-extrabold text-3xl mt-1">{card.value}</div>
            </div>
          ))}
        </div>
      </div>
    );
  }

  // ── Admin dashboard ──
  if ("totalUsers" in dashboard) {
    const d = dashboard as any;
    return (
      <div className="p-10">
        <div className="font-archivo font-extrabold text-2xl mb-6">Admin Dashboard</div>
        <div className="grid grid-cols-4 gap-4">
          {[
            { label: "Total Users", value: d.totalUsers },
            { label: "Interns", value: d.totalInterns },
            { label: "Cases", value: d.totalCases },
            { label: "Templates", value: d.totalTemplates },
          ].map((card) => (
            <div key={card.label} className="bg-white rounded-2xl p-5 shadow-sm">
              <div className="text-sm text-marta-slate-500">{card.label}</div>
              <div className="font-archivo font-extrabold text-3xl mt-1">{card.value}</div>
            </div>
          ))}
        </div>
      </div>
    );
  }

  return <div className="p-10 text-marta-slate-500">Dashboard unavailable</div>;
}
