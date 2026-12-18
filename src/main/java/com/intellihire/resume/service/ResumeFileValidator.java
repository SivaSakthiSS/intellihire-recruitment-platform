package com.intellihire.resume.service;

import com.intellihire.exception.FileValidationException;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Set;

@Component
public class ResumeFileValidator {

    public static final long MAX_FILE_SIZE_BYTES = 5L * 1024 * 1024;
    public static final String PDF_MIME = "application/pdf";
    public static final String DOCX_MIME = "application/vnd.openxmlformats-officedocument.wordprocessingml.document";

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("pdf", "docx");

    public record ValidatedResumeFile(
            String sanitizedFileName,
            String extension,
            String mimeType,
            byte[] bytes,
            String sha256Hash
    ) {
    }

    public ValidatedResumeFile validate(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new FileValidationException("Uploaded resume file is empty");
        }
        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new FileValidationException("Resume file exceeds 5 MB limit");
        }

        String originalName = file.getOriginalFilename();
        if (originalName == null || originalName.isBlank()) {
            throw new FileValidationException("Resume filename is missing");
        }

        String sanitized = sanitizeFileName(originalName);
        String ext = extractExtension(sanitized);
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new FileValidationException("Only PDF and DOCX resume files are supported");
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException ex) {
            throw new FileValidationException("Unable to read uploaded resume bytes");
        }

        if (bytes.length == 0) {
            throw new FileValidationException("Uploaded resume file is empty");
        }

        String contentType = file.getContentType();
        if ("pdf".equals(ext)) {
            if (contentType != null && !contentType.equalsIgnoreCase(PDF_MIME)
                    && !contentType.equalsIgnoreCase("application/octet-stream")) {
                throw new FileValidationException("MIME type does not match PDF document");
            }
            if (!hasPdfMagicBytes(bytes)) {
                throw new FileValidationException("File content is not a valid PDF document");
            }
            return new ValidatedResumeFile(sanitized, ext, PDF_MIME, bytes, sha256(bytes));
        } else {
            if (contentType != null && !contentType.equalsIgnoreCase(DOCX_MIME)
                    && !contentType.equalsIgnoreCase("application/octet-stream")) {
                throw new FileValidationException("MIME type does not match DOCX document");
            }
            if (!hasZipMagicBytes(bytes)) {
                throw new FileValidationException("File content is not a valid DOCX document");
            }
            return new ValidatedResumeFile(sanitized, ext, DOCX_MIME, bytes, sha256(bytes));
        }
    }

    private boolean hasPdfMagicBytes(byte[] bytes) {
        return bytes.length >= 5
                && bytes[0] == '%'
                && bytes[1] == 'P'
                && bytes[2] == 'D'
                && bytes[3] == 'F'
                && bytes[4] == '-';
    }

    private boolean hasZipMagicBytes(byte[] bytes) {
        return bytes.length >= 4
                && bytes[0] == 0x50
                && bytes[1] == 0x4B
                && bytes[2] == 0x03
                && bytes[3] == 0x04;
    }

    private String sanitizeFileName(String name) {
        String baseName = name.replace('\\', '/');
        int lastSlash = baseName.lastIndexOf('/');
        if (lastSlash >= 0) {
            baseName = baseName.substring(lastSlash + 1);
        }
        String cleaned = baseName.replaceAll("[^a-zA-Z0-9._-]", "_");
        return cleaned.isBlank() ? "resume.pdf" : cleaned;
    }

    private String extractExtension(String fileName) {
        int dot = fileName.lastIndexOf('.');
        if (dot < 0 || dot == fileName.length() - 1) {
            return "";
        }
        return fileName.substring(dot + 1).toLowerCase();
    }

    private String sha256(byte[] bytes) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(bytes));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }
}
