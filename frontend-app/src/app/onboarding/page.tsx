"use client";

import { useEffect, useState } from "react";
import {
  api,
  CaseResponse,
  TaskResponse,
  DocumentResponse,
  SignatureResponse,
  OnboardingVideoResponse,
  OnboardingDateOptionResponse,
  OnboardingDateSelectionResponse,
  errorMessage,
} from "@/lib/api";
import { formatInstant, formatLocalDate, ownerLabel } from "@/lib/format";
import DocumentRow from "@/components/DocumentRow";
import BlockerList from "@/components/BlockerList";
import SignatureRow from "@/components/SignatureRow";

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
  const [signatures, setSignatures] = useState<SignatureResponse[]>([]);
  const [videos, setVideos] = useState<OnboardingVideoResponse[]>([]);
  const [dateOptions, setDateOptions] = useState<OnboardingDateOptionResponse[]>([]);
  const [mySelection, setMySelection] = useState<OnboardingDateSelectionResponse | null>(null);
  const [loading, setLoading] = useState(true);
  const [selectingDate, setSelectingDate] = useState(false);
  const [actionError, setActionError] = useState("");

  useEffect(() => {
    async function load() {
      try {
        const casesRes = await api.get<{ content: CaseResponse[] }>("/api/cases?size=10");
        if (casesRes.content.length > 0) {
          const c = casesRes.content[0];
          setCaseData(c);
          // Each section degrades on its own — one failing fetch must not blank the page (P6).
          const [tasksRes, docsRes, sigsRes, videosRes, optionsRes, selectionRes] = await Promise.all([
            api.get<TaskResponse[]>(`/api/cases/${c.id}/tasks`).catch(() => []),
            api.get<DocumentResponse[]>(`/api/cases/${c.id}/documents`).catch(() => []),
            api.get<SignatureResponse[]>(`/api/cases/${c.id}/signatures`).catch(() => []),
            api.get<OnboardingVideoResponse[]>(`/api/videos/cases/${c.id}`).catch(() => []),
            api.get<OnboardingDateOptionResponse[]>("/api/onboarding-dates/options").catch(() => []),
            api.get<OnboardingDateSelectionResponse>(`/api/onboarding-dates/cases/${c.id}/selection`).catch(() => null),
          ]);
          setTasks(tasksRes);
          setDocuments(docsRes);
          setSignatures(sigsRes);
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
      setActionError(errorMessage(e, "Could not select that date"));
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
      setActionError(errorMessage(e, "Could not record that video"));
    }
  }

  if (loading) return <div className="p-10 text-marta-slate-500">Loading...</div>;
  if (!caseData) return <div className="p-10 text-marta-slate-500">No onboarding case found</div>;

  const phaseIdx = getPhaseIndex(caseData.status);

  // Only the intern's own steps belong on this screen. The four §5.5 setup steps are owned by
  // Service Desk and HR — showing them here told the intern to "Request laptop" and "Apply for
  // building badge", work they cannot perform, and dragged their progress down with it.
  const myTasks = tasks.filter((t) => t.ownerRole === "INTERN");
  const othersTasks = tasks.filter((t) => t.ownerRole !== "INTERN");

  const completedTasks = myTasks.filter((t) => t.status === "COMPLETED").length;
  const completedDocs = documents.filter((d) => d.status === "APPROVED").length;
  const requiredVideos = videos.filter((v) => v.required);
  const requiredCompleted = requiredVideos.filter((v) => v.watched).length;
  const totalItems = myTasks.length + documents.length + requiredVideos.length + 1; // +1 for date selection
  const completedItems = completedTasks + completedDocs + requiredCompleted + (mySelection ? 1 : 0);
  const percent = totalItems > 0 ? Math.round((completedItems / totalItems) * 100) : 0;

  // Attention items: the intern's own open steps, soonest first
  const now = new Date();
  const attentionItems = myTasks
    .filter((t) => t.status !== "COMPLETED" && t.dueDate)
    .sort((a, b) => new Date(a.dueDate!).getTime() - new Date(b.dueDate!).getTime());

  return (
    <div>
      {/* Hero */}
      <div className="bg-gradient-to-br from-marta-navy to-marta-blue p-8 text-white">
        <div className="text-sm text-blue-200 font-semibold tracking-wide uppercase">My Onboarding</div>
        {/*
          §10 #6 prohibits a bare percentage as the answer. The number is a progress hint; the
          blocker list below is what actually tells the intern what to do.
        */}
        <h1 className="font-archivo font-extrabold text-3xl mt-1">
          {caseData.readiness?.ready ? "You're all set" : `${caseData.readiness?.percentComplete ?? percent}% complete`}
        </h1>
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
        {/* §10 #6: what is outstanding, named. Replaces a percentage-only hero. */}
        <div>
          <div className="font-archivo font-bold text-base mb-3">What&apos;s left</div>
          <BlockerList
            readiness={caseData.readiness}
            showOwner={false}
            readyMessage="Everything's done — see you on your onboarding date."
          />
        </div>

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
          {actionError && (
            <div className="bg-red-50 border border-red-200 text-marta-red text-sm p-3 rounded-xl mb-3 flex items-start justify-between gap-3">
              <span>{actionError}</span>
              <button onClick={() => setActionError("")} aria-label="Dismiss" className="font-bold">×</button>
            </div>
          )}
          <div className="bg-white border border-marta-slate-200 rounded-2xl overflow-hidden">
            {documents.map((doc) => (
              <DocumentRow
                key={doc.id}
                doc={doc}
                canUpload
                canReview={false}
                onChanged={(updated) =>
                  setDocuments((prev) => prev.map((d) => (d.id === updated.id ? updated : d)))
                }
                onError={setActionError}
              />
            ))}
            {documents.length === 0 && (
              <div className="px-5 py-4 text-sm text-marta-slate-400">No documents required</div>
            )}
          </div>
        </div>

        {/* §1 Stage 2 acknowledgements. Nothing created these rows and nothing could sign one. */}
        {signatures.length > 0 && (
          <div>
            <div className="flex items-center justify-between mb-3">
              <div className="font-archivo font-bold text-base">Acknowledgements</div>
              <span className="text-xs text-marta-slate-400">
                {signatures.filter((sg) => sg.signed).length} of {signatures.length} signed
              </span>
            </div>
            <div className="bg-white border border-marta-slate-200 rounded-2xl overflow-hidden">
              {signatures.map((sg) => (
                <SignatureRow
                  key={sg.id}
                  signature={sg}
                  expectedName={caseData.internName}
                  canSign
                  onChanged={(updated) =>
                    setSignatures((prev) => prev.map((x) => (x.id === updated.id ? updated : x)))
                  }
                  onError={setActionError}
                />
              ))}
            </div>
          </div>
        )}

        {/* Onboarding Videos (§5.1) */}
        <div>
          <div className="flex items-center justify-between mb-3">
            <div>
              <div className="font-archivo font-bold text-base">Onboarding Videos</div>
              <div className="text-[11px] text-marta-slate-400">
                You confirm these yourself — we don&apos;t track playback.
              </div>
            </div>
            <span className="text-xs text-marta-slate-400">{requiredCompleted} of {requiredVideos.length} required confirmed</span>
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
                {/*
                  §5.1: "if you cannot verify watch-through from the player, record intern
                  self-attestation and label it as such in the UI rather than implying
                  verification you don't have." There is no player here and lastPositionSeconds
                  is always 0, so this is an attestation and says so — it previously showed a
                  play glyph and the word "Watched", implying a verification that never happened.
                */}
                {!v.watched && (
                  <button
                    onClick={() => markVideoComplete(v.code)}
                    className="text-xs font-semibold text-marta-blue hover:underline cursor-pointer"
                  >
                    I&apos;ve watched this
                  </button>
                )}
                {v.watched && (
                  <span className="text-[11px] font-bold px-2.5 py-0.5 rounded-md bg-green-50 text-marta-green"
                        title="Recorded from your own confirmation, not verified playback">
                    Self-confirmed
                  </span>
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
                Selected: {formatLocalDate(mySelection.sessionDate)} {mySelection.startTime?.slice(0, 5)} - {mySelection.endTime?.slice(0, 5)}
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
                      {/* Date-only value — new Date() here rendered the previous day. */}
                      {formatLocalDate(opt.sessionDate, { weekday: "long", month: "long", day: "numeric" })}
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
            <div className="font-archivo font-bold text-base">Your Tasks</div>
            <span className="text-xs text-marta-slate-400">{completedTasks} of {myTasks.length} done</span>
          </div>
          <div className="bg-white border border-marta-slate-200 rounded-2xl overflow-hidden">
            {myTasks.map((task, i) => (
              <div key={task.id} className={`flex items-center gap-3.5 px-5 py-3.5 ${i < myTasks.length - 1 ? "border-b border-marta-slate-100" : ""}`}>
                <div className={`w-5 h-5 rounded-full flex items-center justify-center text-xs ${
                  task.status === "COMPLETED" ? "bg-marta-green text-white" :
                  task.status === "IN_PROGRESS" ? "bg-marta-blue text-white" :
                  "border-2 border-marta-slate-300"
                }`}>
                  {task.status === "COMPLETED" ? "✓" : ""}
                </div>
                <div className="flex-1">
                  <div className={`text-sm ${task.status === "COMPLETED" ? "text-marta-slate-400 line-through" : ""}`}>{task.title}</div>
                  {/* No more startsWith("IT_") filtering — the code lives in its own column now. */}
                  {task.description && (
                    <div className="text-xs text-marta-slate-400 mt-0.5">{task.description}</div>
                  )}
                </div>
                {task.dueDate && (
                  <span className={`text-xs ${new Date(task.dueDate) < now ? "text-marta-red font-semibold" : "text-marta-slate-500"}`}>
                    Due {formatInstant(task.dueDate)}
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
            {myTasks.length === 0 && (
              <div className="px-5 py-4 text-sm text-marta-slate-400">Nothing for you to do here right now</div>
            )}
          </div>
        </div>

        {/*
          §1's one-line summary: everyone needs to see where an intern is in the process. These
          steps belong to other teams — visible so the intern knows what is in flight, read-only
          because they cannot action them and must not be nagged about them.
        */}
        {othersTasks.length > 0 && (
          <div>
            <div className="font-archivo font-bold text-base mb-3">Being handled for you</div>
            <div className="bg-white border border-marta-slate-200 rounded-2xl overflow-hidden">
              {othersTasks.map((task, i) => (
                <div key={task.id} className={`flex items-center gap-3.5 px-5 py-3 ${i < othersTasks.length - 1 ? "border-b border-marta-slate-100" : ""}`}>
                  <div className={`w-5 h-5 rounded-full flex items-center justify-center text-xs ${
                    task.status === "COMPLETED" ? "bg-marta-green text-white" : "border-2 border-marta-slate-200"
                  }`}>
                    {task.status === "COMPLETED" ? "✓" : ""}
                  </div>
                  <div className="flex-1 text-sm text-marta-slate-600">{task.title}</div>
                  <span className="text-[11px] font-semibold px-2 py-0.5 rounded bg-marta-slate-100 text-marta-slate-600">
                    {ownerLabel(task.ownerRole)}
                  </span>
                  <span className={`text-[11px] font-bold px-2.5 py-0.5 rounded-md ${
                    task.status === "COMPLETED" ? "bg-green-50 text-marta-green" : "bg-slate-50 text-marta-slate-500"
                  }`}>
                    {task.status === "COMPLETED" ? "Done" : "In progress"}
                  </span>
                </div>
              ))}
            </div>
          </div>
        )}

        {/* §4 lists POC name and email as required content on this screen. */}
        {caseData.pocName && (
          <div className="bg-white border border-marta-slate-200 rounded-2xl px-5 py-4">
            <div className="text-xs font-semibold uppercase tracking-wide text-marta-slate-400 mb-1">Your supervisor</div>
            <div className="text-sm font-semibold">{caseData.pocName}</div>
            {caseData.pocEmail && (
              <a href={`mailto:${caseData.pocEmail}`} className="text-sm text-marta-blue hover:underline">
                {caseData.pocEmail}
              </a>
            )}
          </div>
        )}
      </div>
    </div>
  );
}
