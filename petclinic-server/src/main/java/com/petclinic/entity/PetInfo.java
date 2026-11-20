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

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 宠物档案实体
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@TableName("pet_info")
public class PetInfo extends BaseEntity {

    /**
     * 关联主人 ID (pet_owner.id)
     */
    private Long ownerId;

    /**
     * 宠物名字 (DDL: name)
     */
    @TableField("name")
    private String petName;

    /**
     * 物种类别 (如: CAT, DOG, EXOTIC)
     */
    private String species;

    /**
     * 品种 (如: 金毛寻回犬, 英国短毛猫)
     */
    private String breed;

    /**
     * 性别: MALE(公), FEMALE(母), UNKNOWN(未知)
     */
    private String gender;

    /**
     * 是否已绝育: 0-未绝育, 1-已绝育
     */
    private Integer isNeutered;

    /**
     * 出生日期 (DDL: birthday)
     */
    @TableField("birthday")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "Asia/Shanghai")
    private LocalDate birthDate;

    /**
     * 毛色特征 (扩展字段，非DB列)
     */
    @TableField(exist = false)
    private String color;

    /**
     * 最新记录体重 (单位: kg, 保留两位小数)
     */
    private BigDecimal weight;

    /**
     * 药物/食物过敏史
     */
    private String allergyHistory;

    /**
     * 宠物正面照片 URL (DDL: photo)
     */
    @TableField("photo")
    private String avatar;

    /**
     * 宠物体貌特征或特殊性情备注 (DDL: remark)
     */
    private String remark;

    /**
     * 状态: active(正常), deceased(已离世) (扩展字段，非DB列)
     */
    @TableField(exist = false)
    private String status;

    public String getName() {
        return this.petName;
    }

    public void setName(String name) {
        this.petName = name;
    }
}
