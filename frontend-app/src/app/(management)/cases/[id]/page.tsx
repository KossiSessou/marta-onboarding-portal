"use client";

import { useEffect, useState } from "react";
import { useParams } from "next/navigation";
import { api, CaseResponse, TaskResponse, DocumentResponse, SignatureResponse, errorMessage } from "@/lib/api";
import { caseStatusMeta, formatLocalDate, formatInstant, ownerLabel } from "@/lib/format";
import { useAuth } from "@/lib/auth-context";
import DocumentRow from "@/components/DocumentRow";
import SignatureRow from "@/components/SignatureRow";
import AuditTrail from "@/components/AuditTrail";
import BlockerList from "@/components/BlockerList";
import Link from "next/link";

/*
 * Forms and Orientation are gone rather than left as placeholders. A tab that renders "coming soon"
 * is worse than a missing one: it advertises a feature and then disappoints. Forms have no seeded
 * data (an open question for MARTA — see docs/role-ux.md §12); the day-of console lives at
 * /orientation.
 */
const TABS = ["Overview", "Tasks", "Documents", "Acknowledgements", "History"] as const;

export default function CaseDetailPage() {
  const { can } = useAuth();
  const { id } = useParams();
  const [caseData, setCaseData] = useState<CaseResponse | null>(null);
  const [tasks, setTasks] = useState<TaskResponse[]>([]);
  const [documents, setDocuments] = useState<DocumentResponse[]>([]);
  const [signatures, setSignatures] = useState<SignatureResponse[]>([]);
  const [activeTab, setActiveTab] = useState<string>("Overview");
  const [actionError, setActionError] = useState("");
  const [completing, setCompleting] = useState(false);
  const [loaded, setLoaded] = useState(false);
  const [loadError, setLoadError] = useState("");

  useEffect(() => {
    if (!id) return;
    let cancelled = false;
    (async () => {
      try {
        // The case itself is the only load-bearing fetch. Sections degrade independently —
        // previously one 403 on any of the four rendered "Case not found" for the whole page.
        const c = await api.get<CaseResponse>(`/api/cases/${id}`);
        if (cancelled) return;
        setCaseData(c);

        const [t, d, sg] = await Promise.all([
          api.get<TaskResponse[]>(`/api/cases/${id}/tasks`).catch(() => []),
          api.get<DocumentResponse[]>(`/api/cases/${id}/documents`).catch(() => []),
          api.get<SignatureResponse[]>(`/api/cases/${id}/signatures`).catch(() => []),
        ]);
        if (cancelled) return;
        setTasks(t);
        setDocuments(d);
        setSignatures(sg);
      } catch (e) {
        if (!cancelled) setLoadError(errorMessage(e, "Could not load this case"));
      } finally {
        if (!cancelled) setLoaded(true);
      }
    })();
    return () => { cancelled = true; };
  }, [id]);

  async function completeCase() {
    if (!caseData) return;
    setCompleting(true);
    try {
      // Server-side gate: BR-07 readiness plus BR-08/BR-09 day-of steps. Refusals name what
      // is outstanding rather than just failing.
      setCaseData(await api.post<CaseResponse>(`/api/cases/${caseData.id}/complete`));
    } catch (e) {
      setActionError(errorMessage(e, "Could not close this case"));
    } finally {
      setCompleting(false);
    }
  }

  if (!loaded) return <div className="p-6 sm:p-10 text-marta-slate-500">Loading case…</div>;

  if (!caseData) {
    return (
      <div className="p-6 sm:p-10">
        <div className="bg-red-50 border border-red-200 text-marta-red text-sm p-4 rounded-xl">
          {loadError || "Case not found"}
        </div>
      </div>
    );
  }

  return (
    <div>
      {/* Header */}
      <div className="bg-white border-b border-marta-slate-200 px-6 sm:px-10 pt-6 pb-0">
        <div className="flex items-center gap-2 text-sm text-marta-slate-400 mb-3">
          <Link href="/cases" className="hover:text-marta-blue">Cases</Link>
          <span>/</span>
          <span className="text-marta-slate-700">{caseData.caseNumber}</span>
        </div>
        <div className="flex items-center justify-between mb-4">
          <div>
            <h1 className="font-archivo font-extrabold text-2xl">{caseData.title}</h1>
            <div className="text-sm text-marta-slate-500 mt-0.5">
              Intern: {caseData.internName}
              {caseData.department && <> · {caseData.department}</>}
              {caseData.school && <> · {caseData.school}</>}
            </div>
          </div>
          <div className="flex gap-3">
            {/* Keyed on the real CaseStatus enum — the old comparison used values that do not exist. */}
            <span className={`text-xs font-bold px-3 py-1.5 rounded-lg ${caseStatusMeta(caseData.status).className}`}>
              {caseStatusMeta(caseData.status).label}
            </span>
          </div>
        </div>
        {/* Tabs */}
        <div className="flex gap-0 -mb-px">
          {TABS.map((tab) => (
            <button
              key={tab}
              onClick={() => setActiveTab(tab)}
              className={`px-5 py-3 text-sm font-semibold border-b-2 transition-colors ${
                activeTab === tab
                  ? "border-marta-blue text-marta-blue"
                  : "border-transparent text-marta-slate-500 hover:text-marta-slate-700"
              }`}
            >
              {tab}
            </button>
          ))}
        </div>
      </div>

      {/* Tab content */}
      <div className="p-6 sm:p-10">
        {activeTab === "Overview" && actionError && (
          <div className="bg-red-50 border border-red-200 text-marta-red text-sm p-3 rounded-xl mb-4 flex items-start justify-between gap-3">
            <span>{actionError}</span>
            <button onClick={() => setActionError("")} aria-label="Dismiss" className="font-bold">×</button>
          </div>
        )}
        {activeTab === "Overview" && (
          <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
            <div className="bg-white rounded-2xl p-6 shadow-sm">
              <div className="flex items-center justify-between mb-4">
                <div className="font-archivo font-bold text-base">Readiness</div>
                {caseData.readiness?.ready && can("CASE_COMPLETE") && caseData.status !== "COMPLETE" && (
                  <button onClick={completeCase} disabled={completing}
                    className="text-xs font-bold px-3 py-1.5 rounded-lg bg-marta-green text-white disabled:opacity-50 cursor-pointer">
                    {completing ? "Closing…" : "Mark complete"}
                  </button>
                )}
              </div>
              {/* §10 #6: named blockers, replacing a ring that counted only tasks. */}
              <BlockerList readiness={caseData.readiness} />
            </div>
            <div className="bg-white rounded-2xl p-6 shadow-sm">
              <div className="font-archivo font-bold text-base mb-4">Internship</div>
              <div className="space-y-3 text-sm">
                <div className="flex justify-between gap-4"><span className="text-marta-slate-500">Case Number</span><span className="font-semibold">{caseData.caseNumber}</span></div>
                <div className="flex justify-between gap-4"><span className="text-marta-slate-500">School</span><span className="text-right">{caseData.school || "—"}</span></div>
                <div className="flex justify-between gap-4"><span className="text-marta-slate-500">Department</span><span className="text-right">{caseData.department || "—"}</span></div>
                <div className="flex justify-between gap-4"><span className="text-marta-slate-500">Start Date</span><span>{formatLocalDate(caseData.internshipStartDate)}</span></div>
                <div className="flex justify-between gap-4"><span className="text-marta-slate-500">End Date</span><span>{formatLocalDate(caseData.internshipEndDate)}</span></div>
                <div className="flex justify-between gap-4">
                  <span className="text-marta-slate-500">Supervisor</span>
                  <span className="text-right">
                    {caseData.pocName ? (
                      <>
                        {caseData.pocName}
                        {caseData.pocEmail && (
                          <a href={`mailto:${caseData.pocEmail}`} className="block text-xs text-marta-blue hover:underline">
                            {caseData.pocEmail}
                          </a>
                        )}
                      </>
                    ) : "Not assigned"}
                  </span>
                </div>
                <div className="flex justify-between gap-4"><span className="text-marta-slate-500">Offer Accepted</span><span>{formatInstant(caseData.offerAcceptedAt)}</span></div>
                {caseData.completedAt && <div className="flex justify-between gap-4"><span className="text-marta-slate-500">Completed</span><span>{formatInstant(caseData.completedAt)}</span></div>}
              </div>
            </div>
          </div>
        )}

        {activeTab === "Tasks" && (
          <div className="bg-white border border-marta-slate-200 rounded-2xl overflow-hidden">
            {tasks.map((t, i) => (
              <div key={t.id} className={`flex items-center gap-4 px-6 py-4 ${i < tasks.length - 1 ? "border-b border-marta-slate-100" : ""}`}>
                <div className={`w-5 h-5 rounded-full flex items-center justify-center text-xs ${
                  t.status === "COMPLETED" ? "bg-marta-green text-white" :
                  t.status === "IN_PROGRESS" ? "bg-marta-blue text-white" :
                  "border-2 border-marta-slate-300"
                }`}>{t.status === "COMPLETED" ? "✓" : ""}</div>
                <div className="flex-1">
                  <div className={`text-sm ${t.status === "COMPLETED" ? "text-marta-slate-400 line-through" : "font-semibold"}`}>{t.title}</div>
                  {t.description && <div className="text-xs text-marta-slate-400 mt-0.5">{t.description}</div>}
                  {t.notes && <div className="text-xs text-marta-slate-500 mt-0.5 italic">{t.notes}</div>}
                </div>
                {/* §10 #5: who is holding this up. */}
                <span className="text-[11px] font-semibold px-2 py-0.5 rounded bg-marta-slate-100 text-marta-slate-600">
                  {ownerLabel(t.ownerRole)}
                </span>
                {t.waived && (
                  <span className="text-[11px] font-bold px-2 py-0.5 rounded bg-amber-50 text-marta-yellow">Waived</span>
                )}
                {t.dueDate && <span className="text-xs text-marta-slate-500">Due {formatInstant(t.dueDate)}</span>}
                <span className={`text-[11px] font-bold px-2.5 py-0.5 rounded-md ${
                  t.status === "COMPLETED" ? "bg-green-50 text-marta-green" :
                  t.status === "IN_PROGRESS" ? "bg-blue-50 text-marta-blue" :
                  "bg-slate-50 text-marta-slate-500"
                }`}>{t.status.replace("_", " ")}</span>
              </div>
            ))}
            {tasks.length === 0 && <div className="px-6 py-10 text-center text-sm text-marta-slate-400">No tasks</div>}
          </div>
        )}

        {activeTab === "Documents" && (
          <>
            {actionError && (
              <div className="bg-red-50 border border-red-200 text-marta-red text-sm p-3 rounded-xl mb-3 flex items-start justify-between gap-3">
                <span>{actionError}</span>
                <button onClick={() => setActionError("")} aria-label="Dismiss" className="font-bold">×</button>
              </div>
            )}
            <div className="bg-white border border-marta-slate-200 rounded-2xl overflow-hidden">
              {documents.map((d) => (
                <DocumentRow
                  key={d.id}
                  doc={d}
                  canUpload={false}
                  /* HR can now actually open the file before deciding — the review controls and
                     the download endpoint both used to be missing, so approval was sight-unseen. */
                  canReview={can("DOCUMENT_REVIEW")}
                  onChanged={(updated) =>
                    setDocuments((prev) => prev.map((x) => (x.id === updated.id ? updated : x)))
                  }
                  onError={setActionError}
                />
              ))}
              {documents.length === 0 && <div className="px-6 py-10 text-center text-sm text-marta-slate-400">No documents</div>}
            </div>
          </>
        )}

        {activeTab === "History" && can("AUDIT_VIEW") && <AuditTrail caseId={String(id)} />}
        {activeTab === "History" && !can("AUDIT_VIEW") && (
          <div className="bg-white border border-marta-slate-200 rounded-2xl px-6 py-10 text-center text-sm text-marta-slate-400">
            You do not have access to the audit trail.
          </div>
        )}

        {activeTab === "Acknowledgements" && (
          <div className="bg-white border border-marta-slate-200 rounded-2xl overflow-hidden">
            {signatures.map((sg) => (
              <SignatureRow
                key={sg.id}
                signature={sg}
                /* HR sees the record; only the intern signs (§3: SIGNATURE_SIGN_AS_INTERN is O). */
                canSign={false}
                onChanged={(updated) =>
                  setSignatures((prev) => prev.map((x) => (x.id === updated.id ? updated : x)))
                }
                onError={setActionError}
              />
            ))}
            {signatures.length === 0 && (
              <div className="px-6 py-10 text-center text-sm text-marta-slate-400">
                No acknowledgements on this case.
              </div>
            )}
          </div>
        )}


      </div>
    </div>
  );
}
