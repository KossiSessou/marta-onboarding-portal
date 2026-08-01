"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import {
  api,
  AdminDashboard,
  DashboardResponse,
  errorMessage,
  HrDashboard,
  InternDashboard,
  PocDashboard,
  ServiceDeskDashboard,
} from "@/lib/api";
import { useAuth } from "@/lib/auth-context";
import { caseStatusMeta, formatLocalDate } from "@/lib/format";
import BlockerList from "@/components/BlockerList";

/**
 * Role dashboard.
 *
 * Dispatches on the server-supplied `type` discriminator. The previous version tested for the
 * presence of fields like `phases`, `recentCases` and `interns` — all of which the backend declared
 * but never populated, and which Jackson omits when null. INTERN, HR and POC therefore always fell
 * through to "Dashboard unavailable", while SERVICE_DESK and ADMIN rendered uncomputed zeros.
 */
export default function DashboardPage() {
  const { user } = useAuth();
  const [dashboard, setDashboard] = useState<DashboardResponse | null>(null);
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    if (!user) return;
    api.get<DashboardResponse>("/api/dashboard")
      .then(setDashboard)
      .catch((e) => setError(errorMessage(e, "Could not load your dashboard")))
      .finally(() => setLoading(false));
  }, [user]);

  if (loading) return <div className="p-6 sm:p-10 text-marta-slate-500">Loading dashboard…</div>;

  if (error || !dashboard) {
    return (
      <div className="p-6 sm:p-10">
        <div className="bg-red-50 border border-red-200 text-marta-red text-sm p-4 rounded-xl">
          {error || "Could not load your dashboard"}
        </div>
      </div>
    );
  }

  switch (dashboard.type) {
    case "INTERN":       return <InternView d={dashboard} />;
    case "HR":           return <HrView d={dashboard} />;
    case "SERVICE_DESK": return <ServiceDeskView d={dashboard} />;
    case "POC":          return <PocView d={dashboard} />;
    case "ADMIN":        return <AdminView d={dashboard} />;
  }
}

function Page({ title, subtitle, action, children }: {
  title: string; subtitle?: string; action?: React.ReactNode; children: React.ReactNode;
}) {
  return (
    <div className="p-6 sm:p-10">
      <header className="flex flex-wrap items-start justify-between gap-3 mb-6">
        <div>
          <h1 className="font-archivo font-extrabold text-2xl">{title}</h1>
          {subtitle && <p className="text-sm text-marta-slate-500 mt-0.5">{subtitle}</p>}
        </div>
        {/* One primary action per screen, in a consistent place. */}
        {action}
      </header>
      {children}
    </div>
  );
}

interface Stat {
  label: string;
  value: number;
  urgent?: boolean;
  /** Where this number goes. A counter you cannot act on is decoration. */
  href?: string;
}

/**
 * Responsive from 360px up — the old fixed grid-cols-4 forced horizontal scroll on phones.
 *
 * Tiles with an `href` render as links. Every HR counter has one: "3 documents to review" is only
 * useful if it takes you to the three documents.
 */
function Stats({ items }: { items: Stat[] }) {
  return (
    <dl className="grid grid-cols-2 lg:grid-cols-4 gap-4 mb-6">
      {items.map((s) => {
        const body = (
          <>
            <dt className="text-sm text-marta-slate-500">{s.label}</dt>
            <dd className={`font-archivo font-extrabold text-3xl mt-1 ${s.urgent && s.value > 0 ? "text-marta-red" : ""}`}>
              {s.value}
            </dd>
          </>
        );

        return s.href ? (
          <Link key={s.label} href={s.href}
            className="bg-white rounded-2xl p-5 shadow-sm hover:shadow-md hover:ring-1 hover:ring-marta-blue/30 transition-shadow">
            {body}
          </Link>
        ) : (
          <div key={s.label} className="bg-white rounded-2xl p-5 shadow-sm">{body}</div>
        );
      })}
    </dl>
  );
}

function InternView({ d }: { d: InternDashboard }) {
  if (!d.caseNumber) {
    return (
      <Page title={`Welcome${d.internName ? `, ${d.internName}` : ""}`}>
        <div className="bg-white border border-marta-slate-200 rounded-2xl px-6 py-10 text-center text-sm text-marta-slate-400">
          Your onboarding case hasn&apos;t been set up yet. HR will be in touch.
        </div>
      </Page>
    );
  }

  return (
    <Page
      title={d.readiness?.ready ? "You're all set" : "Your onboarding"}
      subtitle={`${d.caseNumber} · starts ${formatLocalDate(d.internshipStartDate)}`}
    >
      <div className="mb-6">
        <BlockerList
          readiness={d.readiness}
          showOwner={false}
          readyMessage="Everything's done — see you on your onboarding date."
        />
      </div>

      <div className="flex flex-wrap gap-3">
        <Link href="/onboarding"
          className="bg-marta-orange hover:bg-marta-orange-dark text-white font-bold text-sm px-5 py-2.5 rounded-lg">
          Go to My Onboarding
        </Link>
        {d.onboardingDate && (
          <div className="text-sm text-marta-slate-600 self-center">
            Onboarding day: {formatLocalDate(d.onboardingDate, { weekday: "long", month: "long", day: "numeric" })}
          </div>
        )}
      </div>
    </Page>
  );
}

function HrView({ d }: { d: HrDashboard }) {
  return (
    <Page
      title="HR Dashboard"
      subtitle="Active onboarding at a glance"
      /* The start of the canonical flow, and the thing HR does most — so it belongs on the home
         screen, not only on /cases. */
      action={
        <Link href="/cases?new=1"
          className="bg-marta-orange hover:bg-marta-orange-dark text-white font-bold text-sm px-5 py-2.5 rounded-lg">
          Record acceptance
        </Link>
      }
    >
      <Stats items={[
        { label: "Active cases", value: d.activeCases, href: "/cases" },
        { label: "Docs to review", value: d.documentsAwaitingReview, href: "/review" },
        { label: "Overdue items", value: d.overdueItems, urgent: true, href: "/cases?filter=overdue" },
        { label: "Ready for orientation", value: d.readyForOrientation, href: "/cases?filter=ready" },
      ]} />

      <section className="bg-white rounded-2xl shadow-sm overflow-hidden">
        <h2 className="font-archivo font-bold text-base px-5 py-3 border-b border-marta-slate-100">
          Recent cases
        </h2>
        {d.recentCases?.length ? (
          <ul>
            {d.recentCases.map((c) => {
              const status = caseStatusMeta(c.status);
              return (
                <li key={c.id} className="border-b border-marta-slate-100 last:border-b-0">
                  <Link href={`/cases/${c.id}`}
                    className="flex flex-wrap items-center gap-3 px-5 py-3 hover:bg-marta-slate-50">
                    <span className="font-archivo font-bold text-marta-blue text-sm w-28 shrink-0">
                      {c.caseNumber}
                    </span>
                    <span className="flex-1 min-w-[8rem] text-sm font-semibold">{c.internName}</span>
                    <span className="text-xs text-marta-slate-500 w-28 truncate">{c.department || "—"}</span>
                    <span className="text-xs text-marta-slate-500 w-24">
                      {formatLocalDate(c.internshipStartDate, { month: "short", day: "numeric" })}
                    </span>
                    <span className={`text-[11px] font-bold px-2.5 py-0.5 rounded-md ${status.className}`}>
                      {status.label}
                    </span>
                    {/* §10 #6: a named count, not a bare percentage. */}
                    <span className={`text-xs font-semibold w-24 text-right ${c.ready ? "text-marta-green" : "text-marta-slate-600"}`}>
                      {c.ready ? "Ready" : `${c.outstandingBlockers} left`}
                    </span>
                  </Link>
                </li>
              );
            })}
          </ul>
        ) : (
          <p className="px-5 py-8 text-center text-sm text-marta-slate-400">
            No active cases. Record an offer acceptance to start one.
          </p>
        )}
      </section>
    </Page>
  );
}

function ServiceDeskView({ d }: { d: ServiceDeskDashboard }) {
  return (
    <Page title="Service Desk" subtitle="Laptop, work email and Breeze Card setup">
      <Stats items={[
        { label: "Open steps", value: d.openSteps },
        { label: "Due this week", value: d.dueThisWeek },
        { label: "Overdue", value: d.overdueSteps, urgent: true },
      ]} />
      <Link href="/queue"
        className="inline-block bg-marta-blue hover:bg-marta-navy text-white font-bold text-sm px-5 py-2.5 rounded-lg">
        Open the setup queue
      </Link>
    </Page>
  );
}

function PocView({ d }: { d: PocDashboard }) {
  return (
    <Page title="My Interns" subtitle="Progress for the interns you supervise">
      <Stats items={[
        { label: "Assigned interns", value: d.assignedInterns },
        { label: "With outstanding items", value: d.internsWithBlockers, urgent: true },
      ]} />

      {d.interns?.length ? (
        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          {d.interns.map((i) => (
            <Link key={i.caseId} href={`/progress/${i.caseId}`}
              className="bg-white border border-marta-slate-200 rounded-2xl p-5 hover:border-marta-blue transition-colors">
              <div className="flex items-start justify-between gap-3 mb-2">
                <span className="font-semibold">{i.name}</span>
                <span className={`text-[11px] font-bold px-2.5 py-0.5 rounded-md shrink-0 ${
                  i.ready ? "bg-green-50 text-marta-green" : "bg-slate-50 text-marta-slate-600"
                }`}>
                  {i.ready ? "Ready" : `${i.outstandingBlockers} left`}
                </span>
              </div>
              <div className="text-xs text-marta-slate-500 mb-3">
                Starts {formatLocalDate(i.internshipStartDate)}
                {i.onboardingDate && <> · onboarding {formatLocalDate(i.onboardingDate)}</>}
              </div>
              <div className="h-2 bg-marta-slate-100 rounded-full">
                <div className="h-full bg-marta-orange rounded-full" style={{ width: `${i.percentComplete}%` }} />
              </div>
            </Link>
          ))}
        </div>
      ) : (
        <div className="bg-white border border-marta-slate-200 rounded-2xl px-6 py-10 text-center text-sm text-marta-slate-400">
          No interns are assigned to you yet.
        </div>
      )}
    </Page>
  );
}

function AdminView({ d }: { d: AdminDashboard }) {
  return (
    <Page title="Admin" subtitle="Users and notification delivery">
      <Stats items={[
        { label: "Total users", value: d.totalUsers },
        { label: "Interns", value: d.totalInterns },
        { label: "Awaiting activation", value: d.invitedUsers },
        { label: "Active cases", value: d.activeCases },
      ]} />

      <section className="bg-white rounded-2xl shadow-sm p-5">
        <h2 className="font-archivo font-bold text-base mb-3">Notification delivery</h2>
        <dl className="grid grid-cols-2 gap-4 text-sm">
          <div>
            <dt className="text-marta-slate-500">Queued</dt>
            <dd className="font-archivo font-extrabold text-2xl">{d.notificationsPending}</dd>
          </div>
          <div>
            <dt className="text-marta-slate-500">Failed</dt>
            <dd className={`font-archivo font-extrabold text-2xl ${d.notificationsFailed > 0 ? "text-marta-red" : ""}`}>
              {d.notificationsFailed}
            </dd>
          </div>
        </dl>
        <p className="text-xs text-marta-slate-400 mt-3">
          Failed messages have exhausted their retries and will not be resent automatically.
        </p>
      </section>
    </Page>
  );
}
