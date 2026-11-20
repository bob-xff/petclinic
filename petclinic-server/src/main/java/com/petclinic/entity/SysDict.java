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
 * 数据字典表实体 (科室分类/检查项目/药品剂型/疫苗品牌/收费类别等)
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@TableName("sys_dict")
public class SysDict extends BaseEntity {

    /**
     * 字典类型编码 (如: pet_species, dept_type, exam_type, drug_item, vaccine_template)
     */
    private String dictType;

    /**
     * 字典项键名/编码
     */
    private String dictCode;

    /**
     * 字典标签 (展示名称)
     */
    private String dictLabel;

    /**
     * 字典键值 (业务扩展字段，非DB列)
     */
    @TableField(exist = false)
    private String dictValue;

    /**
     * 排序权重 (数值越小越靠前)
     */
    private Integer sortOrder;

    /**
     * 备注说明
     */
    private String remark;

    /**
     * 状态: 1启用, 0禁用
     */
    private Integer status;
}
