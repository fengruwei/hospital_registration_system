package com.hospital.registration.message.application.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 管理员公告命令。
 */
@Data
public class MessageCampaignCommand {

    @NotBlank(message = "公告标题不能为空")
    @Size(max = 100, message = "公告标题不能超过 100 个字符")
    private String title;

    @NotBlank(message = "公告内容不能为空")
    @Size(max = 5000, message = "公告内容不能超过 5000 个字符")
    private String content;

    @NotNull(message = "公告目标类型不能为空")
    @Min(value = 0, message = "公告目标类型非法")
    @Max(value = 3, message = "公告目标类型非法")
    private Integer targetType;

    /** 指定患者或指定医生时必填 */
    private Long targetUserId;
}
