package com.ai.resume.ai;

import lombok.Data;

@Data
public class AiResponse {
    private String content;
    private Integer promptTokens;
    private Integer completionTokens;
    /** 是否因 max_tokens 被截断（finish_reason=length） */
    private Boolean truncated = Boolean.FALSE;
}
