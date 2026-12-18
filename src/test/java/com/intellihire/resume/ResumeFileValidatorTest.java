package com.intellihire.resume;

import com.intellihire.exception.FileValidationException;
import com.intellihire.resume.service.ResumeFileValidator;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ResumeFileValidatorTest {

    private final ResumeFileValidator validator = new ResumeFileValidator();

    @Test
    void acceptsValidPdfMagicBytes() {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "resume.pdf",
                ResumeFileValidator.PDF_MIME,
                "%PDF-1.4 sample content".getBytes()
        );
        ResumeFileValidator.ValidatedResumeFile result = validator.validate(file);
        assertThat(result.extension()).isEqualTo("pdf");
        assertThat(result.sha256Hash()).hasSize(64);
    }

    @Test
    void rejectsExecutableAndSpoofedFiles() {
        MockMultipartFile exe = new MockMultipartFile(
                "file",
                "malware.exe",
                "application/octet-stream",
                "MZ executable".getBytes()
        );
        assertThatThrownBy(() -> validator.validate(exe))
                .isInstanceOf(FileValidationException.class);

        MockMultipartFile spoofedPdf = new MockMultipartFile(
                "file",
                "fake.pdf",
                ResumeFileValidator.PDF_MIME,
                "NOT_A_PDF_HEADER".getBytes()
        );
        assertThatThrownBy(() -> validator.validate(spoofedPdf))
                .isInstanceOf(FileValidationException.class);
    }
}
