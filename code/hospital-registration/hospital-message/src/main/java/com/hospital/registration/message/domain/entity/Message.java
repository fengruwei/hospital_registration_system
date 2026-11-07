package com.hospital.registration.message.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 站内消息实体。
 */
@Data
@TableName("t_message")
public class Message {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 接收用户 */
    private Long userId;

    /** 业务类型（0就诊提醒/1停诊通知/2支付通知/3系统通知） */
    private Integer bizType;

    /** 关联业务 ID */
    private Long bizId;

    /** 消息标题 */
    private String title;

    /** 消息内容 */
    private String content;

    /** 已读标记（0未读/1已读） */
    private Integer readFlag;

    private LocalDateTime createTime;
}
