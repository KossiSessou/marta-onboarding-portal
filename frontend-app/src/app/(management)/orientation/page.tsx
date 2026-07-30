"use client";

import { useEffect, useState } from "react";
import { api, OrientationResponse, OnboardingDateOptionResponse } from "@/lib/api";
import { useAuth } from "@/lib/auth-context";
import { formatLocalDate } from "@/lib/format";

export default function OrientationPage() {
  const { can } = useAuth();
  const [items, setItems] = useState<OrientationResponse[]>([]);
  const [dateOptions, setDateOptions] = useState<OnboardingDateOptionResponse[]>([]);
  const [loading, setLoading] = useState(true);
  const [showNewDate, setShowNewDate] = useState(false);
  const [newDate, setNewDate] = useState({ sessionDate: "", startTime: "09:00", endTime: "12:00", location: "MARTA HQ, Room 200", capacity: 30 });

  useEffect(() => {
    Promise.all([
      api.get<OrientationResponse[]>("/api/orientation/active").catch(() => []),
      api.get<OnboardingDateOptionResponse[]>("/api/onboarding-dates/options").catch(() => []),
    ])
      .then(([ori, dates]) => { setItems(ori); setDateOptions(dates); })
      .finally(() => setLoading(false));
  }, []);

  if (loading) return <div className="p-6 sm:p-10 text-marta-slate-500">Loading...</div>;

  const toggleItem = async (id: string, field: string, value: boolean) => {
    try {
      await api.patch(`/api/orientation/${id}`, { [field]: value });
      setItems((prev) => prev.map((item) => item.id === id ? { ...item, [field]: value } : item));
    } catch (e) {
      console.error(e);
    }
  };

  const togglePublish = async (optionId: string, published: boolean) => {
    try {
      const res = await api.patch<OnboardingDateOptionResponse>(
        `/api/onboarding-dates/options/${optionId}/publish?published=${published}`
      );
      setDateOptions((prev) => prev.map((o) => o.id === optionId ? res : o));
    } catch (e) {
      console.error(e);
    }
  };

  const createOption = async () => {
    try {
      const res = await api.post<OnboardingDateOptionResponse>("/api/onboarding-dates/options", {
        sessionDate: newDate.sessionDate,
        startTime: newDate.startTime,
        endTime: newDate.endTime,
        location: newDate.location,
        capacity: newDate.capacity,
      });
      setDateOptions((prev) => [...prev, res]);
      setShowNewDate(false);
      setNewDate({ sessionDate: "", startTime: "09:00", endTime: "12:00", location: "MARTA HQ, Room 200", capacity: 30 });
    } catch (e) {
      console.error(e);
    }
  };

  return (
    <div className="p-6 sm:p-10">
      {/* Onboarding Date Options (§5.2) */}
      <div className="mb-8">
        <div className="flex items-center justify-between mb-4">
          <div>
            <h1 className="font-archivo font-extrabold text-2xl">Onboarding Dates</h1>
            <div className="text-sm text-marta-slate-500 mt-0.5">Publish date options for interns to select</div>
          </div>
          {can("PUBLISH_DATE") && (
            <button
              onClick={() => setShowNewDate(!showNewDate)}
              className="text-xs font-bold px-4 py-2 rounded-lg bg-marta-blue text-white hover:bg-marta-navy cursor-pointer"
            >
              {showNewDate ? "Cancel" : "+ New Date"}
            </button>
          )}
        </div>

        {showNewDate && (
          <div className="bg-white border border-marta-slate-200 rounded-2xl p-5 mb-4">
            <div className="grid grid-cols-2 md:grid-cols-4 gap-4 mb-4">
              <div>
                <label className="text-xs font-semibold text-marta-slate-600 block mb-1">Date</label>
                <input type="date" value={newDate.sessionDate} onChange={(e) => setNewDate({ ...newDate, sessionDate: e.target.value })}
                  className="w-full text-sm border border-marta-slate-200 rounded-lg px-3 py-2" />
              </div>
              <div>
                <label className="text-xs font-semibold text-marta-slate-600 block mb-1">Start Time</label>
                <input type="time" value={newDate.startTime} onChange={(e) => setNewDate({ ...newDate, startTime: e.target.value })}
                  className="w-full text-sm border border-marta-slate-200 rounded-lg px-3 py-2" />
              </div>
              <div>
                <label className="text-xs font-semibold text-marta-slate-600 block mb-1">End Time</label>
                <input type="time" value={newDate.endTime} onChange={(e) => setNewDate({ ...newDate, endTime: e.target.value })}
                  className="w-full text-sm border border-marta-slate-200 rounded-lg px-3 py-2" />
              </div>
              <div>
                <label className="text-xs font-semibold text-marta-slate-600 block mb-1">Capacity</label>
                <input type="number" value={newDate.capacity} onChange={(e) => setNewDate({ ...newDate, capacity: parseInt(e.target.value) || 30 })}
                  className="w-full text-sm border border-marta-slate-200 rounded-lg px-3 py-2" />
              </div>
            </div>
            <div className="mb-4">
              <label className="text-xs font-semibold text-marta-slate-600 block mb-1">Location</label>
              <input type="text" value={newDate.location} onChange={(e) => setNewDate({ ...newDate, location: e.target.value })}
                className="w-full text-sm border border-marta-slate-200 rounded-lg px-3 py-2" />
            </div>
            <button onClick={createOption} disabled={!newDate.sessionDate}
              className="text-xs font-bold px-4 py-2 rounded-lg bg-marta-blue text-white hover:bg-marta-navy disabled:opacity-50 cursor-pointer">
              Create Date Option
            </button>
          </div>
        )}

        <div className="bg-white border border-marta-slate-200 rounded-2xl overflow-hidden">
          {dateOptions.map((opt, i) => (
            <div key={opt.id} className={`flex items-center gap-4 px-6 py-4 ${i < dateOptions.length - 1 ? "border-b border-marta-slate-100" : ""}`}>
              <div className="flex-1">
                <div className="text-sm font-semibold">
                  {formatLocalDate(opt.sessionDate, { weekday: "long", month: "long", day: "numeric", year: "numeric" })}
                </div>
                <div className="text-xs text-marta-slate-400 mt-0.5">
                  {opt.startTime?.slice(0, 5)} - {opt.endTime?.slice(0, 5)} · {opt.location} · {opt.selectedCount}/{opt.capacity} selected
                </div>
              </div>
              <span className={`text-[11px] font-bold px-2.5 py-0.5 rounded-md ${
                opt.published ? "bg-green-50 text-marta-green" : "bg-marta-slate-100 text-marta-slate-500"
              }`}>
                {opt.published ? "Published" : "Draft"}
              </span>
              {can("PUBLISH_DATE") && (
                <button
                  onClick={() => togglePublish(opt.id, !opt.published)}
                  className={`text-xs font-bold px-3 py-1.5 rounded-lg border cursor-pointer ${
                    opt.published
                      ? "bg-white text-marta-slate-600 border-marta-slate-200 hover:border-marta-red hover:text-marta-red"
                      : "bg-marta-blue text-white border-marta-blue hover:bg-marta-navy"
                  }`}
                >
                  {opt.published ? "Unpublish" : "Publish"}
                </button>
              )}
            </div>
          ))}
          {dateOptions.length === 0 && (
            <div className="px-6 py-10 text-center text-sm text-marta-slate-400">No date options created yet</div>
          )}
        </div>
      </div>

      {/* Day-of Orientation Checklist (existing) */}
      <div>
        <div className="mb-4">
          <h2 className="font-archivo font-extrabold text-2xl">Day-of Checklist</h2>
          <div className="text-sm text-marta-slate-500 mt-0.5">Record day-of steps for orientation sessions</div>
        </div>

        <div className="bg-white border border-marta-slate-200 rounded-2xl overflow-hidden">
          {items.map((item, i) => (
            <div key={item.id} className={`px-6 py-5 ${i < items.length - 1 ? "border-b border-marta-slate-100" : ""}`}>
              <div className="flex items-center justify-between mb-3">
                <div>
                  <div className="font-semibold text-sm">{item.internName}</div>
                  <div className="text-xs text-marta-slate-400">{item.cohortName}</div>
                </div>
                <span className={`text-[11px] font-bold px-2.5 py-0.5 rounded-md ${
                  item.status === "COMPLETED" ? "bg-green-50 text-marta-green" :
                  item.status === "IN_PROGRESS" ? "bg-blue-50 text-marta-blue" :
                  "bg-marta-slate-100 text-marta-slate-500"
                }`}>{item.status}</span>
              </div>
              <div className="flex gap-3">
                {[
                  { field: "photoTaken", label: "Photo", checked: item.photoTaken },
                  { field: "badgeIssued", label: "Badge", checked: item.badgeIssued },
                  { field: "laptopIssued", label: "Laptop", checked: item.laptopIssued },
                  { field: "credentialsProvisioned", label: "Credentials", checked: item.credentialsProvisioned },
                ].map((chip) => (
                  <button
                    key={chip.field}
                    onClick={() => toggleItem(item.id, chip.field, !chip.checked)}
                    disabled={!can("RECORD_DAY_OF")}
                    className={`text-xs font-bold px-3 py-1.5 rounded-lg border transition-colors ${
                      chip.checked
                        ? "bg-marta-green text-white border-marta-green"
                        : "bg-white text-marta-slate-600 border-marta-slate-200 hover:border-marta-blue"
                    } disabled:opacity-50 disabled:cursor-not-allowed`}
                  >
                    {chip.label}
                  </button>
                ))}
              </div>
            </div>
          ))}
          {items.length === 0 && (
            <div className="px-6 py-10 text-center text-sm text-marta-slate-400">No orientation sessions scheduled</div>
          )}
        </div>
      </div>
    </div>
  );
}
