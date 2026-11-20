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
 * 门诊科室与诊室实体
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@TableName("clinic_dept")
public class ClinicDept extends BaseEntity {

    /**
     * 科室名称 (如: 内科诊室, 外科诊室, 疫苗保健室)
     */
    private String deptName;

    /**
     * 科室编码/类型 (DDL: dept_type, 如: INTERNAL, SURGERY, VACCINE)
     */
    @TableField("dept_type")
    private String deptCode;

    /**
     * 绑定的实体房间号 (DDL: room_number, 如: 101内科诊室)
     */
    @TableField("room_number")
    private String roomNo;

    /**
     * 科室描述
     */
    private String description;

    /**
     * 排序权重 (业务扩展字段，非DB列)
     */
    @TableField(exist = false)
    private Integer sortOrder;

    /**
     * 状态: 1启用(正常接诊), 0停用(暂停接诊)
     */
    private Integer status;

    public String getDeptType() {
        return this.deptCode;
    }

    public void setDeptType(String deptType) {
        this.deptCode = deptType;
    }

    public String getRoomNumber() {
        return this.roomNo;
    }

    public void setRoomNumber(String roomNumber) {
        this.roomNo = roomNumber;
    }
}
