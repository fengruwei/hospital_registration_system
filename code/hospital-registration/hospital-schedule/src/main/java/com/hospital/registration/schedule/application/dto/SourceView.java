package com.hospital.registration.schedule.application.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 号源详情视图。
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class SourceView {

    private Long id;

    private Integer sourceNo;

    private Integer status;
}
