package com.hospital.registration.auth.infrastructure.mapper;

import com.hospital.registration.auth.domain.model.SystemConfig;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 系统参数 Mapper。
 */
@Mapper
public interface SystemConfigMapper {

    /**
     * 分页查询参数。
     *
     * @param keyword 关键字
     * @param offset 偏移量
     * @param limit 每页数量
     * @return 参数列表
     */
    @Select("""
            <script>
            SELECT id, config_key, config_name, config_value, value_type, description, update_time
            FROM t_system_config
            <where>
              <if test="keyword != null and keyword != ''">
                (config_key LIKE CONCAT('%', #{keyword}, '%')
                 OR config_name LIKE CONCAT('%', #{keyword}, '%'))
              </if>
            </where>
            ORDER BY config_key
            LIMIT #{limit} OFFSET #{offset}
            </script>
            """)
    List<SystemConfig> selectPage(@Param("keyword") String keyword,
                                  @Param("offset") long offset,
                                  @Param("limit") long limit);

    /**
     * 统计参数数量。
     *
     * @param keyword 关键字
     * @return 参数数量
     */
    @Select("""
            <script>
            SELECT COUNT(*)
            FROM t_system_config
            <where>
              <if test="keyword != null and keyword != ''">
                (config_key LIKE CONCAT('%', #{keyword}, '%')
                 OR config_name LIKE CONCAT('%', #{keyword}, '%'))
              </if>
            </where>
            </script>
            """)
    long count(@Param("keyword") String keyword);

    /**
     * 按键查询参数。
     *
     * @param configKey 参数键
     * @return 系统参数
     */
    @Select("""
            SELECT id, config_key, config_name, config_value, value_type, description, update_time
            FROM t_system_config
            WHERE config_key = #{configKey}
            LIMIT 1
            """)
    SystemConfig selectByKey(@Param("configKey") String configKey);

    /**
     * 更新参数值。
     *
     * @param configKey 参数键
     * @param configValue 参数值
     * @return 受影响行数
     */
    @Update("""
            UPDATE t_system_config
            SET config_value = #{configValue}, update_time = CURRENT_TIMESTAMP
            WHERE config_key = #{configKey}
            """)
    int updateValue(@Param("configKey") String configKey,
                    @Param("configValue") String configValue);
}
