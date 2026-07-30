"use client";

import { useAuth } from "@/lib/auth-context";
import { usePathname } from "next/navigation";
import Link from "next/link";

/**
 * Nav driven by server-issued capabilities, not hardcoded role lists.
 *
 * The role arrays this replaces were the third copy of the §3 matrix and disagreed with the
 * other two — notably granting HR "User Accounts", which §3 reserves for ADMIN. `capability:
 * null` means "any signed-in user".
 */
const NAV_ITEMS: { label: string; href: string; icon: string; capability: string | null }[] = [
  { label: "Dashboard", href: "/dashboard", icon: "◧", capability: null },
  { label: "My Onboarding", href: "/onboarding", icon: "◇", capability: "WATCH_VIDEO" },
  { label: "Cases", href: "/cases", icon: "▤", capability: "CASE_EDIT" },
  { label: "My Interns", href: "/my-interns", icon: "◫", capability: "MARK_PREP" },
  { label: "Queue", href: "/queue", icon: "☰", capability: "MARK_SETUP" },
  { label: "Orientation", href: "/orientation", icon: "◎", capability: "RECORD_DAY_OF" },
  { label: "User Accounts", href: "/admin", icon: "⚙", capability: "USER_MANAGE" },
];

export default function Sidebar() {
  const { user, logout, can } = useAuth();
  const pathname = usePathname();

  if (!user) return null;

  const filtered = NAV_ITEMS.filter((item) => item.capability === null || can(item.capability));
  const initials = user.name.split(" ").map((n) => n[0]).join("").toUpperCase();

  return (
    <aside className="w-60 bg-marta-navy text-slate-300 flex flex-col shrink-0">
      <div className="p-5 flex items-center gap-3">
        <div className="w-9 h-9 rounded-lg bg-marta-orange flex items-center justify-center font-archivo font-extrabold text-white text-lg">M</div>
        <div className="leading-tight">
          <div className="font-archivo font-extrabold text-white text-sm">MARTA</div>
          <div className="text-[11px] text-slate-400 tracking-wide">Onboarding Portal</div>
        </div>
      </div>
      <nav className="flex-1 overflow-y-auto px-3">
        {filtered.map((item) => {
          const active = pathname.startsWith(item.href);
          return (
            <Link
              key={item.href}
              href={item.href}
              className={`flex items-center gap-3 px-3.5 py-2.5 rounded-lg text-sm mb-0.5 transition-colors ${
                active ? "bg-marta-orange text-white font-bold" : "text-slate-400 hover:bg-white/5 hover:text-white"
              }`}
            >
              <span className="text-base">{item.icon}</span>
              {item.label}
            </Link>
          );
        })}
      </nav>
      <div className="p-4 border-t border-white/10 flex items-center gap-3">
        <div className="w-9 h-9 rounded-full bg-marta-orange text-white flex items-center justify-center text-xs font-bold">{initials}</div>
        <div className="flex-1 leading-tight">
          <div className="text-white text-[13px] font-semibold">{user.name}</div>
          <div className="text-[11px] text-slate-400">{user.role}</div>
        </div>
        <button onClick={logout} className="text-slate-400 hover:text-white text-sm cursor-pointer">⎋</button>
      </div>
    </aside>
  );
}
