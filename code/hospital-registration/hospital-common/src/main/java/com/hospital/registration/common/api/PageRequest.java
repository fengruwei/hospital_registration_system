package com.hospital.registration.common.api;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.util.List;

/**
 * 分页请求参数。
 *
 * @param <T> 查询条件类型
 */
@Data
public class PageRequest<T> implements Serializable {

    /** 页码（从 1 开始） */
    private long pageNum = 1;

    /** 每页大小 */
    private long pageSize = 10;

    /** 查询条件 */
    private T query;
}
