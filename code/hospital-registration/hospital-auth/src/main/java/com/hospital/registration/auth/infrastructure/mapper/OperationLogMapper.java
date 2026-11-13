package com.hospital.registration.auth.infrastructure.mapper;

import com.hospital.registration.auth.domain.model.OperationLog;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 操作日志 Mapper。
 */
@Mapper
public interface OperationLogMapper {

    /**
     * 新增操作日志。
     *
     * @param operationLog 操作日志
     * @return 受影响行数
     */
    @Insert("""
            INSERT INTO t_operation_log
                (operator_id, operator_name, role_codes, module_name, action_name,
                 http_method, request_uri, request_params, ip, success,
                 error_message, duration_ms, create_time)
            VALUES
                (#{operatorId}, #{operatorName}, #{roleCodes}, #{module}, #{action},
                 #{httpMethod}, #{requestUri}, #{requestParams}, #{ip}, #{success},
                 #{errorMessage}, #{durationMs}, #{createTime})
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(OperationLog operationLog);

    /**
     * 分页查询操作日志。
     *
     * @param operator 操作人关键字
     * @param module 模块
     * @param success 是否成功
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @param offset 偏移量
     * @param limit 每页数量
     * @return 日志列表
     */
    @Select("""
            <script>
            SELECT id, operator_id, operator_name, role_codes, module_name AS module,
                   action_name AS action, http_method, request_uri, request_params, ip,
                   success, error_message, duration_ms, create_time
            FROM t_operation_log
            <where>
              <if test="operator != null and operator != ''">
                (operator_name LIKE CONCAT('%', #{operator}, '%')
                 OR CAST(operator_id AS CHAR) = #{operator})
              </if>
              <if test="module != null and module != ''">
                AND module_name = #{module}
              </if>
              <if test="success != null">
                AND success = #{success}
              </if>
              <if test="startTime != null">
                AND create_time &gt;= #{startTime}
              </if>
              <if test="endTime != null">
                AND create_time &lt;= #{endTime}
              </if>
            </where>
            ORDER BY create_time DESC, id DESC
            LIMIT #{limit} OFFSET #{offset}
            </script>
            """)
    List<OperationLog> selectPage(@Param("operator") String operator,
                                  @Param("module") String module,
                                  @Param("success") Boolean success,
                                  @Param("startTime") LocalDateTime startTime,
                                  @Param("endTime") LocalDateTime endTime,
                                  @Param("offset") long offset,
                                  @Param("limit") long limit);

    /**
     * 统计操作日志数量。
     *
     * @param operator 操作人关键字
     * @param module 模块
     * @param success 是否成功
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 日志数量
     */
    @Select("""
            <script>
            SELECT COUNT(*)
            FROM t_operation_log
            <where>
              <if test="operator != null and operator != ''">
                (operator_name LIKE CONCAT('%', #{operator}, '%')
                 OR CAST(operator_id AS CHAR) = #{operator})
              </if>
              <if test="module != null and module != ''">
                AND module_name = #{module}
              </if>
              <if test="success != null">
                AND success = #{success}
              </if>
              <if test="startTime != null">
                AND create_time &gt;= #{startTime}
              </if>
              <if test="endTime != null">
                AND create_time &lt;= #{endTime}
              </if>
            </where>
            </script>
            """)
    long count(@Param("operator") String operator,
               @Param("module") String module,
               @Param("success") Boolean success,
               @Param("startTime") LocalDateTime startTime,
               @Param("endTime") LocalDateTime endTime);
}
