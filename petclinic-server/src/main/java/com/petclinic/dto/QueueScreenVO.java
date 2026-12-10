package com.petclinic.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 候诊队列与大屏展示数据 VO (支持 3 诊室并行、公共大屏脱敏及工作台调度详情)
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
     * 等候就诊列表
     */
    private List<WaitingTicketVO> waitingList;

    /**
     * 已过号/待重排列表
     */
    private List<WaitingTicketVO> passedList;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RoomCallingVO {
        private Long deptId;
        private Long doctorId;
        private Long ticketId;
        private String roomNo;
        private String deptName;
        private String doctorName;
        private String ticketNo;
        private String maskedPetName;
        private String petSpecies;
        private Integer callCount;
        private String status;
        private String petName;
        private String ownerName;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class WaitingTicketVO {
        private Long ticketId;
        private Long deptId;
        private String ticketNo;
        private String maskedPetName;
        private String petSpecies;
        private String deptName;
        private Integer sequenceNo;
        private String status;
        private Integer callCount;
        private Integer waitMinutes;
        private String petName;
        private String ownerName;
    }
}
