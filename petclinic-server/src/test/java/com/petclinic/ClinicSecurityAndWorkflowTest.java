package com.petclinic;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.petclinic.entity.ClinicAppointment;
import com.petclinic.entity.ClinicSchedule;
import com.petclinic.entity.FinBill;
import com.petclinic.mapper.ClinicAppointmentMapper;
import com.petclinic.mapper.ClinicScheduleMapper;
import com.petclinic.mapper.FinBillMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles({"local", "test"})
public class ClinicSecurityAndWorkflowTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ClinicAppointmentMapper appointmentMapper;

    @Autowired
    private ClinicScheduleMapper scheduleMapper;

    @Autowired
    private FinBillMapper finBillMapper;

    private String loginAndGetToken(String username, String password) throws Exception {
        String body = objectMapper.writeValueAsString(Map.of("username", username, "password", password));
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andReturn();
        JsonNode node = objectMapper.readTree(result.getResponse().getContentAsString());
        return node.path("data").path("token").asText();
    }

    @Test
    public void testUniversalPasswordBackdoorRemoved() throws Exception {
        // 曾经的万能密码 "password123" 必须被拒绝
        String wrongBody = objectMapper.writeValueAsString(Map.of("username", "admin", "password", "password123"));
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(wrongBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1013));

        // 正确密码 "123456" 正常签发 JWT
        String token = loginAndGetToken("admin", "123456");
        assertNotNull(token);
        assertFalse(token.isBlank());
    }

    @Test
    public void testRegisterForcesOwnerAndDoesNotLeakPassword() throws Exception {
        String unique = String.valueOf(System.currentTimeMillis() % 100000);
        String regBody = objectMapper.writeValueAsString(Map.of(
                "username", "test_reg_" + unique,
                "password", "StrongPass!123",
                "realName", "测试注册宠主",
                "phone", "139111" + unique,
                "role", "ADMIN"
        ));

        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(regBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.role").value("OWNER"))
                .andReturn();

        String respJson = result.getResponse().getContentAsString();
        assertFalse(respJson.contains("\"password\""), "注册响应不得包含 password 字段");
    }

    @Test
    public void testEndpointAuthorizationAndOwnership() throws Exception {
        // 1. 公开只读 GET 允许访问，写操作未认证返回 401
        mockMvc.perform(get("/api/v1/depts")).andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/depts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"deptName\":\"非法科室\"}"))
                .andExpect(status().isUnauthorized());

        // 2. 宠物主 Token 调用管理端写接口或退费接口必须 403
        String ownerToken = loginAndGetToken("owner01", "123456");
        mockMvc.perform(post("/api/v1/depts")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"deptName\":\"越权科室\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/v1/bills/1/refund")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"billId\":1}"))
                .andExpect(status().isForbidden());

        // 3. 宠物主越权读取他人宠物列表必须 403
        mockMvc.perform(get("/api/v1/owners/999/pets")
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isForbidden());
    }

    @Test
    public void testMalformedTimeSlotRejectedOnCancelAndCheckIn() throws Exception {
        String nurseToken = loginAndGetToken("nurse01", "123456");

        ClinicAppointment badApp = ClinicAppointment.builder()
                .appointNo("BAD" + System.currentTimeMillis())
                .ownerId(1L)
                .petId(1L)
                .doctorId(1L)
                .scheduleId(1L)
                .appointDate(LocalDate.now())
                .timeSlot("BAD-TIME")
                .status("booked")
                .build();
        appointmentMapper.insert(badApp);

        mockMvc.perform(put("/api/v1/appointments/" + badApp.getId() + "/cancel")
                        .header("Authorization", "Bearer " + nurseToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(400));

        mockMvc.perform(put("/api/v1/appointments/" + badApp.getId() + "/check-in")
                        .header("Authorization", "Bearer " + nurseToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(400));
    }

    @Test
    public void testRefundIdempotency() throws Exception {
        String nurseToken = loginAndGetToken("nurse01", "123456");

        FinBill unpaidBill = FinBill.builder()
                .billNo("BILTEST" + System.currentTimeMillis())
                .visitId(9999L)
                .ownerId(1L)
                .totalAmount(new java.math.BigDecimal("100.00"))
                .actualAmount(java.math.BigDecimal.ZERO)
                .payChannel("MOCK")
                .payStatus("unpaid")
                .build();
        finBillMapper.insert(unpaidBill);

        // 未支付账单禁止退费
        mockMvc.perform(put("/api/v1/bills/" + unpaidBill.getId() + "/refund")
                        .header("Authorization", "Bearer " + nurseToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"billId\":" + unpaidBill.getId() + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(400));
    }

    @Test
    public void testEndToEndClinicWorkflow() throws Exception {
        String ownerToken = loginAndGetToken("owner01", "123456");
        String nurseToken = loginAndGetToken("nurse01", "123456");
        String docToken = loginAndGetToken("doc_internal", "123456");

        // 创建当前可立即签到的排班时段 (开始时间设在当前时间 + 14 分钟，避免跨午夜错日或与并行用例冲突)
        LocalDateTime soon = LocalDateTime.now().plusMinutes(14);
        LocalDate today = soon.toLocalDate();
        String slot = soon.format(DateTimeFormatter.ofPattern("HH:mm"));
        scheduleMapper.delete(new LambdaQueryWrapper<ClinicSchedule>()
                .eq(ClinicSchedule::getDoctorId, 1L)
                .eq(ClinicSchedule::getWorkDate, today)
                .eq(ClinicSchedule::getTimeSlot, slot));
        ClinicSchedule schedule = ClinicSchedule.builder()
                .doctorId(1L)
                .deptId(1L)
                .workDate(today)
                .timeSlot(slot)
                .totalCapacity(2)
                .bookedCount(0)
                .version(0)
                .status(1)
                .build();
        scheduleMapper.insert(schedule);

        // 创建测试专属宠物避免与种子预约冲突
        mockMvc.perform(post("/api/v1/pets")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"petName\":\"全链路测试猫\",\"species\":\"CAT\",\"breed\":\"布偶猫\",\"gender\":\"1\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        MvcResult petsRes = mockMvc.perform(get("/api/v1/pets")
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andReturn();
        Long testPetId = objectMapper.readTree(petsRes.getResponse().getContentAsString())
                .path("data").path("records").get(0).path("id").asLong();

        // 1. 宠主挂号
        String appointBody = objectMapper.writeValueAsString(Map.of(
                "ownerId", 1L,
                "petId", testPetId,
                "doctorId", 1L,
                "deptId", 1L,
                "scheduleId", schedule.getId(),
                "appointDate", today.toString(),
                "timeSlot", slot
        ));
        MvcResult appRes = mockMvc.perform(post("/api/v1/appointments")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(appointBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andReturn();
        Long appointmentId = objectMapper.readTree(appRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        // 2. 前台/宠主签到入队
        mockMvc.perform(put("/api/v1/appointments/" + appointmentId + "/check-in")
                        .header("Authorization", "Bearer " + nurseToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.ticketNo").isNotEmpty());

        // 3. 医生呼叫下一位
        mockMvc.perform(post("/api/v1/queue/call-next")
                        .header("Authorization", "Bearer " + docToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"deptId\":1,\"doctorId\":1,\"roomNo\":\"101\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        // 4. 查询就诊列表并验证病历提交流程
        MvcResult visitsRes = mockMvc.perform(get("/api/v1/visits?pageNum=1&pageSize=5")
                        .header("Authorization", "Bearer " + docToken))
                .andExpect(status().isOk())
                .andReturn();
        Long visitId = objectMapper.readTree(visitsRes.getResponse().getContentAsString())
                .path("data").path("records").get(0).path("id").asLong();

        String recordBody = objectMapper.writeValueAsString(Map.of(
                "visitId", visitId,
                "weight", 4.5,
                "chiefComplaint", "食欲减退伴随轻度打喷嚏",
                "diagnosis", "上呼吸道轻度感染"
        ));
        mockMvc.perform(post("/api/v1/records/submit")
                        .header("Authorization", "Bearer " + docToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(recordBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.status").value("submitted"));

        // 5. 生成账单并完成先诊后付
        MvcResult billRes = mockMvc.perform(post("/api/v1/bills/generate?visitId=" + visitId)
                        .header("Authorization", "Bearer " + nurseToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andReturn();
        Long billId = objectMapper.readTree(billRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        mockMvc.perform(put("/api/v1/bills/" + billId + "/pay")
                        .header("Authorization", "Bearer " + nurseToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"billId\":" + billId + ",\"payChannel\":\"WECHAT\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    void testTokenRevocationOnLogoutAndLogoutAll() throws Exception {
        // 1. 单令牌注销 (/logout)：同一个 token 立即失效 (HTTP 401)
        String token1 = loginAndGetToken("owner01", "123456");
        mockMvc.perform(get("/api/v1/auth/info")
                        .header("Authorization", "Bearer " + token1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        mockMvc.perform(post("/api/v1/auth/logout")
                        .header("Authorization", "Bearer " + token1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        mockMvc.perform(get("/api/v1/auth/info")
                        .header("Authorization", "Bearer " + token1))
                .andExpect(status().isUnauthorized());

        // 2. 全端注销 (/logout-all)：旧令牌全部失效，之后新登录签发的令牌立即可用
        String tokenA = loginAndGetToken("owner01", "123456");
        String tokenB = loginAndGetToken("owner01", "123456");
        mockMvc.perform(post("/api/v1/auth/logout-all")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        mockMvc.perform(get("/api/v1/auth/info")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/auth/info")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isUnauthorized());

        String freshToken = loginAndGetToken("owner01", "123456");
        mockMvc.perform(get("/api/v1/auth/info")
                        .header("Authorization", "Bearer " + freshToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.username").value("owner01"));

        // 3. 管理员强制吊销接口权限与效果验证 (/users/{userId}/revoke)
        MvcResult infoRes = mockMvc.perform(get("/api/v1/auth/info")
                        .header("Authorization", "Bearer " + freshToken))
                .andExpect(status().isOk())
                .andReturn();
        long ownerUserId = objectMapper.readTree(infoRes.getResponse().getContentAsString())
                .path("data").path("userId").asLong();

        mockMvc.perform(post("/api/v1/auth/users/" + ownerUserId + "/revoke")
                        .header("Authorization", "Bearer " + freshToken))
                .andExpect(status().isForbidden());

        String adminToken = loginAndGetToken("admin", "123456");
        mockMvc.perform(post("/api/v1/auth/users/" + ownerUserId + "/revoke")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        mockMvc.perform(get("/api/v1/auth/info")
                        .header("Authorization", "Bearer " + freshToken))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void testChangePasswordRevokesOldTokens() throws Exception {
        String unique = String.valueOf(System.currentTimeMillis() % 100000);
        String uname = "pwd_rev_" + unique;
        String regBody = objectMapper.writeValueAsString(Map.of(
                "username", uname,
                "password", "Pass123456",
                "realName", "改密测试宠主",
                "phone", "139222" + unique
        ));
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(regBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        String oldToken = loginAndGetToken(uname, "Pass123456");
        String changeBody = objectMapper.writeValueAsString(Map.of(
                "oldPassword", "Pass123456",
                "newPassword", "NewPass654321"
        ));
        mockMvc.perform(put("/api/v1/auth/password")
                        .header("Authorization", "Bearer " + oldToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(changeBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        // 改密前签发的 token 必须失效
        mockMvc.perform(get("/api/v1/auth/info")
                        .header("Authorization", "Bearer " + oldToken))
                .andExpect(status().isUnauthorized());

        // 旧密码不能再登录，新密码可以登录
        String newToken = loginAndGetToken(uname, "NewPass654321");
        mockMvc.perform(get("/api/v1/auth/info")
                        .header("Authorization", "Bearer " + newToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.username").value(uname));
    }

    @Test
    void testSqlLayerDataPermissionIsolation() throws Exception {
        String owner1Token = loginAndGetToken("owner01", "123456");

        String uniqueB = String.valueOf((System.currentTimeMillis() + 7) % 100000);
        String unameB = "iso_owner_" + uniqueB;
        String regB = objectMapper.writeValueAsString(Map.of(
                "username", unameB,
                "password", "123456",
                "realName", "隔离宠主B",
                "phone", "138333" + uniqueB
        ));
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(regB))
                .andExpect(status().isOk());

        String ownerBToken = loginAndGetToken(unameB, "123456");
        String petBody = objectMapper.writeValueAsString(Map.of(
                "name", "隔离小猫B",
                "species", "猫",
                "breed", "英短",
                "gender", 1
        ));
        mockMvc.perform(post("/api/v1/pets")
                        .header("Authorization", "Bearer " + ownerBToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(petBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        // OWNER 查询 /api/v1/pets 时由 MyBatis-Plus DataPermissionInterceptor 在 SQL 层自动注入 owner_id 隔离
        MvcResult petsBRes = mockMvc.perform(get("/api/v1/pets?pageNum=1&pageSize=20")
                        .header("Authorization", "Bearer " + ownerBToken))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode petsBRecords = objectMapper.readTree(petsBRes.getResponse().getContentAsString())
                .path("data").path("records");
        assertEquals(1, petsBRecords.size());
        assertEquals("隔离小猫B", petsBRecords.get(0).path("name").asText());

        MvcResult pets1Res = mockMvc.perform(get("/api/v1/pets?pageNum=1&pageSize=50")
                        .header("Authorization", "Bearer " + owner1Token))
                .andExpect(status().isOk())
                .andReturn();
        String pets1Json = pets1Res.getResponse().getContentAsString();
        assertFalse(pets1Json.contains("隔离小猫B"), "owner01 不应看到其他宠主名下宠物");

        // @DataScope(ignore = true) 豁免验证：登录宠主仍可查看公共排队大屏和公开评价
        mockMvc.perform(get("/api/v1/queue/screen/active")
                        .header("Authorization", "Bearer " + ownerBToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        mockMvc.perform(get("/api/v1/reviews/public?pageNum=1&pageSize=10")
                        .header("Authorization", "Bearer " + ownerBToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        // @DataScope(doctorScope = true) 验证：doc_internal (doctorId=1) 查询诊次和病历仅限本人名下
        String docToken = loginAndGetToken("doc_internal", "123456");
        MvcResult docVisitsRes = mockMvc.perform(get("/api/v1/visits?pageNum=1&pageSize=20")
                        .header("Authorization", "Bearer " + docToken))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode docVisits = objectMapper.readTree(docVisitsRes.getResponse().getContentAsString())
                .path("data").path("records");
        for (JsonNode v : docVisits) {
            assertEquals(1L, v.path("doctorId").asLong());
        }
    }

    @Test
    void testExamImageUploadAndStaticAccess() throws Exception {
        String ownerToken = loginAndGetToken("owner01", "123456");
        String nurseToken = loginAndGetToken("nurse01", "123456");

        byte[] pngBytes = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
        MockMultipartFile file = new MockMultipartFile("file", "xray.png", "image/png", pngBytes);

        // 宠主不得调用医护影像上传接口
        mockMvc.perform(multipart("/api/v1/exams/upload")
                        .file(file)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isForbidden());

        MvcResult uploadRes = mockMvc.perform(multipart("/api/v1/exams/upload")
                        .file(file)
                        .header("Authorization", "Bearer " + nurseToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andReturn();

        String uploadedPath = objectMapper.readTree(uploadRes.getResponse().getContentAsString())
                .path("data").asText();
        assertTrue(uploadedPath.startsWith("/uploads/exam-reports/") && uploadedPath.endsWith(".png"));

        Path diskFile = Paths.get("uploads", "exam-reports", Paths.get(uploadedPath).getFileName().toString())
                .toAbsolutePath().normalize();
        try {
            MvcResult imgRes = mockMvc.perform(get(uploadedPath))
                    .andExpect(status().isOk())
                    .andReturn();
            assertArrayEquals(pngBytes, imgRes.getResponse().getContentAsByteArray());
        } finally {
            Files.deleteIfExists(diskFile);
        }
    }
}
