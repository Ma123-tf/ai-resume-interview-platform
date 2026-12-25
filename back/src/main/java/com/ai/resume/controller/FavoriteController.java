package com.ai.resume.controller;

import com.ai.resume.common.PageResult;
import com.ai.resume.common.Result;
import com.ai.resume.entity.JdInfo;
import com.ai.resume.security.UserContext;
import com.ai.resume.service.FavoriteService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/favorite")
@RequiredArgsConstructor
public class FavoriteController {

    private final FavoriteService favoriteService;

    @PostMapping("/{jdId}")
    public Result<Void> add(@PathVariable Long jdId) {
        favoriteService.add(UserContext.getUserId(), jdId);
        return Result.ok();
    }

    @DeleteMapping("/{jdId}")
    public Result<Void> remove(@PathVariable Long jdId) {
        favoriteService.remove(UserContext.getUserId(), jdId);
        return Result.ok();
    }

    @GetMapping("/list")
    public Result<PageResult<JdInfo>> list(@RequestParam(defaultValue = "1") long pageNum,
                                           @RequestParam(defaultValue = "10") long pageSize) {
        return Result.ok(favoriteService.list(UserContext.getUserId(), pageNum, pageSize));
    }

    @GetMapping("/check/{jdId}")
    public Result<Map<String, Object>> check(@PathVariable Long jdId) {
        return Result.ok(Map.of("favorite", favoriteService.isFavorite(UserContext.getUserId(), jdId)));
    }
}
