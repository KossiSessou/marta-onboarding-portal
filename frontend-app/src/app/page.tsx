"use client";

import { useState } from "react";
import { useAuth } from "@/lib/auth-context";
import { useRouter } from "next/navigation";
import Link from "next/link";
import { api, errorMessage } from "@/lib/api";
import { homeFor } from "@/lib/navigation";

export default function HomePage() {
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);
  const [showForgot, setShowForgot] = useState(false);
  const [forgotEmail, setForgotEmail] = useState("");
  const [forgotSent, setForgotSent] = useState(false);
  const { login } = useAuth();
  const router = useRouter();

  const handleLogin = async (e?: React.FormEvent) => {
    if (e) e.preventDefault();
    setError("");
    setLoading(true);

    try {
      const signedIn = await login(email, password);
      // Each role has one home, and it is the screen where their job happens — an intern landing
      // on a dashboard that summarises /onboarding is a click they should not have to make.
      router.push(homeFor(signedIn.role));
    } catch (err: unknown) {
      setError(errorMessage(err, "Login failed"));
    } finally {
      setLoading(false);
    }
  };

  async function sendReset() {
    try {
      await api.post("/api/auth/forgot-password", { email: forgotEmail.trim() }, { noAuth: true });
    } catch {
      // Swallowed on purpose: reporting failure here would leak whether the address exists.
    } finally {
      setForgotSent(true);
    }
  }

  return (
    <div className="min-h-screen bg-marta-slate-100 flex flex-col justify-center items-center p-4">
      <div className="w-full max-w-md">
        {/* Main Card */}
        <div className="bg-white rounded-2xl shadow-xl p-8 border border-marta-slate-200">
          <div className="flex items-center gap-3.5 mb-6">
            <div className="w-12 h-12 rounded-xl bg-marta-orange flex items-center justify-center font-archivo font-extrabold text-white text-2xl shadow-md">
              M
            </div>
            <div>
              <div className="font-archivo font-extrabold text-marta-navy text-xl">MARTA</div>
              <div className="text-xs text-marta-slate-500 font-medium tracking-wide">Technology Onboarding Portal</div>
            </div>
          </div>

          <h1 className="font-archivo font-extrabold text-2xl text-marta-slate-900 mb-2">Sign in</h1>
          <p className="text-xs text-marta-slate-500 mb-6">
            Welcome! Enter your credentials to access your onboarding dashboard.
          </p>

          {error && (
            <div className="bg-red-50 border border-red-200 text-marta-red text-xs p-3.5 rounded-xl mb-5 font-semibold">
              {error}
            </div>
          )}

          <form onSubmit={(e) => handleLogin(e)} className="space-y-4">
            <div>
              <label className="block text-xs font-bold uppercase tracking-wider text-marta-slate-700 mb-1.5">
                Email Address
              </label>
              <input
                type="email"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                className="w-full px-4 py-3 border border-marta-slate-200 rounded-xl focus:outline-none focus:ring-2 focus:ring-marta-blue/30 focus:border-marta-blue text-sm transition-all"
                placeholder="you@marta.com"
                required
              />
            </div>
            <div>
              <label className="block text-xs font-bold uppercase tracking-wider text-marta-slate-700 mb-1.5">
                Password
              </label>
              <input
                type="password"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                className="w-full px-4 py-3 border border-marta-slate-200 rounded-xl focus:outline-none focus:ring-2 focus:ring-marta-blue/30 focus:border-marta-blue text-sm transition-all"
                placeholder="••••••••"
                required
              />
            </div>

            <button
              type="submit"
              disabled={loading}
              className="w-full bg-marta-orange hover:bg-marta-orange-dark text-white font-bold py-3.5 rounded-xl transition-all shadow-md hover:shadow-lg disabled:opacity-50 cursor-pointer text-sm"
            >
              {loading ? "Signing in..." : "Sign in"}
            </button>
          </form>

          {/* Recovery. The forgot-password endpoint existed with no way to reach it. */}
          <div className="mt-6 pt-5 border-t border-marta-slate-100 flex flex-wrap items-center justify-between gap-2 text-xs">
            <button
              type="button"
              onClick={() => setShowForgot(true)}
              className="text-marta-blue hover:text-marta-navy font-bold hover:underline cursor-pointer"
            >
              Forgot your password?
            </button>
            <Link href="/activate" className="text-marta-blue hover:text-marta-navy font-bold hover:underline">
              Have an activation code?
            </Link>
          </div>

          {showForgot && (
            <div className="mt-4 bg-marta-slate-50 rounded-xl p-4">
              <label htmlFor="forgot-email" className="block text-xs font-bold uppercase tracking-wider text-marta-slate-700 mb-1.5">
                Send a reset link
              </label>
              <div className="flex flex-wrap gap-2">
                <input
                  id="forgot-email" type="email" value={forgotEmail}
                  onChange={(e) => setForgotEmail(e.target.value)}
                  placeholder="you@marta.com"
                  className="flex-1 min-w-[12rem] px-3 py-2 border border-marta-slate-200 rounded-lg text-sm"
                />
                <button
                  type="button" onClick={sendReset} disabled={!forgotEmail.trim() || forgotSent}
                  className="text-xs font-bold px-4 py-2 rounded-lg bg-marta-blue text-white disabled:opacity-50 cursor-pointer"
                >
                  {forgotSent ? "Sent" : "Send link"}
                </button>
              </div>
              {/* Same message either way — the endpoint deliberately does not confirm whether an
                  address exists, and the UI must not undo that. */}
              {forgotSent && (
                <p className="text-[11px] text-marta-slate-500 mt-2">
                  If that address has an account, a reset link is on its way. It expires in an hour.
                </p>
              )}
            </div>
          )}
        </div>

        {/* How Onboarding Accounts Work */}
        <div className="mt-4 p-4 rounded-xl bg-blue-50/60 border border-blue-100 text-xs text-marta-slate-600 space-y-1.5">
          <div className="font-bold text-marta-navy flex items-center gap-1.5">
            <span>ℹ</span> How MARTA Accounts Work:
          </div>
          <p className="text-[11px] leading-relaxed text-marta-slate-500">
            • <strong>Interns:</strong> HR sends an activation link when your offer is recorded. Use it to set your password.
            <br />
            • <strong>Staff:</strong> an administrator creates your account under User Accounts. Sign in with your MARTA email, or reset your password above.
          </p>
        </div>
      </div>
    </div>
  );
}
