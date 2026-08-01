"use client";

import { useState } from "react";
import { api, AuthResponse, setTokens, setUser, toUser, errorMessage, fieldErrorsOf } from "@/lib/api";
import FieldError, { errorBanner } from "@/components/FieldError";
import { useRouter, useSearchParams } from "next/navigation";
import Link from "next/link";

/** Fields this form renders an input and a FieldError for. */
const RENDERED_FIELDS = ["password", "confirmPassword"];

export default function ActivatePage() {
  const searchParams = useSearchParams();
  const token = searchParams.get("token") || "";

  const [password, setPassword] = useState("");
  const [confirm, setConfirm] = useState("");
  const [error, setError] = useState("");
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});
  const [success, setSuccess] = useState("");
  const [loading, setLoading] = useState(false);
  const router = useRouter();

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError("");
    setFieldErrors({});
    if (password !== confirm) {
      setError("Passwords do not match");
      return;
    }
    setLoading(true);
    try {
      const res = await api.post<AuthResponse>("/api/auth/activate", { token, password, confirmPassword: confirm }, { noAuth: true });
      if (res.accessToken && res.refreshToken) {
        setTokens(res.accessToken, res.refreshToken);
        setUser(toUser(res));
      }
      setSuccess("Account activated! Redirecting to your onboarding portal...");
      // Straight to their work, not via a dashboard.
      setTimeout(() => router.push("/onboarding"), 1500);
    } catch (err: unknown) {
      const fields = fieldErrorsOf(err);
      setFieldErrors(fields);
      // Never claim a highlight the form cannot show — see errorBanner.
      setError(errorBanner(fields, RENDERED_FIELDS, errorMessage(err, "Activation failed")));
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
              <div className="text-sm text-marta-slate-500">Account Activation</div>
            </div>
          </div>

          {!token ? (
            <div className="text-center">
              <div className="text-marta-slate-500 text-sm mb-4">
                No activation token found. Please use the link from your activation email.
              </div>
              <Link href="/" className="text-marta-blue hover:text-marta-blue-dark font-semibold text-sm">
                ← Back to home
              </Link>
            </div>
          ) : (
            <>
              <h1 className="font-archivo font-extrabold text-2xl text-marta-slate-900 mb-2">Set your password</h1>
              <p className="text-xs text-marta-slate-500 mb-6">
                At least 12 characters. Activation links expire 14 days after they&apos;re sent.
              </p>
              {error && <div className="bg-red-50 text-marta-red text-sm p-3 rounded-lg mb-4">{error}</div>}
              {success && <div className="bg-green-50 text-marta-green text-sm p-3 rounded-lg mb-4">{success}</div>}
              <form onSubmit={handleSubmit} className="space-y-4">
                <div>
                  <label className="block text-sm font-semibold text-marta-slate-700 mb-1">Password</label>
                  <input
                    type="password"
                    value={password}
                    onChange={(e) => setPassword(e.target.value)}
                    className="w-full px-4 py-3 border border-marta-slate-200 rounded-lg focus:outline-none focus:ring-2 focus:ring-marta-blue/30 focus:border-marta-blue text-sm"
                    placeholder="••••••••"
                    required
                    minLength={12}
                    aria-invalid={Boolean(fieldErrors.password)}
                  />
                  <FieldError message={fieldErrors.password} />
                </div>
                <div>
                  <label className="block text-sm font-semibold text-marta-slate-700 mb-1">Confirm password</label>
                  <input
                    type="password"
                    value={confirm}
                    onChange={(e) => setConfirm(e.target.value)}
                    className="w-full px-4 py-3 border border-marta-slate-200 rounded-lg focus:outline-none focus:ring-2 focus:ring-marta-blue/30 focus:border-marta-blue text-sm"
                    placeholder="••••••••"
                    required
                    minLength={12}
                    aria-invalid={Boolean(fieldErrors.password)}
                  />
                  <FieldError message={fieldErrors.password} />
                </div>
                <button
                  type="submit"
                  disabled={loading}
                  className="w-full bg-marta-orange hover:bg-marta-orange-dark text-white font-bold py-3 rounded-lg transition-colors disabled:opacity-50"
                >
                  {loading ? "Activating..." : "Activate account"}
                </button>
              </form>
            </>
          )}

          <div className="mt-6 text-center">
            <Link href="/" className="text-marta-blue hover:text-marta-blue-dark font-semibold text-sm">
              ← Back to home
            </Link>
          </div>
        </div>
      </div>
    </div>
  );
}
