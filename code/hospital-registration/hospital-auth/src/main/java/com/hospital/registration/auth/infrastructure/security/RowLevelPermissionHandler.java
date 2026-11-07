package com.hospital.registration.auth.infrastructure.security;

import com.baomidou.mybatisplus.extension.plugins.handler.MultiDataPermissionHandler;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.expression.LongValue;
import net.sf.jsqlparser.expression.operators.relational.EqualsTo;
import net.sf.jsqlparser.schema.Column;
import net.sf.jsqlparser.schema.Table;
import org.springframework.stereotype.Component;

/**
 * 行级数据权限处理器（C1 复杂度核心）。
 *
 * <p>规则：</p>
 * <ul>
 *   <li>管理员：不追加过滤，全量可见</li>
 *   <li>医生：仅见自己出诊相关数据（按 doctor_id 过滤，需关联医生档案）</li>
 *   <li>患者：仅见本人数据（按 user_id 过滤）</li>
 * </ul>
 *
 * <p>本处理器对以下表自动追加行级过滤条件：</p>
 * <ul>
 *   <li>t_registration：患者按 user_id，医生按 doctor_id</li>
 *   <li>t_visit_record：患者按 patient_id，医生按 doctor_id</li>
 *   <li>t_message：按 user_id</li>
 * </ul>
 */
@Component
public class RowLevelPermissionHandler implements MultiDataPermissionHandler {

    @Override
    public Expression getSqlSegment(Table table, Expression where, String mappedStatementId) {
        LoginUser user = UserContext.get();
        if (user == null || user.isAdmin()) {
            return null;
        }
        // 仅对列表查询（selectList/selectPage）追加行级过滤；
        // 其余操作（selectById/selectOne/updateById/insert/deleteById 等）
        // 跳过，避免与主键、乐观锁条件冲突导致参数错位。
        // 注意：selectOne 本质是"带条件的单条查询"（如按 orderNo 精确查），
        // 其 where 已是精确条件，追加 user_id/doctor_id 会导致参数错位，
        // 因此与 selectById 一样必须排除。
        if (mappedStatementId == null
                || mappedStatementId.contains("selectById")
                || mappedStatementId.contains("selectOne")
                || mappedStatementId.contains("updateById")
                || mappedStatementId.contains("deleteById")
                || (!mappedStatementId.contains("selectList")
                    && !mappedStatementId.contains("selectPage")
                    && !mappedStatementId.contains("selectMaps")
                    && !mappedStatementId.contains("selectCount"))) {
            return null;
        }
        String tableName = table.getName();
        if (tableName == null) {
            return null;
        }

        Expression filter = null;
        switch (tableName) {
            case "t_registration":
                if (user.isDoctor()) {
                    filter = eq("doctor_id", user.getDoctorId());
                } else if (user.isPatient()) {
                    filter = eq("user_id", user.getUserId());
                }
                break;
            case "t_visit_record":
                if (user.isDoctor()) {
                    filter = eq("doctor_id", user.getDoctorId());
                } else if (user.isPatient()) {
                    filter = eq("patient_id", user.getUserId());
                }
                break;
            case "t_message":
                filter = eq("user_id", user.getUserId());
                break;
            default:
                break;
        }

        if (filter == null) {
            return null;
        }
        // 只返回追加的过滤条件，交由 DataPermissionInterceptor 的 andExpression
        // 与原始 where 合并（框架会自动 AndExpression(where, filter)）。
        // 若在此手动拼接 where 会导致 where 重复（order_no = ? AND order_no = ?）。
        return filter;
    }

    private Expression eq(String column, Long value) {
        if (value == null) {
            return null;
        }
        EqualsTo equalsTo = new EqualsTo();
        equalsTo.setLeftExpression(new Column(column));
        equalsTo.setRightExpression(new LongValue(value));
        return equalsTo;
    }
}
