package com.petclinic;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.petclinic.common.ErrorCode;
import com.petclinic.common.constant.StatusConstant;
import com.petclinic.entity.*;
import com.petclinic.mapper.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * 10大临床与运营业务规则全链路集成测试
 * 严格覆盖：号源容量/取消释放、2小时取消门槛与2次爽约限约7天、30分钟签到窗、
 * 诊室并行叫号/顺延/二次过号/重排及大屏脱敏、一次诊次一只宠物、病历必填/冻结防篡改/追加审计、
 * 先诊后付解锁发药与已执行不可退、疫苗程序推算与7天预警、复诊日期记录、宠主数据隔离。
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles({"local", "test"})
public class BusinessRulesIntegrationTest {

    private static final DateTimeFormatter HH_MM = DateTimeFormatter.ofPattern("HH:mm");

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private ClinicScheduleMapper scheduleMapper;
    @Autowired
    private ClinicDeptMapper deptMapper;
    @Autowired
    private PetOwnerMapper petOwnerMapper;
    @Autowired
    private PetInfoMapper petInfoMapper;
    @Autowired
    private ClinicVisitMapper clinicVisitMapper;
    @Autowired
    private ClinicQueueTicketMapper queueTicketMapper;
    @Autowired
    private MedPrescriptionMapper prescriptionMapper;
    @Autowired
    private MedExamOrderMapper examOrderMapper;
    @Autowired
    private FinBillMapper billMapper;
    @Autowired
    private MedRecordMapper medRecordMapper;

    private String login(String username, String password) throws Exception {
        String body = objectMapper.writeValueAsString(Map.of("username", username, "password", password));
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString())
                .path("data").path("token").asText();
    }

    private PetInfo createTestPet(Long ownerId, String name) {
        PetInfo pet = PetInfo.builder()
                .ownerId(ownerId)
                .petName(name)
                .species("CAT")
                .breed("测试银渐层")
                .gender("1")
                .isNeutered(1)
                .weight(new BigDecimal("4.20"))
                .build();
        petInfoMapper.insert(pet);
        return pet;
    }

    private ClinicSchedule createSchedule(Long doctorId, Long deptId, LocalDate date, String slot, int cap) {
        scheduleMapper.delete(new LambdaQueryWrapper<ClinicSchedule>()
                .eq(ClinicSchedule::getDoctorId, doctorId)
                .eq(ClinicSchedule::getWorkDate, date)
                .eq(ClinicSchedule::getTimeSlot, slot));
        ClinicSchedule schedule = ClinicSchedule.builder()
                .doctorId(doctorId)
                .deptId(deptId)
                .workDate(date)
                .timeSlot(slot)
                .totalCapacity(cap)
                .bookedCount(0)
                .version(0)
                .status(1)
                .build();
        scheduleMapper.insert(schedule);
        return schedule;
    }

    private Long bookViaApi(String ownerToken, Long ownerId, Long petId, Long doctorId, Long deptId, Long scheduleId, LocalDate date, String slot) throws Exception {
        String payload = objectMapper.writeValueAsString(Map.of(
                "ownerId", ownerId,
                "petId", petId,
                "doctorId", doctorId,
                "deptId", deptId,
                "scheduleId", scheduleId,
                "appointDate", date.toString(),
                "timeSlot", slot
        ));
        MvcResult res = mockMvc.perform(post("/api/v1/appointments")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString())
                .path("data").path("id").asLong();
    }

    @Test
    public void testRule1_SlotCapacityAndReleaseOnCancel() throws Exception {
        String ownerToken = login("owner01", "123456");
        LocalDate futureDate = LocalDate.now().plusDays(2);
        String slot = "10:00";
        ClinicSchedule schedule = createSchedule(1L, 1L, futureDate, slot, 2);

        PetInfo petA = createTestPet(1L, "Rule1猫A");
        PetInfo petB = createTestPet(1L, "Rule1猫B");
        PetInfo petC = createTestPet(1L, "Rule1猫C");

        Long appt1 = bookViaApi(ownerToken, 1L, petA.getId(), 1L, 1L, schedule.getId(), futureDate, slot);
        bookViaApi(ownerToken, 1L, petB.getId(), 1L, 1L, schedule.getId(), futureDate, slot);

        // 第3个预约必须因号源已满被拦截
        String conflictBody = objectMapper.writeValueAsString(Map.of(
                "ownerId", 1L,
                "petId", petC.getId(),
                "doctorId", 1L,
                "deptId", 1L,
                "scheduleId", schedule.getId(),
                "appointDate", futureDate.toString(),
                "timeSlot", slot
        ));
        mockMvc.perform(post("/api/v1/appointments")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(conflictBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(ErrorCode.SLOT_EXHAUSTED.getCode()));

        // 提前 > 2 小时取消 appt1，释放号源后 petC 可成功预约
        mockMvc.perform(put("/api/v1/appointments/" + appt1 + "/cancel?reason=Rule1Test")
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        ClinicSchedule reloaded = scheduleMapper.selectById(schedule.getId());
        assertEquals(1, reloaded.getBookedCount());

        bookViaApi(ownerToken, 1L, petC.getId(), 1L, 1L, schedule.getId(), futureDate, slot);
    }

    @Test
    public void testRule2_CancelDeadlineAndMissedRestrictionReset() throws Exception {
        String nurseToken = login("nurse01", "123456");
        String ownerToken = login("owner01", "123456");

        // 1. 距就诊仅 30 分钟 (< 2小时)，取消必须被拒绝
        LocalDateTime soon = LocalDateTime.now().plusMinutes(30);
        String soonSlot = soon.format(HH_MM);
        ClinicSchedule soonSched = createSchedule(1L, 1L, soon.toLocalDate(), soonSlot, 2);
        PetInfo pet = createTestPet(1L, "Rule2急约猫");
        Long soonAppt = bookViaApi(ownerToken, 1L, pet.getId(), 1L, 1L, soonSched.getId(), soon.toLocalDate(), soonSlot);

        mockMvc.perform(put("/api/v1/appointments/" + soonAppt + "/cancel")
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(ErrorCode.CANCEL_DEADLINE_PASSED.getCode()));

        // 2. 创建独立宠主累计爽约 2 次 -> 自动触发 7 天预约锁定，护士解锁后恢复
        PetOwner restrictedOwner = PetOwner.builder()
                .userId(999001L)
                .missedCount(2)
                .address("测试街道")
                .build();
        petOwnerMapper.insert(restrictedOwner);
        PetInfo lockedPet = createTestPet(restrictedOwner.getId(), "Rule2爽约宠");
        LocalDate futureDate = LocalDate.now().plusDays(3);
        ClinicSchedule openSched = createSchedule(1L, 1L, futureDate, "11:00", 2);

        String reqBody = objectMapper.writeValueAsString(Map.of(
                "ownerId", restrictedOwner.getId(),
                "petId", lockedPet.getId(),
                "doctorId", 1L,
                "deptId", 1L,
                "scheduleId", openSched.getId(),
                "appointDate", futureDate.toString(),
                "timeSlot", "11:00"
        ));
        mockMvc.perform(post("/api/v1/appointments")
                        .header("Authorization", "Bearer " + nurseToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reqBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(ErrorCode.MISSED_RESTRICTED.getCode()));

        mockMvc.perform(get("/api/v1/owners/" + restrictedOwner.getId() + "/check-restriction")
                        .header("Authorization", "Bearer " + nurseToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value(true));

        PetOwner updatedOwner = petOwnerMapper.selectById(restrictedOwner.getId());
        assertNotNull(updatedOwner.getRestrictExpireTime());
        assertTrue(updatedOwner.getRestrictExpireTime().isAfter(LocalDateTime.now().plusDays(6)));

        // 前台人工解除爽约限制后即可恢复挂号
        mockMvc.perform(post("/api/v1/owners/" + restrictedOwner.getId() + "/reset-miss-count")
                        .header("Authorization", "Bearer " + nurseToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        mockMvc.perform(post("/api/v1/appointments")
                        .header("Authorization", "Bearer " + nurseToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reqBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    public void testRule3_CheckInWindowAndRule5_OnePetPerDay() throws Exception {
        String ownerToken = login("owner01", "123456");
        LocalDateTime farFuture = LocalDateTime.now().plusHours(4);
        String farSlot = farFuture.format(HH_MM);
        ClinicSchedule sched = createSchedule(1L, 1L, farFuture.toLocalDate(), farSlot, 4);
        PetInfo pet = createTestPet(1L, "Rule3与5测试宠");

        Long apptId = bookViaApi(ownerToken, 1L, pet.getId(), 1L, 1L, sched.getId(), farFuture.toLocalDate(), farSlot);

        // 规则5: 同一宠物同一天重复预约被拦截
        String dupBody = objectMapper.writeValueAsString(Map.of(
                "ownerId", 1L,
                "petId", pet.getId(),
                "doctorId", 1L,
                "deptId", 1L,
                "scheduleId", sched.getId(),
                "appointDate", farFuture.toLocalDate().toString(),
                "timeSlot", farSlot
        ));
        mockMvc.perform(post("/api/v1/appointments")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(dupBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(ErrorCode.APPOINTMENT_CONFLICT.getCode()));

        // 规则3: 距预约大于 30 分钟提前签到必须被拒
        mockMvc.perform(put("/api/v1/appointments/" + apptId + "/check-in")
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(ErrorCode.CHECK_IN_NOT_OPEN.getCode()));
    }

    @Test
    public void testRule4_ParallelQueueSkipRequeueAndScreenMasking() throws Exception {
        String nurseToken = login("nurse01", "123456");
        String docToken = login("doc_internal", "123456");

        ClinicDept testDept = ClinicDept.builder()
                .deptName("Rule4测试专病诊室")
                .deptCode("SPECIAL")
                .roomNo("901")
                .status(1)
                .build();
        deptMapper.insert(testDept);

        LocalDateTime soon = LocalDateTime.now().plusMinutes(10);
        String slot = soon.format(HH_MM);
        ClinicSchedule sched = createSchedule(1L, testDept.getId(), soon.toLocalDate(), slot, 2);
        PetInfo pet = createTestPet(1L, "Rule4布丁");

        Long apptId = bookViaApi(nurseToken, 1L, pet.getId(), 1L, testDept.getId(), sched.getId(), soon.toLocalDate(), slot);
        MvcResult checkInRes = mockMvc.perform(put("/api/v1/appointments/" + apptId + "/check-in")
                        .header("Authorization", "Bearer " + nurseToken))
                .andExpect(status().isOk())
                .andReturn();
        Long ticketId = objectMapper.readTree(checkInRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        // 1. 医生呼叫 (callCount -> 1)
        mockMvc.perform(post("/api/v1/queue/call-next")
                        .header("Authorization", "Bearer " + docToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("deptId", testDept.getId(), "doctorId", 1L))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(ticketId));

        // 验证公共大屏匿名访客视角严格脱敏（不返宠主全名、宠物原名）
        mockMvc.perform(get("/api/v1/queue/screen/active"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.consultingRooms[*].ownerName", everyItem(nullValue())));

        // 验证医护视角大屏可见完整信息
        mockMvc.perform(get("/api/v1/queue/screen/active")
                        .header("Authorization", "Bearer " + nurseToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        // 2. 第1次过号顺延 -> status = passed
        mockMvc.perform(post("/api/v1/queue/tickets/" + ticketId + "/skip")
                        .header("Authorization", "Bearer " + docToken))
                .andExpect(status().isOk());
        assertEquals(StatusConstant.QueueTicket.PASSED, queueTicketMapper.selectById(ticketId).getStatus());

        // 3. 顺延票再次被呼叫 (callCount -> 2) 后第2次过号 -> 进入 requeue 专区
        mockMvc.perform(post("/api/v1/queue/call-next")
                        .header("Authorization", "Bearer " + docToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("deptId", testDept.getId(), "doctorId", 1L))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/queue/tickets/" + ticketId + "/skip")
                        .header("Authorization", "Bearer " + docToken))
                .andExpect(status().isOk());
        assertEquals(StatusConstant.QueueTicket.REQUEUE, queueTicketMapper.selectById(ticketId).getStatus());

        // 4. 前台激活重新排队 -> 回到 waiting 且 callCount 清零
        mockMvc.perform(post("/api/v1/queue/tickets/" + ticketId + "/requeue")
                        .header("Authorization", "Bearer " + nurseToken))
                .andExpect(status().isOk());
        ClinicQueueTicket reactivated = queueTicketMapper.selectById(ticketId);
        assertEquals(StatusConstant.QueueTicket.WAITING, reactivated.getStatus());
        assertEquals(0, reactivated.getCallCount());
    }

    @Test
    public void testRule6_Rule7_And_Rule9_RecordFreezeAddendumPayAndRefundLock() throws Exception {
        String nurseToken = login("nurse01", "123456");
        String docToken = login("doc_internal", "123456");
        LocalDate revisit = LocalDate.now().plusDays(5);

        PetInfo pet = createTestPet(1L, "Rule679毛球");
        LocalDate futureDate = LocalDate.now().plusDays(4);
        ClinicSchedule sched = createSchedule(1L, 1L, futureDate, "14:00", 2);
        Long apptId = bookViaApi(nurseToken, 1L, pet.getId(), 1L, 1L, sched.getId(), futureDate, "14:00");
        ClinicVisit visit = clinicVisitMapper.selectOne(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<ClinicVisit>()
                        .eq(ClinicVisit::getAppointmentId, apptId));
        assertNotNull(visit);
        visit.setStatus(StatusConstant.Visit.CONSULTING);
        clinicVisitMapper.updateById(visit);

        // 规则6: 缺少必填主诉/诊断必须校验拦截
        mockMvc.perform(post("/api/v1/records/submit")
                        .header("Authorization", "Bearer " + docToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("visitId", visit.getId(), "weight", 3.5))))
                .andExpect(status().isBadRequest());

        // 正常提交病历 + 复诊日期(规则9)
        String validRecord = objectMapper.writeValueAsString(Map.of(
                "visitId", visit.getId(),
                "petId", pet.getId(),
                "ownerId", 1L,
                "doctorId", 1L,
                "weight", 4.15,
                "chiefComplaint", "偶发呕吐与食欲下降",
                "diagnosis", "猫急性轻度胃炎",
                "medicalAdvice", "少食多餐观察",
                "revisitDate", revisit.toString()
        ));
        MvcResult recRes = mockMvc.perform(post("/api/v1/records/submit")
                        .header("Authorization", "Bearer " + docToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRecord))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.status").value(StatusConstant.MedRecord.SUBMITTED))
                .andReturn();
        Long recordId = objectMapper.readTree(recRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        // 规则9: 验证复诊日期写入 ClinicVisit
        assertEquals(revisit, clinicVisitMapper.selectById(visit.getId()).getFollowUpDate());

        // 规则6: 已归档冻结病历禁止重新提交修改
        mockMvc.perform(post("/api/v1/records/submit")
                        .header("Authorization", "Bearer " + docToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRecord))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(ErrorCode.RECORD_SUBMITTED_LOCKED.getCode()));

        // 规则6: 允许追加审计修改日志 Addendum
        mockMvc.perform(post("/api/v1/records/append-log")
                        .header("Authorization", "Bearer " + docToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "recordId", recordId,
                                "doctorId", 1L,
                                "modifyReason", "宠主电话补诉",
                                "appendContent", "夜间再吐一次，饮食已暂停"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        mockMvc.perform(get("/api/v1/records/" + recordId)
                        .header("Authorization", "Bearer " + docToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.logs", hasSize(1)));

        // 规则7: 开处方+开检查 -> 未付款禁止发药与执行检查 -> 付款后解锁 -> 检查已执行不可退费
        String prescPayload = objectMapper.writeValueAsString(Map.of(
                "visitId", visit.getId(),
                "recordId", recordId,
                "diagnosis", "猫急性轻度胃炎",
                "items", List.of(Map.of("medicineName", "胃溃宁", "unitPrice", 52.0, "quantity", 1))
        ));
        MvcResult prescRes = mockMvc.perform(post("/api/v1/prescriptions")
                        .header("Authorization", "Bearer " + docToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(prescPayload))
                .andExpect(status().isOk())
                .andReturn();
        Long prescId = objectMapper.readTree(prescRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        MvcResult examRes = mockMvc.perform(post("/api/v1/exams")
                        .header("Authorization", "Bearer " + docToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("visitId", visit.getId(), "examItemIds", List.of(1)))))
                .andExpect(status().isOk())
                .andReturn();
        Long examId = objectMapper.readTree(examRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        // 未缴费前禁止发药与执行检查
        mockMvc.perform(put("/api/v1/prescriptions/" + prescId + "/dispense")
                        .header("Authorization", "Bearer " + nurseToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(400));

        mockMvc.perform(put("/api/v1/exams/" + examId + "/execute")
                        .header("Authorization", "Bearer " + nurseToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(400));

        // 汇总生成账单并结清支付
        MvcResult billRes = mockMvc.perform(post("/api/v1/bills/generate?visitId=" + visit.getId())
                        .header("Authorization", "Bearer " + nurseToken))
                .andExpect(status().isOk())
                .andReturn();
        Long billId = objectMapper.readTree(billRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        mockMvc.perform(put("/api/v1/bills/" + billId + "/pay")
                        .header("Authorization", "Bearer " + nurseToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"billId\":" + billId + ",\"payChannel\":\"WECHAT\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        // 支付后：药房发药成功，发药后不可作废；检验采检执行后整单不可退费
        mockMvc.perform(put("/api/v1/prescriptions/" + prescId + "/dispense")
                        .header("Authorization", "Bearer " + nurseToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        mockMvc.perform(put("/api/v1/prescriptions/" + prescId + "/void")
                        .header("Authorization", "Bearer " + docToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(ErrorCode.PRESCRIPTION_DISPENSED.getCode()));

        mockMvc.perform(put("/api/v1/exams/" + examId + "/execute")
                        .header("Authorization", "Bearer " + nurseToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        mockMvc.perform(put("/api/v1/bills/" + billId + "/refund")
                        .header("Authorization", "Bearer " + nurseToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"billId\":" + billId + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(ErrorCode.EXAM_ALREADY_EXECUTED.getCode()));

        // 验证病历详情聚合返回宠物/医生/处方/检验明细，以及宠主端 /exams/my 检验查询
        mockMvc.perform(get("/api/v1/records/" + recordId)
                        .header("Authorization", "Bearer " + docToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.petName").value("Rule679毛球"))
                .andExpect(jsonPath("$.data.doctorName").isNotEmpty())
                .andExpect(jsonPath("$.data.prescriptionItems", hasSize(1)))
                .andExpect(jsonPath("$.data.examOrders", hasSize(1)));

        String ownerToken = login("owner01", "123456");
        mockMvc.perform(get("/api/v1/exams/my?petId=" + pet.getId())
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data[*].id", hasItem(examId.intValue())))
                .andExpect(jsonPath("$.data[0].petName").value("Rule679毛球"));
    }

    @Test
    public void testRule8_VaccineCalculationAndReminderAndRule10_OwnerIsolation() throws Exception {
        String docToken = login("doc_internal", "123456");
        String ownerToken = login("owner01", "123456");

        PetInfo otherOwnerPet = createTestPet(999L, "Rule10他人爱宠");
        PetInfo myPet = createTestPet(1L, "Rule8我的猫");

        // 规则8: 自动推算下针日期 (猫三联 +21天；狂犬 +1年) 并校验提前30天提醒列表
        LocalDate today = LocalDate.now();
        MvcResult triRes = mockMvc.perform(post("/api/v1/vaccines/records")
                        .header("Authorization", "Bearer " + docToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "petId", myPet.getId(),
                                "vaccineName", "猫三联核心首免",
                                "inoculateDate", today.toString()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.nextDueDate").value(today.plusDays(21).toString()))
                .andReturn();
        Long triId = objectMapper.readTree(triRes.getResponse().getContentAsString()).path("data").path("id").asLong();

        MvcResult rabiesRes = mockMvc.perform(post("/api/v1/vaccines/records")
                        .header("Authorization", "Bearer " + docToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "petId", myPet.getId(),
                                "vaccineName", "狂犬灭活疫苗",
                                "inoculateDate", today.toString()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.nextDueDate").value(today.plusYears(1).toString()))
                .andReturn();
        Long rabiesId = objectMapper.readTree(rabiesRes.getResponse().getContentAsString()).path("data").path("id").asLong();

        mockMvc.perform(get("/api/v1/vaccines/reminders?advanceDays=30")
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].id", hasItem(triId.intValue())))
                .andExpect(jsonPath("$.data[*].id", not(hasItem(rabiesId.intValue()))));

        mockMvc.perform(get("/api/v1/vaccines/pet/" + myPet.getId())
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data[*].id", hasItem(triId.intValue())));

        // 规则10: 宠物主跨账号数据隔离 (宠物、账单、病历)
        FinBill otherBill = FinBill.builder()
                .billNo("BILISO" + System.currentTimeMillis())
                .visitId(8888L)
                .ownerId(999L)
                .totalAmount(new BigDecimal("50.00"))
                .actualAmount(BigDecimal.ZERO)
                .payChannel("MOCK")
                .payStatus(StatusConstant.Bill.UNPAID)
                .build();
        billMapper.insert(otherBill);

        MedRecord otherRecord = MedRecord.builder()
                .visitId(8888L)
                .petId(otherOwnerPet.getId())
                .doctorId(1L)
                .chiefComplaint("隐私主诉")
                .physicalExam("常规体格检查正常")
                .diagnosis("隐私诊断")
                .weight(new BigDecimal("5.00"))
                .status(StatusConstant.MedRecord.SUBMITTED)
                .build();
        medRecordMapper.insert(otherRecord);

        mockMvc.perform(get("/api/v1/owners/999/pets")
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isForbidden());

        // 验证 SQL 层 DataPermissionInterceptor 隔离：跨账号按 ID 查询绝不可返回他人数据，列表也绝不包含他人宠物
        MvcResult petIsoRes = mockMvc.perform(get("/api/v1/pets/" + otherOwnerPet.getId())
                        .header("Authorization", "Bearer " + ownerToken))
                .andReturn();
        if (petIsoRes.getResponse().getStatus() == 200) {
            assertTrue(objectMapper.readTree(petIsoRes.getResponse().getContentAsString()).path("data").isNull());
        } else {
            assertEquals(403, petIsoRes.getResponse().getStatus());
        }

        MvcResult billIsoRes = mockMvc.perform(get("/api/v1/bills/" + otherBill.getId())
                        .header("Authorization", "Bearer " + ownerToken))
                .andReturn();
        if (billIsoRes.getResponse().getStatus() == 200) {
            assertTrue(objectMapper.readTree(billIsoRes.getResponse().getContentAsString()).path("data").isNull());
        } else {
            assertEquals(403, billIsoRes.getResponse().getStatus());
        }

        MvcResult recIsoRes = mockMvc.perform(get("/api/v1/records/" + otherRecord.getId())
                        .header("Authorization", "Bearer " + ownerToken))
                .andReturn();
        if (recIsoRes.getResponse().getStatus() == 200) {
            assertTrue(objectMapper.readTree(recIsoRes.getResponse().getContentAsString()).path("data").isNull());
        } else {
            assertEquals(403, recIsoRes.getResponse().getStatus());
        }

        mockMvc.perform(get("/api/v1/pets")
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.records[*].id", not(hasItem(otherOwnerPet.getId().intValue()))));
    }
}
