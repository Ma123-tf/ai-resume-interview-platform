package com.ai.resume.service;

import com.ai.resume.common.BusinessException;
import com.ai.resume.common.ErrorCode;
import com.ai.resume.config.PlatformProperties;
import com.ai.resume.util.JsonUtils;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * 简历导出 PDF（基于结构化简历 JSON 渲染，自动分页）
 */
@Service
@RequiredArgsConstructor
public class PdfService {

    private static final float MARGIN = 50;

    private final PlatformProperties props;
    private final JsonUtils jsonUtils;

    public byte[] generateResumePdf(String resumeJson) {
        JsonNode root = jsonUtils.parse(resumeJson);
        try {
            List<Line> lines = buildLines(root);

            try (PDDocument doc = new PDDocument()) {
                PDType0Font font = loadFont(doc);

                float pageWidth = PDRectangle.A4.getWidth();
                float pageHeight = PDRectangle.A4.getHeight();
                float y = pageHeight - MARGIN;

                PDPage page = new PDPage();
                doc.addPage(page);
                PDPageContentStream cs = new PDPageContentStream(doc, page);

                for (Line line : lines) {
                    if (y - line.height < MARGIN) {
                        cs.close();
                        page = new PDPage();
                        doc.addPage(page);
                        cs = new PDPageContentStream(doc, page);
                        y = pageHeight - MARGIN;
                    }
                    cs.beginText();
                    cs.setFont(font, line.fontSize);
                    cs.newLineAtOffset(MARGIN, y);
                    cs.showText(line.text);
                    cs.endText();
                    y -= line.height;
                }
                cs.close();

                ByteArrayOutputStream out = new ByteArrayOutputStream();
                doc.save(out);
                return out.toByteArray();
            }
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.SERVER_ERROR, "PDF生成失败：" + e.getMessage());
        }
    }

    private List<Line> buildLines(JsonNode root) throws Exception {
        List<Line> lines = new ArrayList<>();

        String name = text(root, "basicInfo", "name");
        String targetJob = text(root, "basicInfo", "targetJob");
        lines.add(new Line(name.isBlank() ? "个人简历" : name, 20, 26));
        String contact = join(root, "basicInfo", "phone", "email", "city");
        if (!contact.isBlank()) {
            lines.add(new Line(contact, 10, 14));
        }
        lines.add(new Line("", 10, 10));

        addSection(lines, "教育经历");
        addArray(lines, root.get("education"), new String[]{"school", "degree", "major", "startDate", "endDate"});

        addSection(lines, "工作经历");
        addArray(lines, root.get("workExperience"), new String[]{"company", "position", "startDate", "endDate"});

        addSection(lines, "项目经历");
        addArray(lines, root.get("projectExperience"), new String[]{"name", "role", "description", "achievements"});

        addSection(lines, "技能特长");
        addWrapped(lines, arrayToText(root.get("skills")), 11);

        String self = text(root, "selfEvaluation");
        if (!self.isBlank()) {
            addSection(lines, "自我评价");
            addWrapped(lines, self, 11);
        }
        return lines;
    }

    private void addSection(List<Line> lines, String title) {
        lines.add(new Line("", 10, 8));
        lines.add(new Line(title, 13, 18));
    }

    private void addArray(List<Line> lines, JsonNode arr, String[] fields) {
        if (arr == null || !arr.isArray()) {
            return;
        }
        for (JsonNode item : arr) {
            StringBuilder sb = new StringBuilder();
            for (String f : fields) {
                String v = item.path(f).asText("");
                if (!v.isBlank()) {
                    if (sb.length() > 0) {
                        sb.append(" | ");
                    }
                    sb.append(v);
                }
            }
            if (sb.length() > 0) {
                addWrapped(lines, sb.toString(), 10);
            }
            String desc = item.path("description").asText("");
            if (!desc.isBlank()) {
                addWrapped(lines, desc, 9);
            }
            String ach = item.path("achievements").asText("");
            if (!ach.isBlank()) {
                addWrapped(lines, "成果：" + ach, 9);
            }
        }
    }

    private void addWrapped(List<Line> lines, String text, float fontSize) {
        if (text == null || text.isBlank()) {
            return;
        }
        for (String t : text.split("\n")) {
            lines.add(new Line(t, fontSize, fontSize + 4));
        }
    }

    private String text(JsonNode root, String... path) {
        if (root == null) {
            return "";
        }
        JsonNode node = root;
        for (String p : path) {
            node = node.path(p);
        }
        return node.asText("");
    }

    private String join(JsonNode root, String section, String... fields) {
        StringBuilder sb = new StringBuilder();
        for (String f : fields) {
            String v = text(root, section, f);
            if (!v.isBlank()) {
                if (sb.length() > 0) {
                    sb.append("  |  ");
                }
                sb.append(v);
            }
        }
        return sb.toString();
    }

    private String arrayToText(JsonNode arr) {
        if (arr == null || !arr.isArray()) {
            return "";
        }
        List<String> items = new ArrayList<>();
        arr.forEach(n -> items.add(n.asText("")));
        return String.join("、", items);
    }

    private PDType0Font loadFont(PDDocument doc) throws Exception {
        List<String> candidates = new ArrayList<>();
        if (props.getExport().getFontPath() != null && !props.getExport().getFontPath().isBlank()) {
            candidates.add(props.getExport().getFontPath());
        }
        candidates.add("C:/Windows/Fonts/msyh.ttc");
        candidates.add("C:/Windows/Fonts/simhei.ttf");
        candidates.add("C:/Windows/Fonts/simsun.ttc");
        candidates.add("/System/Library/Fonts/PingFang.ttc");
        for (String path : candidates) {
            File f = new File(path);
            if (f.exists()) {
                return PDType0Font.load(doc, f);
            }
        }
        throw new BusinessException(ErrorCode.SERVER_ERROR, "未找到中文字体，请在 platform.export.font-path 配置字体文件路径");
    }

    private static class Line {
        final String text;
        final float fontSize;
        final float height;

        Line(String text, float fontSize, float height) {
            this.text = text;
            this.fontSize = fontSize;
            this.height = height;
        }
    }
}
