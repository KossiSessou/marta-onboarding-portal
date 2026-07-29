"use client";

import { useState } from "react";
import { useAuth } from "@/lib/auth-context";
import { useRouter } from "next/navigation";
import Link from "next/link";

export default function HomePage() {
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);
  const { login } = useAuth();
  const router = useRouter();

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError("");
    setLoading(true);
    try {
      await login(email, password);
      router.push("/dashboard");
    } catch (err: any) {
      setError(err.message || "Login failed");
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="min-h-screen bg-marta-slate-100 flex items-center justify-center p-4">
      <div className="w-full max-w-md">
        <div className="bg-white rounded-2xl shadow-lg p-8">
          <div className="flex items-center gap-3 mb-8">
            <div className="w-12 h-12 rounded-xl bg-marta-orange flex items-center justify-center font-archivo font-extrabold text-white text-2xl">M</div>
            <div>
              <div className="font-archivo font-extrabold text-marta-navy text-xl">MARTA</div>
              <div className="text-sm text-marta-slate-500">Technology Onboarding Portal</div>
            </div>
          </div>
          <h1 className="font-archivo font-extrabold text-2xl text-marta-slate-900 mb-6">Sign in</h1>
          {error && <div className="bg-red-50 text-marta-red text-sm p-3 rounded-lg mb-4">{error}</div>}
          <form onSubmit={handleSubmit} className="space-y-4">
            <div>
              <label className="block text-sm font-semibold text-marta-slate-700 mb-1">Email</label>
              <input
                type="email"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                className="w-full px-4 py-3 border border-marta-slate-200 rounded-lg focus:outline-none focus:ring-2 focus:ring-marta-blue/30 focus:border-marta-blue text-sm"
                placeholder="you@marta.com"
                required
              />
            </div>
            <div>
              <label className="block text-sm font-semibold text-marta-slate-700 mb-1">Password</label>
              <input
                type="password"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                className="w-full px-4 py-3 border border-marta-slate-200 rounded-lg focus:outline-none focus:ring-2 focus:ring-marta-blue/30 focus:border-marta-blue text-sm"
                placeholder="••••••••"
                required
              />
            </div>
            <button
              type="submit"
              disabled={loading}
              className="w-full bg-marta-orange hover:bg-marta-orange-dark text-white font-bold py-3 rounded-lg transition-colors disabled:opacity-50"
            >
              {loading ? "Signing in..." : "Sign in"}
            </button>
          </form>
          <div className="mt-6 flex items-center justify-between text-sm">
            <Link href="/activate" className="text-marta-blue hover:text-marta-blue-dark font-semibold">
              Activate account
            </Link>
            <a href="#" className="text-marta-slate-400 hover:text-marta-slate-600">Forgot password?</a>
          </div>
        </div>
      </div>
    </div>
  );
}
