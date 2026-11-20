package com.petclinic.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 候诊大屏展示数据 VO (支持 3 诊室并行与隐私脱敏展示)
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QueueScreenVO {

    /**
     * 3 个诊室当前呼叫中/就诊中信息
     */
    private List<RoomCallingVO> consultingRooms;

    /**
     * 等候就诊列表 (脱敏后的票号与宠物昵称)
     */
    private List<WaitingTicketVO> waitingList;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RoomCallingVO {
        private String roomNo;
        private String deptName;
        private String doctorName;
        private String ticketNo;
        private String maskedPetName;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class WaitingTicketVO {
        private String ticketNo;
        private String maskedPetName;
        private String deptName;
        private Integer sequenceNo;
    }
}
