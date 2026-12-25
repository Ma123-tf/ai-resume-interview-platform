package com.ai.resume.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 平台自定义配置
 */
@Data
@Component
@ConfigurationProperties(prefix = "platform")
public class PlatformProperties {

    private Jwt jwt = new Jwt();
    private Ai ai = new Ai();
    private Oss oss = new Oss();
    private Payment payment = new Payment();
    private Export export = new Export();
    private Asr asr = new Asr();

    @Data
    public static class Jwt {
        private String secret;
        private int expireMinutes = 30;
        private int refreshExpireDays = 7;
    }

    @Data
    public static class Ai {
        private String baseUrl;
        private String apiKey;
        /** 默认（质量优先）模型 */
        private String model;
        /** 快速模型：用于简历解析、JD匹配等结构化抽取任务，显著降低等待时间 */
        private String fastModel;
        private int timeoutSeconds = 60;
        /** 单次响应最大 token，0 表示不限制 */
        private int maxTokens = 0;
        /**
         * 是否关闭模型的「思考」过程。
         * 结构化抽取/改写这类任务不需要长思考，开启思考会出现
         * "token 全花在 reasoning_content、正文为空" 导致解析失败，且延迟翻几倍。
         */
        private boolean disableThinking = true;
    }

    @Data
    public static class Oss {
        private String endpoint;
        private String accessKeyId;
        private String accessKeySecret;
        private String bucket;
        private String baseUrl;
        private String dirResume = "resume";
        private String dirAvatar = "avatar";
        private String dirExport = "resume/export";
    }

    @Data
    public static class Payment {
        private String mode = "mock";
        private boolean mockAutoSuccess = true;
    }

    @Data
    public static class Export {
        private String fontPath = "C:/Windows/Fonts/msyh.ttc";
    }

    @Data
    public static class Asr {
        private String appKey;
        private String accessKeyId;
        private String accessKeySecret;
        private String endpoint = "nls-meta.cn-shanghai.aliyuncs.com";
        private String wsUrl = "wss://nls-gateway.cn-shanghai.aliyuncs.com/ws/v1";
    }
}
