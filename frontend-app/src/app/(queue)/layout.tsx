import RequireRole from "@/components/RequireRole";

export default function QueueLayout({ children }: { children: React.ReactNode }) {
  return <RequireRole roles={["SERVICE_DESK"]}>{children}</RequireRole>;
}
