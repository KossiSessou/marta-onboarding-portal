"use client";

import { useAuth } from "@/lib/auth-context";
import Sidebar from "@/components/Sidebar";
import { useRouter, usePathname } from "next/navigation";
import { useEffect } from "react";

const PUBLIC_PATHS = ["/", "/activate"];

export default function AppLayout({ children }: { children: React.ReactNode }) {
  const { user, loading } = useAuth();
  const router = useRouter();
  const pathname = usePathname();
  const isPublic = PUBLIC_PATHS.includes(pathname);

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

  // Public pages render without sidebar
  if (isPublic) {
    return <>{children}</>;
  }

  if (!user) return null;

  return (
    <div className="flex h-screen overflow-hidden">
      <Sidebar />
      <main className="flex-1 overflow-y-auto">{children}</main>
    </div>
  );
}
