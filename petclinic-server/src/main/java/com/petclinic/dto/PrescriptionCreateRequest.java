package com.petclinic.dto;

import cn.hutool.core.util.StrUtil;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 开具门诊处方请求参数
 */
@Data
public class PrescriptionCreateRequest {

    @NotNull(message = "就诊ID不能为空")
    private Long visitId;

    private Long recordId;

    private Long petId;

    private Long ownerId;

    private Long doctorId;

    private String diagnosis;

    @NotEmpty(message = "处方药品明细列表不能为空")
    private List<PrescriptionItemDTO> items;

    @Data
    public static class PrescriptionItemDTO {
        private Long drugDictId;
        private Long drugId;
        private Long medicineId;

        private String medicineName;
        private String drugName;

        private String medicineCode;
        private String specification;
        private String spec;

        private String usageMethod;
        private String dosage;
        private String usage;

        private String frequency;
        private Integer days;

        private Integer quantity;

        private String unit;

        private BigDecimal unitPrice;
        private BigDecimal price;

        public String getRealMedicineName() {
            if (StrUtil.isNotBlank(medicineName)) return medicineName;
            if (StrUtil.isNotBlank(drugName)) return drugName;
            return "门诊对症药品";
        }

        public String getRealSpecification() {
            if (StrUtil.isNotBlank(specification)) return specification;
            if (StrUtil.isNotBlank(spec)) return spec;
            return "常规规格";
        }

        public String getRealUsageMethod() {
            if (StrUtil.isNotBlank(usageMethod)) return usageMethod;
            if (StrUtil.isNotBlank(dosage)) return dosage;
            if (StrUtil.isNotBlank(usage)) return usage;
            return "口服";
        }

        public BigDecimal getRealUnitPrice() {
            if (unitPrice != null) return unitPrice;
            if (price != null) return price;
            return BigDecimal.valueOf(50.0);
        }

        public Integer getRealQuantity() {
            return (quantity != null && quantity > 0) ? quantity : 1;
        }

        public Long getRealDrugDictId() {
            if (drugDictId != null) return drugDictId;
            if (drugId != null) return drugId;
            if (medicineId != null) return medicineId;
            return 101L;
        }
    }
}
