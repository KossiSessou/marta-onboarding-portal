import RequireRole from "@/components/RequireRole";

export default function ManagementLayout({ children }: { children: React.ReactNode }) {
  return <RequireRole roles={["HR", "ADMIN"]}>{children}</RequireRole>;
}
