"use client";

import { useEffect, useRef, useState } from "react";
import { api, DocumentResponse, DocumentStatus, errorMessage } from "@/lib/api";
import { formatInstant } from "@/lib/format";

/**
 * One document, with the controls the viewer is actually entitled to.
 *
 * The intern side had no upload control at all — the list rendered status only, so the intern's
 * single most important action had no button and §10 #2 was unreachable. The HR side had no
 * review control, so documents could only be approved through the API.
 */

export const DOC_STATUS_META: Record<DocumentStatus, { label: string; className: string }> = {
  PENDING_UPLOAD:        { label: "Not submitted",  className: "bg-slate-50 text-marta-slate-500" },
  UNDER_REVIEW:          { label: "Under review",   className: "bg-blue-50 text-marta-blue" },
  APPROVED:              { label: "Approved",       className: "bg-green-50 text-marta-green" },
  REJECTED:              { label: "Not accepted",   className: "bg-red-50 text-marta-red" },
  CORRECTION_REQUESTED:  { label: "Needs a fix",    className: "bg-amber-50 text-marta-yellow" },
};

const ACCEPT = ".pdf,.png,.jpg,.jpeg,.docx";

export default function DocumentRow({
  doc,
  canUpload,
  canReview,
  onChanged,
  onError,
}: {
  doc: DocumentResponse;
  canUpload: boolean;
  canReview: boolean;
  onChanged: (updated: DocumentResponse) => void;
  onError: (message: string) => void;
}) {
  const fileInput = useRef<HTMLInputElement>(null);
  const [busy, setBusy] = useState(false);
  const [reviewMode, setReviewMode] = useState<null | "REJECTED" | "CORRECTION_REQUESTED">(null);
  const [comment, setComment] = useState("");
  const [previewUrl, setPreviewUrl] = useState<string | null>(null);
  const [previewing, setPreviewing] = useState(false);

  const meta = DOC_STATUS_META[doc.status] ?? DOC_STATUS_META.PENDING_UPLOAD;
  const needsAction = doc.status === "REJECTED" || doc.status === "CORRECTION_REQUESTED";
  const previewable = Boolean(doc.originalFilename?.match(/\.(pdf|png|jpe?g)$/i));

  useEffect(() => {
    return () => {
      if (previewUrl) URL.revokeObjectURL(previewUrl);
    };
  }, [previewUrl]);


  async function handleFile(file: File | undefined) {
    if (!file) return;
    setBusy(true);
    try {
      onChanged(await api.upload<DocumentResponse>(`/api/cases/${doc.caseId}/documents/${doc.id}/upload`, file));
    } catch (e) {
      // Surfaced, because the server rejects unsupported types and oversized files and the
      // intern needs to know which.
      onError(errorMessage(e, "Could not upload that file"));
    } finally {
      setBusy(false);
      if (fileInput.current) fileInput.current.value = "";
    }
  }

  async function handlePreview() {
    setPreviewing(true);
    try {
      const blob = await api.fileBlob(
        `/api/cases/${doc.caseId}/documents/${doc.id}/download`
      );
      if (previewUrl) URL.revokeObjectURL(previewUrl);
      setPreviewUrl(URL.createObjectURL(blob));
    } catch (e) {
      onError(errorMessage(e, "Could not preview that file"));
    } finally {
      setPreviewing(false);
    }
  }

  function closePreview() {
    if (previewUrl) URL.revokeObjectURL(previewUrl);
    setPreviewUrl(null);
  }

  async function handleDownload() {
    try {
      await api.download(
        `/api/cases/${doc.caseId}/documents/${doc.id}/download`,
        doc.originalFilename ?? doc.label
      );
    } catch (e) {
      onError(errorMessage(e, "Could not download that file"));
    }
  }

  async function submitReview(status: DocumentStatus, reviewComment?: string) {
    setBusy(true);
    try {
      onChanged(await api.post<DocumentResponse>(
        `/api/cases/${doc.caseId}/documents/${doc.id}/review`,
        { status, comment: reviewComment ?? null }
      ));
      setReviewMode(null);
      setComment("");
    } catch (e) {
      onError(errorMessage(e, "Could not record that review"));
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="px-5 py-3.5 border-b border-marta-slate-100 last:border-b-0">
      <div className="flex flex-wrap items-center gap-3">
        <div className="flex-1 min-w-[10rem]">
          <div className="text-sm">
            {doc.label}
            {doc.required && <span className="text-marta-red ml-1" aria-label="required">*</span>}
          </div>
          {doc.version > 1 && (
            <div className="text-[11px] text-marta-slate-400">Version {doc.version}</div>
          )}
          {doc.originalFilename && (
            <div className="text-[11px] text-marta-slate-400 truncate">{doc.originalFilename}</div>
          )}
        </div>

        {/* Status is text as well as colour — §7's accessibility floor forbids colour alone. */}
        <span className={`text-[11px] font-bold px-2.5 py-0.5 rounded-md ${meta.className}`}>
          {meta.label}
        </span>

        {doc.hasFile && (canReview || canUpload) && (
          <div className="flex items-center gap-3">
            {canReview && previewable && (
              <button
                onClick={handlePreview}
                disabled={previewing}
                className="text-xs font-semibold text-marta-blue hover:underline disabled:opacity-50 cursor-pointer"
              >
                {previewing ? "Opening…" : "Preview"}
              </button>
            )}
            <button onClick={handleDownload}
              className="text-xs font-semibold text-marta-blue hover:underline cursor-pointer">
              Download
            </button>
          </div>
        )}

        {canUpload && doc.status !== "APPROVED" && (
          <>
            <input
              ref={fileInput} type="file" accept={ACCEPT} className="hidden"
              aria-label={`Upload ${doc.label}`}
              onChange={(e) => handleFile(e.target.files?.[0])}
            />
            <button
              onClick={() => fileInput.current?.click()} disabled={busy}
              className="text-xs font-bold px-3 py-1.5 rounded-lg bg-marta-blue text-white hover:bg-marta-navy disabled:opacity-50 cursor-pointer"
            >
              {busy ? "Uploading…" : doc.hasFile ? "Replace" : "Upload"}
            </button>
          </>
        )}

        {canReview && doc.status === "UNDER_REVIEW" && (
          <div className="flex gap-2">
            <button onClick={() => submitReview("APPROVED")} disabled={busy}
              className="text-xs font-bold px-3 py-1.5 rounded-lg bg-marta-green text-white disabled:opacity-50 cursor-pointer">
              Approve
            </button>
            <button onClick={() => setReviewMode("CORRECTION_REQUESTED")} disabled={busy}
              className="text-xs font-bold px-3 py-1.5 rounded-lg border border-marta-slate-200 text-marta-slate-700 disabled:opacity-50 cursor-pointer">
              Request fix
            </button>
            <button onClick={() => setReviewMode("REJECTED")} disabled={busy}
              className="text-xs font-bold px-3 py-1.5 rounded-lg border border-marta-slate-200 text-marta-red disabled:opacity-50 cursor-pointer">
              Reject
            </button>
          </div>
        )}
      </div>

      {/* HR's reason, shown to the intern so a rejection is actionable rather than mysterious. */}
      {needsAction && doc.reviewComment && (
        <div className="mt-2 text-xs bg-amber-50 border border-amber-200 rounded-lg px-3 py-2">
          <span className="font-semibold">What to fix: </span>{doc.reviewComment}
          {doc.reviewedByName && (
            <span className="text-marta-slate-500"> — {doc.reviewedByName}
              {doc.reviewedAt && <>, {formatInstant(doc.reviewedAt)}</>}
            </span>
          )}
        </div>
      )}

      {previewUrl && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/70 p-4"
          role="dialog"
          aria-modal="true"
          aria-label={`Preview ${doc.originalFilename ?? doc.label}`}
          onClick={closePreview}
        >
          <div
            className="flex h-[90vh] w-full max-w-6xl flex-col overflow-hidden rounded-xl bg-white shadow-2xl"
            onClick={(event) => event.stopPropagation()}
          >
            <div className="flex items-center justify-between border-b border-marta-slate-200 px-4 py-3">
              <div className="min-w-0">
                <div className="text-sm font-bold text-marta-slate-800">Document preview</div>
                <div className="truncate text-xs text-marta-slate-500">
                  {doc.originalFilename ?? doc.label}
                </div>
              </div>
              <button
                type="button"
                onClick={closePreview}
                className="rounded-lg px-3 py-1.5 text-sm font-semibold text-marta-slate-700 hover:bg-marta-slate-100"
              >
                Close
              </button>
            </div>
            <iframe
              src={previewUrl}
              title={`Preview ${doc.originalFilename ?? doc.label}`}
              className="h-full w-full border-0"
            />
          </div>
        </div>
      )}

      {reviewMode && (
        <div className="mt-2 flex flex-wrap gap-2">
          <input
            type="text" value={comment} onChange={(e) => setComment(e.target.value)}
            placeholder="Tell the intern what to change (required)"
            aria-label="Review comment"
            className="flex-1 min-w-[16rem] px-3 py-1.5 border border-marta-slate-200 rounded-lg text-sm"
          />
          <button
            onClick={() => submitReview(reviewMode, comment)}
            disabled={busy || !comment.trim()}
            className="text-xs font-bold px-3 py-1.5 rounded-lg bg-marta-blue text-white disabled:opacity-50 cursor-pointer"
          >
            Send
          </button>
          <button onClick={() => { setReviewMode(null); setComment(""); }}
            className="text-xs font-semibold px-3 py-1.5 rounded-lg text-marta-slate-600">
            Cancel
          </button>
        </div>
      )}
    </div>
  );
}

  );
}
