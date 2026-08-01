"use client";

import { useAuth } from "@/lib/auth-context";
import Sidebar from "@/components/Sidebar";
import Inbox from "@/components/Inbox";
import { useRouter, usePathname } from "next/navigation";
import { useEffect, useState } from "react";

const PUBLIC_PATHS = ["/", "/activate", "/reset-password"];

/**
 * Authenticated shell: nav, header, content.
 *
 * The sidebar is a drawer below `md`. It used to be a fixed `w-60`, always rendered, which left
 * 120 px of content on a 360 px screen — below §7's stated minimum width, on the device the intern
 * is most likely to be using.
 *
 * The header exists to anchor the two things that need a fixed home: the nav toggle and the inbox.
 */
export default function AppLayout({ children }: { children: React.ReactNode }) {
  const { user, loading } = useAuth();
  const router = useRouter();
  const pathname = usePathname();
  const isPublic = PUBLIC_PATHS.includes(pathname);
  // Tracks *which* path the drawer was opened on, rather than a bare boolean. A route change then
  // closes it by derivation instead of by a setState in an effect.
  const [navOpenFor, setNavOpenFor] = useState<string | null>(null);
  const navOpen = navOpenFor === pathname;

  useEffect(() => {
    if (!loading && !user && !isPublic) {
      router.push("/");
    }
  }, [user, loading, router, isPublic]);

  if (loading) {
    return (
      <div className="flex items-center justify-center h-screen bg-marta-slate-100">
        <div className="text-marta-navy font-archivo font-bold text-lg">Loading...</div>
      </div>
    );
  }

  // Public pages render without the shell
  if (isPublic) {
    return <>{children}</>;
  }

  if (!user) return null;

  return (
    <div className="flex h-screen overflow-hidden">
      {/* Permanent from md up. */}
      <div className="hidden md:flex">
        <Sidebar />
      </div>

      {/* Drawer below md. */}
      {navOpen && (
        <>
          <div
            className="md:hidden fixed inset-0 bg-black/40 z-40"
            onClick={() => setNavOpenFor(null)}
            aria-hidden="true"
          />
          <div className="md:hidden fixed inset-y-0 left-0 z-50 flex">
            <Sidebar onNavigate={() => setNavOpenFor(null)} />
          </div>
        </>
      )}

      <div className="flex-1 flex flex-col overflow-hidden">
        <header className="flex items-center justify-between gap-3 px-4 sm:px-6 h-14 bg-white border-b border-marta-slate-200 shrink-0">
          <button
            onClick={() => setNavOpenFor(pathname)}
            aria-label="Open navigation"
            aria-expanded={navOpen}
            className="md:hidden w-9 h-9 rounded-lg hover:bg-marta-slate-100 flex items-center justify-center cursor-pointer"
          >
            <span aria-hidden="true" className="text-lg">☰</span>
          </button>

          {/* Keeps the inbox right-aligned once the toggle is hidden at md and up. */}
          <div className="flex-1" />

          <Inbox />
        </header>

        <main className="flex-1 overflow-y-auto">{children}</main>
      </div>
    </div>
  );
}
