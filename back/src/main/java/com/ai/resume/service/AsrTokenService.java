package com.ai.resume.service;

import com.ai.resume.common.BusinessException;
import com.ai.resume.common.ErrorCode;
import com.ai.resume.config.PlatformProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

/**
 * 阿里云智能语音交互（NLS）Token 服务：服务端用 AccessKey 签名换取临时 Token，避免密钥暴露给前端
 */
@Slf4j
@Service
public class AsrTokenService {

    private static final DateTimeFormatter TS_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss'Z'");

    private final PlatformProperties props;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    private volatile String cachedToken;
    private volatile long cachedExpireAt;

    public AsrTokenService(PlatformProperties props, ObjectMapper objectMapper) {
        this.props = props;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    }

    public Map<String, Object> getConfig() {
        PlatformProperties.Asr asr = props.getAsr();
        if (asr == null || isBlank(asr.getAppKey()) || isBlank(asr.getAccessKeyId()) || isBlank(asr.getAccessKeySecret())) {
            throw new BusinessException(ErrorCode.SERVER_ERROR, "语音识别(ASR)未配置，请在 application.yml 中填写 platform.asr 相关信息");
        }
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("appKey", asr.getAppKey());
        map.put("wsUrl", asr.getWsUrl());
        map.put("token", getToken());
        return map;
    }

    private String getToken() {
        long now = System.currentTimeMillis() / 1000;
        if (cachedToken != null && cachedExpireAt - now > 60) {
            return cachedToken;
        }
        synchronized (this) {
            now = System.currentTimeMillis() / 1000;
            if (cachedToken != null && cachedExpireAt - now > 60) {
                return cachedToken;
            }
            String[] token = requestToken();
            cachedToken = token[0];
            cachedExpireAt = Long.parseLong(token[1]);
            return cachedToken;
        }
    }

    private String[] requestToken() {
        PlatformProperties.Asr asr = props.getAsr();
        Map<String, String> params = new TreeMap<>();
        params.put("AccessKeyId", asr.getAccessKeyId());
        params.put("Action", "CreateToken");
        params.put("Format", "JSON");
        params.put("RegionId", "cn-shanghai");
        params.put("SignatureMethod", "HMAC-SHA1");
        params.put("SignatureNonce", UUID.randomUUID().toString());
        params.put("SignatureVersion", "1.0");
        params.put("Timestamp", ZonedDateTime.now(ZoneOffset.UTC).format(TS_FORMAT));
        params.put("Version", "2019-02-28");

        String query = canonicalize(params);
        String stringToSign = "GET&%2F&" + percentEncode(query);
        String signature = percentEncode(hmacSha1(asr.getAccessKeySecret() + "&", stringToSign));

        String url = "https://" + asr.getEndpoint() + "/?" + query + "&Signature=" + signature;
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(10))
                    .GET()
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                log.error("获取ASR Token失败 status={}, body={}", response.statusCode(), response.body());
                throw new BusinessException(ErrorCode.SERVER_ERROR, "语音识别服务初始化失败");
            }
            JsonNode root = objectMapper.readTree(response.body());
            // 阿里云在 HTTP 200 中也可能返回错误信息（如 40020503 No permission!）；
            // 成功时 ErrMsg 通常是空字符串，不能只判断字段是否存在
            String errMsg = root.path("ErrMsg").asText("");
            if (!errMsg.isBlank()) {
                String code = root.path("ErrCode").asText("");
                log.error("获取ASR Token被拒绝 code={} msg={}", code, errMsg);
                throw new BusinessException(ErrorCode.SERVER_ERROR,
                        "语音识别授权失败：" + errMsg + "（" + code + "），请为 RAM 用户授予 AliyunNLSFullAccess 权限");
            }
            JsonNode tokenNode = root.path("Token");
            String id = tokenNode.path("Id").asText("");
            long expire = tokenNode.path("ExpireTime").asLong(0);
            if (id.isEmpty()) {
                throw new BusinessException(ErrorCode.SERVER_ERROR, "语音识别服务初始化失败");
            }
            return new String[]{id, String.valueOf(expire)};
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("获取ASR Token异常", e);
            throw new BusinessException(ErrorCode.SERVER_ERROR, "语音识别服务初始化失败");
        }
    }

    private String canonicalize(Map<String, String> params) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> e : params.entrySet()) {
            if (sb.length() > 0) {
                sb.append('&');
            }
            sb.append(percentEncode(e.getKey())).append('=').append(percentEncode(e.getValue()));
        }
        return sb.toString();
    }

    private String percentEncode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8)
                .replace("+", "%20")
                .replace("*", "%2A")
                .replace("%7E", "~");
    }

    private String hmacSha1(String key, String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), "HmacSHA1"));
            byte[] raw = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(raw);
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.SERVER_ERROR, "语音识别服务初始化失败");
        }
    }

    private boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
