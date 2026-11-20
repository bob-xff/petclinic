package com.petclinic.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.petclinic.common.BaseEntity;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * 宠物电子疫苗本与驱虫免疫记录实体
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@TableName("pet_vaccine_record")
public class PetVaccineRecord extends BaseEntity {

    /**
     * 关联宠物档案 ID
     */
    private Long petId;

    /**
     * 疫苗字典/模板ID (DDL: vaccine_dict_id)
     */
    private Long vaccineDictId;

    /**
     * 关联就诊流水ID (DDL: visit_id)
     */
    private Long visitId;

    /**
     * 关联宠物主 ID (业务扩展字段，非DB列)
     */
    @TableField(exist = false)
    private Long ownerId;

    /**
     * 项目分类 (业务扩展字段，非DB列)
     */
    @TableField(exist = false)
    private String vaccineType;

    /**
     * 接种项目/药品名称 (如: 猫三联妙三多, 狂犬疫苗, 超可信内外同驱)
     */
    private String vaccineName;

    /**
     * 疫苗药监批号 (DDL: batch_no)
     */
    @TableField("batch_no")
    private String batchNumber;

    /**
     * 本次实际接种日期 (DDL: inoculation_date)
     */
    @TableField("inoculation_date")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "Asia/Shanghai")
    private LocalDate inoculateDate;

    /**
     * 推算下一针应接种日期 (规则8: 根据免疫模板推算，到期前7天提醒)
     */
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "Asia/Shanghai")
    private LocalDate nextDueDate;

    /**
     * 接种兽医 ID
     */
    private Long doctorId;

    /**
     * 是否已推送下针到期提醒 (业务扩展字段，非DB列)
     */
    @TableField(exist = false)
    private Integer remindSent;

    /**
     * 接种后反应与注意事项备注
     */
    private String remark;

    public String getBatchNo() {
        return this.batchNumber;
    }

    public void setBatchNo(String batchNo) {
        this.batchNumber = batchNo;
    }

    public LocalDate getInoculationDate() {
        return this.inoculateDate;
    }

    public void setInoculationDate(LocalDate inoculationDate) {
        this.inoculateDate = inoculationDate;
    }
}
