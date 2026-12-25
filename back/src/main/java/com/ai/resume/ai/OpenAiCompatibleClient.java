package com.ai.resume.ai;

import com.ai.resume.common.BusinessException;
import com.ai.resume.common.ErrorCode;
import com.ai.resume.config.PlatformProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * OpenAI 兼容接口大模型客户端（通义千问/DeepSeek/GPT 等均可通过兼容模式接入）
 *
 * <p>性能相关约定：
 * <ul>
 *     <li>不做同步重试：网络异常直接快速失败，避免一次超时 + 一次重试把等待翻倍（40s 尖峰的主要来源）；</li>
 *     <li>固定 HTTP/1.1：部分兼容网关在 HTTP/2 长响应下会 reset 连接；</li>
 *     <li>JSON 任务带 response_format=json_object，并支持按调用限制 max_tokens；</li>
 *     <li>支持流式（SSE）读取，用于简历解析等长输出场景。</li>
 * </ul>
 */
@Slf4j
@Component
public class OpenAiCompatibleClient implements AiClient {

    private final PlatformProperties props;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public OpenAiCompatibleClient(PlatformProperties props, ObjectMapper objectMapper) {
        this.props = props;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(Math.min(15, props.getAi().getTimeoutSeconds())))
                .build();
    }

    @Override
    public AiResponse chat(List<AiMessage> messages, double temperature) {
        return chat(null, messages, temperature, false, 0);
    }

    @Override
    public AiResponse chat(String model, List<AiMessage> messages, double temperature, boolean jsonMode, int maxTokens) {
        String useModel = model == null || model.isBlank() ? props.getAi().getModel() : model;
        String body = buildBody(useModel, messages, temperature, jsonMode, maxTokens, false);
        long start = System.currentTimeMillis();

        try {
            HttpResponse<String> response = httpClient.send(buildRequest(body), HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                log.error("AI调用失败 model={} status={} body={}", useModel, response.statusCode(), shortText(response.body()));
                throw new BusinessException(ErrorCode.AI_BUSY, "AI服务调用失败，请检查模型配置");
            }
            JsonNode root = objectMapper.readTree(response.body());
            String content = "";
            JsonNode choices = root.path("choices");
            boolean truncated = false;
            if (choices.isArray() && choices.size() > 0) {
                content = choices.get(0).path("message").path("content").asText("");
                truncated = "length".equals(choices.get(0).path("finish_reason").asText(""));
                if (truncated) {
                    log.warn("AI输出被 max_tokens 截断 model={} maxTokens={} 实际token={}",
                            useModel, maxTokens, root.path("usage").path("completion_tokens").asInt());
                }
            }
            AiResponse aiResponse = new AiResponse();
            aiResponse.setContent(content);
            aiResponse.setTruncated(truncated);
            JsonNode usage = root.path("usage");
            aiResponse.setPromptTokens(usage.path("prompt_tokens").asInt());
            aiResponse.setCompletionTokens(usage.path("completion_tokens").asInt());
            log.info("AI调用完成 model={} json={} maxTokens={} 耗时={}ms 输出token={}",
                    useModel, jsonMode, maxTokens, System.currentTimeMillis() - start, aiResponse.getCompletionTokens());
            return aiResponse;
        } catch (BusinessException e) {
            throw e;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BusinessException(ErrorCode.AI_BUSY, "AI服务调用被中断");
        } catch (Exception e) {
            log.warn("AI调用失败（快速失败，不重试） model={} 耗时={}ms : {}",
                    useModel, System.currentTimeMillis() - start, e.toString());
            throw new BusinessException(ErrorCode.AI_BUSY, "AI服务繁忙，请稍后重试");
        }
    }

    @Override
    public AiResponse chatStream(String model, List<AiMessage> messages, double temperature,
                                 boolean jsonMode, int maxTokens, Consumer<String> onDelta) {
        String useModel = model == null || model.isBlank() ? props.getAi().getModel() : model;
        String body = buildBody(useModel, messages, temperature, jsonMode, maxTokens, true);
        long start = System.currentTimeMillis();

        try {
            // 注意：不能用 send()+ofLines()，那会等整包读完才返回；ofInputStream 才会真正增量
            HttpResponse<InputStream> response = httpClient.send(
                    buildRequest(body), HttpResponse.BodyHandlers.ofInputStream());
            if (response.statusCode() != 200) {
                String text = new String(response.body().readAllBytes(), StandardCharsets.UTF_8);
                log.error("AI流式调用失败 model={} status={} body={}", useModel, response.statusCode(), shortText(text));
                throw new BusinessException(ErrorCode.AI_BUSY, "AI服务调用失败，请检查模型配置");
            }

            StringBuilder full = new StringBuilder();
            StringBuilder rawSample = new StringBuilder();
            long[] firstTokenAt = {0};
            boolean[] truncated = {false};
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(response.body(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    String trimmed = line.trim();
                    if (rawSample.length() < 800) {
                        rawSample.append(trimmed).append('\n');
                    }
                    if (!trimmed.startsWith("data:")) {
                        continue;
                    }
                    String data = trimmed.substring(5).trim();
                    if (data.isEmpty() || "[DONE]".equals(data)) {
                        continue;
                    }
                    JsonNode node;
                    try {
                        node = objectMapper.readTree(data);
                    } catch (Exception ignore) {
                        continue;
                    }
                    // 上游可能在事件流里返回错误对象
                    if (node.has("error")) {
                        String msg = node.path("error").path("message").asText("上游返回错误");
                        log.error("AI流式返回错误 model={} msg={}", useModel, msg);
                        throw new BusinessException(ErrorCode.AI_BUSY, "AI服务返回错误：" + msg);
                    }
                    JsonNode delta = node.path("choices").path(0).path("delta").path("content");
                    if ("length".equals(node.path("choices").path(0).path("finish_reason").asText(""))) {
                        truncated[0] = true;
                    }
                    if (delta.isTextual() && !delta.asText().isEmpty()) {
                        if (firstTokenAt[0] == 0) {
                            firstTokenAt[0] = System.currentTimeMillis();
                            log.info("AI流式首字 model={} 首字耗时={}ms", useModel, firstTokenAt[0] - start);
                        }
                        full.append(delta.asText());
                        if (onDelta != null) {
                            onDelta.accept(delta.asText());
                        }
                    }
                }
            }

            // 少数情况下上游会把 stream 请求当成普通响应返回完整 JSON，这里顺手兼容掉
            if (full.length() == 0) {
                String raw = rawSample.toString().trim();
                int brace = raw.indexOf('{');
                if (brace >= 0) {
                    try {
                        JsonNode node = objectMapper.readTree(raw.substring(brace));
                        String content = node.path("choices").path(0).path("message").path("content").asText("");
                        if (!content.isBlank()) {
                            full.append(content);
                            if (onDelta != null) {
                                onDelta.accept(content);
                            }
                            log.info("AI流式接口返回了完整JSON，已直接采用 model={}", useModel);
                        }
                    } catch (Exception ignore) {
                        // 不是完整 JSON，按空流处理，由上层兜底
                    }
                }
            }

            if (full.length() == 0) {
                log.warn("AI流式返回内容为空 model={} 耗时={}ms 原始样本={}", useModel,
                        System.currentTimeMillis() - start, shortText(rawSample.toString()));
            }

            AiResponse aiResponse = new AiResponse();
            aiResponse.setContent(full.toString());
            aiResponse.setCompletionTokens(0);
            aiResponse.setTruncated(truncated[0]);
            if (truncated[0]) {
                log.warn("AI流式输出被 max_tokens 截断 model={} maxTokens={} 输出字符={}", useModel, maxTokens, full.length());
            }
            log.info("AI流式完成 model={} 总耗时={}ms 输出字符={}", useModel,
                    System.currentTimeMillis() - start, full.length());
            return aiResponse;
        } catch (BusinessException e) {
            throw e;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BusinessException(ErrorCode.AI_BUSY, "AI服务调用被中断");
        } catch (Exception e) {
            log.warn("AI流式调用失败 model={} 耗时={}ms : {}", useModel, System.currentTimeMillis() - start, e.toString());
            throw new BusinessException(ErrorCode.AI_BUSY, "AI服务繁忙，请稍后重试");
        }
    }

    private String buildBody(String model, List<AiMessage> messages, double temperature,
                             boolean jsonMode, int maxTokens, boolean stream) {
        List<Map<String, String>> msgs = messages.stream()
                .map(m -> Map.of("role", m.getRole(), "content", m.getContent()))
                .toList();

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", model);
        body.put("messages", msgs);
        body.put("temperature", temperature);
        // 关闭思考：否则模型可能把全部 max_tokens 用在 reasoning_content 上，正文为空
        if (props.getAi().isDisableThinking()) {
            body.put("thinking", Map.of("type", "disabled"));
        }
        if (stream) {
            body.put("stream", true);
        }
        if (jsonMode) {
            body.put("response_format", Map.of("type", "json_object"));
        }
        int limit = maxTokens > 0 ? maxTokens : props.getAi().getMaxTokens();
        if (limit > 0) {
            body.put("max_tokens", limit);
        }
        try {
            return objectMapper.writeValueAsString(body);
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.AI_BUSY, "AI请求构造失败");
        }
    }

    private HttpRequest buildRequest(String body) {
        String baseUrl = props.getAi().getBaseUrl();
        String url = baseUrl.endsWith("/") ? baseUrl + "chat/completions" : baseUrl + "/chat/completions";
        return HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(props.getAi().getTimeoutSeconds()))
                .header("Authorization", "Bearer " + props.getAi().getApiKey())
                .header("Content-Type", "application/json")
                .header("Accept", "text/event-stream")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
    }

    private String shortText(String text) {
        if (text == null) {
            return "";
        }
        return text.length() > 400 ? text.substring(0, 400) : text;
    }
}
