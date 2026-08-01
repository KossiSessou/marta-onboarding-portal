"use client";

import AuditTrail from "@/components/AuditTrail";

/**
 * The global audit trail. §3 grants "View audit log" to HR and ADMIN.
 *
 * The per-case view on case detail is the more useful one day to day; this exists for the
 * cross-case question ("who changed what this week") and for anyone auditing the system itself.
 */
export default function AuditPage() {
  return (
    <div className="p-6 sm:p-10">
      <header className="mb-6">
        <h1 className="font-archivo font-extrabold text-2xl">Audit Log</h1>
        <p className="text-sm text-marta-slate-500 mt-0.5">
          Every state change, newest first. Append-only — entries cannot be edited or removed.
        </p>
      </header>
      <AuditTrail />
    </div>
  );
}
