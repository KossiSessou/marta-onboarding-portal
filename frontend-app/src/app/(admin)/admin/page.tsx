"use client";

import { useEffect, useState } from "react";
import { api, User, errorMessage } from "@/lib/api";

const ROLES = ["INTERN", "HR", "SERVICE_DESK", "POC", "ADMIN"];

export default function AdminUsersPage() {
  const [users, setUsers] = useState<User[]>([]);
  const [loading, setLoading] = useState(true);

  // Modal state
  const [showModal, setShowModal] = useState(false);
  const [name, setName] = useState("");
  const [email, setEmail] = useState("");
  const [martaId, setMartaId] = useState("");
  const [role, setRole] = useState("INTERN");
  const [password, setPassword] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");

  useEffect(() => {
    let cancelled = false;
    // Written as an inline async IIFE so it is locally obvious that every setState happens after
    // an await — nothing cascades synchronously off the effect body.
    (async () => {
      try {
        const data = await api.get<User[]>("/api/users");
        if (!cancelled) setUsers(data);
      } catch (e: unknown) {
        if (!cancelled) setError(errorMessage(e, "Could not load user accounts"));
      } finally {
        if (!cancelled) setLoading(false);
      }
    })();
    return () => { cancelled = true; };
  }, []);

  /** Refresh after a mutation. Called from event handlers, never from an effect. */
  const reloadUsers = async () => {
    try {
      setUsers(await api.get<User[]>("/api/users"));
    } catch (e: unknown) {
      setError(errorMessage(e, "Could not refresh the user list"));
    }
  };

  const handleCreateUser = async (e: React.FormEvent) => {
    e.preventDefault();
    setError("");
    setSubmitting(true);
    try {
      await api.post("/api/users", {
        name,
        email,
        martaId: martaId || undefined,
        role,
        password: password || undefined,
      });
      if (role === "INTERN" || !password) {
        setSuccess(`Account created for ${name}! Activation email sent.`);
      } else {
        setSuccess(`Staff account created for ${name}! Password set.`);
      }
      setShowModal(false);
      setName("");
      setEmail("");
      setMartaId("");
      setPassword("");
      setRole("INTERN");
      await reloadUsers();
    } catch (err: unknown) {
      setError(errorMessage(err, "Could not create the account"));
    } finally {
      setSubmitting(false);
    }
  };

  const handleResendActivation = async (userId: string, userName: string) => {
    try {
      await api.post(`/api/users/${userId}/send-activation`);
      setSuccess(`Activation email re-sent to ${userName}.`);
      setTimeout(() => setSuccess(""), 4000);
    } catch (err: unknown) {
      setError(errorMessage(err, "Could not send the activation email"));
    }
  };

  if (loading) return <div className="p-6 sm:p-10 text-marta-slate-500">Loading user accounts...</div>;

  const roleColors: Record<string, string> = {
    ADMIN: "bg-purple-50 text-marta-purple border-purple-200",
    HR: "bg-blue-50 text-marta-blue border-blue-200",
    SERVICE_DESK: "bg-amber-50 text-marta-yellow border-amber-200",
    POC: "bg-slate-50 text-marta-slate-700 border-slate-200",
    INTERN: "bg-green-50 text-marta-green border-green-200",
  };

  return (
    <div className="p-6 sm:p-10">
      {/* Header */}
      <div className="flex items-center justify-between mb-6">
        <div>
          <h1 className="font-archivo font-extrabold text-2xl text-marta-slate-900">User Accounts</h1>
          <div className="text-sm text-marta-slate-500 mt-0.5">Manage users, set staff credentials, and send intern activation links</div>
        </div>
        <button
          onClick={() => { setError(""); setShowModal(true); }}
          className="bg-marta-orange hover:bg-marta-orange-dark text-white font-bold text-sm px-5 py-2.5 rounded-lg transition-colors cursor-pointer flex items-center gap-2"
        >
          <span>+</span> Create Account
        </button>
      </div>

      {success && (
        <div className="bg-green-50 text-marta-green text-sm p-4 rounded-xl mb-6 border border-green-200 flex items-center justify-between">
          <span>{success}</span>
          <button onClick={() => setSuccess("")} className="text-marta-green font-bold">×</button>
        </div>
      )}

      {error && (
        <div className="bg-red-50 text-marta-red text-sm p-4 rounded-xl mb-6 border border-red-200 flex items-center justify-between">
          <span>{error}</span>
          <button onClick={() => setError("")} className="text-marta-red font-bold">×</button>
        </div>
      )}

      {/* Users Table */}
      <div className="bg-white border border-marta-slate-200 rounded-2xl overflow-hidden shadow-sm">
        <div className="grid grid-cols-[1.5fr_1.8fr_120px_120px_160px] gap-3 px-6 py-3 min-w-[52rem] bg-marta-slate-50 border-b border-marta-slate-200 text-[11px] font-bold tracking-wide uppercase text-marta-slate-400">
          <div>Name</div>
          <div>Email</div>
          <div>Role</div>
          <div>Status</div>
          <div>Actions</div>
        </div>

        {users.map((u) => {
          const initials = u.name.split(" ").map((n) => n[0]).join("").toUpperCase();
          return (
            <div
              key={u.id}
              className="grid grid-cols-[1.5fr_1.8fr_120px_120px_160px] gap-3 px-6 py-4 min-w-[52rem] border-b border-marta-slate-100 items-center text-sm hover:bg-marta-slate-50 transition-colors"
            >
              <div className="flex items-center gap-3">
                <div className="w-9 h-9 rounded-full bg-marta-slate-100 text-marta-navy flex items-center justify-center text-xs font-bold shrink-0">
                  {initials}
                </div>
                <div>
                  <div className="font-semibold text-marta-slate-900">{u.name}</div>
                  {u.martaId && <div className="text-xs text-marta-slate-400">ID: {u.martaId}</div>}
                </div>
              </div>
              <div className="text-marta-slate-600 font-mono text-xs">{u.email}</div>
              <div>
                <span className={`text-[11px] font-bold px-2.5 py-1 rounded-md border ${roleColors[u.role] || "bg-slate-50 text-marta-slate-500"}`}>
                  {u.role}
                </span>
              </div>
              <div>
                <span className={`text-xs font-semibold ${u.active ? "text-marta-green" : "text-marta-orange"}`}>
                  {u.active ? "● Active" : "○ Pending"}
                </span>
              </div>
              <div>
                {u.role === "INTERN" ? (
                  <button
                    onClick={() => handleResendActivation(u.id, u.name)}
                    className="text-xs font-semibold text-marta-blue hover:text-marta-navy hover:underline cursor-pointer"
                  >
                    Send activation email
                  </button>
                ) : (
                  <span className="text-xs text-marta-slate-400">Direct account</span>
                )}
              </div>
            </div>
          );
        })}

        {users.length === 0 && (
          <div className="px-6 py-12 text-center text-sm text-marta-slate-400">No users found</div>
        )}
      </div>

      {/* Create Account Modal */}
      {showModal && (
        <div className="fixed inset-0 bg-black/40 backdrop-blur-xs flex items-center justify-center p-4 z-50">
          <div className="bg-white rounded-2xl shadow-xl w-full max-w-md p-6">
            <div className="flex items-center justify-between mb-5">
              <h2 className="font-archivo font-extrabold text-xl text-marta-slate-900">Create New Account</h2>
              <button onClick={() => setShowModal(false)} className="text-marta-slate-400 hover:text-marta-slate-600 font-bold">×</button>
            </div>
            <form onSubmit={handleCreateUser} className="space-y-4">
              <div>
                <label className="block text-sm font-semibold text-marta-slate-700 mb-1">Full Name</label>
                <input
                  type="text"
                  value={name}
                  onChange={(e) => setName(e.target.value)}
                  className="w-full px-4 py-2.5 border border-marta-slate-200 rounded-lg text-sm focus:outline-none focus:ring-2 focus:ring-marta-blue/30 focus:border-marta-blue"
                  placeholder="e.g. Sarah Connor"
                  required
                />
              </div>
              <div>
                <label className="block text-sm font-semibold text-marta-slate-700 mb-1">Email Address</label>
                <input
                  type="email"
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  className="w-full px-4 py-2.5 border border-marta-slate-200 rounded-lg text-sm focus:outline-none focus:ring-2 focus:ring-marta-blue/30 focus:border-marta-blue"
                  placeholder="user@marta.com"
                  required
                />
              </div>
              <div>
                <label className="block text-sm font-semibold text-marta-slate-700 mb-1">Role</label>
                <select
                  value={role}
                  onChange={(e) => setRole(e.target.value)}
                  className="w-full px-4 py-2.5 border border-marta-slate-200 rounded-lg text-sm focus:outline-none focus:ring-2 focus:ring-marta-blue/30 focus:border-marta-blue bg-white"
                >
                  {ROLES.map((r) => (
                    <option key={r} value={r}>{r}</option>
                  ))}
                </select>
              </div>

              {role === "INTERN" ? (
                <div className="bg-blue-50 text-marta-blue text-xs p-3 rounded-lg border border-blue-200">
                  ℹ Interns gain access by receiving an activation link email to set their password.
                </div>
              ) : (
                <div>
                  <label className="block text-sm font-semibold text-marta-slate-700 mb-1">Initial Password</label>
                  <input
                    type="password"
                    value={password}
                    onChange={(e) => setPassword(e.target.value)}
                    className="w-full px-4 py-2.5 border border-marta-slate-200 rounded-lg text-sm focus:outline-none focus:ring-2 focus:ring-marta-blue/30 focus:border-marta-blue"
                    placeholder="••••••••"
                    minLength={8}
                    required
                  />
                  <div className="text-[11px] text-marta-slate-400 mt-1">Staff accounts can log in immediately using this initial password.</div>
                </div>
              )}

              <div>
                <label className="block text-sm font-semibold text-marta-slate-700 mb-1">MARTA ID (Optional)</label>
                <input
                  type="text"
                  value={martaId}
                  onChange={(e) => setMartaId(e.target.value)}
                  className="w-full px-4 py-2.5 border border-marta-slate-200 rounded-lg text-sm focus:outline-none focus:ring-2 focus:ring-marta-blue/30 focus:border-marta-blue"
                  placeholder="e.g. MARTA042"
                />
              </div>

              <div className="pt-2 flex items-center justify-end gap-3">
                <button
                  type="button"
                  onClick={() => setShowModal(false)}
                  className="px-4 py-2.5 rounded-lg text-sm font-semibold text-marta-slate-600 hover:bg-marta-slate-100"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  disabled={submitting}
                  className="bg-marta-orange hover:bg-marta-orange-dark text-white font-bold text-sm px-5 py-2.5 rounded-lg transition-colors disabled:opacity-50"
                >
                  {submitting ? "Creating..." : role === "INTERN" ? "Create & Send Activation" : "Create Staff Account"}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
