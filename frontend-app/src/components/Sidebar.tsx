"use client";

import { useAuth } from "@/lib/auth-context";
import { navFor } from "@/lib/navigation";
import { usePathname } from "next/navigation";
import Link from "next/link";

/**
 * Role navigation. Items come from the authored manifest in lib/navigation.ts, not from capability
 * overlap — see the note there for why those are different questions.
 */
export default function Sidebar({ onNavigate }: { onNavigate?: () => void }) {
  const { user, logout } = useAuth();
  const pathname = usePathname();

  if (!user) return null;

  const items = navFor(user.role);
  const initials = user.name.split(" ").map((n) => n[0]).join("").toUpperCase();

  return (
    <aside className="w-60 bg-marta-navy text-slate-300 flex flex-col shrink-0 h-full">
      <div className="p-5 flex items-center gap-3">
        <div className="w-9 h-9 rounded-lg bg-marta-orange flex items-center justify-center font-archivo font-extrabold text-white text-lg">M</div>
        <div className="leading-tight">
          <div className="font-archivo font-extrabold text-white text-sm">MARTA</div>
          <div className="text-[11px] text-slate-400 tracking-wide">Onboarding Portal</div>
        </div>
      </div>

      <nav aria-label="Main" className="flex-1 overflow-y-auto px-3">
        {items.map((item) => {
          // Exact match, or a child route. Startswith alone would light up "Cases" while on
          // "/cases-progress", which is a different screen for a different role.
          const active = pathname === item.href || pathname.startsWith(`${item.href}/`);
          return (
            <Link
              key={item.href}
              href={item.href}
              onClick={onNavigate}
              aria-current={active ? "page" : undefined}
              className={`flex items-center gap-3 px-3.5 py-2.5 rounded-lg text-sm mb-0.5 transition-colors ${
                active ? "bg-marta-orange text-white font-bold" : "text-slate-400 hover:bg-white/5 hover:text-white"
              }`}
            >
              <span className="text-base" aria-hidden="true">{item.icon}</span>
              {item.label}
            </Link>
          );
        })}
      </nav>

      <div className="p-4 border-t border-white/10 flex items-center gap-3">
        <div className="w-9 h-9 rounded-full bg-marta-orange text-white flex items-center justify-center text-xs font-bold shrink-0">
          {initials}
        </div>
        <div className="flex-1 leading-tight min-w-0">
          <div className="text-white text-[13px] font-semibold truncate">{user.name}</div>
          <div className="text-[11px] text-slate-400">{user.role.replace("_", " ")}</div>
        </div>
        <button onClick={logout} aria-label="Sign out"
          className="text-slate-400 hover:text-white text-sm cursor-pointer">
          <span aria-hidden="true">⎋</span>
        </button>
      </div>
    </aside>
  );
}
