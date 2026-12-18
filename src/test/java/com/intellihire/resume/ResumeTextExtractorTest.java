package com.intellihire.resume;

import com.intellihire.exception.FileValidationException;
import com.intellihire.resume.service.ResumeTextExtractor;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ResumeTextExtractorTest {

    private final ResumeTextExtractor extractor = new ResumeTextExtractor();

    @Test
    void extractsTextFromRealPdfAndDocx() throws Exception {
        byte[] pdfBytes = createSamplePdf("Java and Spring Boot Developer with 3 years experience.");
        String pdfText = extractor.extractText(pdfBytes, "pdf");
        assertThat(pdfText).contains("Java and Spring Boot Developer");

        byte[] docxBytes = createSampleDocx("Backend Engineer skilled in MySQL and REST API.");
        String docxText = extractor.extractText(docxBytes, "docx");
        assertThat(docxText).contains("MySQL and REST API");
    }

    @Test
    void rejectsCorruptedPdfBytes() {
        byte[] corrupted = "%PDF-1.4 corrupted".getBytes();
        assertThatThrownBy(() -> extractor.extractText(corrupted, "pdf"))
                .isInstanceOf(FileValidationException.class);
    }

    private byte[] createSamplePdf(String text) throws Exception {
        try (PDDocument doc = new PDDocument();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDPage page = new PDPage();
            doc.addPage(page);
            try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                cs.beginText();
                cs.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                cs.newLineAtOffset(50, 700);
                cs.showText(text);
                cs.endText();
            }
            doc.save(out);
            return out.toByteArray();
        }
    }

    private byte[] createSampleDocx(String text) throws Exception {
        try (XWPFDocument doc = new XWPFDocument();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            XWPFParagraph p = doc.createParagraph();
            p.createRun().setText(text);
            doc.write(out);
            return out.toByteArray();
        }
    }
}
