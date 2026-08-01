"use client";

import { Suspense, useState } from "react";
import { useRouter, useSearchParams } from "next/navigation";
import Link from "next/link";
import { api, errorMessage, fieldErrorsOf } from "@/lib/api";
import FieldError, { errorBanner } from "@/components/FieldError";

/**
 * Set a new password from a reset link.
 *
 * EmailService has been linking here since the reset flow was built — the page did not exist, so
 * every reset email led to a 404. That made password recovery unusable for staff, who have no other
 * way back in: interns can be re-invited by HR, but a locked-out staff account had no path at all.
 *
 * Deliberately mirrors /activate: same layout, same rules, same tone. They are the same task from
 * the user's point of view — choose a password and get in.
 */
/** Fields this form renders an input and a FieldError for. */
const RENDERED_FIELDS = ["password", "confirmPassword"];

export default function ResetPasswordPage() {
  return (
    <Suspense fallback={<div className="min-h-screen bg-marta-slate-100" />}>
      <ResetPasswordForm />
    </Suspense>
  );
}

function ResetPasswordForm() {
  const searchParams = useSearchParams();
  const token = searchParams.get("token") ?? "";
  const router = useRouter();

  const [password, setPassword] = useState("");
  const [confirm, setConfirm] = useState("");
  const [error, setError] = useState("");
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});
  const [done, setDone] = useState(false);
  const [busy, setBusy] = useState(false);

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    setError("");
    setFieldErrors({});

    if (password !== confirm) {
      setError("Those passwords don't match.");
      return;
    }

    setBusy(true);
    try {
      await api.post("/api/auth/reset-password",
        { token, password, confirmPassword: confirm }, { noAuth: true });
      setDone(true);
      setTimeout(() => router.push("/"), 1800);
    } catch (err: unknown) {
      // Expired and already-used tokens both arrive here, and both are the server's words.
      const fields = fieldErrorsOf(err);
      setFieldErrors(fields);
      // Never claim a highlight the form cannot show — see errorBanner.
      setError(errorBanner(fields, RENDERED_FIELDS, errorMessage(err, "Could not reset your password")));
    } finally {
      setBusy(false);
    }
  }

  const field = "w-full px-4 py-3 border border-marta-slate-200 rounded-xl focus:outline-none focus:ring-2 focus:ring-marta-blue/30 focus:border-marta-blue text-sm";

  return (
    <div className="min-h-screen bg-marta-slate-100 flex items-center justify-center p-4">
      <div className="w-full max-w-md">
        <div className="bg-white rounded-2xl shadow-lg p-8">
          <div className="flex items-center gap-3 mb-8">
            <div className="w-12 h-12 rounded-xl bg-marta-orange flex items-center justify-center font-archivo font-extrabold text-white text-2xl">M</div>
            <div>
              <div className="font-archivo font-extrabold text-marta-navy text-xl">MARTA</div>
              <div className="text-sm text-marta-slate-500">Reset password</div>
            </div>
          </div>

          {!token ? (
            <div className="text-center">
              <p className="text-marta-slate-600 text-sm mb-1">This link is missing its reset code.</p>
              <p className="text-marta-slate-500 text-sm mb-4">
                Use the link from your reset email, or request a new one.
              </p>
              <Link href="/" className="text-marta-blue hover:text-marta-blue-dark font-semibold text-sm">
                ← Back to sign in
              </Link>
            </div>
          ) : done ? (
            <div className="text-center">
              <p className="bg-green-50 text-marta-green text-sm p-3 rounded-lg mb-4">
                Password updated. Taking you to sign in…
              </p>
              <Link href="/" className="text-marta-blue hover:text-marta-blue-dark font-semibold text-sm">
                Sign in now
              </Link>
            </div>
          ) : (
            <>
              <h1 className="font-archivo font-extrabold text-2xl text-marta-slate-900 mb-2">
                Choose a new password
              </h1>
              <p className="text-xs text-marta-slate-500 mb-6">
                At least 12 characters. Reset links expire an hour after they&apos;re sent.
              </p>

              {error && (
                <div className="bg-red-50 border border-red-200 text-marta-red text-sm p-3 rounded-lg mb-4">
                  {error}
                </div>
              )}

              <form onSubmit={handleSubmit} className="space-y-4">
                <div>
                  <label htmlFor="rp-password" className="block text-sm font-semibold text-marta-slate-700 mb-1">
                    New password
                  </label>
                  <input
                    id="rp-password" type="password" required minLength={12}
                    value={password} onChange={(e) => setPassword(e.target.value)}
                    aria-invalid={Boolean(fieldErrors.password)}
                    placeholder="••••••••••••" className={field}
                  />
                  <FieldError message={fieldErrors.password} />
                </div>
                <div>
                  <label htmlFor="rp-confirm" className="block text-sm font-semibold text-marta-slate-700 mb-1">
                    Confirm password
                  </label>
                  <input
                    id="rp-confirm" type="password" required minLength={12}
                    value={confirm} onChange={(e) => setConfirm(e.target.value)}
                    aria-invalid={Boolean(fieldErrors.confirmPassword)}
                    placeholder="••••••••••••" className={field}
                  />
                  <FieldError message={fieldErrors.confirmPassword} />
                </div>
                <button
                  type="submit" disabled={busy}
                  className="w-full bg-marta-orange hover:bg-marta-orange-dark text-white font-bold py-3 rounded-xl transition-colors disabled:opacity-50 cursor-pointer"
                >
                  {busy ? "Updating…" : "Update password"}
                </button>
              </form>
            </>
          )}

          <div className="mt-6 text-center">
            <Link href="/" className="text-marta-blue hover:text-marta-blue-dark font-semibold text-sm">
              ← Back to sign in
            </Link>
          </div>
        </div>
      </div>
    </div>
  );
}
