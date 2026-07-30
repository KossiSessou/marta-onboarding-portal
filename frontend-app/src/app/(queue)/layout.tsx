import RequireCapability from "@/components/RequireCapability";

/**
 * The Service Desk queue. Gated on MARK_SETUP, so HR and ADMIN — who also hold it per §3 — can
 * reach the queue too, rather than being locked out by a literal SERVICE_DESK role check.
 */
export default function QueueLayout({ children }: { children: React.ReactNode }) {
  return <RequireCapability capability="MARK_SETUP">{children}</RequireCapability>;
}
