/**
 * A server-supplied validation message for one field.
 *
 * Shared so every form reports failures the same way. The backend has always returned
 * `fieldErrors`, but `api.ts` flattened errors to their top-level message and discarded it — so a
 * validation failure could only ever render as "Some fields need attention." with no indication of
 * which field. `ApiError` now carries them; this renders them.
 *
 * Defined at module scope on purpose: a component declared inside a render is a new type on every
 * pass, which remounts the node and drops focus mid-typing.
 */
export default function FieldError({ message }: { message?: string }) {
  if (!message) return null;
  return (
    <p role="alert" className="text-[11px] font-semibold text-marta-red mt-1">
      {message}
    </p>
  );
}

/**
 * Turn a failed request into what the banner should say.
 *
 * The rule that matters: **a form must never tell you to check highlighted fields when nothing is
 * highlighted.** That happens whenever the server rejects a field the form does not render — a
 * derived value like `title`, or a field the client never sends — and it leaves the user hunting
 * for a marker that will never appear. Any error we cannot attach to an input is stated in full
 * instead, so nothing is ever silently invisible.
 *
 * @param rendered field names this form actually shows an input (and a FieldError) for
 */
export function errorBanner(
  fieldErrors: Record<string, string>,
  rendered: string[],
  fallback: string
): string {
  const entries = Object.entries(fieldErrors);
  if (entries.length === 0) return fallback;

  const unmatched = entries.filter(([name]) => !rendered.includes(name));
  const matched = entries.length - unmatched.length;

  if (unmatched.length === 0) {
    return "Check the highlighted fields below.";
  }

  // Name the field, because an unmatched key is usually a client/server mismatch and the name is
  // the most useful thing a reader can pass on.
  const detail = unmatched.map(([name, message]) => `${message} (${name})`).join(". ");
  return matched > 0
    ? `${detail}. Also check the highlighted fields below.`
    : detail;
}
