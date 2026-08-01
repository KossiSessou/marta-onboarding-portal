import { OwnerRole } from "@/lib/api";

/**
 * Navigation, authored per role.
 *
 * Nav used to be derived from capabilities: each item declared a capability and appeared for
 * anyone holding it. That conflates two different questions. Capability answers *may this user do
 * it* — the right question for authorization. Nav answers *is this part of this user's job* — and
 * the answers differ. HR holds MARK_SETUP so they can clear a step in an emergency, which is not a
 * reason to put the Service Desk queue in HR's sidebar. Derived nav gave HR five items, two of them
 * other people's screens.
 *
 * Capability still guards every route (see the RequireCapability layouts). It has simply stopped
 * being the reason an item is listed.
 */

export interface NavItem {
  label: string;
  href: string;
  icon: string;
}

/** Where each role lands after sign-in: the screen where they actually work (P1). */
export const HOME_BY_ROLE: Record<string, string> = {
  INTERN: "/onboarding",
  HR: "/dashboard",
  SERVICE_DESK: "/queue",
  POC: "/my-interns",
  ADMIN: "/dashboard",
};

export function homeFor(role: string | undefined): string {
  if (!role) return "/dashboard";
  return HOME_BY_ROLE[role] ?? "/dashboard";
}

const INTERN: NavItem[] = [
  { label: "My Onboarding", href: "/onboarding", icon: "◇" },
];

const HR: NavItem[] = [
  { label: "Dashboard", href: "/dashboard", icon: "◧" },
  { label: "Cases", href: "/cases", icon: "▤" },
  { label: "Review Queue", href: "/review", icon: "✓" },
  { label: "Onboarding Dates", href: "/orientation", icon: "◎" },
  { label: "Audit Log", href: "/audit", icon: "❐" },
];

const SERVICE_DESK: NavItem[] = [
  { label: "My Queue", href: "/queue", icon: "☰" },
  { label: "Cases", href: "/cases-progress", icon: "▤" },
];

const POC: NavItem[] = [
  { label: "My Interns", href: "/my-interns", icon: "◫" },
];

/** §2: "ADMIN — Manages users and templates. Superset of HR." */
const ADMIN: NavItem[] = [
  ...HR,
  { label: "User Accounts", href: "/admin", icon: "⚙" },
  { label: "Delivery Log", href: "/delivery", icon: "✉" },
];

const NAV_BY_ROLE: Record<string, NavItem[]> = {
  INTERN,
  HR,
  SERVICE_DESK,
  POC,
  ADMIN,
};

export function navFor(role: OwnerRole | string | undefined): NavItem[] {
  if (!role) return [];
  return NAV_BY_ROLE[role] ?? [];
}
