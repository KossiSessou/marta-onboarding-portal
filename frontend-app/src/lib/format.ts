/**
 * Display helpers shared across screens.
 *
 * Two bugs this exists to prevent:
 *
 * 1. `new Date("2026-05-18")` parses as UTC midnight, so `toLocaleDateString()` renders it as
 *    May 17 for any viewer west of Greenwich. Every date-only value from the API (LocalDate:
 *    internshipStartDate, sessionDate) must go through formatLocalDate.
 *
 * 2. Status colour maps were keyed on strings that are not CaseStatus values ("Documents",
 *    "COMPLETED"), so no key ever matched and every case rendered grey with a raw enum label.
 *    One map, keyed on the real enum, used everywhere.
 */

/** Parse a date-only "YYYY-MM-DD" as a local calendar date, not a UTC instant. */
export function parseLocalDate(iso: string): Date {
  const [y, m, d] = iso.split("-").map(Number);
  return new Date(y, m - 1, d);
}

export function formatLocalDate(
  iso: string | undefined,
  opts: Intl.DateTimeFormatOptions = { month: "short", day: "numeric", year: "numeric" }
): string {
  if (!iso) return "—";
  return parseLocalDate(iso).toLocaleDateString("en-US", opts);
}

/** For real instants (createdAt, dueDate) — these are timestamps, so Date parsing is correct. */
export function formatInstant(
  iso: string | undefined,
  opts: Intl.DateTimeFormatOptions = { month: "short", day: "numeric", year: "numeric" }
): string {
  if (!iso) return "—";
  return new Date(iso).toLocaleDateString("en-US", opts);
}

export const CASE_STATUS_META: Record<string, { label: string; className: string }> = {
  OFFER_ACCEPTED:        { label: "Offer accepted", className: "bg-slate-50 text-marta-slate-600" },
  DOCUMENTS:             { label: "Documents",      className: "bg-blue-50 text-marta-blue" },
  TECH_PREP:             { label: "Tech prep",      className: "bg-amber-50 text-marta-yellow" },
  ORIENTATION_SCHEDULED: { label: "Orientation",    className: "bg-purple-50 text-marta-purple" },
  ORIENTATION_COMPLETE:  { label: "Orientation done", className: "bg-purple-50 text-marta-purple" },
  COMPLETE:              { label: "Complete",       className: "bg-green-50 text-marta-green" },
  WITHDRAWN:             { label: "Withdrawn",      className: "bg-red-50 text-marta-red" },
};

export function caseStatusMeta(status: string) {
  return CASE_STATUS_META[status] ?? {
    label: status.replace(/_/g, " ").toLowerCase(),
    className: "bg-slate-50 text-marta-slate-500",
  };
}

export const OWNER_ROLE_LABEL: Record<string, string> = {
  INTERN: "Intern",
  HR: "HR",
  SERVICE_DESK: "Service Desk",
  POC: "Supervisor",
  ADMIN: "Admin",
};

export function ownerLabel(role: string | undefined): string {
  return role ? OWNER_ROLE_LABEL[role] ?? role : "—";
}
