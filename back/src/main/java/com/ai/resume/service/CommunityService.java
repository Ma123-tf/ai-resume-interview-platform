package com.ai.resume.service;

import com.ai.resume.common.BusinessException;
import com.ai.resume.common.ErrorCode;
import com.ai.resume.common.PageResult;
import com.ai.resume.dto.CommunityCommentRequest;
import com.ai.resume.dto.CommunityPostRequest;
import com.ai.resume.entity.CommunityComment;
import com.ai.resume.entity.CommunityPost;
import com.ai.resume.entity.CommunityPostLike;
import com.ai.resume.entity.User;
import com.ai.resume.mapper.CommunityCommentMapper;
import com.ai.resume.mapper.CommunityPostLikeMapper;
import com.ai.resume.mapper.CommunityPostMapper;
import com.ai.resume.mapper.UserMapper;
import com.ai.resume.util.JsonUtils;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 面试心得社区：发帖、信息流、点赞、评论
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CommunityService {

    private static final int MAX_IMAGES = 9;

    private final CommunityPostMapper postMapper;
    private final CommunityCommentMapper commentMapper;
    private final CommunityPostLikeMapper likeMapper;
    private final UserMapper userMapper;
    private final JsonUtils jsonUtils;

    public PageResult<Map<String, Object>> list(Long userId, long pageNum, long pageSize,
                                                String topic, String sort, boolean mine) {
        LambdaQueryWrapper<CommunityPost> qw = new LambdaQueryWrapper<>();
        if (topic != null && !topic.isBlank()) {
            qw.eq(CommunityPost::getTopic, topic.trim());
        }
        if (mine) {
            qw.eq(CommunityPost::getUserId, userId);
        }
        if ("hot".equalsIgnoreCase(sort)) {
            qw.last("ORDER BY (like_count * 3 + comment_count * 2 + view_count) DESC, id DESC");
        } else {
            qw.orderByDesc(CommunityPost::getId);
        }

        Page<CommunityPost> page = postMapper.selectPage(new Page<>(pageNum, pageSize), qw);
        List<Map<String, Object>> items = toItems(userId, page.getRecords());
        return PageResult.of(items, page.getTotal(), pageNum, pageSize);
    }

    public Map<String, Object> detail(Long userId, Long postId) {
        CommunityPost post = getPost(postId);
        // 浏览数自增（失败不影响主流程）
        try {
            postMapper.update(null, new LambdaUpdateWrapper<CommunityPost>()
                    .eq(CommunityPost::getId, postId)
                    .setSql("view_count = view_count + 1"));
            post.setViewCount((post.getViewCount() == null ? 0 : post.getViewCount()) + 1);
        } catch (Exception ignore) {
            // ignore
        }
        List<Map<String, Object>> items = toItems(userId, List.of(post));
        Map<String, Object> result = items.get(0);
        result.put("comments", listComments(postId));
        return result;
    }

    @Transactional
    public Map<String, Object> create(Long userId, CommunityPostRequest req) {
        String content = req.getContent() == null ? "" : req.getContent().trim();
        if (content.isEmpty()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "内容不能为空");
        }
        List<String> images = req.getImages() == null ? List.of()
                : req.getImages().stream().filter(s -> s != null && !s.isBlank()).limit(MAX_IMAGES).toList();

        CommunityPost post = new CommunityPost();
        post.setUserId(userId);
        post.setContent(content);
        post.setImages(images.isEmpty() ? null : jsonUtils.toJson(images));
        post.setTopic(blankToNull(req.getTopic()));
        post.setCompany(blankToNull(req.getCompany()));
        post.setPosition(blankToNull(req.getPosition()));
        post.setLikeCount(0);
        post.setCommentCount(0);
        post.setViewCount(0);
        postMapper.insert(post);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", post.getId());
        return result;
    }

    @Transactional
    public void delete(Long userId, boolean admin, Long postId) {
        CommunityPost post = getPost(postId);
        if (!admin && !post.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "只能删除自己的心得");
        }
        postMapper.deleteById(postId);
        commentMapper.delete(new LambdaQueryWrapper<CommunityComment>().eq(CommunityComment::getPostId, postId));
        likeMapper.delete(new LambdaQueryWrapper<CommunityPostLike>().eq(CommunityPostLike::getPostId, postId));
    }

    @Transactional
    public Map<String, Object> toggleLike(Long userId, Long postId) {
        getPost(postId);
        CommunityPostLike existed = likeMapper.selectOne(new LambdaQueryWrapper<CommunityPostLike>()
                .eq(CommunityPostLike::getPostId, postId)
                .eq(CommunityPostLike::getUserId, userId)
                .last("LIMIT 1"));

        boolean liked;
        if (existed == null) {
            CommunityPostLike like = new CommunityPostLike();
            like.setPostId(postId);
            like.setUserId(userId);
            like.setCreateTime(LocalDateTime.now());
            likeMapper.insert(like);
            postMapper.update(null, new LambdaUpdateWrapper<CommunityPost>()
                    .eq(CommunityPost::getId, postId)
                    .setSql("like_count = like_count + 1"));
            liked = true;
        } else {
            likeMapper.deleteById(existed.getId());
            postMapper.update(null, new LambdaUpdateWrapper<CommunityPost>()
                    .eq(CommunityPost::getId, postId)
                    .setSql("like_count = GREATEST(like_count - 1, 0)"));
            liked = false;
        }

        CommunityPost post = postMapper.selectById(postId);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("liked", liked);
        result.put("likeCount", post == null || post.getLikeCount() == null ? 0 : post.getLikeCount());
        return result;
    }

    public List<Map<String, Object>> listComments(Long postId) {
        List<CommunityComment> comments = commentMapper.selectList(new LambdaQueryWrapper<CommunityComment>()
                .eq(CommunityComment::getPostId, postId)
                .orderByAsc(CommunityComment::getId)
                .last("LIMIT 200"));
        if (comments.isEmpty()) {
            return List.of();
        }
        Set<Long> userIds = comments.stream().map(CommunityComment::getUserId).collect(Collectors.toSet());
        Map<Long, User> users = userMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(User::getId, u -> u));

        List<Map<String, Object>> list = new ArrayList<>();
        for (CommunityComment c : comments) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", c.getId());
            item.put("content", c.getContent());
            item.put("createTime", c.getCreateTime());
            item.put("author", authorMap(users.get(c.getUserId())));
            list.add(item);
        }
        return list;
    }

    @Transactional
    public Map<String, Object> addComment(Long userId, Long postId, CommunityCommentRequest req) {
        getPost(postId);
        String content = req.getContent() == null ? "" : req.getContent().trim();
        if (content.isEmpty()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "评论内容不能为空");
        }
        CommunityComment comment = new CommunityComment();
        comment.setPostId(postId);
        comment.setUserId(userId);
        comment.setContent(content);
        commentMapper.insert(comment);
        postMapper.update(null, new LambdaUpdateWrapper<CommunityPost>()
                .eq(CommunityPost::getId, postId)
                .setSql("comment_count = comment_count + 1"));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", comment.getId());
        return result;
    }

    @Transactional
    public void deleteComment(Long userId, boolean admin, Long commentId) {
        CommunityComment comment = commentMapper.selectById(commentId);
        if (comment == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "评论不存在");
        }
        if (!admin && !comment.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "只能删除自己的评论");
        }
        commentMapper.deleteById(commentId);
        postMapper.update(null, new LambdaUpdateWrapper<CommunityPost>()
                .eq(CommunityPost::getId, comment.getPostId())
                .setSql("comment_count = GREATEST(comment_count - 1, 0)"));
    }

    /** 热门话题（按帖子数） */
    public List<Map<String, Object>> topics() {
        QueryWrapper<CommunityPost> qw = new QueryWrapper<>();
        qw.select("topic", "COUNT(*) AS cnt")
                .isNotNull("topic")
                .ne("topic", "")
                .groupBy("topic")
                .orderByDesc("cnt")
                .last("LIMIT 12");
        List<Map<String, Object>> rows = postMapper.selectMaps(qw);
        List<Map<String, Object>> list = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("topic", row.get("topic"));
            item.put("count", row.get("cnt"));
            list.add(item);
        }
        return list;
    }

    // ==================== 内部方法 ====================

    private CommunityPost getPost(Long postId) {
        CommunityPost post = postMapper.selectById(postId);
        if (post == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "心得不存在或已删除");
        }
        return post;
    }

    private List<Map<String, Object>> toItems(Long currentUserId, List<CommunityPost> posts) {
        if (posts == null || posts.isEmpty()) {
            return List.of();
        }
        Set<Long> userIds = posts.stream().map(CommunityPost::getUserId).collect(Collectors.toSet());
        Map<Long, User> users = userMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(User::getId, u -> u));

        Set<Long> likedIds = new HashSet<>();
        if (currentUserId != null) {
            List<CommunityPostLike> likes = likeMapper.selectList(new LambdaQueryWrapper<CommunityPostLike>()
                    .eq(CommunityPostLike::getUserId, currentUserId)
                    .in(CommunityPostLike::getPostId, posts.stream().map(CommunityPost::getId).toList()));
            likes.forEach(l -> likedIds.add(l.getPostId()));
        }

        List<Map<String, Object>> items = new ArrayList<>();
        for (CommunityPost p : posts) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", p.getId());
            item.put("content", p.getContent());
            item.put("images", parseImages(p.getImages()));
            item.put("topic", p.getTopic());
            item.put("company", p.getCompany());
            item.put("position", p.getPosition());
            item.put("likeCount", nvl(p.getLikeCount()));
            item.put("commentCount", nvl(p.getCommentCount()));
            item.put("viewCount", nvl(p.getViewCount()));
            item.put("createTime", p.getCreateTime());
            item.put("liked", likedIds.contains(p.getId()));
            item.put("mine", currentUserId != null && currentUserId.equals(p.getUserId()));
            item.put("author", authorMap(users.get(p.getUserId())));
            items.add(item);
        }
        return items;
    }

    private Map<String, Object> authorMap(User user) {
        Map<String, Object> author = new LinkedHashMap<>();
        if (user == null) {
            author.put("id", null);
            author.put("nickname", "已注销用户");
            author.put("avatar", null);
            author.put("vip", false);
            return author;
        }
        author.put("id", user.getId());
        author.put("nickname", user.getNickname() == null || user.getNickname().isBlank()
                ? user.getUsername() : user.getNickname());
        author.put("avatar", user.getAvatar());
        author.put("vip", isVip(user));
        return author;
    }

    private boolean isVip(User user) {
        if (user.getMemberStatus() == null || user.getMemberStatus() != 1) {
            return false;
        }
        return user.getMemberExpireTime() == null || user.getMemberExpireTime().isAfter(LocalDateTime.now());
    }

    private List<String> parseImages(String images) {
        if (images == null || images.isBlank()) {
            return List.of();
        }
        JsonNode node = jsonUtils.parse(images);
        if (node == null || !node.isArray()) {
            return List.of();
        }
        List<String> list = new ArrayList<>();
        node.forEach(n -> {
            if (n.isTextual() && !n.asText().isBlank()) {
                list.add(n.asText());
            }
        });
        return list;
    }

    private int nvl(Integer value) {
        return value == null ? 0 : value;
    }

    private String blankToNull(String text) {
        if (text == null) {
            return null;
        }
        String trimmed = text.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
