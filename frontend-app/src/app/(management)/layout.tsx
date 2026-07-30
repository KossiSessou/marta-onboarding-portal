import RequireCapability from "@/components/RequireCapability";

/** Case management is HR and ADMIN — expressed as the capability, not the role list. */
export default function ManagementLayout({ children }: { children: React.ReactNode }) {
  return <RequireCapability capability="CASE_EDIT">{children}</RequireCapability>;
}
