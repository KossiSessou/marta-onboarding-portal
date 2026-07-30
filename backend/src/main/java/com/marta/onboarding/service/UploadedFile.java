package com.marta.onboarding.service;

import com.marta.onboarding.exception.BusinessRuleException;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;

/**
 * A validated upload: sniffed content type, content hash, and a safe filename.
 *
 * §7 calls the upload pipeline "non-negotiable" and specifies magic-byte sniffing (not
 * extension), a size cap, filename sanitization, SHA-256, and downloads always as attachments.
 * None of it existed. In particular the stored MIME type came from {@code
 * MultipartFile.getContentType()} — a client-supplied header — and was persisted as fact. Serving
 * that back is a stored-XSS primitive: upload {@code x.html} declared {@code text/html}, get
 * same-origin script execution when anyone opens it, and with tokens in localStorage that is
 * account takeover.
 */
public record UploadedFile(
    byte[] content,
    String sniffedContentType,
    String sha256,
    String safeFilename
) {

    /** Only what onboarding paperwork legitimately needs. Anything else is rejected. */
    private enum Signature {
        PDF("application/pdf", ".pdf", 0, 0x25, 0x50, 0x44, 0x46),                       // %PDF
        PNG("image/png", ".png", 0, 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A),
        JPEG("image/jpeg", ".jpg", 0, 0xFF, 0xD8, 0xFF),
        // DOCX is a ZIP container; the OOXML check below narrows it further.
        ZIP_OOXML("application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                  ".docx", 0, 0x50, 0x4B, 0x03, 0x04);

        final String mimeType;
        final String extension;
        final int offset;
        final int[] magic;

        Signature(String mimeType, String extension, int offset, int... magic) {
            this.mimeType = mimeType;
            this.extension = extension;
            this.offset = offset;
            this.magic = magic;
        }

        boolean matches(byte[] content) {
            if (content.length < offset + magic.length) return false;
            for (int i = 0; i < magic.length; i++) {
                if ((content[offset + i] & 0xFF) != magic[i]) return false;
            }
            return true;
        }
    }

    public static UploadedFile validate(MultipartFile file, long maxBytes) {
        if (file == null || file.isEmpty()) {
            throw new BusinessRuleException("No file was uploaded");
        }
        if (file.getSize() > maxBytes) {
            throw new BusinessRuleException(
                "File is too large. The limit is " + (maxBytes / (1024 * 1024)) + " MB.");
        }

        byte[] content;
        try (InputStream in = file.getInputStream()) {
            content = in.readAllBytes();
        } catch (IOException e) {
            throw new BusinessRuleException("Could not read the uploaded file");
        }

        Signature signature = sniff(content);
        if (signature == null) {
            throw new BusinessRuleException(
                "Unsupported file type. Upload a PDF, PNG, JPEG or Word document.");
        }

        return new UploadedFile(
            content,
            signature.mimeType,
            sha256(content),
            sanitizeFilename(file.getOriginalFilename(), signature.extension));
    }

    /** Decided by content, never by the declared type or the filename extension. */
    private static Signature sniff(byte[] content) {
        for (Signature candidate : Signature.values()) {
            if (candidate.matches(content)) {
                // A bare ZIP is not a document. Require the OOXML marker so arbitrary archives
                // cannot ride in as .docx.
                if (candidate == Signature.ZIP_OOXML && !looksLikeOoxml(content)) {
                    return null;
                }
                return candidate;
            }
        }
        return null;
    }

    private static boolean looksLikeOoxml(byte[] content) {
        // "word/" appears in the central directory of a real .docx.
        String head = new String(content, 0, Math.min(content.length, 4096),
            java.nio.charset.StandardCharsets.ISO_8859_1);
        return head.contains("word/") || head.contains("[Content_Types].xml");
    }

    private static String sha256(byte[] content) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }

    /**
     * Strip everything that could traverse a path or inject a header, then force the extension
     * to match what the bytes actually are.
     *
     * The old {@code generateKey} spliced the raw extension straight onto the storage key and
     * NPE'd on a null filename.
     */
    private static String sanitizeFilename(String original, String correctExtension) {
        String base = original == null ? "upload" : original;

        // Windows and POSIX separators, then anything outside a conservative allowlist.
        base = base.replace('\\', '/');
        base = base.substring(base.lastIndexOf('/') + 1);
        int dot = base.lastIndexOf('.');
        if (dot > 0) base = base.substring(0, dot);
        base = base.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9._-]", "-");
        base = base.replaceAll("-{2,}", "-").replaceAll("^[.-]+|[.-]+$", "");

        if (base.isBlank()) base = "upload";
        if (base.length() > 80) base = base.substring(0, 80);

        return base + correctExtension;
    }
}
