package com.ai.resume.service;

import com.ai.resume.ai.AiClient;
import com.ai.resume.ai.AiMessage;
import com.ai.resume.ai.AiResponse;
import com.ai.resume.common.BusinessException;
import com.ai.resume.common.ErrorCode;
import com.ai.resume.common.PageResult;
import com.ai.resume.config.PlatformProperties;
import com.ai.resume.dto.ChatRequest;
import com.ai.resume.dto.InterviewCreateRequest;
import com.ai.resume.entity.InterviewMessage;
import com.ai.resume.entity.InterviewSession;
import com.ai.resume.entity.JdInfo;
import com.ai.resume.entity.Resume;
import com.ai.resume.entity.User;
import com.ai.resume.mapper.InterviewMessageMapper;
import com.ai.resume.mapper.InterviewSessionMapper;
import com.ai.resume.mapper.JdInfoMapper;
import com.ai.resume.mapper.ResumeMapper;
import com.ai.resume.mapper.UserMapper;
import com.ai.resume.util.JsonUtils;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class InterviewService {

    private static final String FINISH_PROMPT = "你是一位面试评估专家。请根据以上面试对话内容，给出专业复盘报告。只输出JSON：{\"totalScore\":0到100的整数,\"reviewReport\":{\"dimensionScores\":{\"表达能力\":0,\"技术深度\":0,\"逻辑清晰度\":0,\"岗位匹配度\":0},\"strengths\":[],\"weaknesses\":[],\"improveSuggestions\":[]}}。strengths/weaknesses/improveSuggestions 各不超过4条，每条不超过30字，避免空泛。";

    /** 单次提问与复盘报告的输出上限（报告条目多，给足额度避免 JSON 被截断） */
    private static final int TOKENS_QUESTION = 320;
    private static final int TOKENS_REPORT = 1600;

    private final InterviewSessionMapper sessionMapper;
    private final InterviewMessageMapper messageMapper;
    private final ResumeMapper resumeMapper;
    private final JdInfoMapper jdInfoMapper;
    private final UserMapper userMapper;
    private final AiClient aiClient;
    private final JsonUtils jsonUtils;
    private final QuotaService quotaService;
    private final PlatformProperties props;

    /** JD 存储上限 / 注入 prompt 的上限（全文塞进去会拖慢每一轮） */
    private static final int JD_STORE_MAX = 3000;
    private static final int JD_PROMPT_MAX = 1200;

    public Map<String, Object> createSession(Long userId, InterviewCreateRequest req) {
        InterviewSession session = new InterviewSession();
        session.setUserId(userId);
        session.setResumeId(req.getResumeId());
        session.setJdId(req.getJdId());
        session.setJdContent(resolveJdContent(req));
        session.setJobTitle(req.getJobTitle());
        session.setInterviewType(req.getInterviewType() == null ? "技术面" : req.getInterviewType());
        session.setDifficulty(req.getDifficulty() == null ? 1 : req.getDifficulty());
        session.setStatus(0);
        session.setQuestionCount(0);
        session.setMaxQuestion(req.getMaxQuestion() == null ? 10 : req.getMaxQuestion());
        session.setAiModel(props.getAi().getModel());
        session.setStartTime(LocalDateTime.now());
        sessionMapper.insert(session);

        User user = userMapper.selectById(userId);
        quotaService.checkAndConsume(user, "interview", session.getId());

        String resumeContent = loadResumeContent(req.getResumeId());

        String firstQuestion = callText(List.of(
                AiMessage.system(buildInterviewerPrompt(session, resumeContent)),
                AiMessage.user("请开始面试，提出第一个问题。")));

        InterviewMessage message = new InterviewMessage();
        message.setSessionId(session.getId());
        message.setRole("ai");
        message.setContent(firstQuestion);
        message.setSequence(1);
        message.setAiModel(props.getAi().getModel());
        messageMapper.insert(message);

        session.setQuestionCount(1);
        sessionMapper.updateById(session);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("sessionId", session.getId());
        result.put("aiQuestion", firstQuestion);
        result.put("messageId", message.getId());
        return result;
    }

    public Map<String, Object> chat(Long userId, Long sessionId, ChatRequest req) {
        InterviewSession session = getOwnSession(userId, sessionId);
        if (session.getStatus() != 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "面试已结束");
        }

        // 保存用户回答
        InterviewMessage userMessage = new InterviewMessage();
        userMessage.setSessionId(sessionId);
        userMessage.setRole("user");
        userMessage.setContent(req.getUserAnswer());
        userMessage.setSequence(session.getQuestionCount() * 2);
        messageMapper.insert(userMessage);

        // 构建历史上下文
        List<InterviewMessage> history = messageMapper.selectList(new LambdaQueryWrapper<InterviewMessage>()
                .eq(InterviewMessage::getSessionId, sessionId).orderByAsc(InterviewMessage::getSequence));
        List<AiMessage> messages = new ArrayList<>();
        messages.add(AiMessage.system(buildInterviewerPrompt(session, loadResumeContent(session.getResumeId()))));
        for (InterviewMessage m : history) {
            if ("ai".equals(m.getRole())) {
                messages.add(AiMessage.assistant(m.getContent()));
            } else if ("user".equals(m.getRole())) {
                messages.add(AiMessage.user(m.getContent()));
            }
        }

        String nextQuestion = callText(messages);

        InterviewMessage aiMessage = new InterviewMessage();
        aiMessage.setSessionId(sessionId);
        aiMessage.setRole("ai");
        aiMessage.setContent(nextQuestion);
        aiMessage.setSequence(session.getQuestionCount() * 2 + 1);
        aiMessage.setAiModel(props.getAi().getModel());
        messageMapper.insert(aiMessage);

        session.setQuestionCount(session.getQuestionCount() + 1);
        sessionMapper.updateById(session);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("aiQuestion", nextQuestion);
        result.put("messageId", aiMessage.getId());
        result.put("questionCount", session.getQuestionCount());
        result.put("maxQuestion", session.getMaxQuestion());
        return result;
    }

    public Map<String, Object> finish(Long userId, Long sessionId) {
        InterviewSession session = getOwnSession(userId, sessionId);
        if (session.getStatus() == 1) {
            // 幂等：已经结束过的面试直接返回已有报告，避免重复点击报错
            Map<String, Object> existing = new LinkedHashMap<>();
            existing.put("sessionId", sessionId);
            existing.put("totalScore", session.getTotalScore() == null ? 0 : session.getTotalScore());
            existing.put("reviewReport", parseOrRaw(session.getReviewReport()));
            return existing;
        }

        List<InterviewMessage> history = messageMapper.selectList(new LambdaQueryWrapper<InterviewMessage>()
                .eq(InterviewMessage::getSessionId, sessionId).orderByAsc(InterviewMessage::getSequence));

        long answered = history.stream()
                .filter(m -> "user".equals(m.getRole()) && m.getContent() != null && !m.getContent().isBlank())
                .count();

        JsonNode report;
        int totalScore;
        if (answered == 0) {
            // 一题未答：不调用大模型，直接生成一份“未作答”报告，保证一定能正常结束
            totalScore = 0;
            report = buildReport(null, 0, 0);
        } else {
            JsonNode rawReport = null;
            int aiScore = 0;
            try {
                List<AiMessage> messages = new ArrayList<>();
                messages.add(AiMessage.system(buildFinishPrompt(session)));
                for (InterviewMessage m : history) {
                    if ("ai".equals(m.getRole())) {
                        messages.add(AiMessage.assistant(m.getContent()));
                    } else if ("user".equals(m.getRole())) {
                        messages.add(AiMessage.user(m.getContent()));
                    }
                }
                AiResponse resp = aiClient.chat(props.getAi().getFastModel(), messages, 0.4, true, TOKENS_REPORT);
                JsonNode root = jsonUtils.parse(jsonUtils.extractJson(resp.getContent()));
                if (root != null) {
                    aiScore = root.path("totalScore").asInt(0);
                    rawReport = root.path("reviewReport");
                }
            } catch (Exception e) {
                log.warn("面试复盘生成失败，降级为本地基础报告 sessionId={} : {}", sessionId, e.getMessage());
            }
            totalScore = rawReport == null ? localScore(answered) : clamp(aiScore);
            report = buildReport(rawReport, answered, totalScore);
        }

        session.setStatus(1);
        session.setTotalScore(totalScore);
        session.setReviewReport(jsonUtils.toJson(report));
        session.setEndTime(LocalDateTime.now());
        sessionMapper.updateById(session);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("sessionId", sessionId);
        result.put("totalScore", totalScore);
        result.put("reviewReport", report);
        return result;
    }

    private static final String[] DIM_KEYS = {"表达能力", "技术深度", "逻辑清晰度", "岗位匹配度"};

    /** 依据作答数量给出的兜底分（AI 不可用时使用） */
    private int localScore(long answered) {
        return clamp((int) Math.min(85, 50 + answered * 5));
    }

    private int clamp(int score) {
        return Math.max(0, Math.min(100, score));
    }

    /**
     * 归一化复盘报告：保证四个维度、三组建议一定存在且结构正确，
     * 前端不会因为模型少给字段而渲染异常。
     */
    private JsonNode buildReport(JsonNode raw, long answered, int fallbackScore) {
        ObjectNode report = jsonUtils.createObjectNode();
        ObjectNode dims = jsonUtils.createObjectNode();
        JsonNode rawDims = raw == null ? null : raw.path("dimensionScores");
        for (String key : DIM_KEYS) {
            int value = fallbackScore;
            if (rawDims != null && rawDims.has(key) && rawDims.path(key).isNumber()) {
                value = rawDims.path(key).asInt();
            }
            dims.put(key, clamp(value));
        }
        report.set("dimensionScores", dims);

        if (answered == 0) {
            report.set("strengths", arrayOf("本次面试尚未作答，暂无可评估的亮点"));
            report.set("weaknesses", arrayOf("未回答任何问题，无法评估表达、专业深度与岗位匹配度"));
            report.set("improveSuggestions", arrayOf(
                    "建议先完整回答至少一个问题再结束面试，以便获得有参考价值的复盘",
                    "作答前可以先用 STAR 结构梳理清楚：情境、任务、行动、结果",
                    "回答时尽量给出具体项目和量化数据，例如性能提升比例、覆盖用户量"));
        } else {
            report.set("strengths", arrayOr(raw == null ? null : raw.path("strengths"),
                    "能够完整参与本次面试并回答提问"));
            report.set("weaknesses", arrayOr(raw == null ? null : raw.path("weaknesses"),
                    "本次为系统基础评估，AI 复盘服务暂时不可用"));
            report.set("improveSuggestions", arrayOr(raw == null ? null : raw.path("improveSuggestions"),
                    "建议稍后重新进入该面试记录，重新生成一次 AI 复盘报告"));
        }
        return report;
    }

    private ArrayNode arrayOf(String... values) {
        ArrayNode node = jsonUtils.createObjectNode().arrayNode();
        for (String v : values) {
            node.add(v);
        }
        return node;
    }

    private ArrayNode arrayOr(JsonNode raw, String... defaultValue) {
        if (raw != null && raw.isArray() && !raw.isEmpty()) {
            ArrayNode node = jsonUtils.createObjectNode().arrayNode();
            int count = 0;
            for (JsonNode item : raw) {
                String text = item.isTextual() ? item.asText() : item.toString();
                if (text != null && !text.isBlank()) {
                    node.add(text.trim());
                    if (++count >= 8) {
                        break;
                    }
                }
            }
            if (count > 0) {
                return node;
            }
        }
        return arrayOf(defaultValue);
    }

    public PageResult<InterviewSession> list(Long userId, long pageNum, long pageSize) {
        Page<InterviewSession> page = sessionMapper.selectPage(new Page<>(pageNum, pageSize),
                new LambdaQueryWrapper<InterviewSession>().eq(InterviewSession::getUserId, userId)
                        .orderByDesc(InterviewSession::getCreateTime));
        return PageResult.of(page);
    }

    public Map<String, Object> detail(Long userId, Long sessionId) {
        InterviewSession session = getOwnSession(userId, sessionId);
        List<InterviewMessage> messages = messageMapper.selectList(new LambdaQueryWrapper<InterviewMessage>()
                .eq(InterviewMessage::getSessionId, sessionId).orderByAsc(InterviewMessage::getSequence));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", session.getId());
        result.put("jobTitle", session.getJobTitle());
        result.put("interviewType", session.getInterviewType());
        result.put("difficulty", session.getDifficulty());
        result.put("status", session.getStatus());
        result.put("totalScore", session.getTotalScore());
        result.put("questionCount", session.getQuestionCount());
        result.put("maxQuestion", session.getMaxQuestion());
        result.put("createTime", session.getCreateTime());
        result.put("reviewReport", parseOrRaw(session.getReviewReport()));
        List<Map<String, Object>> msgs = new ArrayList<>();
        for (InterviewMessage m : messages) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("role", m.getRole());
            item.put("content", m.getContent());
            item.put("createTime", m.getCreateTime());
            msgs.add(item);
        }
        result.put("messages", msgs);
        return result;
    }

    public void delete(Long userId, Long sessionId) {
        getOwnSession(userId, sessionId);
        sessionMapper.deleteById(sessionId);
        messageMapper.delete(new LambdaQueryWrapper<InterviewMessage>().eq(InterviewMessage::getSessionId, sessionId));
    }

    private InterviewSession getOwnSession(Long userId, Long sessionId) {
        InterviewSession session = sessionMapper.selectById(sessionId);
        if (session == null || !session.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "面试记录不存在");
        }
        return session;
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

    /** 取本次面试要用的 JD：优先用前端粘贴的，其次按 jdId 从岗位库补 */
    private String resolveJdContent(InterviewCreateRequest req) {
        String jdContent = req.getJdContent();
        if ((jdContent == null || jdContent.isBlank()) && req.getJdId() != null) {
            JdInfo jd = jdInfoMapper.selectById(req.getJdId());
            if (jd != null) {
                jdContent = jd.getJdContent();
            }
        }
        return trimTo(jdContent, JD_STORE_MAX);
    }

    private String buildInterviewerPrompt(InterviewSession session, String resumeContent) {
        StringBuilder sb = new StringBuilder();
        sb.append("你是一位经验丰富的面试官，正在进行").append(session.getInterviewType())
                .append("面试，目标岗位：").append(session.getJobTitle())
                .append("，难度：").append(session.getDifficulty()).append("。");

        String jd = trimTo(session.getJdContent(), JD_PROMPT_MAX);
        if (jd != null && !jd.isBlank()) {
            sb.append("\n【岗位JD要点】\n").append(jd).append("\n")
                    .append("提问要求：紧扣上面 JD 中的技术要求、岗位职责和业务场景，优先覆盖 JD 明确写到的能力点；")
                    .append("不要照读 JD 原文，不要一次问多个问题。\n");
        }

        if (resumeContent != null && !resumeContent.isBlank()) {
            sb.append("候选人简历如下：\n").append(resumeContent).append("\n");
        }
        sb.append("请结合候选人回答进行针对性提问和追问，每次只输出一个问题，不要输出任何其他文字。");
        return sb.toString();
    }

    /** 复盘 prompt：有 JD 时要求评分与结论对齐岗位要求 */
    private String buildFinishPrompt(InterviewSession session) {
        StringBuilder sb = new StringBuilder(FINISH_PROMPT);
        String jd = trimTo(session.getJdContent(), JD_PROMPT_MAX);
        if (jd != null && !jd.isBlank()) {
            sb.append("\n目标岗位：").append(session.getJobTitle()).append("\n")
                    .append("岗位JD要点：\n").append(jd).append("\n")
                    .append("评分要求：dimensionScores 中的「岗位匹配度」必须对照 JD 中的具体要求打分；")
                    .append("strengths / weaknesses / improveSuggestions 要尽量引用 JD 里写到的技能或职责点，避免空泛。");
        }
        return sb.toString();
    }

    private String trimTo(String text, int max) {
        if (text == null) {
            return null;
        }
        String trimmed = text.trim();
        return trimmed.length() <= max ? trimmed : trimmed.substring(0, max);
    }

    private String callText(List<AiMessage> messages) {
        AiResponse resp = aiClient.chat(props.getAi().getFastModel(), messages, 0.7, false, TOKENS_QUESTION);
        String content = resp.getContent() == null ? "" : resp.getContent().trim();
        if (content.isBlank()) {
            throw new BusinessException(ErrorCode.AI_BUSY, "AI未返回有效内容");
        }
        return content;
    }

    private Object parseOrRaw(String json) {
        if (json == null || json.isBlank()) {
            return null;
        }
        JsonNode node = jsonUtils.parse(json);
        return node != null ? node : json;
    }
}
