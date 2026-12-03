package com.petclinic.security.datascope;

import com.baomidou.mybatisplus.extension.plugins.handler.MultiDataPermissionHandler;
import com.petclinic.security.SecurityUtils;
import lombok.extern.slf4j.Slf4j;
import net.sf.jsqlparser.JSQLParserException;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.expression.LongValue;
import net.sf.jsqlparser.expression.operators.relational.EqualsTo;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.schema.Column;
import net.sf.jsqlparser.schema.Table;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * 数据层多角色行级权限处理器 (MyBatis-Plus MultiDataPermissionHandler)
 * - OWNER 角色：在 SQL 拦截层自动强制隔离本人宠物/预约/就诊/账单/病历/处方/检查/疫苗/消息数据
 * - DOCTOR 角色：在启用 @DataScope(doctorScope = true) 的方法上自动按 doctor_id 过滤接诊列表
 * - ADMIN / NURSE 角色与未认证/公共脱敏端点：放行或显式 @DataScope(ignore = true) 豁免
 */
@Slf4j
@Component
public class ClinicDataPermissionHandler implements MultiDataPermissionHandler {

    private static final Set<String> OWNER_DIRECT_TABLES = Set.of(
            "pet_info", "clinic_appointment", "clinic_visit", "fin_bill", "clinic_review"
    );

    private static final Set<String> PET_LINKED_TABLES = Set.of(
            "med_record", "pet_vaccine_record"
    );

    private static final Set<String> VISIT_LINKED_TABLES = Set.of(
            "med_prescription", "med_exam_order"
    );

    private static final Set<String> DOCTOR_SCOPED_TABLES = Set.of(
            "clinic_visit", "med_record", "med_prescription", "med_exam_order", "clinic_appointment"
    );

    @Override
    public Expression getSqlSegment(Table table, Expression where, String mappedStatementId) {
        DataScopeContext.DataScopeRule rule = DataScopeContext.current();
        if (rule != null && rule.ignore()) {
            return null;
        }
        if (SecurityUtils.getAuthentication() == null) {
            return null;
        }

        String role = SecurityUtils.getCurrentRole();
        if (role == null || "ADMIN".equalsIgnoreCase(role) || "NURSE".equalsIgnoreCase(role)) {
            return null;
        }

        String tableName = normalizeTableName(table.getName());

        if ("OWNER".equalsIgnoreCase(role)) {
            return buildOwnerScopeExpression(table, tableName);
        }

        if ("DOCTOR".equalsIgnoreCase(role) && rule != null && rule.doctorScope()) {
            return buildDoctorScopeExpression(table, tableName, rule.doctorColumn());
        }

        return null;
    }

    private Expression buildOwnerScopeExpression(Table table, String tableName) {
        Long ownerId = SecurityUtils.getCurrentOwnerIdFromToken();
        Long userId = SecurityUtils.getCurrentUserId();
        String aliasPrefix = table.getAlias() != null ? table.getAlias().getName() + "." : "";

        if (OWNER_DIRECT_TABLES.contains(tableName)) {
            return ownerId != null ? equalsCol(table, "owner_id", ownerId) : denyAll();
        }
        if ("pet_owner".equals(tableName)) {
            return ownerId != null ? equalsCol(table, "id", ownerId) : denyAll();
        }
        if ("sys_notification".equals(tableName)) {
            return userId != null ? equalsCol(table, "user_id", userId) : denyAll();
        }
        if (PET_LINKED_TABLES.contains(tableName)) {
            if (ownerId == null) return denyAll();
            return parseCond(aliasPrefix + "pet_id IN (SELECT id FROM pet_info WHERE owner_id = " + ownerId + " AND deleted = 0)");
        }
        if (VISIT_LINKED_TABLES.contains(tableName)) {
            if (ownerId == null) return denyAll();
            return parseCond(aliasPrefix + "visit_id IN (SELECT id FROM clinic_visit WHERE owner_id = " + ownerId + " AND deleted = 0)");
        }
        return null;
    }

    private Expression buildDoctorScopeExpression(Table table, String tableName, String doctorColumn) {
        if (!DOCTOR_SCOPED_TABLES.contains(tableName)) {
            return null;
        }
        Long doctorId = SecurityUtils.getCurrentDoctorIdFromToken();
        if (doctorId == null) {
            return denyAll();
        }
        return equalsCol(table, doctorColumn, doctorId);
    }

    private Expression equalsCol(Table table, String column, long value) {
        return new EqualsTo(new Column(table, column), new LongValue(value));
    }

    private Expression denyAll() {
        return new EqualsTo(new LongValue(1), new LongValue(0));
    }

    private Expression parseCond(String sqlCond) {
        try {
            return CCJSqlParserUtil.parseCondExpression(sqlCond);
        } catch (JSQLParserException e) {
            log.error("[DataScope] 构造 SQL 数据权限条件失败: {}", sqlCond, e);
            return denyAll();
        }
    }

    private String normalizeTableName(String rawName) {
        if (rawName == null) return "";
        return rawName.replace("`", "").replace("\"", "").trim().toLowerCase();
    }
}
