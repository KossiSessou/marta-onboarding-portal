"use client";

import { useEffect, useState } from "react";
import { useParams } from "next/navigation";
import { api, CaseResponse, TaskResponse, DocumentResponse, SignatureResponse } from "@/lib/api";
import Link from "next/link";

const TABS = ["Overview", "Tasks", "Documents", "Forms", "Signatures", "Orientation"] as const;

export default function CaseDetailPage() {
  const { id } = useParams();
  const [caseData, setCaseData] = useState<CaseResponse | null>(null);
  const [tasks, setTasks] = useState<TaskResponse[]>([]);
  const [documents, setDocuments] = useState<DocumentResponse[]>([]);
  const [signatures, setSignatures] = useState<SignatureResponse[]>([]);
  const [activeTab, setActiveTab] = useState<string>("Overview");
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    if (!id) return;
    Promise.all([
      api.get<CaseResponse>(`/api/cases/${id}`),
      api.get<TaskResponse[]>(`/api/cases/${id}/tasks`),
      api.get<DocumentResponse[]>(`/api/cases/${id}/documents`),
      api.get<SignatureResponse[]>(`/api/cases/${id}/signatures`),
    ])
      .then(([c, t, d, s]) => { setCaseData(c); setTasks(t); setDocuments(d); setSignatures(s); })
      .catch(console.error)
      .finally(() => setLoading(false));
  }, [id]);

  if (loading) return <div className="p-10 text-marta-slate-500">Loading case...</div>;
  if (!caseData) return <div className="p-10 text-marta-slate-500">Case not found</div>;

  const taskPercent = caseData.totalTasks > 0 ? Math.round((caseData.completedTasks / caseData.totalTasks) * 100) : 0;

  return (
    <div>
      {/* Header */}
      <div className="bg-white border-b border-marta-slate-200 px-10 pt-6 pb-0">
        <div className="flex items-center gap-2 text-sm text-marta-slate-400 mb-3">
          <Link href="/cases" className="hover:text-marta-blue">Cases</Link>
          <span>/</span>
          <span className="text-marta-slate-700">{caseData.caseNumber}</span>
        </div>
        <div className="flex items-center justify-between mb-4">
          <div>
            <div className="font-archivo font-extrabold text-2xl">{caseData.title}</div>
            <div className="text-sm text-marta-slate-500 mt-0.5">Intern: {caseData.internName} · Cohort: {caseData.cohortName}</div>
          </div>
          <div className="flex gap-3">
            <span className={`text-xs font-bold px-3 py-1.5 rounded-lg ${
              caseData.status === "COMPLETED" ? "bg-green-50 text-marta-green" :
              caseData.status === "IN_PROGRESS" ? "bg-blue-50 text-marta-blue" :
              "bg-marta-slate-100 text-marta-slate-600"
            }`}>{caseData.status}</span>
            <span className={`text-xs font-bold px-3 py-1.5 rounded-lg ${
              caseData.priority === "HIGH" || caseData.priority === "URGENT" ? "bg-red-50 text-marta-red" :
              "bg-marta-slate-100 text-marta-slate-600"
            }`}>{caseData.priority}</span>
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
      <div className="p-10">
        {activeTab === "Overview" && (
          <div className="grid grid-cols-2 gap-6">
            <div className="bg-white rounded-2xl p-6 shadow-sm">
              <div className="font-archivo font-bold text-base mb-4">Progress</div>
              <div className="flex items-center gap-6">
                <svg width="80" height="80" viewBox="0 0 90 90">
                  <circle cx="45" cy="45" r="38" fill="none" stroke="#EAF0F5" strokeWidth="10" />
                  <circle cx="45" cy="45" r="38" fill="none" stroke="#F5821F" strokeWidth="10" strokeLinecap="round"
                    strokeDasharray="238.8" strokeDashoffset={238.8 - (238.8 * taskPercent / 100)} transform="rotate(-90 45 45)" />
                  <text x="45" y="50" textAnchor="middle" fontFamily="Archivo" fontSize="20" fontWeight="800" fill="#101922">{taskPercent}%</text>
                </svg>
                <div className="space-y-2 text-sm">
                  <div className="flex justify-between gap-6"><span className="text-marta-slate-500">Tasks</span><span className="font-semibold">{caseData.completedTasks}/{caseData.totalTasks}</span></div>
                  <div className="flex justify-between gap-6"><span className="text-marta-slate-500">Documents</span><span className="font-semibold">{caseData.receivedDocuments}/{caseData.totalDocuments}</span></div>
                  <div className="flex justify-between gap-6"><span className="text-marta-slate-500">Signatures</span><span className="font-semibold">{caseData.signedSignatures}/{caseData.totalSignatures}</span></div>
                </div>
              </div>
            </div>
            <div className="bg-white rounded-2xl p-6 shadow-sm">
              <div className="font-archivo font-bold text-base mb-4">Details</div>
              <div className="space-y-3 text-sm">
                <div className="flex justify-between"><span className="text-marta-slate-500">Case Number</span><span className="font-semibold">{caseData.caseNumber}</span></div>
                <div className="flex justify-between"><span className="text-marta-slate-500">Created</span><span>{new Date(caseData.createdAt).toLocaleDateString()}</span></div>
                {caseData.dueDate && <div className="flex justify-between"><span className="text-marta-slate-500">Due Date</span><span>{new Date(caseData.dueDate).toLocaleDateString()}</span></div>}
                {caseData.completedAt && <div className="flex justify-between"><span className="text-marta-slate-500">Completed</span><span>{new Date(caseData.completedAt).toLocaleDateString()}</span></div>}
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
                </div>
                {t.dueDate && <span className="text-xs text-marta-slate-500">Due {new Date(t.dueDate).toLocaleDateString()}</span>}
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
          <div className="bg-white border border-marta-slate-200 rounded-2xl overflow-hidden">
            {documents.map((d, i) => (
              <div key={d.id} className={`flex items-center gap-4 px-6 py-4 ${i < documents.length - 1 ? "border-b border-marta-slate-100" : ""}`}>
                <div className={`w-5 h-5 rounded-full flex items-center justify-center text-xs ${
                  d.approved ? "bg-marta-green text-white" :
                  d.received ? "bg-marta-blue text-white" :
                  "border-2 border-marta-slate-300"
                }`}>{d.approved ? "✓" : d.received ? "⋯" : ""}</div>
                <div className="flex-1 text-sm">{d.label}</div>
                <span className="text-xs text-marta-slate-400">{d.type.replace(/_/g, " ")}</span>
                <span className={`text-[11px] font-bold px-2.5 py-0.5 rounded-md ${
                  d.approved ? "bg-green-50 text-marta-green" :
                  d.received ? "bg-blue-50 text-marta-blue" :
                  d.required ? "bg-red-50 text-marta-red" : "bg-slate-50 text-marta-slate-500"
                }`}>
                  {d.approved ? "Approved" : d.received ? "Under review" : d.required ? "Required" : "Optional"}
                </span>
              </div>
            ))}
            {documents.length === 0 && <div className="px-6 py-10 text-center text-sm text-marta-slate-400">No documents</div>}
          </div>
        )}

        {activeTab === "Signatures" && (
          <div className="bg-white border border-marta-slate-200 rounded-2xl overflow-hidden">
            {signatures.map((s, i) => (
              <div key={s.id} className={`flex items-center gap-4 px-6 py-4 ${i < signatures.length - 1 ? "border-b border-marta-slate-100" : ""}`}>
                <div className={`w-5 h-5 rounded-full flex items-center justify-center text-xs ${
                  s.signed ? "bg-marta-green text-white" : "border-2 border-marta-slate-300"
                }`}>{s.signed ? "✓" : ""}</div>
                <div className="flex-1 text-sm font-semibold">{s.signatureType.replace(/_/g, " ")}</div>
                {s.signed && <span className="text-xs text-marta-slate-500">Signed by {s.typedName}</span>}
                <span className={`text-[11px] font-bold px-2.5 py-0.5 rounded-md ${
                  s.signed ? "bg-green-50 text-marta-green" : "bg-slate-50 text-marta-slate-500"
                }`}>{s.signed ? "Signed" : "Pending"}</span>
              </div>
            ))}
            {signatures.length === 0 && <div className="px-6 py-10 text-center text-sm text-marta-slate-400">No signature requests</div>}
          </div>
        )}

        {(activeTab === "Forms" || activeTab === "Orientation") && (
          <div className="bg-white border border-marta-slate-200 rounded-2xl p-10 text-center text-sm text-marta-slate-400">
            {activeTab} content coming soon
          </div>
        )}
      </div>
    </div>
  );
}
