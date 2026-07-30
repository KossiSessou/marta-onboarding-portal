import RequireCapability from "@/components/RequireCapability";

/**
 * The PII-free progress view (§3.1 CASE_VIEW_PROGRESS).
 *
 * A separate route group from (management) on purpose: /cases/* requires CASE_EDIT, so Service Desk
 * and POC could never open a case at all. They could list every case and then 403 on each one.
 */
export default function ProgressLayout({ children }: { children: React.ReactNode }) {
  return <RequireCapability capability="CASE_VIEW_PROGRESS">{children}</RequireCapability>;
}
