"use client";

import { useAuth } from "@/lib/auth-context";
import { useRouter } from "next/navigation";
import { useEffect } from "react";

/**
 * Gate a route group on a server-issued capability rather than a hardcoded role list.
 *
 * The role literals this replaces were a third copy of the §3 matrix, alongside the backend's
 * Authorizer and AuthService.buildCapabilities — and they disagreed. Capabilities now come from
 * PermissionMatrix via /api/auth/me, so the UI hides exactly what the server would deny.
 *
 * This is presentation only. §3's rule stands: "the UI only hides what the policy would deny" —
 * every route still enforces server-side.
 */
export default function RequireCapability({
  capability,
  children,
}: {
  capability: string;
  children: React.ReactNode;
}) {
  const { user, loading, can } = useAuth();
  const router = useRouter();
  const allowed = can(capability);

  useEffect(() => {
    if (!loading && user && !allowed) {
      router.replace("/dashboard");
    }
  }, [user, loading, allowed, router]);

  if (loading || !user || !allowed) return null;
  return <>{children}</>;
}
