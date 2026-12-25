package com.ai.resume.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 发布面试心得
 */
@Data
public class CommunityPostRequest {

    @NotBlank(message = "内容不能为空")
    @Size(max = 2000, message = "内容最多 2000 字")
    private String content;

    /** 图片地址，最多 9 张 */
    private List<String> images;

    @Size(max = 40, message = "话题最多 40 字")
    private String topic;

    @Size(max = 100, message = "公司最多 100 字")
    private String company;

    @Size(max = 100, message = "岗位最多 100 字")
    private String position;
}
