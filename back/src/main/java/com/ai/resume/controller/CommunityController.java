package com.ai.resume.controller;

import com.ai.resume.common.PageResult;
import com.ai.resume.common.Result;
import com.ai.resume.dto.CommunityCommentRequest;
import com.ai.resume.dto.CommunityPostRequest;
import com.ai.resume.security.LoginUser;
import com.ai.resume.security.UserContext;
import com.ai.resume.service.CommunityService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 面试心得社区
 */
@RestController
@RequestMapping("/api/community")
@RequiredArgsConstructor
public class CommunityController {

    private final CommunityService communityService;

    /** 信息流：sort=latest|hot，mine=true 只看自己的，topic 按话题筛选 */
    @GetMapping("/posts")
    public Result<PageResult<Map<String, Object>>> list(@RequestParam(defaultValue = "1") long pageNum,
                                                        @RequestParam(defaultValue = "10") long pageSize,
                                                        @RequestParam(required = false) String topic,
                                                        @RequestParam(defaultValue = "latest") String sort,
                                                        @RequestParam(defaultValue = "false") boolean mine) {
        return Result.ok(communityService.list(UserContext.getUserId(), pageNum, pageSize, topic, sort, mine));
    }

    @GetMapping("/posts/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        return Result.ok(communityService.detail(UserContext.getUserId(), id));
    }

    @PostMapping("/posts")
    public Result<Map<String, Object>> create(@Valid @RequestBody CommunityPostRequest req) {
        return Result.ok(communityService.create(UserContext.getUserId(), req));
    }

    @DeleteMapping("/posts/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        communityService.delete(UserContext.getUserId(), isAdmin(), id);
        return Result.ok();
    }

    @PostMapping("/posts/{id}/like")
    public Result<Map<String, Object>> like(@PathVariable Long id) {
        return Result.ok(communityService.toggleLike(UserContext.getUserId(), id));
    }

    @GetMapping("/posts/{id}/comments")
    public Result<List<Map<String, Object>>> comments(@PathVariable Long id) {
        return Result.ok(communityService.listComments(id));
    }

    @PostMapping("/posts/{id}/comments")
    public Result<Map<String, Object>> addComment(@PathVariable Long id,
                                                  @Valid @RequestBody CommunityCommentRequest req) {
        return Result.ok(communityService.addComment(UserContext.getUserId(), id, req));
    }

    @DeleteMapping("/comments/{id}")
    public Result<Void> deleteComment(@PathVariable Long id) {
        communityService.deleteComment(UserContext.getUserId(), isAdmin(), id);
        return Result.ok();
    }

    @GetMapping("/topics")
    public Result<List<Map<String, Object>>> topics() {
        return Result.ok(communityService.topics());
    }

    private boolean isAdmin() {
        LoginUser user = UserContext.get();
        return user != null && user.getRole() != null && user.getRole() == 0;
    }
}
