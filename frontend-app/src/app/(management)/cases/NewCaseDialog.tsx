"use client";

import { useEffect, useState } from "react";
import { api, CaseResponse, CreateCaseRequest, User, errorMessage, fieldErrorsOf } from "@/lib/api";
import FieldError, { errorBanner } from "@/components/FieldError";

/**
 * §1 Stage 1, step 3: "HR receives the signed offer and records the acceptance in the portal.
 * This is the first moment the portal knows the intern exists."
 *
 * This screen did not exist. The "+ New case" button had no onClick and there was no form or
 * route anywhere, so the canonical flow could not be started at all — which made every §10
 * criterion downstream unreachable.
 *
 * No priority field and no due date: §1–§6 never mention priority, and BR-03 derives every
 * deadline from internshipStartDate rather than having anyone type one.
 */
/** Fields this form renders an input and a FieldError for. */
const RENDERED_FIELDS = ["internId", "name", "email", "internshipStartDate", "offerAcceptedAt"];

export default function NewCaseDialog({
  onClose,
  onCreated,
}: {
  onClose: () => void;
  onCreated: (created: CaseResponse) => void;
}) {
  const [interns, setInterns] = useState<User[]>([]);
  const [supervisors, setSupervisors] = useState<User[]>([]);
  const [loadingPeople, setLoadingPeople] = useState(true);

  const [mode, setMode] = useState<"existing" | "invite">("existing");
  const [internId, setInternId] = useState("");
  const [inviteName, setInviteName] = useState("");
  const [inviteEmail, setInviteEmail] = useState("");

  const [school, setSchool] = useState("");
  const [department, setDepartment] = useState("");
  const [startDate, setStartDate] = useState("");
  const [endDate, setEndDate] = useState("");
  const [pocUserId, setPocUserId] = useState("");
  const [acceptedOn, setAcceptedOn] = useState(() => new Date().toISOString().slice(0, 10));

  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState("");
  // Field name → message, straight from the server's bean validation.
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});

  useEffect(() => {
    Promise.all([
      api.get<User[]>("/api/users/interns").catch(() => []),
      api.get<User[]>("/api/users/supervisors").catch(() => []),
    ])
      .then(([i, s]) => {
        setInterns(i);
        setSupervisors(s);
        if (i.length === 0) setMode("invite");
      })
      .finally(() => setLoadingPeople(false));
  }, []);

  const canSubmit =
    !submitting &&
    !!startDate &&
    !!acceptedOn &&
    (mode === "existing" ? !!internId : !!inviteName.trim() && !!inviteEmail.trim());

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    setError("");
    setFieldErrors({});
    setSubmitting(true);

    try {
      // Inviting creates the account in INVITED status and sends the one activation email
      // (§1 Stage 1 step 4). The case is then opened against it.
      let resolvedInternId = internId;
      if (mode === "invite") {
        const invited = await api.post<User>("/api/users/interns", {
          name: inviteName.trim(),
          email: inviteEmail.trim(),
        });
        resolvedInternId = invited.id;
      }

      const body: CreateCaseRequest = {
        title: `Onboarding — ${mode === "invite" ? inviteName.trim() : internName(resolvedInternId)}`,
        internId: resolvedInternId,
        school: school.trim() || undefined,
        department: department.trim() || undefined,
        internshipStartDate: startDate,
        internshipEndDate: endDate || undefined,
        pocUserId: pocUserId || undefined,
        // Date-only input, but the server records an instant.
        offerAcceptedAt: new Date(`${acceptedOn}T12:00:00`).toISOString(),
      };

      const created = await api.post<CaseResponse>("/api/cases", body);
      onCreated(created);
    } catch (err: unknown) {
      // Surfaced, not console.error'd: BR-02 rejects a second active case for the same intern
      // and HR needs to see why.
      const fields = fieldErrorsOf(err);
      setFieldErrors(fields);
      // Never claim a highlight the form cannot show — see errorBanner.
      setError(errorBanner(fields, RENDERED_FIELDS, errorMessage(err, "Could not record this acceptance")));
    } finally {
      setSubmitting(false);
    }
  }

  function internName(id: string) {
    return interns.find((i) => i.id === id)?.name ?? "intern";
  }

  const label = "block text-xs font-semibold text-marta-slate-600 mb-1";

  /** Invalid fields get a red border as well as the message — never colour alone (§7). */
  function fieldClass(name?: string) {
    const invalid = name ? Boolean(fieldErrors[name]) : false;
    return `w-full px-3 py-2 border rounded-lg text-sm focus:outline-none focus:ring-2 ${
      invalid
        ? "border-marta-red focus:ring-marta-red/30"
        : "border-marta-slate-200 focus:ring-marta-blue/30 focus:border-marta-blue"
    }`;
  }
  const field = fieldClass();


  return (
    <div
      className="fixed inset-0 bg-black/40 flex items-start sm:items-center justify-center p-4 z-50 overflow-y-auto"
      role="dialog"
      aria-modal="true"
      aria-labelledby="new-case-title"
      onKeyDown={(e) => e.key === "Escape" && onClose()}
    >
      <div className="bg-white rounded-2xl shadow-xl w-full max-w-lg p-6 my-8">
        <div className="flex items-start justify-between mb-1">
          <h2 id="new-case-title" className="font-archivo font-extrabold text-xl text-marta-slate-900">
            Record offer acceptance
          </h2>
          <button onClick={onClose} aria-label="Close" className="text-marta-slate-400 hover:text-marta-slate-600 font-bold text-lg leading-none">
            ×
          </button>
        </div>
        <p className="text-xs text-marta-slate-500 mb-5">
          Opens the intern&apos;s case and starts setup. Deadlines are derived from the start date.
        </p>

        {error && (
          <div className="bg-red-50 border border-red-200 text-marta-red text-xs p-3 rounded-xl mb-4 font-semibold">
            {error}
          </div>
        )}

        <form onSubmit={handleSubmit} className="space-y-4">
          <fieldset>
            <legend className={label}>Intern</legend>
            <div className="flex gap-2 mb-2">
              <button
                type="button"
                onClick={() => setMode("existing")}
                disabled={interns.length === 0}
                className={`text-xs font-bold px-3 py-1.5 rounded-lg border ${
                  mode === "existing"
                    ? "bg-marta-blue text-white border-marta-blue"
                    : "bg-white text-marta-slate-600 border-marta-slate-200 disabled:opacity-40"
                }`}
              >
                Existing
              </button>
              <button
                type="button"
                onClick={() => setMode("invite")}
                className={`text-xs font-bold px-3 py-1.5 rounded-lg border ${
                  mode === "invite"
                    ? "bg-marta-blue text-white border-marta-blue"
                    : "bg-white text-marta-slate-600 border-marta-slate-200"
                }`}
              >
                Invite new
              </button>
            </div>

            {mode === "existing" ? (
              <>
              <select value={internId} onChange={(e) => setInternId(e.target.value)}
                aria-invalid={Boolean(fieldErrors.internId)} className={fieldClass("internId")}>
                <option value="">
                  {loadingPeople ? "Loading interns…" : "Select an intern"}
                </option>
                {interns.map((i) => (
                  <option key={i.id} value={i.id}>
                    {i.name} — {i.email}
                  </option>
                ))}
              </select>
              <FieldError message={fieldErrors.internId} />
              </>
            ) : (
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <div>
                  <input
                    type="text" value={inviteName} onChange={(e) => setInviteName(e.target.value)}
                    aria-label="Intern full name" aria-invalid={Boolean(fieldErrors.name)}
                    placeholder="Full name" className={fieldClass("name")}
                  />
                  <FieldError message={fieldErrors.name} />
                </div>
                <div>
                  <input
                    type="email" value={inviteEmail} onChange={(e) => setInviteEmail(e.target.value)}
                    aria-label="Intern email" aria-invalid={Boolean(fieldErrors.email)}
                    placeholder="personal@email.com" className={fieldClass("email")}
                  />
                  <FieldError message={fieldErrors.email} />
                </div>
                <p className="text-[11px] text-marta-slate-400 sm:col-span-2">
                  They receive one activation email to set a password.
                </p>
              </div>
            )}
          </fieldset>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div>
              <label htmlFor="nc-school" className={label}>School</label>
              <input id="nc-school" type="text" value={school} onChange={(e) => setSchool(e.target.value)} className={field} />
            </div>
            <div>
              <label htmlFor="nc-dept" className={label}>Department</label>
              <input id="nc-dept" type="text" value={department} onChange={(e) => setDepartment(e.target.value)} className={field} />
            </div>
            <div>
              <label htmlFor="nc-start" className={label}>Internship start *</label>
              <input id="nc-start" type="date" required value={startDate}
                onChange={(e) => setStartDate(e.target.value)}
                aria-invalid={Boolean(fieldErrors.internshipStartDate)}
                className={fieldClass("internshipStartDate")} />
              <FieldError message={fieldErrors.internshipStartDate} />
            </div>
            <div>
              <label htmlFor="nc-end" className={label}>Internship end</label>
              <input id="nc-end" type="date" value={endDate} onChange={(e) => setEndDate(e.target.value)} className={field} />
            </div>
            <div>
              <label htmlFor="nc-poc" className={label}>Supervisor (POC)</label>
              <select id="nc-poc" value={pocUserId} onChange={(e) => setPocUserId(e.target.value)} className={field}>
                <option value="">Unassigned</option>
                {supervisors.map((s) => (
                  <option key={s.id} value={s.id}>{s.name}</option>
                ))}
              </select>
            </div>
            <div>
              <label htmlFor="nc-accepted" className={label}>Offer accepted on *</label>
              <input id="nc-accepted" type="date" required value={acceptedOn}
                onChange={(e) => setAcceptedOn(e.target.value)}
                aria-invalid={Boolean(fieldErrors.offerAcceptedAt)}
                className={fieldClass("offerAcceptedAt")} />
              <FieldError message={fieldErrors.offerAcceptedAt} />
            </div>
          </div>

          <div className="pt-2 flex items-center justify-end gap-3">
            <button type="button" onClick={onClose}
              className="px-4 py-2 rounded-lg text-sm font-semibold text-marta-slate-600 hover:bg-marta-slate-100">
              Cancel
            </button>
            <button type="submit" disabled={!canSubmit}
              className="bg-marta-orange hover:bg-marta-orange-dark text-white font-bold text-sm px-5 py-2 rounded-lg disabled:opacity-50">
              {submitting ? "Recording…" : "Record acceptance"}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
