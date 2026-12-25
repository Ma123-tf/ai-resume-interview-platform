package com.ai.resume.util;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Component;

/**
 * JSON 工具：从大模型返回文本中提取 JSON
 */
@Component
public class JsonUtils {

    private final ObjectMapper objectMapper;

    public JsonUtils(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /**
     * 从 AI 返回文本中提取 JSON 字符串（去除 markdown 代码块、前后缀说明）
     */
    public String extractJson(String content) {
        if (content == null || content.isBlank()) {
            return null;
        }
        String text = content.trim();
        // 去掉 ```json ... ``` 或 ``` ... ```
        int fenceStart = text.indexOf("```");
        if (fenceStart >= 0) {
            int fenceEnd = text.lastIndexOf("```");
            if (fenceEnd > fenceStart) {
                text = text.substring(fenceStart + 3, fenceEnd).trim();
                int nl = text.indexOf('\n');
                if (nl >= 0 && (text.substring(0, nl).trim().equals("json"))) {
                    text = text.substring(nl + 1).trim();
                }
            }
        }
        // 截取第一个 { 或 [ 到最后一个 } 或 ]
        int startObj = text.indexOf('{');
        int startArr = text.indexOf('[');
        int start = -1;
        char endChar = '}';
        if (startObj >= 0 && (startArr < 0 || startObj < startArr)) {
            start = startObj;
            endChar = '}';
        } else if (startArr >= 0) {
            start = startArr;
            endChar = ']';
        }
        if (start < 0) {
            return null;
        }
        int end = text.lastIndexOf(endChar);
        if (end < start) {
            return null;
        }
        return text.substring(start, end + 1);
    }

    public JsonNode parse(String json) {
        try {
            return objectMapper.readTree(json);
        } catch (Exception e) {
            return null;
        }
    }

    public String toJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            return null;
        }
    }

    public ObjectNode createObjectNode() {
        return objectMapper.createObjectNode();
    }
}
