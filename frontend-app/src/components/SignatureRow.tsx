"use client";

import { useState } from "react";
import { api, SignatureResponse, errorMessage } from "@/lib/api";
import { formatInstant } from "@/lib/format";

/**
 * One acknowledgement the intern signs by typing their name.
 *
 * §1 Stage 2 includes "the in-portal forms and acknowledgements", and §8 keeps them in scope: "The
 * acknowledgements the intern signs in Stage 2 are in scope." The endpoint and the `typedName`
 * column both existed; nothing created the rows and no screen could sign one, so this part of Stage 2
 * was unreachable.
 *
 * Typed-name signing is what the data model supports. It is attribution, not a cryptographic
 * signature, and the copy says so rather than implying more (P7).
 */

const LABELS: Record<string, { title: string; blurb: string }> = {
  INTERN_AGREEMENT: {
    title: "Internship agreement",
    blurb: "Confirms the terms of your internship with MARTA Technology.",
  },
  CODE_OF_CONDUCT: {
    title: "Code of conduct",
    blurb: "MARTA's expectations for conduct in the workplace.",
  },
  EQUIPMENT_ACK: {
    title: "Equipment acknowledgement",
    blurb: "Confirms you'll look after the laptop and badge issued to you.",
  },
  PHOTO_ID: {
    title: "Photo and ID consent",
    blurb: "Permission to take your badge photo and hold identifying details.",
  },
};

function meta(type: string) {
  return LABELS[type] ?? {
    title: type.replace(/_/g, " ").toLowerCase(),
    blurb: "",
  };
}

export default function SignatureRow({
  signature,
  expectedName,
  canSign,
  onChanged,
  onError,
}: {
  signature: SignatureResponse;
  /** The signer's own name, used to prompt — not enforced, people write their names differently. */
  expectedName?: string;
  canSign: boolean;
  onChanged: (updated: SignatureResponse) => void;
  onError: (message: string) => void;
}) {
  const [open, setOpen] = useState(false);
  const [typedName, setTypedName] = useState(expectedName ?? "");
  const [busy, setBusy] = useState(false);

  const info = meta(signature.signatureType);

  async function sign() {
    setBusy(true);
    try {
      onChanged(await api.post<SignatureResponse>(
        `/api/cases/${signature.caseId}/signatures/${signature.id}/sign`,
        { typedName: typedName.trim() }
      ));
      setOpen(false);
    } catch (e) {
      onError(errorMessage(e, "Could not record your signature"));
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="px-5 py-3.5 border-b border-marta-slate-100 last:border-b-0">
      <div className="flex flex-wrap items-center gap-3">
        <span className={`w-5 h-5 rounded-full flex items-center justify-center text-xs shrink-0 ${
          signature.signed ? "bg-marta-green text-white" : "border-2 border-marta-slate-300"
        }`} aria-hidden="true">
          {signature.signed ? "✓" : ""}
        </span>

        <div className="flex-1 min-w-[12rem]">
          <div className="text-sm">{info.title}</div>
          {info.blurb && !signature.signed && (
            <p className="text-xs text-marta-slate-400 mt-0.5">{info.blurb}</p>
          )}
          {signature.signed && signature.typedName && (
            /* Attribution, so the record shows who signed and when (P7). */
            <p className="text-xs text-marta-slate-500 mt-0.5">
              Signed by {signature.typedName}
              {signature.signedAt && <> · {formatInstant(signature.signedAt)}</>}
            </p>
          )}
        </div>

        {/* Text as well as colour (§7). */}
        <span className={`text-[11px] font-bold px-2.5 py-0.5 rounded-md ${
          signature.signed ? "bg-green-50 text-marta-green" : "bg-slate-50 text-marta-slate-500"
        }`}>
          {signature.signed ? "Signed" : "Not signed"}
        </span>

        {canSign && !signature.signed && (
          <button onClick={() => setOpen(!open)}
            className="text-xs font-bold px-3 py-1.5 rounded-lg bg-marta-blue text-white hover:bg-marta-navy cursor-pointer">
            {open ? "Cancel" : "Sign"}
          </button>
        )}
      </div>

      {open && !signature.signed && (
        <div className="mt-3 bg-marta-slate-50 rounded-lg p-3">
          <label htmlFor={`sig-${signature.id}`} className="block text-xs font-semibold text-marta-slate-600 mb-1">
            Type your full name to sign
          </label>
          <div className="flex flex-wrap gap-2">
            <input
              id={`sig-${signature.id}`}
              type="text"
              value={typedName}
              onChange={(e) => setTypedName(e.target.value)}
              className="flex-1 min-w-[14rem] px-3 py-1.5 border border-marta-slate-200 rounded-lg text-sm"
            />
            <button onClick={sign} disabled={busy || typedName.trim().length < 2}
              className="text-xs font-bold px-4 py-1.5 rounded-lg bg-marta-green text-white disabled:opacity-50 cursor-pointer">
              {busy ? "Signing…" : "Sign"}
            </button>
          </div>
          <p className="text-[11px] text-marta-slate-400 mt-2">
            Typing your name records your agreement, with the date and time.
          </p>
        </div>
      )}
    </div>
  );
}
