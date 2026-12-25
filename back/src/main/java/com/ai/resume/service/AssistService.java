package com.ai.resume.service;

import com.ai.resume.ai.AiClient;
import com.ai.resume.ai.AiMessage;
import com.ai.resume.ai.AiResponse;
import com.ai.resume.common.BusinessException;
import com.ai.resume.common.ErrorCode;
import com.ai.resume.dto.AssistAnswerRequest;
import com.ai.resume.entity.Resume;
import com.ai.resume.mapper.ResumeMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AssistService {

    private final AsrTokenService asrTokenService;
    private final ResumeMapper resumeMapper;
    private final AiClient aiClient;

    public Map<String, Object> asrConfig() {
        return asrTokenService.getConfig();
    }

    public Map<String, Object> answer(Long userId, AssistAnswerRequest req) {
        StringBuilder userContent = new StringBuilder();
        if (req.getJobTitle() != null && !req.getJobTitle().isBlank()) {
            userContent.append("目标岗位：").append(req.getJobTitle()).append("\n");
        }
        if (req.getInterviewType() != null && !req.getInterviewType().isBlank()) {
            userContent.append("面试类型：").append(req.getInterviewType()).append("\n");
        }
        String resumeContent = loadResumeContent(req.getResumeId());
        if (!resumeContent.isBlank()) {
            userContent.append("候选人简历：\n").append(resumeContent).append("\n");
        }
        userContent.append("面试官问题：").append(req.getQuestion());

        List<AiMessage> messages = List.of(
                AiMessage.system("你是一位专业的求职面试答题助手。请根据候选人简历与岗位信息，针对面试官的问题，给出一个专业、口语化、适合直接口头作答的参考答案。要求：1) 直接输出答案正文，不要任何解释或前缀；2) 语言自然、口语化；3) 结构清晰可适当分点；4) 控制在150-300字左右。"),
                AiMessage.user(userContent.toString())
        );
        AiResponse resp = aiClient.chat(messages, 0.7);
        String answer = resp.getContent() == null ? "" : resp.getContent().trim();
        if (answer.isBlank()) {
            throw new BusinessException(ErrorCode.AI_BUSY, "AI未返回有效答案");
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("answer", answer);
        return result;
    }

    private String loadResumeContent(Long resumeId) {
        if (resumeId == null) {
            return "";
        }
        Resume resume = resumeMapper.selectById(resumeId);
        if (resume == null) {
            return "";
        }
        return resume.getParsedContent() != null ? resume.getParsedContent() : resume.getBaseInfo();
    }
}
