package com.ai.resume.ai;

import java.util.List;
import java.util.function.Consumer;

public interface AiClient {

    AiResponse chat(List<AiMessage> messages, double temperature);

    /**
     * @param model     模型名，为空则用默认模型
     * @param jsonMode  是否要求返回严格 JSON
     * @param maxTokens 输出上限，0 表示不限制
     */
    AiResponse chat(String model, List<AiMessage> messages, double temperature, boolean jsonMode, int maxTokens);

    default AiResponse chat(String model, List<AiMessage> messages, double temperature, boolean jsonMode) {
        return chat(model, messages, temperature, jsonMode, 0);
    }

    default AiResponse chatJson(List<AiMessage> messages, double temperature) {
        return chat(null, messages, temperature, true, 0);
    }

    /**
     * 流式调用：每收到一段增量内容回调一次 onDelta，返回完整内容。
     */
    default AiResponse chatStream(String model, List<AiMessage> messages, double temperature,
                                  boolean jsonMode, int maxTokens, Consumer<String> onDelta) {
        throw new UnsupportedOperationException("当前客户端不支持流式调用");
    }
}
