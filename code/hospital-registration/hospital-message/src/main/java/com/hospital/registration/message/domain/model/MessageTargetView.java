package com.hospital.registration.message.domain.model;

import lombok.Data;

/**
 * 公告可指定的患者视图。
 */
@Data
public class MessageTargetView {

    private Long id;

    private String username;

    private String realName;
}
