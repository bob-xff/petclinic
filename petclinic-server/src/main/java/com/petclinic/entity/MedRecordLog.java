package com.petclinic.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.petclinic.common.BaseEntity;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * 电子病历质控追加审计日志实体 (规则6: 提交后不可直接修改，只能追加修正)
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@TableName("med_record_log")
public class MedRecordLog extends BaseEntity {

    /**
     * 关联病历 ID (med_record.id)
     */
    private Long recordId;

    /**
     * 追加修改兽医 ID
     */
    private Long doctorId;

    /**
     * 日志审计内容说明 (DDL: content)
     */
    private String content;

    /**
     * 日志类型: ADDENDUM(追加记录), REVISION(补充修改) (DDL: log_type)
     */
    private String logType;

    /**
     * 追加修正原因 (业务扩展字段，非DB列)
     */
    @TableField(exist = false)
    private String modifyReason;

    /**
     * 追加修正正文内容 (业务扩展字段，非DB列)
     */
    @TableField(exist = false)
    private String appendContent;

    /**
     * 修正前的病历历史快照备份 (业务扩展字段，非DB列)
     */
    @TableField(exist = false)
    private String previousContent;
}
