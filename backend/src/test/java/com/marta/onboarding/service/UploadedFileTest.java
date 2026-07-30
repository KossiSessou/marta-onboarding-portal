package com.marta.onboarding.service;

import com.marta.onboarding.exception.BusinessRuleException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * §7's upload pipeline: "Magic-byte sniffing (not extension), size cap, filename sanitization,
 * SHA-256... Non-negotiable."
 */
class UploadedFileTest {

    private static final long TEN_MB = 10L * 1024 * 1024;

    private static byte[] pdf() {
        byte[] content = new byte[64];
        content[0] = 0x25; content[1] = 0x50; content[2] = 0x44; content[3] = 0x46; // %PDF
        return content;
    }

    private static byte[] png() {
        return new byte[] {
            (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0
        };
    }

    @Test
    @DisplayName("Content type comes from the bytes, not the client's declared header")
    void sniffsRatherThanTrustingTheClient() {
        // The declared type is the attack surface: it used to be stored as fact and served back,
        // which turns an upload into stored XSS.
        var file = new MockMultipartFile("file", "invoice.pdf", "text/html", pdf());

        UploadedFile result = UploadedFile.validate(file, TEN_MB);

        assertThat(result.sniffedContentType()).isEqualTo("application/pdf");
    }

    @Test
    @DisplayName("An HTML payload wearing a .pdf name is rejected outright")
    void rejectsDisguisedHtml() {
        var file = new MockMultipartFile("file", "harmless.pdf", "application/pdf",
            "<script>alert(document.cookie)</script>".getBytes());

        assertThatThrownBy(() -> UploadedFile.validate(file, TEN_MB))
            .isInstanceOf(BusinessRuleException.class)
            .hasMessageContaining("Unsupported file type");
    }

    @Test
    @DisplayName("A bare ZIP cannot pass as a Word document")
    void rejectsPlainZipMasqueradingAsDocx() {
        // DOCX is a ZIP container, so the ZIP magic alone is not sufficient evidence.
        byte[] zip = new byte[512];
        zip[0] = 0x50; zip[1] = 0x4B; zip[2] = 0x03; zip[3] = 0x04;

        assertThatThrownBy(() ->
            UploadedFile.validate(new MockMultipartFile("file", "cv.docx", null, zip), TEN_MB))
            .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    @DisplayName("Oversized uploads are refused with a clear message, not a 500")
    void rejectsOversizedFile() {
        var file = new MockMultipartFile("file", "big.pdf", "application/pdf", pdf());

        assertThatThrownBy(() -> UploadedFile.validate(file, 10))
            .isInstanceOf(BusinessRuleException.class)
            .hasMessageContaining("too large");
    }

    @Test
    @DisplayName("Empty uploads are refused")
    void rejectsEmptyFile() {
        assertThatThrownBy(() ->
            UploadedFile.validate(new MockMultipartFile("file", "x.pdf", "application/pdf", new byte[0]), TEN_MB))
            .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    @DisplayName("Filenames are stripped of path traversal and given the correct extension")
    void sanitizesFilename() {
        // The old generateKey spliced the raw extension onto the storage key verbatim.
        var traversal = new MockMultipartFile("file",
            "../../../etc/passwd.pdf", "application/pdf", pdf());
        assertThat(UploadedFile.validate(traversal, TEN_MB).safeFilename())
            .isEqualTo("passwd.pdf")
            .doesNotContain("/")
            .doesNotContain("..");

        // Extension follows the sniffed type, so a mislabelled PNG cannot keep a .pdf suffix.
        var mislabelled = new MockMultipartFile("file", "scan.pdf", "application/pdf", png());
        assertThat(UploadedFile.validate(mislabelled, TEN_MB).safeFilename()).endsWith(".png");

        // A null filename used to throw NullPointerException.
        var noName = new MockMultipartFile("file", null, "application/pdf", pdf());
        assertThat(UploadedFile.validate(noName, TEN_MB).safeFilename()).isEqualTo("upload.pdf");
    }

    @Test
    @DisplayName("SHA-256 is computed over the content and is stable")
    void hashesContent() {
        String first = UploadedFile.validate(
            new MockMultipartFile("file", "a.pdf", null, pdf()), TEN_MB).sha256();
        String second = UploadedFile.validate(
            new MockMultipartFile("file", "b.pdf", null, pdf()), TEN_MB).sha256();

        assertThat(first).hasSize(64).matches("[0-9a-f]{64}").isEqualTo(second);
    }
}
