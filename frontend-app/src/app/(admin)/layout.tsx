import RequireCapability from "@/components/RequireCapability";

/**
 * spec §3 restricts "Manage users & templates" to ADMIN. This previously allowed HR, matching a
 * backend that also allowed HR — which together let any HR account create an ADMIN user.
 */
export default function AdminLayout({ children }: { children: React.ReactNode }) {
  return <RequireCapability capability="USER_MANAGE">{children}</RequireCapability>;
}
