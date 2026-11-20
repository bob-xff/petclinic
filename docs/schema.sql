-- ==============================================================================
-- 宠物门诊全流程平台 (PetClinic) - MySQL 8.0 数据库建表 DDL 与种子数据脚本
-- 
-- 系统架构: Spring Boot 3.2 + JDK 17 + MyBatis-Plus 3.5 + MySQL 8.0 + Redis 7
-- 字符集: utf8mb4, 排序规则: utf8mb4_unicode_ci, 存储引擎: InnoDB
-- 统一公共字段: id (BIGINT UNSIGNED), create_time, update_time, deleted (TINYINT 逻辑删除)
-- 包含模块: 系统管理 (4表) + 客户宠物 (2表) + 排班门诊 (4表) + 诊疗处方 (5表) + 财务健康 (5表) = 20张核心表
-- ==============================================================================

CREATE DATABASE IF NOT EXISTS `petclinic` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE `petclinic`;

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ==============================================================================
-- 1. 系统管理模块 (System Management)
-- ==============================================================================

-- ------------------------------------------------------------------------------
-- 1.1 系统用户表 (sys_user)
-- 涵盖 4 类角色: 宠物主 (OWNER)、前台护士 (NURSE)、兽医师 (DOCTOR)、院长/管理员 (ADMIN)
-- ------------------------------------------------------------------------------
DROP TABLE IF EXISTS `sys_user`;
CREATE TABLE `sys_user` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `username` VARCHAR(64) NOT NULL COMMENT '登录账号/用户名',
  `password` VARCHAR(128) NOT NULL COMMENT 'BCrypt加密密码',
  `real_name` VARCHAR(64) NOT NULL COMMENT '用户真实姓名',
  `phone` VARCHAR(20) NOT NULL COMMENT '联系手机号',
  `avatar` VARCHAR(255) NOT NULL DEFAULT '' COMMENT '头像图片URL',
  `role` VARCHAR(20) NOT NULL COMMENT '用户角色: OWNER(宠主), NURSE(护士), DOCTOR(兽医), ADMIN(院长/管理员)',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '账号状态: 1启用, 0禁用',
  `last_login_time` DATETIME DEFAULT NULL COMMENT '最后登录时间',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除标记: 0未删除, 1已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`),
  KEY `idx_phone` (`phone`),
  KEY `idx_role_status` (`role`, `status`),
  KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统用户基础表';

-- ------------------------------------------------------------------------------
-- 1.2 系统字典配置表 (sys_dict)
-- 统一维护物种、科室分类、检查分类、给药途径、频次、疫苗推算模板、药品目录等业务字典
-- ------------------------------------------------------------------------------
DROP TABLE IF EXISTS `sys_dict`;
CREATE TABLE `sys_dict` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '字典主键ID',
  `dict_type` VARCHAR(64) NOT NULL COMMENT '字典类型代码(如: pet_species, dept_type, exam_type, drug_item, vaccine_template)',
  `dict_code` VARCHAR(64) NOT NULL COMMENT '字典键值/编码',
  `dict_label` VARCHAR(128) NOT NULL COMMENT '字典显示名称/标签',
  `sort_order` INT NOT NULL DEFAULT 0 COMMENT '排序权重(数值越小越靠前)',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '字典启用状态: 1启用, 0禁用',
  `remark` VARCHAR(512) NOT NULL DEFAULT '' COMMENT '备注扩展说明(可存储JSON元数据配置，如推荐价格、天数等)',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除标记: 0未删除, 1已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_type_code` (`dict_type`, `dict_code`),
  KEY `idx_type_status` (`dict_type`, `status`, `sort_order`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='业务数据字典与扩展配置表';

-- ------------------------------------------------------------------------------
-- 1.3 门诊科室及诊室表 (clinic_dept)
-- 对应 3 诊室并行架构: 内科、外科、疫苗保健科，并绑定独立诊室房间号
-- ------------------------------------------------------------------------------
DROP TABLE IF EXISTS `clinic_dept`;
CREATE TABLE `clinic_dept` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '科室主键ID',
  `dept_name` VARCHAR(64) NOT NULL COMMENT '科室名称',
  `dept_type` VARCHAR(32) NOT NULL COMMENT '科室类型: INTERNAL(内科), SURGERY(外科), VACCINE(疫苗保健)',
  `room_number` VARCHAR(32) NOT NULL COMMENT '诊室房间号(如: 101内科诊室, 102外科诊室, 103疫苗保健室)',
  `description` VARCHAR(255) NOT NULL DEFAULT '' COMMENT '科室职能与诊疗范围介绍',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '科室运营状态: 1正常接诊, 0暂停接诊',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除标记: 0未删除, 1已删除',
  PRIMARY KEY (`id`),
  KEY `idx_dept_type` (`dept_type`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='门诊科室与诊室配置表';

-- ------------------------------------------------------------------------------
-- 1.4 门诊医生信息表 (clinic_doctor)
-- 兽医师执业档案，与 sys_user 一对一关联，配置挂号问诊费、科室归属与排班属性
-- ------------------------------------------------------------------------------
DROP TABLE IF EXISTS `clinic_doctor`;
CREATE TABLE `clinic_doctor` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '医生档案主键ID',
  `user_id` BIGINT UNSIGNED NOT NULL COMMENT '关联sys_user用户ID',
  `dept_id` BIGINT UNSIGNED NOT NULL COMMENT '所属科室ID，关联clinic_dept.id',
  `title` VARCHAR(32) NOT NULL DEFAULT '执业兽医师' COMMENT '职称: 执业兽医师, 主治兽医师, 主任兽医师',
  `specialty` VARCHAR(255) NOT NULL DEFAULT '' COMMENT '专长领域(如小动物软组织外科、猫病综合内科、幼宠免疫等)',
  `consultation_fee` DECIMAL(10, 2) NOT NULL DEFAULT 0.00 COMMENT '门诊基础挂号问诊费(元)',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '坐诊状态: 1正常出诊, 0停诊休假',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除标记: 0未删除, 1已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_id` (`user_id`),
  KEY `idx_dept_id` (`dept_id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='门诊兽医信息与资费表';


-- ==============================================================================
-- 2. 客户与宠物资产模块 (Customer & Pet Assets)
-- ==============================================================================

-- ------------------------------------------------------------------------------
-- 2.1 宠物主扩展信息表 (pet_owner)
-- 绑定 sys_user，承载家庭住址、紧急联系人以及业务规则2锁定的爽约处罚标记
-- 业务规则2: 爽约2次限约7天 (no_show_count, restrict_until)
-- ------------------------------------------------------------------------------
DROP TABLE IF EXISTS `pet_owner`;
CREATE TABLE `pet_owner` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '宠物主主键ID',
  `user_id` BIGINT UNSIGNED NOT NULL COMMENT '关联sys_user用户ID',
  `gender` TINYINT NOT NULL DEFAULT 0 COMMENT '性别: 0保密/未知, 1男, 2女',
  `address` VARCHAR(255) NOT NULL DEFAULT '' COMMENT '居住联系地址',
  `emergency_contact` VARCHAR(64) NOT NULL DEFAULT '' COMMENT '紧急联系人姓名',
  `emergency_phone` VARCHAR(20) NOT NULL DEFAULT '' COMMENT '紧急联系电话',
  `no_show_count` INT NOT NULL DEFAULT 0 COMMENT '30天内累计爽约次数',
  `restrict_until` DATETIME DEFAULT NULL COMMENT '限制预约惩罚截止时间(累计爽约2次自动锁定7天)',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除标记: 0未删除, 1已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_id` (`user_id`),
  KEY `idx_restrict_until` (`restrict_until`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='宠物主客户档案表';

-- ------------------------------------------------------------------------------
-- 2.2 宠物档案信息表 (pet_info)
-- 登记宠物品种、体态、绝育、过敏史及当前体重，支持多宠家庭建档
-- ------------------------------------------------------------------------------
DROP TABLE IF EXISTS `pet_info`;
CREATE TABLE `pet_info` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '宠物主键ID',
  `owner_id` BIGINT UNSIGNED NOT NULL COMMENT '归属宠主ID，关联pet_owner.id',
  `name` VARCHAR(64) NOT NULL COMMENT '宠物昵称',
  `species` VARCHAR(32) NOT NULL COMMENT '物种分类: CAT(猫), DOG(狗), OTHER(其他异宠)',
  `breed` VARCHAR(64) NOT NULL DEFAULT '' COMMENT '品种名称(如英国短毛猫、金毛寻回犬、布偶猫)',
  `gender` TINYINT NOT NULL DEFAULT 0 COMMENT '宠物性别: 0未知, 1公/雄, 2母/雌',
  `birthday` DATE DEFAULT NULL COMMENT '出生日期',
  `is_neutered` TINYINT NOT NULL DEFAULT 0 COMMENT '绝育状态: 0未绝育, 1已绝育, 2不详',
  `weight` DECIMAL(5, 2) NOT NULL DEFAULT 0.00 COMMENT '最新测定体重(单位: kg)',
  `allergy_history` VARCHAR(255) NOT NULL DEFAULT '' COMMENT '过敏病史或药物禁忌',
  `photo` VARCHAR(255) NOT NULL DEFAULT '' COMMENT '宠物相片URL',
  `remark` VARCHAR(255) NOT NULL DEFAULT '' COMMENT '毛色性格特征备忘',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除标记: 0未删除, 1已删除',
  PRIMARY KEY (`id`),
  KEY `idx_owner_id` (`owner_id`),
  KEY `idx_species_breed` (`species`, `breed`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='宠物基础健康档案表';


-- ==============================================================================
-- 3. 排班、预约与门诊流转模块 (Scheduling & Clinic Flow)
-- ==============================================================================

-- ------------------------------------------------------------------------------
-- 3.1 医生排班与号源表 (clinic_schedule)
-- 业务规则1: 每30分钟1个slot，每slot放号2个容量；支持预约未来7天
-- 并发控制: 乐观锁 version + 唯一索引 uk_doctor_date_slot 杜绝排班冲突与号源超卖
-- ------------------------------------------------------------------------------
DROP TABLE IF EXISTS `clinic_schedule`;
CREATE TABLE `clinic_schedule` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '排班号源主键ID',
  `doctor_id` BIGINT UNSIGNED NOT NULL COMMENT '出诊医生ID，关联clinic_doctor.id',
  `work_date` DATE NOT NULL COMMENT '出诊排班日期',
  `time_slot` VARCHAR(10) NOT NULL COMMENT '30分钟时段切片(如: 09:00, 09:30, 10:00, 14:00)',
  `total_capacity` INT NOT NULL DEFAULT 2 COMMENT '本时段可预约总容量(默认2个挂号名额)',
  `booked_count` INT NOT NULL DEFAULT 0 COMMENT '已预约占用名额数量',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '排班状态: 1正常开放预约, 0已约满或手动关闭',
  `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号(配合Redis预扣与DB并发更新防超卖)',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除标记: 0未删除, 1已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_doctor_date_slot` (`doctor_id`, `work_date`, `time_slot`),
  KEY `idx_work_date` (`work_date`),
  KEY `idx_doctor_work_date` (`doctor_id`, `work_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='医生出诊排班与时段号源表';

-- ------------------------------------------------------------------------------
-- 3.2 门诊预约单表 (clinic_appointment)
-- 业务规则1/2/5: 提前2小时可取消预约，一人一号一宠
-- 状态: PENDING(待签到), CHECKED_IN(已签到), CANCELLED(已取消), NO_SHOW(已爽约)
-- ------------------------------------------------------------------------------
DROP TABLE IF EXISTS `clinic_appointment`;
CREATE TABLE `clinic_appointment` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '预约单主键ID',
  `appoint_no` VARCHAR(32) NOT NULL COMMENT '预约业务流水单号(格式: AP+年月日+8位序号)',
  `owner_id` BIGINT UNSIGNED NOT NULL COMMENT '预约宠主ID，关联pet_owner.id',
  `pet_id` BIGINT UNSIGNED NOT NULL COMMENT '就诊宠物ID，关联pet_info.id',
  `doctor_id` BIGINT UNSIGNED NOT NULL COMMENT '主诊医生ID，关联clinic_doctor.id',
  `schedule_id` BIGINT UNSIGNED NOT NULL COMMENT '关联排班时段ID，关联clinic_schedule.id',
  `appoint_date` DATE NOT NULL COMMENT '预约就诊日期',
  `time_slot` VARCHAR(10) NOT NULL COMMENT '预约就诊时段(如: 09:00)',
  `status` VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT '预约单状态: PENDING(待签到), CHECKED_IN(已签到), CANCELLED(已取消), NO_SHOW(已爽约)',
  `cancel_reason` VARCHAR(255) NOT NULL DEFAULT '' COMMENT '取消预约原因',
  `remark` VARCHAR(255) NOT NULL DEFAULT '' COMMENT '宠主挂号主诉备忘',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除标记: 0未删除, 1已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_appoint_no` (`appoint_no`),
  KEY `idx_owner_status` (`owner_id`, `status`),
  KEY `idx_doctor_date` (`doctor_id`, `appoint_date`),
  KEY `idx_schedule_id` (`schedule_id`),
  KEY `idx_pet_id` (`pet_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='门诊预约挂号记录表';

-- ------------------------------------------------------------------------------
-- 3.3 门诊候诊排队号票表 (clinic_queue_ticket)
-- 业务规则3/4: 预约前30分钟可签到；3诊室并行叫号；过号顺延2位，呼叫2次未到转已过号/待重排
-- 状态: WAITING(排队中), CALLING(呼叫中), IN_PROGRESS(就诊中), COMPLETED(已完成), PASSED(已过号), VOID(已作废)
-- ------------------------------------------------------------------------------
DROP TABLE IF EXISTS `clinic_queue_ticket`;
CREATE TABLE `clinic_queue_ticket` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '排队票号主键ID',
  `appointment_id` BIGINT UNSIGNED NOT NULL COMMENT '关联预约单ID，关联clinic_appointment.id',
  `dept_id` BIGINT UNSIGNED NOT NULL COMMENT '分诊科室ID，关联clinic_dept.id',
  `ticket_number` VARCHAR(16) NOT NULL COMMENT '候诊排队票号(如: A001, B002, C003)',
  `status` VARCHAR(20) NOT NULL DEFAULT 'WAITING' COMMENT '号票状态: WAITING(排队候诊中), CALLING(呼叫中), IN_PROGRESS(就诊中), COMPLETED(已完成), PASSED(已过号), VOID(已作废)',
  `call_count` INT NOT NULL DEFAULT 0 COMMENT '已连续呼叫次数(达到2次未应答可标记过号顺延)',
  `called_time` DATETIME DEFAULT NULL COMMENT '最近一次叫号播报时间',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除标记: 0未删除, 1已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_appointment` (`appointment_id`),
  KEY `idx_dept_status_ticket` (`dept_id`, `status`, `ticket_number`),
  KEY `idx_called_time` (`called_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='门诊候诊排队与叫号票务表';

-- ------------------------------------------------------------------------------
-- 3.4 就诊流程生命周期主表 (clinic_visit)
-- 业务规则5/9: 一次诊次=一只宠物，贯穿从签到到病历、开方、缴费、复诊提醒的完整状态机
-- 状态机: APPOINTED(已预约), CHECKED_IN(已签到), WAITING(候诊中), IN_PROGRESS(就诊中), 
--         PENDING_PAY(待缴费), COMPLETED(已完成), CANCELLED(已取消), NO_SHOW(爽约), PASSED(已过号)
-- ------------------------------------------------------------------------------
DROP TABLE IF EXISTS `clinic_visit`;
CREATE TABLE `clinic_visit` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '就诊主键ID',
  `visit_no` VARCHAR(32) NOT NULL COMMENT '就诊全局业务流水号(格式: V+年月日+8位序号)',
  `appointment_id` BIGINT UNSIGNED NOT NULL COMMENT '关联预约单ID，关联clinic_appointment.id',
  `owner_id` BIGINT UNSIGNED NOT NULL COMMENT '宠主ID，关联pet_owner.id',
  `pet_id` BIGINT UNSIGNED NOT NULL COMMENT '就诊宠物ID，关联pet_info.id',
  `doctor_id` BIGINT UNSIGNED NOT NULL COMMENT '接诊医生ID，关联clinic_doctor.id',
  `dept_id` BIGINT UNSIGNED NOT NULL COMMENT '接诊科室ID，关联clinic_dept.id',
  `status` VARCHAR(20) NOT NULL DEFAULT 'APPOINTED' COMMENT '就诊全流程状态: APPOINTED, CHECKED_IN, WAITING, IN_PROGRESS, PENDING_PAY, COMPLETED, CANCELLED, NO_SHOW, PASSED',
  `start_time` DATETIME DEFAULT NULL COMMENT '兽医点击开始接诊时间',
  `end_time` DATETIME DEFAULT NULL COMMENT '接诊开单/诊治完毕时间',
  `follow_up_date` DATE DEFAULT NULL COMMENT '医生建议复诊日期(到期自动触发系统通知)',
  `follow_up_note` VARCHAR(255) NOT NULL DEFAULT '' COMMENT '建议复诊注意事项与医嘱备忘',
  `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除标记: 0未删除, 1已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_visit_no` (`visit_no`),
  KEY `idx_appointment_id` (`appointment_id`),
  KEY `idx_owner_status` (`owner_id`, `status`),
  KEY `idx_doctor_status` (`doctor_id`, `status`),
  KEY `idx_dept_status` (`dept_id`, `status`),
  KEY `idx_pet_id` (`pet_id`),
  KEY `idx_follow_up_date` (`follow_up_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='门诊接诊流程生命周期主表';


-- ==============================================================================
-- 4. 诊疗与处方核心模块 (Medical Record & Prescriptions)
-- ==============================================================================

-- ------------------------------------------------------------------------------
-- 4.1 门诊电子病历主表 (med_record)
-- 业务规则6: 主诉、诊断、就诊体重必填；提交后不可修改，物理锁定
-- 状态: DRAFT(草稿中), SUBMITTED(已提交归档)
-- ------------------------------------------------------------------------------
DROP TABLE IF EXISTS `med_record`;
CREATE TABLE `med_record` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '病历主键ID',
  `visit_id` BIGINT UNSIGNED NOT NULL COMMENT '就诊单ID，关联clinic_visit.id',
  `pet_id` BIGINT UNSIGNED NOT NULL COMMENT '就诊宠物ID，关联pet_info.id',
  `doctor_id` BIGINT UNSIGNED NOT NULL COMMENT '主治兽医ID，关联clinic_doctor.id',
  `chief_complaint` TEXT NOT NULL COMMENT '主诉(必填: 宠主描述的发病诱因、症状与病程)',
  `present_illness` TEXT DEFAULT NULL COMMENT '现病史(病情发展过程与既往用药处置)',
  `physical_exam` TEXT NOT NULL COMMENT '体格检查(必填: 包含体温T、心率HR、呼吸RR、被毛皮肤、淋巴结触诊等)',
  `diagnosis` VARCHAR(255) NOT NULL COMMENT '明确诊断结论(必填: 处方与处置必须关联此诊断)',
  `medical_advice` TEXT DEFAULT NULL COMMENT '兽医综合医嘱与喂养日常护理建议',
  `weight` DECIMAL(5, 2) NOT NULL COMMENT '就诊当日测定体重kg(必填: 用于精准核定药物剂量)',
  `status` VARCHAR(20) NOT NULL DEFAULT 'DRAFT' COMMENT '病历质控状态: DRAFT(草稿阶段可修改), SUBMITTED(已提交锁定只读)',
  `submitted_time` DATETIME DEFAULT NULL COMMENT '正式提交归档时间(锁定后不可更改)',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除标记: 0未删除, 1已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_visit_id` (`visit_id`),
  KEY `idx_pet_id` (`pet_id`),
  KEY `idx_doctor_id` (`doctor_id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='门诊电子病历主表';

-- ------------------------------------------------------------------------------
-- 4.2 病历追加与修正审计日志表 (med_record_log)
-- 业务规则6: 病历提交后物理锁定不可原位修改，后续任何变动只能通过追加记录追溯审计
-- 日志类型: CORRECTION(勘误修正), SUPPLEMENT(补充病情/回访反馈)
-- ------------------------------------------------------------------------------
DROP TABLE IF EXISTS `med_record_log`;
CREATE TABLE `med_record_log` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '病历审计日志ID',
  `record_id` BIGINT UNSIGNED NOT NULL COMMENT '归属病历ID，关联med_record.id',
  `doctor_id` BIGINT UNSIGNED NOT NULL COMMENT '操作兽医ID，关联clinic_doctor.id',
  `content` TEXT NOT NULL COMMENT '追加或勘误的医学说明正文',
  `log_type` VARCHAR(20) NOT NULL DEFAULT 'SUPPLEMENT' COMMENT '操作分类: CORRECTION(勘误更正), SUPPLEMENT(补充病程与化验)',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建/追加时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除标记: 0未删除, 1已删除',
  PRIMARY KEY (`id`),
  KEY `idx_record_id` (`record_id`),
  KEY `idx_doctor_id` (`doctor_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='病历追加修正审计日志表';

-- ------------------------------------------------------------------------------
-- 4.3 电子处方主表 (med_prescription)
-- 业务规则6/7: 处方关联诊断；先诊后付；药房凭已支付状态发药
-- 状态: ACTIVE(生效可用), VOIDED(已作废), DISPENSED(已发药)
-- ------------------------------------------------------------------------------
DROP TABLE IF EXISTS `med_prescription`;
CREATE TABLE `med_prescription` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '处方主键ID',
  `prescription_no` VARCHAR(32) NOT NULL COMMENT '处方流水号(格式: RX+年月日+8位序号)',
  `visit_id` BIGINT UNSIGNED NOT NULL COMMENT '关联就诊单ID，关联clinic_visit.id',
  `record_id` BIGINT UNSIGNED NOT NULL COMMENT '关联病历ID，关联med_record.id',
  `doctor_id` BIGINT UNSIGNED NOT NULL COMMENT '开方医生ID，关联clinic_doctor.id',
  `diagnosis` VARCHAR(255) NOT NULL COMMENT '处方诊断结论(强制关联病历诊断)',
  `total_amount` DECIMAL(10, 2) NOT NULL DEFAULT 0.00 COMMENT '处方药品总金额(元)',
  `status` VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' COMMENT '处方流转状态: ACTIVE(开具生效), VOIDED(已作废), DISPENSED(药房已核发)',
  `dispensed_time` DATETIME DEFAULT NULL COMMENT '药房核实发药时间',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除标记: 0未删除, 1已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_prescription_no` (`prescription_no`),
  KEY `idx_visit_id` (`visit_id`),
  KEY `idx_record_id` (`record_id`),
  KEY `idx_doctor_status` (`doctor_id`, `status`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='电子处方主表';

-- ------------------------------------------------------------------------------
-- 4.4 处方药品明细表 (med_presc_item)
-- 规范化给药途径、频次、给药天数、规格与计算小计
-- ------------------------------------------------------------------------------
DROP TABLE IF EXISTS `med_presc_item`;
CREATE TABLE `med_presc_item` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '处方明细ID',
  `prescription_id` BIGINT UNSIGNED NOT NULL COMMENT '关联处方主表ID，关联med_prescription.id',
  `drug_dict_id` BIGINT UNSIGNED NOT NULL COMMENT '药品字典编码ID，关联sys_dict.id',
  `drug_name` VARCHAR(128) NOT NULL COMMENT '药品商品通用名',
  `specification` VARCHAR(64) NOT NULL COMMENT '药品规格包装(如: 50mg*10片/盒, 10ml:50mg)',
  `usage_method` VARCHAR(32) NOT NULL COMMENT '给药途径: 口服, 皮下注射, 静脉滴注, 外用涂抹, 滴眼, 滴耳',
  `frequency` VARCHAR(32) NOT NULL COMMENT '用药频次: QD(每日1次), BID(每日2次), TID(每日3次), PRN(必要时)',
  `days` INT NOT NULL DEFAULT 1 COMMENT '用药疗程天数',
  `quantity` INT NOT NULL DEFAULT 1 COMMENT '开药总数量(包装单位数量)',
  `unit_price` DECIMAL(10, 2) NOT NULL DEFAULT 0.00 COMMENT '药品单价(元)',
  `subtotal` DECIMAL(10, 2) NOT NULL DEFAULT 0.00 COMMENT '药品小计总额(quantity * unit_price)',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除标记: 0未删除, 1已删除',
  PRIMARY KEY (`id`),
  KEY `idx_prescription_id` (`prescription_id`),
  KEY `idx_drug_dict_id` (`drug_dict_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='处方药品开立明细表';

-- ------------------------------------------------------------------------------
-- 4.5 检验检查申请与报告表 (med_exam_order)
-- 业务规则7: 检查先开立、缴费后执行；未执行可退费，已执行锁定不可退
-- 状态: ORDERED(已开立待缴费/待检), EXECUTING(检查执行中), COMPLETED(报告已出), CANCELLED(已取消)
-- ------------------------------------------------------------------------------
DROP TABLE IF EXISTS `med_exam_order`;
CREATE TABLE `med_exam_order` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '检查单主键ID',
  `exam_no` VARCHAR(32) NOT NULL COMMENT '检查单编号(格式: EX+年月日+8位序号)',
  `visit_id` BIGINT UNSIGNED NOT NULL COMMENT '关联就诊单ID，关联clinic_visit.id',
  `doctor_id` BIGINT UNSIGNED NOT NULL COMMENT '申请兽医师ID，关联clinic_doctor.id',
  `exam_type_dict_id` BIGINT UNSIGNED NOT NULL COMMENT '检查分类字典ID(关联sys_dict: 血常规/生化/DR/彩超等)',
  `exam_name` VARCHAR(128) NOT NULL COMMENT '检查项目名称',
  `status` VARCHAR(20) NOT NULL DEFAULT 'ORDERED' COMMENT '检查状态: ORDERED(已开立待执行), EXECUTING(检查执行中), COMPLETED(报告已出具), CANCELLED(已取消退检)',
  `result_summary` VARCHAR(255) NOT NULL DEFAULT '' COMMENT '检验检查诊断摘要结论',
  `result_detail` TEXT DEFAULT NULL COMMENT '化验指标结构化明细数值(可存JSON指标对)',
  `report_image` VARCHAR(255) NOT NULL DEFAULT '' COMMENT '检验报告扫描单或影像图片URL',
  `executed_time` DATETIME DEFAULT NULL COMMENT '实际采样检验执行时间',
  `reported_time` DATETIME DEFAULT NULL COMMENT '检验医师报告审核回填时间',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除标记: 0未删除, 1已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_exam_no` (`exam_no`),
  KEY `idx_visit_id` (`visit_id`),
  KEY `idx_doctor_id` (`doctor_id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='诊疗检验检查申请与检验报告表';


-- ==============================================================================
-- 5. 财务、健康与互动模块 (Finance, Health & Engagement)
-- ==============================================================================

-- ------------------------------------------------------------------------------
-- 5.1 门诊就诊收费结算单表 (fin_bill)
-- 业务规则7: 先诊后付；汇总门诊挂号、处方、检查与处置全部费用统一结算
-- 状态: UNPAID(待支付), PAID(已支付), PARTIAL_REFUND(部分退款), FULL_REFUND(全额退款), VOID(已作废)
-- ------------------------------------------------------------------------------
DROP TABLE IF EXISTS `fin_bill`;
CREATE TABLE `fin_bill` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '账单主键ID',
  `bill_no` VARCHAR(32) NOT NULL COMMENT '门诊收费账单号(格式: BL+年月日+8位序号)',
  `visit_id` BIGINT UNSIGNED NOT NULL COMMENT '关联就诊单ID，关联clinic_visit.id',
  `owner_id` BIGINT UNSIGNED NOT NULL COMMENT '付款宠主ID，关联pet_owner.id',
  `total_amount` DECIMAL(10, 2) NOT NULL DEFAULT 0.00 COMMENT '账单应付总金额(元)',
  `paid_amount` DECIMAL(10, 2) NOT NULL DEFAULT 0.00 COMMENT '实际支付金额(元)',
  `pay_method` VARCHAR(32) DEFAULT NULL COMMENT '支付途径: WECHAT(微信支付), ALIPAY(支付宝), CASH(现金), POS(银联刷卡)',
  `status` VARCHAR(20) NOT NULL DEFAULT 'UNPAID' COMMENT '结算状态: UNPAID(待结算), PAID(已支付), PARTIAL_REFUND(部分退款), FULL_REFUND(全额退款), VOID(已作废)',
  `paid_time` DATETIME DEFAULT NULL COMMENT '付款结算完成时间',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除标记: 0未删除, 1已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_bill_no` (`bill_no`),
  KEY `idx_visit_id` (`visit_id`),
  KEY `idx_owner_status` (`owner_id`, `status`),
  KEY `idx_status` (`status`),
  KEY `idx_paid_time` (`paid_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='门诊综合收费结算账单表';

-- ------------------------------------------------------------------------------
-- 5.2 门诊收费明细项目表 (fin_bill_item)
-- 业务规则7: 记录每一项药品、检验、治疗、诊金明细；未发药可退款，已执行不可退
-- ------------------------------------------------------------------------------
DROP TABLE IF EXISTS `fin_bill_item`;
CREATE TABLE `fin_bill_item` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '账单项目明细ID',
  `bill_id` BIGINT UNSIGNED NOT NULL COMMENT '归属账单ID，关联fin_bill.id',
  `item_type` VARCHAR(20) NOT NULL COMMENT '费用类别: DRUG(药品费), EXAM(化验检查), TREATMENT(手术处置/治疗费), CONSULTATION(挂号诊金)',
  `item_name` VARCHAR(128) NOT NULL COMMENT '收费收费项目明细名称',
  `quantity` INT NOT NULL DEFAULT 1 COMMENT '数量',
  `unit_price` DECIMAL(10, 2) NOT NULL DEFAULT 0.00 COMMENT '单价(元)',
  `subtotal` DECIMAL(10, 2) NOT NULL DEFAULT 0.00 COMMENT '明细小计金额(元)',
  `refundable` TINYINT NOT NULL DEFAULT 1 COMMENT '是否支持退费: 1可退款, 0不可退款(已发药/已出检验报告锁定不可退)',
  `refunded` TINYINT NOT NULL DEFAULT 0 COMMENT '是否已退费: 0未退款, 1已办理退款',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除标记: 0未删除, 1已删除',
  PRIMARY KEY (`id`),
  KEY `idx_bill_id` (`bill_id`),
  KEY `idx_item_type` (`item_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='门诊收费项目明细与退费标记表';

-- ------------------------------------------------------------------------------
-- 5.3 宠物疫苗与免疫接种健康档案表 (pet_vaccine_record)
-- 业务规则8: 程序模板化；依据上次接种推算下次到期日；提前7天预警通知
-- ------------------------------------------------------------------------------
DROP TABLE IF EXISTS `pet_vaccine_record`;
CREATE TABLE `pet_vaccine_record` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '接种记录主键ID',
  `pet_id` BIGINT UNSIGNED NOT NULL COMMENT '受种宠物ID，关联pet_info.id',
  `vaccine_dict_id` BIGINT UNSIGNED NOT NULL COMMENT '疫苗字典/模板ID，关联sys_dict.id',
  `vaccine_name` VARCHAR(128) NOT NULL COMMENT '疫苗规范品名(如: 妙三多猫三联、辉瑞狂犬疫苗、犬卫佳捌联等)',
  `batch_no` VARCHAR(64) NOT NULL COMMENT '疫苗药监批号(冷链与药品溯源质控)',
  `inoculation_date` DATE NOT NULL COMMENT '实际注射接种日期',
  `next_due_date` DATE NOT NULL COMMENT '推荐下次注射到期日(根据模板间隔自动推算)',
  `doctor_id` BIGINT UNSIGNED NOT NULL COMMENT '注射接种兽医ID，关联clinic_doctor.id',
  `visit_id` BIGINT UNSIGNED DEFAULT NULL COMMENT '关联就诊流水ID，关联clinic_visit.id(可选)',
  `remark` VARCHAR(255) NOT NULL DEFAULT '' COMMENT '注射部位、反应及健康观察备注',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除标记: 0未删除, 1已删除',
  PRIMARY KEY (`id`),
  KEY `idx_pet_id` (`pet_id`),
  KEY `idx_next_due_date` (`next_due_date`),
  KEY `idx_doctor_id` (`doctor_id`),
  KEY `idx_visit_id` (`visit_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='宠物疫苗免疫接种与健康档案表';

-- ------------------------------------------------------------------------------
-- 5.4 就诊满意度与服务评价表 (clinic_review)
-- 宠主就医评价闭环，支持匿名评价、1~5星打分与管理端质控审核
-- 状态: PENDING(待审核), APPROVED(审核展示), REJECTED(违规驳回), HIDDEN(已隐藏)
-- ------------------------------------------------------------------------------
DROP TABLE IF EXISTS `clinic_review`;
CREATE TABLE `clinic_review` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '评价主键ID',
  `visit_id` BIGINT UNSIGNED NOT NULL COMMENT '就诊单ID，关联clinic_visit.id',
  `owner_id` BIGINT UNSIGNED NOT NULL COMMENT '评价宠主ID，关联pet_owner.id',
  `doctor_id` BIGINT UNSIGNED NOT NULL COMMENT '被评价主诊兽医ID，关联clinic_doctor.id',
  `rating` TINYINT NOT NULL DEFAULT 5 COMMENT '综合就医满意度星级: 1~5星',
  `content` TEXT DEFAULT NULL COMMENT '就医服务评价反馈文本',
  `is_anonymous` TINYINT NOT NULL DEFAULT 0 COMMENT '是否匿名评价: 0实名昵称, 1匿名',
  `status` VARCHAR(20) NOT NULL DEFAULT 'APPROVED' COMMENT '质控审核状态: PENDING(待审), APPROVED(审核通过), REJECTED(驳回), HIDDEN(隐藏)',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除标记: 0未删除, 1已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_visit_id` (`visit_id`),
  KEY `idx_doctor_rating` (`doctor_id`, `rating`),
  KEY `idx_owner_id` (`owner_id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='就诊体验与医疗服务评价表';

-- ------------------------------------------------------------------------------
-- 5.5 系统站内消息与提醒通知表 (sys_notification)
-- 业务规则8/9: 疫苗到期7天预警通知、排队叫号通知、复诊提醒与系统公告
-- 类型: VACCINE_REMINDER(疫苗提醒), APPOINTMENT(预约状态), QUEUE_CALL(排队叫号), FOLLOW_UP(复诊提醒), SYSTEM(系统公告)
-- ------------------------------------------------------------------------------
DROP TABLE IF EXISTS `sys_notification`;
CREATE TABLE `sys_notification` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '通知消息主键ID',
  `user_id` BIGINT UNSIGNED NOT NULL COMMENT '接收通知的用户ID，关联sys_user.id',
  `title` VARCHAR(128) NOT NULL COMMENT '通知消息标题',
  `content` TEXT NOT NULL COMMENT '通知内容明细正文',
  `type` VARCHAR(32) NOT NULL COMMENT '通知分类: VACCINE_REMINDER, APPOINTMENT, QUEUE_CALL, FOLLOW_UP, SYSTEM',
  `is_read` TINYINT NOT NULL DEFAULT 0 COMMENT '是否已读: 0未读, 1已读',
  `related_id` BIGINT UNSIGNED DEFAULT NULL COMMENT '关联业务实体主键ID(如预约单ID、疫苗记录ID、就诊ID)',
  `related_type` VARCHAR(32) DEFAULT NULL COMMENT '关联业务实体类别(如 appointment, vaccine, visit)',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除标记: 0未删除, 1已删除',
  PRIMARY KEY (`id`),
  KEY `idx_user_read` (`user_id`, `is_read`),
  KEY `idx_type` (`type`),
  KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统站内消息与待办提醒表';


-- ==============================================================================
-- 6. 基础种子数据注入 (Seed Data)
-- ==============================================================================

-- ------------------------------------------------------------------------------
-- 6.1 基础字典数据 (sys_dict)
-- 涵盖物种、科室类型、检查项目、给药途径、用药频次、疫苗模板、15种常用药品
-- ------------------------------------------------------------------------------
INSERT INTO `sys_dict` (`id`, `dict_type`, `dict_code`, `dict_label`, `sort_order`, `status`, `remark`) VALUES
-- 宠物物种字典 (pet_species)
(1, 'pet_species', 'CAT', '猫咪', 1, 1, '猫科小动物'),
(2, 'pet_species', 'DOG', '犬类', 2, 1, '犬科小动物'),
(3, 'pet_species', 'OTHER', '异宠/其他', 3, 1, '兔/龙猫/仓鼠/鸟类等'),

-- 门诊科室分类字典 (dept_type)
(10, 'dept_type', 'INTERNAL', '全科内科', 1, 1, '呼吸/消化/泌尿/心血管/老年病门诊'),
(11, 'dept_type', 'SURGERY', '外科诊疗', 2, 1, '软组织外科/骨科/绝育手术/创伤缝合'),
(12, 'dept_type', 'VACCINE', '疫苗保健', 3, 1, '免疫接种/定期驱虫/健康常规体检'),

-- 给药途径字典 (drug_usage)
(20, 'drug_usage', 'ORAL', '口服', 1, 1, '经口喂服或混入食物中给药'),
(21, 'drug_usage', 'SUBCUTANEOUS', '皮下注射', 2, 1, '颈背部皮下轻捏推注'),
(22, 'drug_usage', 'INTRAVENOUS', '静脉滴注', 3, 1, '建立静脉留置针缓慢输液'),
(23, 'drug_usage', 'TOPICAL', '外用涂抹/喷雾', 4, 1, '体表患处清洗后喷涂'),
(24, 'drug_usage', 'EYE_DROP', '滴眼', 5, 1, '眼结膜囊点眼'),
(25, 'drug_usage', 'EAR_DROP', '滴耳', 6, 1, '滴入耳道并按摩耳根'),

-- 用药频次字典 (drug_frequency)
(30, 'drug_frequency', 'QD', '每日一次 (QD)', 1, 1, '每24小时给药一次'),
(31, 'drug_frequency', 'BID', '每日两次 (BID)', 2, 1, '每12小时给药一次'),
(32, 'drug_frequency', 'TID', '每日三次 (TID)', 3, 1, '每8小时给药一次'),
(33, 'drug_frequency', 'PRN', '必要时 (PRN)', 4, 1, '根据发作情况对症给药'),
(34, 'drug_frequency', 'MONTHLY', '每月一次', 5, 1, '常规体内外预防驱虫频次'),

-- 检查项目分类字典 (exam_type)
(40, 'exam_type', 'EXAM_BLOOD', '血常规五分类全血分析', 1, 1, '{"price": 60.00, "sample": "全血", "desc": "检查白细胞、红细胞、血小板与炎性反应"}'),
(41, 'exam_type', 'EXAM_BIOCHEM', '生化综合检查 (12项)', 2, 1, '{"price": 180.00, "sample": "血清", "desc": "肝肾功能、血糖、胰酶全面评估"}'),
(42, 'exam_type', 'EXAM_DR', '数字化DR影像透视 (正侧位)', 3, 1, '{"price": 120.00, "sample": "影像", "desc": "胸腔肺部、骨骼关节、胃肠异物透视"}'),
(43, 'exam_type', 'EXAM_US', '腹部彩色超声 (彩超)', 4, 1, '{"price": 150.00, "sample": "超声", "desc": "肝胆胰脾肾膀胱实质脏器与积液排查"}'),
(44, 'exam_type', 'EXAM_FPV', '猫泛白细胞减少症快检 (猫瘟胶体金)', 5, 1, '{"price": 80.00, "sample": "粪便/拭子", "desc": "猫瘟病毒高敏感特异性抗原检测"}'),
(45, 'exam_type', 'EXAM_CDV', '犬瘟/细小二合一抗原快检', 6, 1, '{"price": 90.00, "sample": "眼鼻分泌物/粪便", "desc": "幼犬核心高致死病毒快速筛查"}'),
(46, 'exam_type', 'EXAM_SKIN', '皮肤刮片显微镜检与伍德氏灯', 7, 1, '{"price": 40.00, "sample": "皮屑被毛", "desc": "真菌孢子菌丝、螨虫病原体鉴别"}'),
(47, 'exam_type', 'EXAM_URINE', '尿沉渣镜检与尿常规十项', 8, 1, '{"price": 50.00, "sample": "新鲜尿液", "desc": "泌尿道结石结晶、血尿与感染排查"}'),

-- 疫苗程序推算模板字典 (vaccine_template)
-- 业务规则8: 模板化推算，remark 存储建议注射间隔天数与目标宠物品种
(50, 'vaccine_template', 'VAC_CAT_CORE1', '妙三多猫三联第1针 (幼猫首免)', 1, 1, '{"interval_days": 21, "species": "CAT", "price": 120.00, "desc": "预防猫瘟、猫杯状病毒、猫疱疹病毒"}'),
(51, 'vaccine_template', 'VAC_CAT_CORE2', '妙三多猫三联第2针 (幼猫加强)', 2, 1, '{"interval_days": 21, "species": "CAT", "price": 120.00, "desc": "首免后21天注射强化机体抗体效价"}'),
(52, 'vaccine_template', 'VAC_CAT_CORE3', '妙三多猫三联第3针 (基础固化)', 3, 1, '{"interval_days": 365, "species": "CAT", "price": 120.00, "desc": "基础免疫第3针，完成后转入年度加强"}'),
(53, 'vaccine_template', 'VAC_CAT_RABIES', '宠必威锐必威犬猫狂犬疫苗', 4, 1, '{"interval_days": 365, "species": "ALL", "price": 80.00, "desc": "3月龄以上接种，法律强制要求年度加强"}'),
(54, 'vaccine_template', 'VAC_DOG_CORE1', '优免康犬卫佳伍联第1针 (幼犬首免)', 5, 1, '{"interval_days": 21, "species": "DOG", "price": 100.00, "desc": "预防犬瘟、细小、传染性肝炎等核心传染病"}'),
(55, 'vaccine_template', 'VAC_DOG_CORE2', '优免康犬卫佳捌联第2针 (幼犬加强)', 6, 1, '{"interval_days": 21, "species": "DOG", "price": 120.00, "desc": "首免后21天强化勾端螺旋体等广谱防护"}'),
(56, 'vaccine_template', 'VAC_DOG_CORE3', '优免康犬卫佳捌联第3针 (基础固化)', 7, 1, '{"interval_days": 365, "species": "DOG", "price": 120.00, "desc": "基础免疫完结针，转入年度加强"}'),
(57, 'vaccine_template', 'VAC_DEWORM_IN', '体内全谱驱虫程序', 8, 1, '{"interval_days": 90, "species": "ALL", "price": 45.00, "desc": "预防肠道蛔虫、钩虫、绦虫等，成年每3个月一次"}'),
(58, 'vaccine_template', 'VAC_DEWORM_OUT', '体外滴剂广谱驱虫程序', 9, 1, '{"interval_days": 30, "species": "ALL", "price": 60.00, "desc": "预防跳蚤、蜱虫、耳螨，每月1次常规滴剂"}'),

-- 15种常用门诊药品字典 (drug_catalog)
-- 包含抗生素、消炎镇痛、内外驱虫、胃肠消化、五官外用等
(101, 'drug_catalog', 'DRUG_01', '阿莫西林克拉维酸钾片 (速诺 Synulox)', 1, 1, '{"spec":"50mg*10片/盒", "unit":"盒", "price":65.00, "usage":"口服", "freq":"BID", "desc":"犬猫广谱抗生素，用于呼吸道、泌尿道及皮下感染"}'),
(102, 'drug_catalog', 'DRUG_02', '马波沙星片 (麻佛微 Marbocyl)', 2, 1, '{"spec":"20mg*10片/盒", "unit":"盒", "price":88.00, "usage":"口服", "freq":"QD", "desc":"第三代动物专用氟喹诺酮强效抗菌剂"}'),
(103, 'drug_catalog', 'DRUG_03', '甲硝唑片 (犬猫专用口服片)', 3, 1, '{"spec":"200mg*20片/瓶", "unit":"瓶", "price":25.00, "usage":"口服", "freq":"BID", "desc":"针对厌氧菌感染、滴虫及贾第鞭毛虫引发的顽固性腹泻"}'),
(104, 'drug_catalog', 'DRUG_04', '美洛昔康内服悬浮液 (犬用 麦高臣)', 4, 1, '{"spec":"10ml:15mg/瓶", "unit":"瓶", "price":95.00, "usage":"口服", "freq":"QD", "desc":"非甾体抗炎镇痛退热药，用于急慢性骨关节炎与术后止痛"}'),
(105, 'drug_catalog', 'DRUG_05', '托芬那酸片 (妥芬 Tolfedine)', 5, 1, '{"spec":"60mg*6片/盒", "unit":"盒", "price":72.00, "usage":"口服", "freq":"QD", "desc":"猫咪专用安全抗炎镇痛退热口服药"}'),
(106, 'drug_catalog', 'DRUG_06', '大宠爱爱沃克滴剂 (塞拉菌素 45mg)', 6, 1, '{"spec":"45mg:0.75ml*1支/盒", "unit":"盒", "price":78.00, "usage":"外用涂抹/喷雾", "freq":"MONTHLY", "desc":"猫用经典体内外同驱滴剂，防心丝虫/跳蚤/耳螨/蛔虫"}'),
(107, 'drug_catalog', 'DRUG_07', '海乐妙片 (米尔贝肟吡喹酮片 幼猫/成猫)', 7, 1, '{"spec":"16mg*2片/盒", "unit":"盒", "price":55.00, "usage":"口服", "freq":"MONTHLY", "desc":"猫咪专用高适口性牛肉味广谱体内驱虫药"}'),
(108, 'drug_catalog', 'DRUG_08', '超可信咀嚼片 (阿福拉纳二氢泼尼松 犬用)', 8, 1, '{"spec":"11.3mg*3块/盒", "unit":"盒", "price":168.00, "usage":"口服", "freq":"MONTHLY", "desc":"狗狗体外跳蚤蜱虫牛肉味嚼块，起效迅速"}'),
(109, 'drug_catalog', 'DRUG_09', '犬心保牛肉嚼块 (伊维菌素双羟萘酸噻嘧啶)', 9, 1, '{"spec":"6块/盒 (中型犬适用)", "unit":"盒", "price":145.00, "usage":"口服", "freq":"MONTHLY", "desc":"月月预防犬心丝虫及驱杀肠道蛔虫钩虫"}'),
(110, 'drug_catalog', 'DRUG_10', '蒙脱石散 (宠物医用止泻散剂)', 10, 1, '{"spec":"3g*10袋/盒", "unit":"盒", "price":32.00, "usage":"口服", "freq":"TID", "desc":"消化道粘膜保护剂，强力吸附肠道病毒毒素与致病菌"}'),
(111, 'drug_catalog', 'DRUG_11', '益生菌活性冻干复合粉 (肠胃宝)', 11, 1, '{"spec":"5g*10包/盒", "unit":"盒", "price":48.00, "usage":"口服", "freq":"BID", "desc":"改善犬猫菌群失调、便秘、食欲不振及抗生素后调理"}'),
(112, 'drug_catalog', 'DRUG_12', '硫酸新霉素滴眼液 (托百士通用型)', 12, 1, '{"spec":"8ml/支", "unit":"支", "price":38.00, "usage":"滴眼", "freq":"TID", "desc":"细菌性结膜炎、角膜炎、角膜溃疡清创杀菌"}'),
(113, 'drug_catalog', 'DRUG_13', '盐酸特比萘芬外用喷雾剂 (皮特芬)', 13, 1, '{"spec":"50ml/瓶", "unit":"瓶", "price":52.00, "usage":"外用涂抹/喷雾", "freq":"BID", "desc":"犬猫真菌性皮炎、钱癣、钱币状红斑特效喷剂"}'),
(114, 'drug_catalog', 'DRUG_14', '红霉素眼膏 (医用抗炎润滑型)', 14, 1, '{"spec":"2.5g/支", "unit":"支", "price":15.00, "usage":"滴眼", "freq":"BID", "desc":"眼部及浅表外伤局部长效抗菌软膏"}'),
(115, 'drug_catalog', 'DRUG_15', '复方制霉菌素洗耳液 (耳康/维克耳漂)', 15, 1, '{"spec":"100ml/瓶", "unit":"瓶", "price":68.00, "usage":"滴耳", "freq":"BID", "desc":"深层溶解清除耳道耳垢，治疗马拉色菌及细菌性外耳炎"}');

-- ------------------------------------------------------------------------------
-- 6.2 门诊科室种子数据 (clinic_dept)
-- 预置 3 独立诊室: 101内科、102外科、103疫苗保健室
-- ------------------------------------------------------------------------------
INSERT INTO `clinic_dept` (`id`, `dept_name`, `dept_type`, `room_number`, `description`, `status`) VALUES
(1, '小动物全科内科', 'INTERNAL', '101诊室', '专业诊治犬猫消化系统、呼吸道感染、心血管疾病、内分泌与老年慢性病', 1),
(2, '软组织与骨外科', 'SURGERY', '102诊室', '专业开展外伤创口缝合清创、犬猫微创绝育手术、复杂骨折内固定与浅表肿物切除', 1),
(3, '免疫体检保健科', 'VACCINE', '103诊室', '提供幼宠核心多联疫苗接种、法定狂犬疫苗接种、全生命周期健康体检评估与定期驱虫', 1);

-- ------------------------------------------------------------------------------
-- 6.3 系统账号种子数据 (sys_user)
-- 包含 4 类角色: 管理员、前台护士、3名科室兽医师、1名演示宠物主
-- 初始测试密码统一为: 123456
-- BCrypt哈希值: $2a$10$7JB720yubVSZvUI0rEqK/.VqGOZTH.ulu33dHOiBE8ByOhJIrdAu2
-- ------------------------------------------------------------------------------
INSERT INTO `sys_user` (`id`, `username`, `password`, `real_name`, `phone`, `avatar`, `role`, `status`, `last_login_time`) VALUES
(1, 'admin', '$2a$10$7JB720yubVSZvUI0rEqK/.VqGOZTH.ulu33dHOiBE8ByOhJIrdAu2', '张宏远 (院长)', '13800000001', 'https://api.dicebear.com/7.x/avataaars/svg?seed=admin', 'ADMIN', 1, '2026-11-17 08:30:00'),
(2, 'nurse01', '$2a$10$7JB720yubVSZvUI0rEqK/.VqGOZTH.ulu33dHOiBE8ByOhJIrdAu2', '李婷婷 (前台分诊)', '13800000002', 'https://api.dicebear.com/7.x/avataaars/svg?seed=nurse01', 'NURSE', 1, '2026-11-17 08:35:00'),
(3, 'doc_internal', '$2a$10$7JB720yubVSZvUI0rEqK/.VqGOZTH.ulu33dHOiBE8ByOhJIrdAu2', '赵建华 (内科医生)', '13800000003', 'https://api.dicebear.com/7.x/avataaars/svg?seed=doc_internal', 'DOCTOR', 1, '2026-11-17 08:40:00'),
(4, 'doc_surgery', '$2a$10$7JB720yubVSZvUI0rEqK/.VqGOZTH.ulu33dHOiBE8ByOhJIrdAu2', '钱学森 (外科医生)', '13800000004', 'https://api.dicebear.com/7.x/avataaars/svg?seed=doc_surgery', 'DOCTOR', 1, '2026-11-17 08:42:00'),
(5, 'doc_vaccine', '$2a$10$7JB720yubVSZvUI0rEqK/.VqGOZTH.ulu33dHOiBE8ByOhJIrdAu2', '孙思怡 (保健医生)', '13800000005', 'https://api.dicebear.com/7.x/avataaars/svg?seed=doc_vaccine', 'DOCTOR', 1, '2026-11-17 08:45:00'),
(6, 'owner01', '$2a$10$7JB720yubVSZvUI0rEqK/.VqGOZTH.ulu33dHOiBE8ByOhJIrdAu2', '周小敏 (宠主)', '13800000006', 'https://api.dicebear.com/7.x/avataaars/svg?seed=owner01', 'OWNER', 1, '2026-11-17 09:00:00');

-- ------------------------------------------------------------------------------
-- 6.4 门诊医生执业档案种子数据 (clinic_doctor)
-- 对应 3 个科室的 3 名坐诊医生，设置挂号资费与职称
-- ------------------------------------------------------------------------------
INSERT INTO `clinic_doctor` (`id`, `user_id`, `dept_id`, `title`, `specialty`, `consultation_fee`, `status`) VALUES
(1, 3, 1, '主治兽医师', '擅长猫慢性胃肠炎、胰腺炎、老年犬心肾综合征与复杂内分泌疾病调理', 50.00, 1),
(2, 4, 2, '主任兽医师', '擅长小动物软组织微创手术、四肢长骨骨折内固定手术与腹部疝气修补术', 80.00, 1),
(3, 5, 3, '执业兽医师', '擅长幼龄幼宠母源抗体检测、核心免疫程序规划、营养评估与寄生虫综合驱避', 30.00, 1);

-- ------------------------------------------------------------------------------
-- 6.5 宠主客户档案与宠物种子数据 (pet_owner, pet_info)
-- ------------------------------------------------------------------------------
INSERT INTO `pet_owner` (`id`, `user_id`, `gender`, `address`, `emergency_contact`, `emergency_phone`, `no_show_count`, `restrict_until`) VALUES
(1, 6, 2, '杭州市西湖区文三路古荡新村8幢2单元301', '周爸爸', '13900000006', 0, NULL);

INSERT INTO `pet_info` (`id`, `owner_id`, `name`, `species`, `breed`, `gender`, `birthday`, `is_neutered`, `weight`, `allergy_history`, `photo`, `remark`) VALUES
(1, 1, '咪咪 (Mimi)', 'CAT', '英国短毛猫 (蓝猫)', 1, '2024-05-12', 1, 4.65, '对青霉素类偶见皮疹', 'https://images.unsplash.com/photo-1514888286974-6c03e2ca1dba?w=200', '蓝灰色短毛，胆小亲人，喜食鸡肉冻干'),
(2, 1, '旺财 (WangCai)', 'DOG', '金毛寻回犬', 1, '2025-01-20', 0, 26.80, '无已知过敏史', 'https://images.unsplash.com/photo-1552053831-71594a27632d?w=200', '浅金色长毛，活泼好动，食欲极佳');

-- ------------------------------------------------------------------------------
-- 6.6 示例排班与号源种子数据 (clinic_schedule)
-- 为 3 位医生在当前及未来日期预置排班号源 (09:00, 09:30, 10:00, 14:00, 14:30, 15:00)
-- ------------------------------------------------------------------------------
INSERT INTO `clinic_schedule` (`id`, `doctor_id`, `work_date`, `time_slot`, `total_capacity`, `booked_count`, `status`, `version`) VALUES
-- 赵医生 (内科) - 今日排班
(1, 1, CURRENT_DATE(), '09:00', 2, 1, 1, 1),
(2, 1, CURRENT_DATE(), '09:30', 2, 0, 1, 0),
(3, 1, CURRENT_DATE(), '10:00', 2, 0, 1, 0),
(4, 1, CURRENT_DATE(), '14:00', 2, 0, 1, 0),
(5, 1, CURRENT_DATE(), '14:30', 2, 0, 1, 0),
-- 钱医生 (外科) - 今日排班
(6, 2, CURRENT_DATE(), '09:00', 2, 0, 1, 0),
(7, 2, CURRENT_DATE(), '09:30', 2, 0, 1, 0),
(8, 2, CURRENT_DATE(), '10:00', 2, 0, 1, 0),
(9, 2, CURRENT_DATE(), '14:00', 2, 0, 1, 0),
-- 孙医生 (疫苗保健) - 今日排班
(10, 3, CURRENT_DATE(), '09:00', 2, 0, 1, 0),
(11, 3, CURRENT_DATE(), '09:30', 2, 0, 1, 0),
(12, 3, CURRENT_DATE(), '10:00', 2, 0, 1, 0),
(13, 3, CURRENT_DATE(), '14:00', 2, 0, 1, 0),
-- 明日排班示例
(14, 1, DATE_ADD(CURRENT_DATE(), INTERVAL 1 DAY), '09:00', 2, 0, 1, 0),
(15, 1, DATE_ADD(CURRENT_DATE(), INTERVAL 1 DAY), '09:30', 2, 0, 1, 0),
(16, 2, DATE_ADD(CURRENT_DATE(), INTERVAL 1 DAY), '09:00', 2, 0, 1, 0),
(17, 3, DATE_ADD(CURRENT_DATE(), INTERVAL 1 DAY), '09:00', 2, 0, 1, 0);

-- ------------------------------------------------------------------------------
-- 6.7 示例门诊全流程闭环数据 (预约 -> 签到号票 -> 就诊流程 -> 电子病历 -> 处方 -> 账单)
-- 演示咪咪猫咪在内科的一次就诊记录
-- ------------------------------------------------------------------------------
INSERT INTO `clinic_appointment` (`id`, `appoint_no`, `owner_id`, `pet_id`, `doctor_id`, `schedule_id`, `appoint_date`, `time_slot`, `status`, `remark`) VALUES
(1, 'AP202611170001', 1, 1, 1, 1, CURRENT_DATE(), '09:00', 'CHECKED_IN', '猫咪近两日食欲不振，偶有干呕');

INSERT INTO `clinic_queue_ticket` (`id`, `appointment_id`, `dept_id`, `ticket_number`, `status`, `call_count`, `called_time`) VALUES
(1, 1, 1, 'A001', 'COMPLETED', 1, CURRENT_TIMESTAMP());

INSERT INTO `clinic_visit` (`id`, `visit_no`, `appointment_id`, `owner_id`, `pet_id`, `doctor_id`, `dept_id`, `status`, `start_time`, `end_time`, `follow_up_date`, `follow_up_note`, `version`) VALUES
(1, 'V202611170001', 1, 1, 1, 1, 1, 'COMPLETED', CURRENT_TIMESTAMP(), CURRENT_TIMESTAMP(), DATE_ADD(CURRENT_DATE(), INTERVAL 7 DAY), '7天后复查血常规及胃肠功能恢复情况', 1);

INSERT INTO `med_record` (`id`, `visit_id`, `pet_id`, `doctor_id`, `chief_complaint`, `present_illness`, `physical_exam`, `diagnosis`, `medical_advice`, `weight`, `status`, `submitted_time`) VALUES
(1, 1, 1, 1, '食欲减退2天，昨日至今呕吐黄色泡沫胃液2次，精神稍显沉郁。', '主诉未接触异物，近日未换粮，体温稍有波动。', 'T: 38.6℃, HR: 145bpm, RR: 28次/分。腹部触诊胃区轻度敏感，肠鸣音活跃，脱水程度约5%，可视粘膜粉红。', '急性轻度胃肠炎 (伴轻度脱水)', '建议清淡易消化流质饮食，少食多餐；遵医嘱按时服用保护胃粘膜与止吐消炎药物，若持续呕吐需及时急诊复查。', 4.65, 'SUBMITTED', CURRENT_TIMESTAMP());

INSERT INTO `med_record_log` (`id`, `record_id`, `doctor_id`, `content`, `log_type`) VALUES
(1, 1, 1, '宠主离院前再次电话确认：已交代服药需饭后半小时服用，避免空腹刺激胃黏膜。', 'SUPPLEMENT');

INSERT INTO `med_prescription` (`id`, `prescription_no`, `visit_id`, `record_id`, `doctor_id`, `diagnosis`, `total_amount`, `status`, `dispensed_time`) VALUES
(1, 'RX202611170001', 1, 1, 1, '急性轻度胃肠炎 (伴轻度脱水)', 97.00, 'DISPENSED', CURRENT_TIMESTAMP());

INSERT INTO `med_presc_item` (`id`, `prescription_id`, `drug_dict_id`, `drug_name`, `specification`, `usage_method`, `frequency`, `days`, `quantity`, `unit_price`, `subtotal`) VALUES
(1, 1, 101, '阿莫西林克拉维酸钾片 (速诺 Synulox)', '50mg*10片/盒', '口服', 'BID', 5, 1, 65.00, 65.00),
(2, 1, 110, '蒙脱石散 (宠物医用止泻散剂)', '3g*10袋/盒', '口服', 'TID', 3, 1, 32.00, 32.00);

INSERT INTO `med_exam_order` (`id`, `exam_no`, `visit_id`, `doctor_id`, `exam_type_dict_id`, `exam_name`, `status`, `result_summary`, `result_detail`, `report_image`, `executed_time`, `reported_time`) VALUES
(1, 'EX202611170001', 1, 1, 40, '血常规五分类全血分析', 'COMPLETED', '白细胞WBC轻度偏高(14.8x10^9/L)，提示轻度细菌性炎性反应，未见严重贫血或血小板异常。', '{"WBC": "14.8 10^9/L (参考: 5.5-12.5)", "RBC": "7.2 10^12/L (参考: 5.0-10.0)", "HGB": "128 g/L (参考: 80-150)", "PLT": "280 10^9/L (参考: 150-400)"}', 'https://images.unsplash.com/photo-1579154204601-01588f351e67?w=400', CURRENT_TIMESTAMP(), CURRENT_TIMESTAMP());

INSERT INTO `fin_bill` (`id`, `bill_no`, `visit_id`, `owner_id`, `total_amount`, `paid_amount`, `pay_method`, `status`, `paid_time`) VALUES
(1, 'BL202611170001', 1, 1, 207.00, 207.00, 'WECHAT', 'PAID', CURRENT_TIMESTAMP());

INSERT INTO `fin_bill_item` (`id`, `bill_id`, `item_type`, `item_name`, `quantity`, `unit_price`, `subtotal`, `refundable`, `refunded`) VALUES
(1, 1, 'CONSULTATION', '内科专家门诊诊查费', 1, 50.00, 50.00, 0, 0),
(2, 1, 'EXAM', '血常规五分类全血分析', 1, 60.00, 60.00, 0, 0),
(3, 1, 'DRUG', '阿莫西林克拉维酸钾片 (速诺 50mg*10片/盒)', 1, 65.00, 65.00, 0, 0),
(4, 1, 'DRUG', '蒙脱石散 (3g*10袋/盒)', 1, 32.00, 32.00, 0, 0);

INSERT INTO `pet_vaccine_record` (`id`, `pet_id`, `vaccine_dict_id`, `vaccine_name`, `batch_no`, `inoculation_date`, `next_due_date`, `doctor_id`, `visit_id`, `remark`) VALUES
(1, 1, 50, '妙三多猫三联第1针 (幼猫首免)', 'VAC2025112001', DATE_SUB(CURRENT_DATE(), INTERVAL 21 DAY), CURRENT_DATE(), 3, 1, '体温正常，精神活泼，左后肢皮下注射，无过敏红肿反应'),
(2, 2, 54, '优免康犬卫佳伍联第1针 (幼犬首免)', 'DOG2026021008', DATE_SUB(CURRENT_DATE(), INTERVAL 14 DAY), DATE_ADD(CURRENT_DATE(), INTERVAL 7 DAY), 3, NULL, '注射顺畅，饮食排便正常');

INSERT INTO `clinic_review` (`id`, `visit_id`, `owner_id`, `doctor_id`, `rating`, `content`, `is_anonymous`, `status`) VALUES
(1, 1, 1, 1, 5, '赵医生问诊非常仔细有耐心！对待猫咪特别轻柔，猫咪全程很配合，开药也很中肯，非常推荐！', 0, 'APPROVED');

INSERT INTO `sys_notification` (`id`, `user_id`, `title`, `content`, `type`, `is_read`, `related_id`, `related_type`) VALUES
(1, 6, '猫咪免疫接种到期提醒', '尊敬的周小敏女士：您的爱宠【咪咪】猫三联加强疫苗接种已到期，请及时登录系统预约门诊接种。', 'VACCINE_REMINDER', 0, 1, 'vaccine'),
(2, 6, '门诊就医复诊提醒', '您的爱宠【咪咪】内科就诊已完成，赵建华医生建议您于 7 天后进行复查，关注胃肠恢复情况。', 'FOLLOW_UP', 0, 1, 'visit');

SET FOREIGN_KEY_CHECKS = 1;

-- ==============================================================================
-- 脚本编写完成！
-- 20张表结构、统一公共审计字段、业务唯一索引与高频查询联合索引均已就绪。
-- 包含3个科室、3名兽医档案、基础字典配置、疫苗推算模板、15种常用药品与全流程闭环演示数据。
-- ==============================================================================
