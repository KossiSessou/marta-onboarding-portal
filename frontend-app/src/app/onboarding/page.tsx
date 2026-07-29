"use client";

import { useEffect, useState } from "react";
import {
  api,
  CaseResponse,
  TaskResponse,
  DocumentResponse,
  OnboardingVideoResponse,
  OnboardingDateOptionResponse,
  OnboardingDateSelectionResponse,
} from "@/lib/api";

const PHASES = ["Documents", "Tech Prep", "Orientation", "Complete"];

function getPhaseIndex(status: string): number {
  const map: Record<string, number> = {
    OFFER_ACCEPTED: 0,
    DOCUMENTS: 0,
    TECH_PREP: 1,
    ORIENTATION_SCHEDULED: 2,
    ORIENTATION_COMPLETE: 2,
    COMPLETE: 3,
  };
  return map[status] ?? 0;
}

function formatDuration(seconds: number): string {
  const m = Math.floor(seconds / 60);
  const s = seconds % 60;
  return `${m}:${s.toString().padStart(2, "0")}`;
}

export default function OnboardingPage() {
  const [caseData, setCaseData] = useState<CaseResponse | null>(null);
  const [tasks, setTasks] = useState<TaskResponse[]>([]);
  const [documents, setDocuments] = useState<DocumentResponse[]>([]);
  const [videos, setVideos] = useState<OnboardingVideoResponse[]>([]);
  const [dateOptions, setDateOptions] = useState<OnboardingDateOptionResponse[]>([]);
  const [mySelection, setMySelection] = useState<OnboardingDateSelectionResponse | null>(null);
  const [loading, setLoading] = useState(true);
  const [selectingDate, setSelectingDate] = useState(false);

  useEffect(() => {
    async function load() {
      try {
        const casesRes = await api.get<{ content: CaseResponse[] }>("/api/cases?size=10");
        if (casesRes.content.length > 0) {
          const c = casesRes.content[0];
          setCaseData(c);
          const [tasksRes, docsRes, videosRes, optionsRes, selectionRes] = await Promise.all([
            api.get<TaskResponse[]>(`/api/cases/${c.id}/tasks`),
            api.get<DocumentResponse[]>(`/api/cases/${c.id}/documents`),
            api.get<OnboardingVideoResponse[]>(`/api/videos/cases/${c.id}`),
            api.get<OnboardingDateOptionResponse[]>("/api/onboarding-dates/options"),
            api.get<OnboardingDateSelectionResponse>(`/api/onboarding-dates/cases/${c.id}/selection`).catch(() => null),
          ]);
          setTasks(tasksRes);
          setDocuments(docsRes);
          setVideos(videosRes);
          setDateOptions(optionsRes);
          setMySelection(selectionRes);
        }
      } catch (e) {
        console.error(e);
      } finally {
        setLoading(false);
      }
    }
    load();
  }, []);

  async function selectDate(optionId: string) {
    if (!caseData) return;
    setSelectingDate(true);
    try {
      const res = await api.post<OnboardingDateSelectionResponse>(
        `/api/onboarding-dates/cases/${caseData.id}/select`,
        { optionId }
      );
      setMySelection(res);
    } catch (e) {
      console.error(e);
    } finally {
      setSelectingDate(false);
    }
  }

  async function markVideoComplete(videoCode: string) {
    if (!caseData) return;
    try {
      const res = await api.post<OnboardingVideoResponse>(
        `/api/videos/cases/${caseData.id}/${videoCode}/complete`,
        { lastPositionSeconds: 0 }
      );
      setVideos((prev) => prev.map((v) => (v.code === videoCode ? res : v)));
    } catch (e) {
      console.error(e);
    }
  }

  if (loading) return <div className="p-10 text-marta-slate-500">Loading...</div>;
  if (!caseData) return <div className="p-10 text-marta-slate-500">No onboarding case found</div>;

  const phaseIdx = getPhaseIndex(caseData.status);
  const completedTasks = tasks.filter((t) => t.status === "COMPLETED").length;
  const completedDocs = documents.filter((d) => d.approved).length;
  const completedVideos = videos.filter((v) => v.watched).length;
  const requiredVideos = videos.filter((v) => v.required);
  const requiredCompleted = requiredVideos.filter((v) => v.watched).length;
  const totalItems = tasks.length + documents.length + requiredVideos.length + 1; // +1 for date selection
  const completedItems = completedTasks + completedDocs + requiredCompleted + (mySelection ? 1 : 0);
  const percent = totalItems > 0 ? Math.round((completedItems / totalItems) * 100) : 0;

  // Attention items: tasks due soon or overdue, sorted by due date
  const now = new Date();
  const attentionItems = tasks
    .filter((t) => t.status !== "COMPLETED" && t.dueDate)
    .sort((a, b) => new Date(a.dueDate!).getTime() - new Date(b.dueDate!).getTime());

  return (
    <div>
      {/* Hero */}
      <div className="bg-gradient-to-br from-marta-navy to-marta-blue p-8 text-white">
        <div className="text-sm text-blue-200 font-semibold tracking-wide uppercase">My Onboarding</div>
        <div className="font-archivo font-extrabold text-3xl mt-1">{percent}% Complete</div>
        <div className="text-sm text-blue-100 mt-1">Case {caseData.caseNumber}</div>
      </div>

      {/* Phase stepper */}
      <div className="bg-white border-b border-marta-slate-200 px-8 py-4">
        <div className="max-w-3xl mx-auto flex items-center gap-1">
          {PHASES.map((phase, i) => (
            <div key={phase} className="flex items-center gap-1 flex-1">
              <div className={`w-7 h-7 rounded-full flex items-center justify-center text-xs font-bold shrink-0 ${
                i < phaseIdx ? "bg-marta-green text-white" :
                i === phaseIdx ? "bg-marta-blue text-white" :
                "bg-marta-slate-100 text-marta-slate-400"
              }`}>
                {i < phaseIdx ? "✓" : i + 1}
              </div>
              <span className={`text-xs font-semibold ${i === phaseIdx ? "text-marta-blue" : i < phaseIdx ? "text-marta-green" : "text-marta-slate-400"}`}>
                {phase}
              </span>
              {i < PHASES.length - 1 && <div className={`flex-1 h-0.5 mx-1 ${i < phaseIdx ? "bg-marta-green" : "bg-marta-slate-100"}`} />}
            </div>
          ))}
        </div>
      </div>

      <div className="max-w-3xl mx-auto p-8 space-y-6">
        {/* Needs attention */}
        {attentionItems.length > 0 && (
          <div>
            <div className="font-archivo font-bold text-base mb-3">Needs Your Attention</div>
            <div className="bg-white border border-marta-slate-200 rounded-2xl overflow-hidden">
              {attentionItems.map((task, i) => {
                const due = new Date(task.dueDate!);
                const overdue = due < now;
                return (
                  <div key={task.id} className={`flex items-center gap-3 px-5 py-3 ${i < attentionItems.length - 1 ? "border-b border-marta-slate-100" : ""}`}>
                    <div className={`w-2 h-2 rounded-full ${overdue ? "bg-marta-red" : "bg-marta-orange"}`} />
                    <div className="flex-1 text-sm">{task.title}</div>
                    <span className={`text-xs font-semibold ${overdue ? "text-marta-red" : "text-marta-slate-500"}`}>
                      {overdue ? "Overdue" : `Due ${due.toLocaleDateString()}`}
                    </span>
                  </div>
                );
              })}
            </div>
          </div>
        )}

        {/* Documents */}
        <div>
          <div className="flex items-center justify-between mb-3">
            <div className="font-archivo font-bold text-base">Documents</div>
            <span className="text-xs text-marta-slate-400">{completedDocs} of {documents.length} approved</span>
          </div>
          <div className="bg-white border border-marta-slate-200 rounded-2xl overflow-hidden">
            {documents.map((doc, i) => (
              <div key={doc.id} className={`flex items-center gap-3.5 px-5 py-3.5 ${i < documents.length - 1 ? "border-b border-marta-slate-100" : ""}`}>
                <div className={`w-5 h-5 rounded-full flex items-center justify-center text-xs ${
                  doc.approved ? "bg-marta-green text-white" :
                  doc.received ? "bg-marta-blue text-white" :
                  "border-2 border-marta-slate-300"
                }`}>
                  {doc.approved ? "✓" : doc.received ? "⋯" : ""}
                </div>
                <div className="flex-1 text-sm">{doc.label}</div>
                <span className={`text-[11px] font-bold px-2.5 py-0.5 rounded-md ${
                  doc.approved ? "bg-green-50 text-marta-green" :
                  doc.received ? "bg-blue-50 text-marta-blue" :
                  "bg-red-50 text-marta-red"
                }`}>
                  {doc.approved ? "Approved" : doc.received ? "Under review" : "Not submitted"}
                </span>
              </div>
            ))}
            {documents.length === 0 && (
              <div className="px-5 py-4 text-sm text-marta-slate-400">No documents required</div>
            )}
          </div>
        </div>

        {/* Onboarding Videos (§5.1) */}
        <div>
          <div className="flex items-center justify-between mb-3">
            <div className="font-archivo font-bold text-base">Onboarding Videos</div>
            <span className="text-xs text-marta-slate-400">{requiredCompleted} of {requiredVideos.length} required watched</span>
          </div>
          <div className="bg-white border border-marta-slate-200 rounded-2xl overflow-hidden">
            {videos.map((v, i) => (
              <div key={v.id} className={`flex items-center gap-3.5 px-5 py-3.5 ${i < videos.length - 1 ? "border-b border-marta-slate-100" : ""} ${v.watched ? "bg-green-50/30" : ""}`}>
                <div className={`w-5 h-5 rounded-full flex items-center justify-center text-xs ${
                  v.watched ? "bg-marta-green text-white" :
                  "border-2 border-marta-slate-300"
                }`}>
                  {v.watched ? "✓" : "▶"}
                </div>
                <div className="flex-1">
                  <div className="text-sm">{v.title}</div>
                  {v.durationSeconds && (
                    <div className="text-xs text-marta-slate-400">{formatDuration(v.durationSeconds)}</div>
                  )}
                </div>
                {v.required && (
                  <span className="text-[10px] font-bold px-1.5 py-0.5 rounded bg-orange-50 text-marta-orange">Required</span>
                )}
                {!v.watched && (
                  <button
                    onClick={() => markVideoComplete(v.code)}
                    className="text-xs font-semibold text-marta-blue hover:underline cursor-pointer"
                  >
                    Mark watched
                  </button>
                )}
                {v.watched && (
                  <span className="text-[11px] font-bold px-2.5 py-0.5 rounded-md bg-green-50 text-marta-green">Watched</span>
                )}
              </div>
            ))}
            {videos.length === 0 && (
              <div className="px-5 py-4 text-sm text-marta-slate-400">No videos available</div>
            )}
          </div>
        </div>

        {/* Onboarding Date Selection (§5.2) */}
        <div>
          <div className="flex items-center justify-between mb-3">
            <div className="font-archivo font-bold text-base">Onboarding Date</div>
            {mySelection && (
              <span className="text-xs font-semibold text-marta-green">
                Selected: {new Date(mySelection.sessionDate).toLocaleDateString()} {mySelection.startTime?.slice(0, 5)} - {mySelection.endTime?.slice(0, 5)}
              </span>
            )}
          </div>
          <div className="bg-white border border-marta-slate-200 rounded-2xl overflow-hidden">
            {dateOptions.map((opt, i) => {
              const isSelected = mySelection?.optionId === opt.id;
              const isFull = opt.selectedCount >= opt.capacity;
              return (
                <div key={opt.id} className={`flex items-center gap-3.5 px-5 py-3.5 ${i < dateOptions.length - 1 ? "border-b border-marta-slate-100" : ""} ${isSelected ? "bg-blue-50" : ""}`}>
                  <div className={`w-5 h-5 rounded-full flex items-center justify-center text-xs ${
                    isSelected ? "bg-marta-blue text-white" : "border-2 border-marta-slate-300"
                  }`}>
                    {isSelected ? "✓" : ""}
                  </div>
                  <div className="flex-1">
                    <div className="text-sm font-semibold">
                      {new Date(opt.sessionDate).toLocaleDateString("en-US", { weekday: "long", month: "long", day: "numeric" })}
                    </div>
                    <div className="text-xs text-marta-slate-400">{opt.startTime?.slice(0, 5)} - {opt.endTime?.slice(0, 5)} · {opt.location}</div>
                  </div>
                  <span className="text-xs text-marta-slate-500">
                    {opt.selectedCount}/{opt.capacity} spots
                  </span>
                  {!isSelected && (
                    <button
                      onClick={() => selectDate(opt.id)}
                      disabled={isFull || selectingDate}
                      className={`text-xs font-semibold px-3 py-1 rounded-lg cursor-pointer ${
                        isFull
                          ? "bg-marta-slate-100 text-marta-slate-400"
                          : "bg-marta-blue text-white hover:bg-marta-navy"
                      }`}
                    >
                      {isFull ? "Full" : "Select"}
                    </button>
                  )}
                  {isSelected && (
                    <span className="text-xs font-bold px-3 py-1 rounded-lg bg-green-50 text-marta-green">Selected</span>
                  )}
                </div>
              );
            })}
            {dateOptions.length === 0 && (
              <div className="px-5 py-4 text-sm text-marta-slate-400">No dates available yet. HR will publish options soon.</div>
            )}
          </div>
        </div>

        {/* Tasks */}
        <div>
          <div className="flex items-center justify-between mb-3">
            <div className="font-archivo font-bold text-base">Tasks</div>
            <span className="text-xs text-marta-slate-400">{completedTasks} of {tasks.length} done</span>
          </div>
          <div className="bg-white border border-marta-slate-200 rounded-2xl overflow-hidden">
            {tasks.map((task, i) => (
              <div key={task.id} className={`flex items-center gap-3.5 px-5 py-3.5 ${i < tasks.length - 1 ? "border-b border-marta-slate-100" : ""}`}>
                <div className={`w-5 h-5 rounded-full flex items-center justify-center text-xs ${
                  task.status === "COMPLETED" ? "bg-marta-green text-white" :
                  task.status === "IN_PROGRESS" ? "bg-marta-blue text-white" :
                  "border-2 border-marta-slate-300"
                }`}>
                  {task.status === "COMPLETED" ? "✓" : ""}
                </div>
                <div className="flex-1">
                  <div className={`text-sm ${task.status === "COMPLETED" ? "text-marta-slate-400 line-through" : ""}`}>{task.title}</div>
                  {task.description && !task.description.startsWith("IT_") && !task.description.startsWith("HR_") && (
                    <div className="text-xs text-marta-slate-400 mt-0.5">{task.description}</div>
                  )}
                </div>
                {task.dueDate && (
                  <span className={`text-xs ${new Date(task.dueDate) < now ? "text-marta-red font-semibold" : "text-marta-slate-500"}`}>
                    Due {new Date(task.dueDate).toLocaleDateString()}
                  </span>
                )}
                <span className={`text-[11px] font-bold px-2.5 py-0.5 rounded-md ${
                  task.status === "COMPLETED" ? "bg-green-50 text-marta-green" :
                  task.status === "IN_PROGRESS" ? "bg-blue-50 text-marta-blue" :
                  "bg-slate-50 text-marta-slate-500"
                }`}>
                  {task.status.replace("_", " ")}
                </span>
              </div>
            ))}
            {tasks.length === 0 && (
              <div className="px-5 py-4 text-sm text-marta-slate-400">No tasks assigned</div>
            )}
          </div>
        </div>
      </div>
    </div>
  );
}
