package com.intellihire.resume.service;

import com.intellihire.exception.FileValidationException;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.io.IOException;

@Component
public class ResumeTextExtractor {

    public String extractText(byte[] bytes, String extension) {
        String text = switch (extension.toLowerCase()) {
            case "pdf" -> extractFromPdf(bytes);
            case "docx" -> extractFromDocx(bytes);
            default -> throw new FileValidationException("Unsupported resume format: " + extension);
        };

        String normalized = text == null ? "" : text.replaceAll("\\r\\n?", "\n").trim();
        if (normalized.isBlank()) {
            throw new FileValidationException("Resume contains no extractable text (empty or image-only document)");
        }
        return normalized;
    }

    private String extractFromPdf(byte[] bytes) {
        try (PDDocument document = Loader.loadPDF(bytes)) {
            PDFTextStripper stripper = new PDFTextStripper();
            return stripper.getText(document);
        } catch (IOException ex) {
            throw new FileValidationException("Unable to parse PDF document: file may be corrupted or encrypted");
        }
    }

    private String extractFromDocx(byte[] bytes) {
        try (ByteArrayInputStream in = new ByteArrayInputStream(bytes);
             XWPFDocument doc = new XWPFDocument(in);
             XWPFWordExtractor extractor = new XWPFWordExtractor(doc)) {
            return extractor.getText();
        } catch (Exception ex) {
            throw new FileValidationException("Unable to parse DOCX document: file may be malformed");
        }
    }
}
