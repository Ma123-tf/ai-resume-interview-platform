package com.ai.resume.util;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;

/**
 * 简历文件文本提取（PDF/DOCX/TXT）
 */
@Component
public class FileTextExtractor {

    public String extract(byte[] bytes, String filename) {
        if (bytes == null || filename == null) {
            return "";
        }
        String lower = filename.toLowerCase();
        try {
            if (lower.endsWith(".pdf")) {
                return extractPdf(bytes);
            } else if (lower.endsWith(".docx")) {
                return extractDocx(bytes);
            } else if (lower.endsWith(".txt") || lower.endsWith(".md")) {
                return new String(bytes, StandardCharsets.UTF_8);
            }
        } catch (Exception ignored) {
            // 解析失败返回空，由调用方决定回退
        }
        return "";
    }

    private String extractPdf(byte[] bytes) throws Exception {
        try (PDDocument document = PDDocument.load(new ByteArrayInputStream(bytes))) {
            PDFTextStripper stripper = new PDFTextStripper();
            return stripper.getText(document);
        }
    }

    private String extractDocx(byte[] bytes) throws Exception {
        try (XWPFDocument document = new XWPFDocument(new ByteArrayInputStream(bytes));
             XWPFWordExtractor extractor = new XWPFWordExtractor(document)) {
            return extractor.getText();
        }
    }
}
