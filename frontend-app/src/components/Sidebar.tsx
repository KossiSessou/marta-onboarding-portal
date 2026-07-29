"use client";

import { useAuth } from "@/lib/auth-context";
import { usePathname } from "next/navigation";
import Link from "next/link";

const NAV_ITEMS = [
  { label: "Dashboard", href: "/dashboard", icon: "◧", roles: ["INTERN", "HR", "SERVICE_DESK", "POC", "ADMIN"] },
  { label: "My Onboarding", href: "/onboarding", icon: "◇", roles: ["INTERN"] },
  { label: "Cases", href: "/cases", icon: "▤", roles: ["HR", "ADMIN"] },
  { label: "Queue", href: "/queue", icon: "☰", roles: ["SERVICE_DESK"] },
  { label: "Orientation", href: "/orientation", icon: "◎", roles: ["HR", "ADMIN"] },
  { label: "Admin", href: "/admin", icon: "⚙", roles: ["ADMIN"] },
];

export default function Sidebar() {
  const { user, logout } = useAuth();
  const pathname = usePathname();

  if (!user) return null;

  const filtered = NAV_ITEMS.filter((item) => item.roles.includes(user.role));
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
