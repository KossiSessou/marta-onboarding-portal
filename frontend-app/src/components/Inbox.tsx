"use client";

import { useCallback, useEffect, useRef, useState } from "react";
import { api, NotificationResponse, errorMessage } from "@/lib/api";
import { formatInstant } from "@/lib/format";

/**
 * Notification panel.
 *
 * There was no notification UI at all — no inbox, no bell — so every row written with channel
 * IN_APP was undeliverable. That silently broke two §6 rules: ITEM_OVERDUE cc's HR in-app and
 * ONBOARDING_DATE_CONFIRMED cc's the POC in-app, and neither recipient could ever see them.
 *
 * A panel rather than a page, because notifications are context for the work you are doing, not a
 * destination you navigate to.
 */

const POLL_MS = 60_000;

export default function Inbox() {
  const [open, setOpen] = useState(false);
  const [unread, setUnread] = useState(0);
  const [items, setItems] = useState<NotificationResponse[]>([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");
  const containerRef = useRef<HTMLDivElement>(null);

  /** Called from handlers, never from an effect body. */
  const refreshCount = useCallback(async () => {
    try {
      const res = await api.get<{ count: number }>("/api/notifications/unread/count");
      setUnread(res.count);
    } catch {
      // A failed count is not worth interrupting the page for — the bell stays as it was.
    }
  }, []);

  useEffect(() => {
    let cancelled = false;

    // Inline, so it is locally evident that the fetch precedes every state update.
    async function poll() {
      try {
        const res = await api.get<{ count: number }>("/api/notifications/unread/count");
        if (!cancelled) setUnread(res.count);
      } catch {
        /* ignored — see refreshCount */
      }
    }

    void poll();
    const timer = setInterval(() => void poll(), POLL_MS);
    return () => {
      cancelled = true;
      clearInterval(timer);
    };
  }, []);

  // Close on outside click and on Escape, so the panel behaves like a menu.
  useEffect(() => {
    if (!open) return;

    function onPointerDown(e: MouseEvent) {
      if (!containerRef.current?.contains(e.target as Node)) setOpen(false);
    }
    function onKeyDown(e: KeyboardEvent) {
      if (e.key === "Escape") setOpen(false);
    }
    document.addEventListener("mousedown", onPointerDown);
    document.addEventListener("keydown", onKeyDown);
    return () => {
      document.removeEventListener("mousedown", onPointerDown);
      document.removeEventListener("keydown", onKeyDown);
    };
  }, [open]);

  async function toggle() {
    const next = !open;
    setOpen(next);
    if (!next) return;

    setLoading(true);
    setError("");
    try {
      setItems(await api.get<NotificationResponse[]>("/api/notifications"));
    } catch (e) {
      setError(errorMessage(e, "Could not load your notifications"));
    } finally {
      setLoading(false);
    }
  }

  async function markRead(id: string) {
    try {
      const updated = await api.patch<NotificationResponse>(`/api/notifications/${id}/read`);
      setItems((prev) => prev.map((n) => (n.id === updated.id ? updated : n)));
      void refreshCount();
    } catch (e) {
      setError(errorMessage(e, "Could not mark that as read"));
    }
  }

  async function markAllRead() {
    try {
      await api.patch("/api/notifications/read-all");
      setItems((prev) => prev.map((n) => ({ ...n, read: true })));
      setUnread(0);
    } catch (e) {
      setError(errorMessage(e, "Could not mark everything as read"));
    }
  }

  return (
    <div ref={containerRef} className="relative">
      <button
        onClick={toggle}
        aria-expanded={open}
        aria-haspopup="true"
        aria-label={unread > 0 ? `Notifications, ${unread} unread` : "Notifications"}
        className="relative w-9 h-9 rounded-lg hover:bg-marta-slate-100 flex items-center justify-center text-lg cursor-pointer"
      >
        <span aria-hidden="true">🔔</span>
        {unread > 0 && (
          <span className="absolute -top-0.5 -right-0.5 min-w-[18px] h-[18px] px-1 bg-marta-orange text-white rounded-full text-[10px] font-bold flex items-center justify-center">
            {unread > 99 ? "99+" : unread}
          </span>
        )}
      </button>

      {open && (
        <div
          role="dialog"
          aria-label="Notifications"
          className="absolute right-0 mt-2 w-[min(22rem,calc(100vw-2rem))] bg-white border border-marta-slate-200 rounded-2xl shadow-xl z-50 overflow-hidden"
        >
          <div className="flex items-center justify-between gap-3 px-4 py-3 border-b border-marta-slate-100">
            <h2 className="font-archivo font-bold text-sm">Notifications</h2>
            {items.some((n) => !n.read) && (
              <button onClick={markAllRead}
                className="text-xs font-semibold text-marta-blue hover:underline cursor-pointer">
                Mark all read
              </button>
            )}
          </div>

          {error && (
            <p className="px-4 py-3 text-xs text-marta-red bg-red-50">{error}</p>
          )}

          <div className="max-h-[24rem] overflow-y-auto">
            {loading ? (
              <p className="px-4 py-8 text-center text-sm text-marta-slate-400">Loading…</p>
            ) : items.length === 0 ? (
              /* Empty states name the situation rather than just reporting absence (P6). */
              <p className="px-4 py-8 text-center text-sm text-marta-slate-400">
                Nothing yet. Updates about your onboarding will appear here.
              </p>
            ) : (
              <ul>
                {items.map((n) => (
                  <li key={n.id}
                    className={`px-4 py-3 border-b border-marta-slate-100 last:border-b-0 ${n.read ? "" : "bg-blue-50/40"}`}>
                    <div className="flex items-start gap-2">
                      {/* Unread is marked by weight and a dot, never by colour alone (§7). */}
                      {!n.read && (
                        <span className="w-2 h-2 rounded-full bg-marta-blue mt-1.5 shrink-0" aria-hidden="true" />
                      )}
                      <div className="flex-1 min-w-0">
                        <div className={`text-sm ${n.read ? "text-marta-slate-600" : "font-semibold"}`}>
                          {n.title}
                          {!n.read && <span className="sr-only"> (unread)</span>}
                        </div>
                        {n.message && (
                          <p className="text-xs text-marta-slate-500 mt-0.5 whitespace-pre-line">{n.message}</p>
                        )}
                        <div className="flex items-center gap-3 mt-1">
                          <time className="text-[11px] text-marta-slate-400">
                            {formatInstant(n.createdAt, { month: "short", day: "numeric", hour: "numeric", minute: "2-digit" })}
                          </time>
                          {!n.read && (
                            <button onClick={() => markRead(n.id)}
                              className="text-[11px] font-semibold text-marta-blue hover:underline cursor-pointer">
                              Mark read
                            </button>
                          )}
                        </div>
                      </div>
                    </div>
                  </li>
                ))}
              </ul>
            )}
          </div>
        </div>
      )}
    </div>
  );
}
