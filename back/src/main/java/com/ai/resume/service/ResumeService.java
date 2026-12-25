package com.ai.resume.service;

import com.ai.resume.ai.AiClient;
import com.ai.resume.ai.AiMessage;
import com.ai.resume.ai.AiResponse;
import com.ai.resume.common.BusinessException;
import com.ai.resume.common.ErrorCode;
import com.ai.resume.common.PageResult;
import com.ai.resume.config.PlatformProperties;
import com.ai.resume.dto.ResumeCreateRequest;
import com.ai.resume.dto.ResumeOptimizeRequest;
import com.ai.resume.entity.*;
import com.ai.resume.mapper.*;
import com.ai.resume.oss.OssService;
import com.ai.resume.util.FileTextExtractor;
import com.ai.resume.util.JsonUtils;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@Service
@RequiredArgsConstructor
public class ResumeService {

    /** 输入正文上限：超长简历截断，避免 prompt 过长拖慢首字 */
    private static final int MAX_INPUT_CHARS = 8000;
    /** 各阶段输出 token 上限：在"够用"和"别拖慢"之间取平衡，过小会截断成非法 JSON（截断时还会自动放大一次） */
    private static final int TOKENS_PARSE = 1800;
    private static final int TOKENS_MATCH = 1000;
    private static final int TOKENS_OPTIMIZE = 2600;
    private static final int TOKENS_DIAGNOSE = 800;
    /** 截断放大重试的上限 */
    private static final int TOKENS_MAX = 4000;
    /** 解析失败后的后台重试次数与间隔（秒） */
    private static final int MAX_AUTO_RETRY = 2;
    private static final int[] RETRY_DELAY_SECONDS = {45, 120};

    private static final String PARSE_PROMPT = "你是简历解析专家。从简历文本中提取结构化信息，只输出JSON，不要解释文字，不要换行缩进。结构：{\"basicInfo\":{\"name\":\"\",\"phone\":\"\",\"email\":\"\",\"city\":\"\",\"targetJob\":\"\",\"yearsOfExperience\":\"\"},\"education\":[{\"school\":\"\",\"degree\":\"\",\"major\":\"\",\"startDate\":\"\",\"endDate\":\"\"}],\"workExperience\":[{\"company\":\"\",\"position\":\"\",\"startDate\":\"\",\"endDate\":\"\",\"description\":\"\"}],\"projectExperience\":[{\"name\":\"\",\"role\":\"\",\"description\":\"\",\"achievements\":\"\"}],\"skills\":[],\"certificates\":[],\"selfEvaluation\":\"\"}。规则：没有内容的字段直接省略，不要输出空字符串或空数组；skills 最多12个；certificates 最多5个；每条 description 不超过80字；selfEvaluation 不超过60字；不要编造简历里没有的信息。";

    private static final String MATCH_PROMPT = "你是资深HR，分析简历与岗位JD的匹配度。只输出JSON，不要解释、不要换行缩进：{\"matchScore\":0到100的整数,\"matchDetail\":{\"matchedSkills\":[],\"missingSkills\":[],\"advantages\":[],\"suggestions\":[]}}。每个数组最多4项，每项不超过20字。";

    private static final String OPTIMIZE_CONTENT_PROMPT = "你是资深简历优化专家，擅长STAR法则和量化成果表达。根据简历内容和目标岗位重写简历。只输出JSON，不要解释文字，不要换行缩进：{\"basicInfo\":{...},\"education\":[...],\"workExperience\":[...],\"projectExperience\":[...],\"skills\":[...],\"selfEvaluation\":\"...\"}。要求：量化成果、贴合岗位关键词、删除空话；每条 description 不超过100字且只保留2个要点；selfEvaluation 不超过60字；education 保持原样；总输出不超过1000字。";

    private static final String DIAGNOSE_PROMPT = "你是资深HR，评估这份简历与目标岗位的匹配情况。只输出JSON，不要解释、不要换行缩进：{\"score\":0到100的整数,\"strengths\":[],\"weaknesses\":[],\"suggestions\":[],\"keywordCoverage\":[]}。strengths/weaknesses/suggestions 各不超过3条且每条不超过25字；keywordCoverage 为关键词数组，不超过8个。";

    /** 流式解析线程池 */
    private final ExecutorService streamExecutor = Executors.newFixedThreadPool(4, r -> {
        Thread t = new Thread(r, "resume-stream");
        t.setDaemon(true);
        return t;
    });
    /** 解析失败后的后台重试调度器 */
    private final ScheduledExecutorService retryScheduler = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "resume-parse-retry");
        t.setDaemon(true);
        return t;
    });
    /** 已排队的重试次数，避免同一份简历重复排队 */
    private final Map<Long, Integer> retryAttempts = new ConcurrentHashMap<>();

    private final ResumeMapper resumeMapper;
    private final ResumeVersionMapper resumeVersionMapper;
    private final ResumeOptimizeRecordMapper optimizeRecordMapper;
    private final ResumeJdMatchMapper resumeJdMatchMapper;
    private final JdInfoMapper jdInfoMapper;
    private final UserMapper userMapper;
    private final AiClient aiClient;
    private final JsonUtils jsonUtils;
    private final QuotaService quotaService;
    private final OssService ossService;
    private final FileTextExtractor fileTextExtractor;
    private final PdfService pdfService;
    private final PlatformProperties props;

    public Map<String, Object> upload(MultipartFile file) {
        try {
            byte[] bytes = file.getBytes();
            String name = file.getOriginalFilename();
            String text = fileTextExtractor.extract(bytes, name);
            String url = ossService.upload(bytes, name, file.getContentType(), props.getOss().getDirResume());
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("fileUrl", url);
            r.put("fileName", name);
            r.put("text", text);
            return r;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.SERVER_ERROR, "文件上传失败：" + e.getMessage());
        }
    }

    public Map<String, Object> create(Long userId, ResumeCreateRequest req) {
        Resume resume = new Resume();
        resume.setUserId(userId);
        resume.setResumeName(req.getResumeName());
        resume.setOriginalFileUrl(req.getOriginalFileUrl());
        resume.setTemplateId(req.getTemplateId());
        resume.setStatus(0);
        resume.setCurrentVersion(1);
        resume.setIsDefault(0);
        resumeMapper.insert(resume);
        Long resumeId = resume.getId();

        String resumeText = req.getResumeText();
        String jdContent = req.getJdContent();
        if ((jdContent == null || jdContent.isBlank()) && req.getJdId() != null) {
            JdInfo jd = jdInfoMapper.selectById(req.getJdId());
            if (jd != null) {
                jdContent = jd.getJdContent();
            }
        }

        boolean hasText = resumeText != null && !resumeText.isBlank();
        boolean hasJd = jdContent != null && !jdContent.isBlank();
        final String parseInput = limitInput(resumeText);
        final String matchInput = limitInput(jdContent);

        // 解析与岗位匹配互相独立，并行执行，总耗时约等于较慢的那一个（原来串行相加）
        CompletableFuture<ParseResult> parseFuture = hasText
                ? CompletableFuture.supplyAsync(() -> doParse(parseInput))
                : CompletableFuture.completedFuture(ParseResult.EMPTY);
        CompletableFuture<MatchResult> matchFuture = (hasText && hasJd)
                ? CompletableFuture.supplyAsync(() -> doMatch(parseInput, matchInput))
                : CompletableFuture.completedFuture(null);

        ParseResult parsed = parseFuture.join();
        MatchResult match = matchFuture.join();

        Integer matchScore = null;
        String matchDetail = null;
        if (match != null) {
            matchScore = match.score();
            matchDetail = match.detailJson();
            if (req.getJdId() != null) {
                upsertJdMatch(resumeId, req.getJdId(), userId, matchScore, matchDetail);
            }
        }

        resume.setParsedContent(parsed.parsedJson());
        resume.setBaseInfo(parsed.baseInfoJson());
        resume.setStatus(parsed.status());
        resumeMapper.updateById(resume);

        if (parsed.status() == 4 && hasText) {
            // 失败快速返回给用户，后台按退避节奏自动重试，不阻塞本次请求
            scheduleParseRetry(resumeId, parseInput, 1);
        }

        ResumeVersion version = new ResumeVersion();
        version.setResumeId(resumeId);
        version.setVersionNo(1);
        version.setVersionName("原始版本");
        version.setContent(parsed.parsedJson());
        version.setMatchScore(matchScore);
        version.setMatchJdId(req.getJdId());
        version.setSource("original");
        resumeVersionMapper.insert(version);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", resumeId);
        result.put("resumeName", req.getResumeName());
        result.put("matchScore", matchScore);
        result.put("status", resume.getStatus());
        return result;
    }

    /** 简历解析结果（解析失败时不抛异常，落库为状态4，保证创建流程可用） */
    private record ParseResult(String parsedJson, String baseInfoJson, int status) {
        static final ParseResult EMPTY = new ParseResult(null, null, 0);
    }

    /** JD匹配结果 */
    private record MatchResult(int score, String detailJson) {
    }

    private ParseResult doParse(String resumeText) {
        try {
            JsonNode parsed = callJson(props.getAi().getFastModel(),
                    List.of(AiMessage.system(PARSE_PROMPT), AiMessage.user(limitInput(resumeText))), 0.2, TOKENS_PARSE, "简历解析");
            JsonNode basicInfo = parsed.get("basicInfo");
            return new ParseResult(jsonUtils.toJson(parsed),
                    basicInfo == null ? null : jsonUtils.toJson(basicInfo), 2);
        } catch (Exception e) {
            log.warn("简历解析失败，标记为解析失败状态：{}", e.getMessage());
            return new ParseResult(null, null, 4);
        }
    }

    private MatchResult doMatch(String resumeText, String jdContent) {
        try {
            JsonNode match = callJson(props.getAi().getFastModel(),
                    List.of(AiMessage.system(MATCH_PROMPT),
                            AiMessage.user("简历内容：\n" + limitInput(resumeText) + "\n\n岗位JD：\n" + limitInput(jdContent))), 0.2, TOKENS_MATCH, "JD匹配");
            return new MatchResult(match.path("matchScore").asInt(0), jsonUtils.toJson(match.path("matchDetail")));
        } catch (Exception e) {
            log.warn("JD匹配失败，跳过匹配结果：{}", e.getMessage());
            return null;
        }
    }

    public PageResult<Map<String, Object>> list(Long userId, long pageNum, long pageSize) {
        Page<Resume> page = resumeMapper.selectPage(new Page<>(pageNum, pageSize),
                new LambdaQueryWrapper<Resume>().eq(Resume::getUserId, userId).orderByDesc(Resume::getCreateTime));
        List<Long> ids = page.getRecords().stream().map(Resume::getId).toList();
        Map<Long, Integer> scoreMap = getMatchScoreMap(ids);
        List<Map<String, Object>> list = new ArrayList<>();
        for (Resume r : page.getRecords()) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", r.getId());
            item.put("resumeName", r.getResumeName());
            item.put("matchScore", scoreMap.get(r.getId()));
            item.put("createTime", r.getCreateTime());
            item.put("hasJd", scoreMap.get(r.getId()) != null);
            item.put("status", r.getStatus());
            list.add(item);
        }
        return PageResult.of(list, page.getTotal(), pageNum, pageSize);
    }

    public Map<String, Object> detail(Long userId, Long resumeId) {
        Resume resume = getOwnResume(userId, resumeId);
        Map<Long, Integer> scoreMap = getMatchScoreMap(List.of(resumeId));
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", resume.getId());
        result.put("resumeName", resume.getResumeName());
        result.put("originalFileUrl", resume.getOriginalFileUrl());
        result.put("matchScore", scoreMap.get(resumeId));
        result.put("baseInfo", parseOrRaw(resume.getBaseInfo()));
        result.put("parsedContent", parseOrRaw(resume.getParsedContent()));
        result.put("diagnoseReport", parseOrRaw(resume.getDiagnoseReport()));
        result.put("optimizedContent", parseOrRaw(resume.getOptimizedContent()));
        result.put("status", resume.getStatus());
        result.put("createTime", resume.getCreateTime());
        return result;
    }

    public Map<String, Object> optimize(Long userId, Long resumeId, ResumeOptimizeRequest req) {
        Resume resume = getOwnResume(userId, resumeId);
        User user = userMapper.selectById(userId);
        quotaService.checkAndConsume(user, "resume", resumeId);

        if (resume.getParsedContent() == null || resume.getParsedContent().isBlank()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "简历尚未解析完成，无法优化");
        }

        String jdContent = null;
        if (req.getJdId() != null) {
            JdInfo jd = jdInfoMapper.selectById(req.getJdId());
            if (jd != null) {
                jdContent = jd.getJdContent();
            }
        }

        StringBuilder prompt = new StringBuilder();
        prompt.append("简历内容：\n").append(resume.getParsedContent()).append("\n\n");
        prompt.append("目标岗位：").append(req.getTargetJob() == null ? "" : req.getTargetJob()).append("\n");
        if (jdContent != null) {
            prompt.append("岗位JD：\n").append(jdContent).append("\n");
        }
        if (req.getExtraRequire() != null) {
            prompt.append("额外要求：").append(req.getExtraRequire()).append("\n");
        }

        final String promptText = prompt.toString();
        long start = System.currentTimeMillis();
        // 重写简历（大输出）与诊断报告（小输出）并行：原来串行输出两段内容，诊断部分白白拖慢整体
        CompletableFuture<JsonNode> contentFuture = CompletableFuture.supplyAsync(() -> callJson(
                props.getAi().getModel(),
                List.of(AiMessage.system(OPTIMIZE_CONTENT_PROMPT), AiMessage.user(promptText)), 0.3, TOKENS_OPTIMIZE, "简历优化"));
        CompletableFuture<JsonNode> diagnoseFuture = CompletableFuture.supplyAsync(() -> {
            try {
                return callJson(props.getAi().getFastModel(),
                        List.of(AiMessage.system(DIAGNOSE_PROMPT), AiMessage.user(promptText)), 0.2, TOKENS_DIAGNOSE, "简历诊断");
            } catch (Exception e) {
                log.warn("简历诊断生成失败，跳过诊断报告：{}", e.getMessage());
                return null;
            }
        });

        JsonNode optimizedNode = unwrap(contentFuture.join(), "optimizedContent");
        JsonNode diagnoseNode = unwrap(diagnoseFuture.join(), "diagnoseReport");
        int duration = (int) (System.currentTimeMillis() - start);

        if (optimizedNode == null || optimizedNode.isNull() || optimizedNode.isEmpty()) {
            throw new BusinessException(ErrorCode.AI_BUSY, "简历优化结果为空，请稍后重试");
        }
        String optimizedJson = jsonUtils.toJson(optimizedNode);
        String diagnoseJson = diagnoseNode != null ? jsonUtils.toJson(diagnoseNode) : null;

        int newVersion = (resume.getCurrentVersion() == null ? 1 : resume.getCurrentVersion()) + 1;
        resume.setOptimizedContent(optimizedJson);
        resume.setDiagnoseReport(diagnoseJson);
        resume.setCurrentVersion(newVersion);
        resume.setStatus(3);
        resumeMapper.updateById(resume);

        ResumeVersion version = new ResumeVersion();
        version.setResumeId(resumeId);
        version.setVersionNo(newVersion);
        version.setVersionName("AI优化版");
        version.setContent(optimizedJson);
        version.setMatchJdId(req.getJdId());
        version.setSource("ai_optimize");
        resumeVersionMapper.insert(version);

        ResumeOptimizeRecord record = new ResumeOptimizeRecord();
        record.setUserId(userId);
        record.setResumeId(resumeId);
        record.setResumeVersionId(version.getId());
        record.setTargetJob(req.getTargetJob());
        record.setJdId(req.getJdId());
        record.setPromptText(prompt.toString());
        record.setAiResponse(optimizedJson);
        record.setStatus(0);
        record.setDurationMs(duration);
        optimizeRecordMapper.insert(record);

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("optimizedContent", optimizedNode);
        resp.put("diagnoseReport", diagnoseNode);
        return resp;
    }

    public Map<String, Object> match(Long userId, Long resumeId, Long jdId, String jdContent) {
        Resume resume = getOwnResume(userId, resumeId);
        if (jdContent == null || jdContent.isBlank()) {
            if (jdId != null) {
                JdInfo jd = jdInfoMapper.selectById(jdId);
                if (jd != null) {
                    jdContent = jd.getJdContent();
                }
            }
        }
        if (jdContent == null || jdContent.isBlank()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "请提供岗位JD");
        }
        if (resume.getParsedContent() == null || resume.getParsedContent().isBlank()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "简历尚未解析完成");
        }
        JsonNode match = callJson(props.getAi().getFastModel(),
                List.of(AiMessage.system(MATCH_PROMPT),
                        AiMessage.user("简历内容：\n" + resume.getParsedContent() + "\n\n岗位JD：\n" + limitInput(jdContent))), 0.2, TOKENS_MATCH, "岗位匹配");
        int matchScore = match.path("matchScore").asInt(0);
        String matchDetail = jsonUtils.toJson(match.path("matchDetail"));
        if (jdId != null) {
            upsertJdMatch(resumeId, jdId, userId, matchScore, matchDetail);
        }
        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("matchScore", matchScore);
        resp.put("matchDetail", jsonUtils.parse(matchDetail));
        return resp;
    }

    public Map<String, Object> export(Long userId, Long resumeId) {
        Resume resume = getOwnResume(userId, resumeId);
        String content = resume.getOptimizedContent() != null ? resume.getOptimizedContent() : resume.getParsedContent();
        if (content == null || content.isBlank()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "暂无简历内容可导出");
        }
        byte[] pdf = pdfService.generateResumePdf(content);
        String url = ossService.upload(pdf, resume.getResumeName() + ".pdf", "application/pdf", props.getOss().getDirExport());
        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("pdfUrl", url);
        return resp;
    }

    public void delete(Long userId, Long resumeId) {
        getOwnResume(userId, resumeId);
        resumeMapper.deleteById(resumeId);
    }

    public List<ResumeVersion> versions(Long userId, Long resumeId) {
        getOwnResume(userId, resumeId);
        return resumeVersionMapper.selectList(new LambdaQueryWrapper<ResumeVersion>()
                .eq(ResumeVersion::getResumeId, resumeId).orderByDesc(ResumeVersion::getVersionNo));
    }

    private void upsertJdMatch(Long resumeId, Long jdId, Long userId, Integer matchScore, String matchDetail) {
        ResumeJdMatch m = resumeJdMatchMapper.selectOne(new LambdaQueryWrapper<ResumeJdMatch>()
                .eq(ResumeJdMatch::getResumeId, resumeId).eq(ResumeJdMatch::getJdId, jdId));
        if (m == null) {
            m = new ResumeJdMatch();
            m.setResumeId(resumeId);
            m.setJdId(jdId);
            m.setUserId(userId);
        }
        m.setMatchScore(matchScore);
        m.setMatchDetail(matchDetail);
        m.setMatchTime(LocalDateTime.now());
        if (m.getId() == null) {
            resumeJdMatchMapper.insert(m);
        } else {
            resumeJdMatchMapper.updateById(m);
        }
    }

    private Resume getOwnResume(Long userId, Long resumeId) {
        Resume resume = resumeMapper.selectById(resumeId);
        if (resume == null || !resume.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "简历不存在");
        }
        return resume;
    }

    /**
     * 重新解析：从 OSS 取回原始文件 → 重新提取文本 → 重新调用 AI。
     * 用于「解析失败」后自助恢复，不必删掉重传。
     */
    public Map<String, Object> reparse(Long userId, Long resumeId) {
        Resume resume = getOwnResume(userId, resumeId);
        String url = resume.getOriginalFileUrl();
        if (url == null || url.isBlank()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "该简历没有原始文件，无法重新解析，请重新上传");
        }
        byte[] bytes = ossService.download(url);
        if (bytes == null || bytes.length == 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "原始文件读取失败，请重新上传");
        }
        String text = fileTextExtractor.extract(bytes, url);
        if (text == null || text.isBlank()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "未能从原始文件中提取到文本（可能是扫描版 PDF）");
        }

        ParseResult parsed = doParse(text);
        if (parsed.status() != 2) {
            scheduleParseRetry(resumeId, limitInput(text), 1);
            throw new BusinessException(ErrorCode.AI_BUSY, "重新解析仍未成功，已转入后台自动重试");
        }

        resume.setParsedContent(parsed.parsedJson());
        resume.setBaseInfo(parsed.baseInfoJson());
        resume.setStatus(2);
        resumeMapper.updateById(resume);
        updateOriginalVersion(resumeId, parsed.parsedJson());
        log.info("简历重新解析成功 resumeId={}", resumeId);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", resumeId);
        result.put("status", 2);
        return result;
    }

    private Map<Long, Integer> getMatchScoreMap(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Map.of();
        }
        QueryWrapper<ResumeVersion> qw = new QueryWrapper<>();
        qw.select("resume_id", "MAX(match_score) AS match_score");
        qw.in("resume_id", ids);
        qw.isNotNull("match_score");
        qw.groupBy("resume_id");
        List<Map<String, Object>> maps = resumeVersionMapper.selectMaps(qw);
        Map<Long, Integer> result = new HashMap<>();
        for (Map<String, Object> m : maps) {
            Object rid = m.get("resume_id");
            Object score = m.get("match_score");
            if (rid != null && score != null) {
                result.put(Long.valueOf(rid.toString()), Integer.valueOf(score.toString()));
            }
        }
        return result;
    }

    private Object parseOrRaw(String json) {
        if (json == null || json.isBlank()) {
            return null;
        }
        JsonNode node = jsonUtils.parse(json);
        return node != null ? node : json;
    }

    private JsonNode callJson(String model, List<AiMessage> messages, double temperature, int maxTokens) {
        return callJson(model, messages, temperature, maxTokens, "AI任务");
    }

    /**
     * 调用并解析 JSON：如果模型输出被 max_tokens 截断，自动放大一倍额度再试一次
     * （这不是网络重试，只在"输出没写完"时发生，避免把一份长简历判成解析失败）
     */
    private JsonNode callJson(String model, List<AiMessage> messages, double temperature,
                              int maxTokens, String label) {
        AiResponse resp = aiClient.chat(model, messages, temperature, true, maxTokens);
        JsonNode node = parseAiJson(resp, label);
        if (node == null && Boolean.TRUE.equals(resp.getTruncated())) {
            int bigger = Math.min(maxTokens * 2, TOKENS_MAX);
            if (bigger > maxTokens) {
                log.warn("{} 输出被截断(maxTokens={})，放大到 {} 重试", label, maxTokens, bigger);
                resp = aiClient.chat(model, messages, temperature, true, bigger);
                node = parseAiJson(resp, label);
            }
        }
        if (node == null) {
            throw new BusinessException(ErrorCode.AI_BUSY, "AI返回内容格式异常");
        }
        return node;
    }

    private JsonNode parseAiJson(AiResponse resp, String label) {
        String raw = resp.getContent();
        JsonNode node = jsonUtils.parse(jsonUtils.extractJson(raw));
        if (node == null) {
            log.warn("{} JSON解析失败 truncated={} 原始输出前600字：{}", label, resp.getTruncated(), abbreviate(raw, 600));
        }
        return node;
    }

    private String abbreviate(String text, int max) {
        if (text == null) {
            return "";
        }
        String oneLine = text.replaceAll("\\s+", " ");
        return oneLine.length() <= max ? oneLine : oneLine.substring(0, max) + "...";
    }

    /** 模型有时会把结果再包一层，这里统一取出目标字段 */
    private JsonNode unwrap(JsonNode node, String field) {
        if (node == null || node.isNull()) {
            return null;
        }
        JsonNode inner = node.get(field);
        return inner != null && !inner.isNull() ? inner : node;
    }

    private String limitInput(String text) {
        if (text == null) {
            return null;
        }
        String trimmed = text.trim();
        return trimmed.length() <= MAX_INPUT_CHARS ? trimmed : trimmed.substring(0, MAX_INPUT_CHARS);
    }

    // ==================== 流式解析 ====================

    /**
     * 流式解析：模型每输出一段就推给前端，首字通常在 1 秒内到达。
     * 事件：start / delta{chars,stage} / done{id,status} / error{message}
     */
    public SseEmitter createStreaming(Long userId, ResumeCreateRequest req) {
        SseEmitter emitter = new SseEmitter(180_000L);

        streamExecutor.execute(() -> {
            Resume resume = new Resume();
            resume.setUserId(userId);
            resume.setResumeName(req.getResumeName());
            resume.setOriginalFileUrl(req.getOriginalFileUrl());
            resume.setTemplateId(req.getTemplateId());
            resume.setStatus(0);
            resume.setCurrentVersion(1);
            resume.setIsDefault(0);
            resumeMapper.insert(resume);
            Long resumeId = resume.getId();
            long start = System.currentTimeMillis();

            String resumeText = req.getResumeText();
            final String input = limitInput(resumeText);
            String jdContent = req.getJdContent();
            if ((jdContent == null || jdContent.isBlank()) && req.getJdId() != null) {
                JdInfo jd = jdInfoMapper.selectById(req.getJdId());
                if (jd != null) {
                    jdContent = jd.getJdContent();
                }
            }
            final String matchJd = limitInput(jdContent);

            try {
                Map<String, Object> init = new LinkedHashMap<>();
                init.put("id", resumeId);
                init.put("resumeName", req.getResumeName());
                emitter.send(SseEmitter.event().name("start").data(init, MediaType.APPLICATION_JSON));

                if (input == null || input.isBlank()) {
                    throw new BusinessException(ErrorCode.BAD_REQUEST, "没有可解析的简历文本");
                }

                CompletableFuture<MatchResult> matchFuture = (matchJd != null && !matchJd.isBlank())
                        ? CompletableFuture.supplyAsync(() -> doMatch(input, matchJd))
                        : CompletableFuture.completedFuture(null);

                StringBuilder acc = new StringBuilder();
                long[] lastEmitAt = {0};
                AtomicBoolean clientGone = new AtomicBoolean(false);
                List<AiMessage> parseMessages = List.of(AiMessage.system(PARSE_PROMPT), AiMessage.user(input));
                String full;

                try {
                    AiResponse resp = aiClient.chatStream(
                            props.getAi().getFastModel(), parseMessages,
                            // 流式解析不用 response_format=json_object：实测上游会因此把首字推迟到 ~2.9s，
                            // 普通流式首字约 1.6s；JSON 合法性由 prompt 约束 + extractJson 兜底保证
                            0.2, false, TOKENS_PARSE,
                            delta -> {
                                acc.append(delta);
                                long now = System.currentTimeMillis();
                                if (now - lastEmitAt[0] < 120) {
                                    return;
                                }
                                lastEmitAt[0] = now;
                                try {
                                    Map<String, Object> ev = new LinkedHashMap<>();
                                    ev.put("chars", acc.length());
                                    ev.put("stage", detectStage(acc.toString()));
                                    ev.put("elapsedMs", now - start);
                                    emitter.send(SseEmitter.event().name("delta").data(ev, MediaType.APPLICATION_JSON));
                                } catch (Exception e) {
                                    clientGone.set(true);
                                    throw new RuntimeException("客户端已断开", e);
                                }
                            });

                    full = acc.length() > 0 ? acc.toString() : resp.getContent();
                    if (full == null || full.isBlank()) {
                        // 上游偶发「空流」：HTTP 200 但一个内容分片都没有。交给下面的非流式兜底
                        log.warn("流式解析返回空内容，改用非流式补一次 resumeId={}", resumeId);
                        sendNote(emitter, "模型未返回内容，正在用备用方式重新解析…");
                        full = null;
                    }
                } catch (Exception streamError) {
                    if (clientGone.get()) {
                        throw streamError;
                    }
                    log.warn("流式解析异常，改用非流式补一次 resumeId={} : {}", resumeId, streamError.getMessage());
                    sendNote(emitter, "连接中断，正在用备用方式重新解析…");
                    full = null;
                }

                JsonNode parsed = (full == null || full.isBlank())
                        ? null : jsonUtils.parse(jsonUtils.extractJson(full));
                if (parsed == null) {
                    // 流式没给出可用 JSON（空流/中断/输出被截断）：用非流式补齐，截断会自动放大额度
                    log.warn("流式结果不可用，改用非流式解析 resumeId={} 已收到字符={}",
                            resumeId, full == null ? 0 : full.length());
                    parsed = callJson(props.getAi().getFastModel(), parseMessages, 0.2, TOKENS_PARSE, "简历解析");
                }

                Integer matchScore = null;
                String matchDetail = null;
                MatchResult match = null;
                try {
                    match = matchFuture.get(15, TimeUnit.SECONDS);
                } catch (Exception ignore) {
                    // 匹配慢于解析时不等它，先返回解析结果
                }
                if (match != null) {
                    matchScore = match.score();
                    matchDetail = match.detailJson();
                    if (req.getJdId() != null) {
                        upsertJdMatch(resumeId, req.getJdId(), userId, matchScore, matchDetail);
                    }
                }

                JsonNode basicInfo = parsed.get("basicInfo");
                resume.setParsedContent(jsonUtils.toJson(parsed));
                resume.setBaseInfo(basicInfo == null ? null : jsonUtils.toJson(basicInfo));
                resume.setStatus(2);
                resumeMapper.updateById(resume);

                ResumeVersion version = new ResumeVersion();
                version.setResumeId(resumeId);
                version.setVersionNo(1);
                version.setVersionName("原始版本");
                version.setContent(jsonUtils.toJson(parsed));
                version.setMatchScore(matchScore);
                version.setMatchJdId(req.getJdId());
                version.setSource("original");
                resumeVersionMapper.insert(version);

                Map<String, Object> done = new LinkedHashMap<>();
                done.put("id", resumeId);
                done.put("resumeName", req.getResumeName());
                done.put("status", 2);
                done.put("matchScore", matchScore);
                done.put("elapsedMs", System.currentTimeMillis() - start);
                emitter.send(SseEmitter.event().name("done").data(done, MediaType.APPLICATION_JSON));
                emitter.complete();
                log.info("流式解析完成 resumeId={} 耗时={}ms", resumeId, System.currentTimeMillis() - start);
            } catch (Exception e) {
                log.warn("流式解析失败 resumeId={} 耗时={}ms : {}", resumeId,
                        System.currentTimeMillis() - start, e.toString());
                Resume failed = resumeMapper.selectById(resumeId);
                if (failed != null) {
                    failed.setStatus(4);
                    resumeMapper.updateById(failed);
                }
                if (input != null && !input.isBlank()) {
                    scheduleParseRetry(resumeId, input, 1);
                }
                try {
                    Map<String, Object> err = new LinkedHashMap<>();
                    err.put("resumeId", resumeId);
                    err.put("message", e instanceof BusinessException be ? be.getMessage() : "解析失败，已转入后台重试");
                    emitter.send(SseEmitter.event().name("error").data(err, MediaType.APPLICATION_JSON));
                } catch (Exception ignore) {
                    // 客户端已断开，忽略
                }
                emitter.complete();
            }
        });

        return emitter;
    }

    /** 推送一条提示（客户端已断开时静默忽略） */
    private void sendNote(SseEmitter emitter, String text) {
        try {
            Map<String, Object> ev = new LinkedHashMap<>();
            ev.put("chars", 0);
            ev.put("stage", text);
            ev.put("elapsedMs", 0);
            emitter.send(SseEmitter.event().name("delta").data(ev, MediaType.APPLICATION_JSON));
        } catch (Exception ignore) {
            // 忽略
        }
    }

    private String detectStage(String accumulated) {
        if (accumulated.contains("\"selfEvaluation\"") || accumulated.contains("\"certificates\"")) {
            return "整理技能与自我评价";
        }
        if (accumulated.contains("\"projectExperience\"")) {
            return "提取项目经历";
        }
        if (accumulated.contains("\"workExperience\"")) {
            return "提取工作与实习经历";
        }
        if (accumulated.contains("\"education\"")) {
            return "提取教育经历";
        }
        if (accumulated.contains("\"basicInfo\"")) {
            return "识别基本信息";
        }
        return "正在读取简历内容";
    }

    // ==================== 失败后的后台重试 ====================

    private void scheduleParseRetry(Long resumeId, String text, int attempt) {
        if (attempt > MAX_AUTO_RETRY) {
            retryAttempts.remove(resumeId);
            return;
        }
        Integer scheduled = retryAttempts.get(resumeId);
        if (scheduled != null && scheduled >= attempt) {
            return;
        }
        retryAttempts.put(resumeId, attempt);
        int delay = RETRY_DELAY_SECONDS[Math.min(attempt - 1, RETRY_DELAY_SECONDS.length - 1)];
        retryScheduler.schedule(() -> runParseRetry(resumeId, text, attempt), delay, TimeUnit.SECONDS);
        log.info("已安排简历解析后台重试 resumeId={} 第{}次 延迟{}s", resumeId, attempt, delay);
    }

    private void runParseRetry(Long resumeId, String text, int attempt) {
        try {
            Resume resume = resumeMapper.selectById(resumeId);
            if (resume == null || resume.getStatus() == null || resume.getStatus() != 4) {
                retryAttempts.remove(resumeId);
                return;
            }
            ParseResult parsed = doParse(text);
            if (parsed.status() == 2) {
                resume.setParsedContent(parsed.parsedJson());
                resume.setBaseInfo(parsed.baseInfoJson());
                resume.setStatus(2);
                resumeMapper.updateById(resume);
                updateOriginalVersion(resumeId, parsed.parsedJson());
                retryAttempts.remove(resumeId);
                log.info("简历解析后台重试成功 resumeId={} 第{}次", resumeId, attempt);
            } else {
                scheduleParseRetry(resumeId, text, attempt + 1);
            }
        } catch (Exception e) {
            log.warn("简历解析后台重试异常 resumeId={} 第{}次 : {}", resumeId, attempt, e.toString());
            scheduleParseRetry(resumeId, text, attempt + 1);
        }
    }

    private void updateOriginalVersion(Long resumeId, String content) {
        List<ResumeVersion> versions = resumeVersionMapper.selectList(new LambdaQueryWrapper<ResumeVersion>()
                .eq(ResumeVersion::getResumeId, resumeId)
                .eq(ResumeVersion::getSource, "original"));
        if (!versions.isEmpty()) {
            ResumeVersion version = versions.get(0);
            version.setContent(content);
            resumeVersionMapper.updateById(version);
        }
    }
}
