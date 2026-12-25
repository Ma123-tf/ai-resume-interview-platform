package com.ai.resume.controller;

import com.ai.resume.common.BusinessException;
import com.ai.resume.common.ErrorCode;
import com.ai.resume.common.Result;
import com.ai.resume.config.PlatformProperties;
import com.ai.resume.oss.OssService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@RequestMapping("/api/common")
@RequiredArgsConstructor
public class CommonController {

    private final OssService ossService;
    private final PlatformProperties props;

    @PostMapping("/upload")
    public Result<Map<String, Object>> upload(@RequestParam("file") MultipartFile file,
                                              @RequestParam(value = "dir", required = false) String dir) {
        try {
            String targetDir = dir == null || dir.isBlank() ? props.getOss().getDirAvatar() : dir;
            String url = ossService.upload(file.getBytes(), file.getOriginalFilename(), file.getContentType(), targetDir);
            return Result.ok(Map.of("url", url, "fileName", file.getOriginalFilename()));
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.SERVER_ERROR, "文件上传失败：" + e.getMessage());
        }
    }
}
