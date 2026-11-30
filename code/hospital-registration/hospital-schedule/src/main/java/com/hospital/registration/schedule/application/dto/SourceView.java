package com.hospital.registration.schedule.application.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 号源详情视图。
 */
@Data
@AllArgsConstructor
public class SourceView {

    private Long id;

    private Integer sourceNo;

    private Integer status;
}
