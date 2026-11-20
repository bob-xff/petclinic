# 宠物门诊全流程平台（PetClinic）接口契约规范 (OpenAPI 3.0)

**文档版本**：V1.0.0  
**通信协议**：HTTP/1.1、HTTPS、WebSocket (WSS)  
**数据交互格式**：`application/json;charset=UTF-8`  
**统一前缀**：`/api/v1`  
**WebSocket 端点**：`/ws/queue`

---

## 1. 通用协议与数据标准

### 1.1 鉴权与认证
- 采用 **JWT (JSON Web Token)** 无状态令牌认证。
- 客户端在登录成功后获取 `token`，并在后续每一次 HTTP 请求的 Header 中携带：
  ```http
  Authorization: Bearer <your_jwt_token_here>
  ```
- **公开免鉴权端点**：
  - `/api/v1/auth/login`（系统用户登录）
  - `/api/v1/auth/register`（宠物主注册）
  - `/api/v1/queue/screen/active`（大屏公开轮询数据接口）
  - `/ws/queue/**`（大屏 WebSocket 广播通道）

### 1.2 统一响应报文结构 (`Result<T>`)
所有 HTTP RESTful 接口无论成功或失败，均返回统一结构的 JSON 对象：

```json
{
  "code": 200,
  "message": "success",
  "data": {},
  "timestamp": 1731888000000
}
```

| 字段名 | 类型 | 说明 |
|---|---|---|
| `code` | Integer | 响应业务状态码：`200` 表示处理成功，非 200 表示各类业务或系统异常 |
| `message` | String | 提示信息，面向客户端友好的说明文案 |
| `data` | Object / Array / Null | 响应实体数据载荷（查询单条为对象，分页/列表为集合或分页体） |
| `timestamp` | Long | 服务端响应时间戳（毫秒） |

### 1.3 核心状态码与业务错误码清单

| 状态码 (`code`) | 英文定义 | 中文含义与触发场景 |
|:---:|---|---|
| **200** | `SUCCESS` | 操作成功 |
| **400** | `BAD_REQUEST` | 请求参数校验不合法（缺少必填项、格式错误） |
| **401** | `UNAUTHORIZED` | 凭证无效或 Token 已过期，需重新登录 |
| **403** | `FORBIDDEN` | 当前角色无权操作目标资源（越权拦截） |
| **404** | `NOT_FOUND` | 目标业务实体对象不存在 |
| **500** | `INTERNAL_ERROR` | 服务器内部未捕获异常 |
| **1001** | `SLOT_CAPACITY_EXHAUSTED` | 目标时段号源已售罄（并发抢占失败） |
| **1002** | `APPOINTMENT_CONFLICT` | 同一宠物在同一日期已存在未完成的预约 |
| **1003** | `NO_SHOW_RESTRICTED` | 该账号因 30 天内爽约 2 次，正处于限约惩罚期内 |
| **1004** | `CANCEL_WINDOW_CLOSED` | 距就诊时间不足 2 小时，已关闭自助取消通道 |
| **1005** | `RECORD_ALREADY_SUBMITTED` | 病历已提交锁定，严禁修改，请通过追加日志更新 |
| **1006** | `BILL_ALREADY_PAID` | 收费单已处于支付完成状态，不可重复缴费 |
| **1007** | `ITEM_NON_REFUNDABLE` | 化验检验项目已进入执行或已出报告，不可退费 |
| **1008** | `PRESCRIPTION_UNPAID` | 处方尚未完成结算，药房禁止发药 |

### 1.4 分页参数与分页模型 (`PageResult<T>`)
- **分页请求 Query 参数**：
  - `pageNum`：当前页码（从 1 开始，默认 1）
  - `pageSize`：每页数据条数（默认 10，最大 100）
- **分页响应 `data` 结构**：
  ```json
  {
    "records": [],
    "total": 48,
    "pageNum": 1,
    "pageSize": 10,
    "pages": 5
  }
  ```

---

## 2. 接口端点清单（共 17 个模块约 70 个端点）

### 2.1 认证与鉴权模块 (`AuthController`)
| 请求方法 | 接口路径 | 权限 | 功能描述 |
|---|---|:---:|---|
| `POST` | `/api/v1/auth/login` | 公开 | 用户密码登录（返回 JWT Token、角色及基本信息） |
| `POST` | `/api/v1/auth/register` | 公开 | 宠物主快速注册 |
| `GET` | `/api/v1/auth/info` | 登录态 | 获取当前登录用户完整资料与权限列表 |
| `POST` | `/api/v1/auth/logout` | 登录态 | 用户退出登录（吊销 Token 状态） |

### 2.2 客户与档案模块 (`OwnerController`)
| 请求方法 | 接口路径 | 权限 | 功能描述 |
|---|---|:---:|---|
| `GET` | `/api/v1/owners/page` | NURSE/ADMIN | 分页查询全院宠物主档案（支持按姓名/手机搜索） |
| `GET` | `/api/v1/owners/{id}` | 登录态 | 获取指定宠物主详情档案 |
| `GET` | `/api/v1/owners/me` | OWNER | 宠物主获取本人专属档案 |
| `PUT` | `/api/v1/owners/{id}` | 登录态 | 更新宠物主基础资料（地址、紧急联络人） |

### 2.3 宠物档案管理模块 (`PetController`)
| 请求方法 | 接口路径 | 权限 | 功能描述 |
|---|---|:---:|---|
| `POST` | `/api/v1/pets` | 登录态 | 新建宠物档案（物种/品种/生日/体重/过敏史） |
| `PUT` | `/api/v1/pets/{id}` | 登录态 | 修改宠物基本信息 |
| `GET` | `/api/v1/pets/{id}` | 登录态 | 查询宠物详细档案及综合统计 |
| `DELETE` | `/api/v1/pets/{id}` | OWNER/ADMIN | 软删除宠物档案 |
| `GET` | `/api/v1/pets/owner/{ownerId}` | 登录态 | 查询指定主人名下的所有宠物列表 |
| `GET` | `/api/v1/pets/my` | OWNER | 宠物主快速获取本人的宠物卡片列表 |
| `GET` | `/api/v1/pets/{id}/weight-history`| 登录态 | 获取宠物历史体重变化曲线数据（时间-体重列表） |

### 2.4 科室与诊室模块 (`DeptController`)
| 请求方法 | 接口路径 | 权限 | 功能描述 |
|---|---|:---:|---|
| `GET` | `/api/v1/depts` | 公开 | 获取全院启用科室及物理诊室列表 |
| `POST` | `/api/v1/depts` | ADMIN | 新增科室/诊室 |
| `PUT` | `/api/v1/depts/{id}` | ADMIN | 修改科室信息或诊室绑定 |
| `DELETE` | `/api/v1/depts/{id}` | ADMIN | 停用/删除科室 |

### 2.5 兽医师档案模块 (`DoctorController`)
| 请求方法 | 接口路径 | 权限 | 功能描述 |
|---|---|:---:|---|
| `GET` | `/api/v1/doctors` | 公开 | 查询出诊医生列表（支持按科室过滤） |
| `GET` | `/api/v1/doctors/{id}` | 公开 | 获取医生详细履历、专长与诊金标准 |
| `POST` | `/api/v1/doctors` | ADMIN | 新建兽医档案并关联账号 |
| `PUT` | `/api/v1/doctors/{id}` | ADMIN | 更新医生职称、专长或接诊状态 |

### 2.6 排班与号源模块 (`ScheduleController`)
| 请求方法 | 接口路径 | 权限 | 功能描述 |
|---|---|:---:|---|
| `GET` | `/api/v1/schedules/week` | 公开 | 查询医生周排班矩阵视图 |
| `GET` | `/api/v1/schedules/available-slots`| 公开 | 查询指定医生在特定日期的所有 30 分钟号源余量 |
| `POST` | `/api/v1/schedules/batch` | ADMIN | 批量录入或生成医生出诊排班与号源切片 |
| `PUT` | `/api/v1/schedules/{id}/capacity` | ADMIN | 调整特定时段的最大接诊容量 |

### 2.7 门诊预约挂号模块 (`AppointmentController`)
| 请求方法 | 接口路径 | 权限 | 功能描述 |
|---|---|:---:|---|
| `POST` | `/api/v1/appointments` | OWNER/NURSE | 分时预约挂号（防超卖核心接口） |
| `POST` | `/api/v1/appointments/walk-in` | NURSE | 前台现场加号并同步签到 |
| `PUT` | `/api/v1/appointments/{id}/cancel` | OWNER/NURSE | 取消预约（校验 2 小时窗口并释放号源） |
| `PUT` | `/api/v1/appointments/{id}/checkin`| NURSE | 到店核销签到（生成排队票并入队列） |
| `GET` | `/api/v1/appointments/my` | OWNER | 宠物主查询个人预约挂号列表 |
| `GET` | `/api/v1/appointments/page` | NURSE/ADMIN | 前台多维度检索全院预约单 |
| `GET` | `/api/v1/appointments/{id}` | 登录态 | 查询单笔预约明细及条形码/就诊码 |

### 2.8 签到叫号与大屏调度 (`QueueController`)
| 请求方法 | 接口路径 | 权限 | 功能描述 |
|---|---|:---:|---|
| `GET` | `/api/v1/queue/dept/{deptId}` | NURSE/DOCTOR | 查看指定诊室当前排队队列（呼叫中/等待中/已过号） |
| `POST` | `/api/v1/queue/call-next` | DOCTOR | 医生呼叫下一位患者（触发 WebSocket 全局广播） |
| `PUT` | `/api/v1/queue/{ticketId}/pass` | DOCTOR | 呼叫未到顺延过号（后移 2 位或标记待重排） |
| `PUT` | `/api/v1/queue/{ticketId}/requeue`| NURSE | 前台为已过号患者重新激活并入队 |
| `GET` | `/api/v1/queue/screen/active` | 公开 | 公共候诊大屏轮询接口（3 诊室当前叫号与等候列表） |
| `GET` | `/api/v1/queue/my-progress/{appointmentId}` | OWNER | 宠主 H5 实时查询本人排队等待顺位 |

### 2.9 就诊流水控制模块 (`VisitController`)
| 请求方法 | 接口路径 | 权限 | 功能描述 |
|---|---|:---:|---|
| `GET` | `/api/v1/visits/{id}` | 登录态 | 获取门诊就诊单全貌（含病历、处方、费用进度） |
| `PUT` | `/api/v1/visits/{id}/start` | DOCTOR | 医生开始门诊接诊 |
| `PUT` | `/api/v1/visits/{id}/complete` | DOCTOR | 医生完成诊疗接诊，流转至待缴费 |
| `GET` | `/api/v1/visits/pet/{petId}/timeline` | 登录态 | 查询指定宠物全生命周期就诊时间线历史 |

### 2.10 电子病历与质控模块 (`MedRecordController`)
| 请求方法 | 接口路径 | 权限 | 功能描述 |
|---|---|:---:|---|
| `POST` | `/api/v1/records` | DOCTOR | 保存病历草稿（主诉/现病史/体格检查/诊断/体重） |
| `PUT` | `/api/v1/records/{id}/submit` | DOCTOR | 正式提交病历（锁定物理记录为只读） |
| `POST` | `/api/v1/records/{id}/append-log`| DOCTOR | 对已锁定病历追加订正/补充记录日志 |
| `GET` | `/api/v1/records/visit/{visitId}` | 登录态 | 根据就诊单 ID 获取病历详情及追加历史 |

### 2.11 电子处方模块 (`PrescriptionController`)
| 请求方法 | 接口路径 | 权限 | 功能描述 |
|---|---|:---:|---|
| `POST` | `/api/v1/prescriptions` | DOCTOR | 开立电子处方（录入药品明细并校验诊断） |
| `PUT` | `/api/v1/prescriptions/{id}/void`| DOCTOR | 作废未缴费的处方单 |
| `PUT` | `/api/v1/prescriptions/{id}/dispense`| NURSE | 药房核发药品（校验必须已支付） |
| `GET` | `/api/v1/prescriptions/visit/{visitId}`| 登录态 | 查看门诊关联的处方明细清单 |

### 2.12 检验化验与报告模块 (`ExamOrderController`)
| 请求方法 | 接口路径 | 权限 | 功能描述 |
|---|---|:---:|---|
| `POST` | `/api/v1/exams` | DOCTOR | 开具化验检查单（血常规/生化/DR等） |
| `PUT` | `/api/v1/exams/{id}/execute` | NURSE/DOCTOR | 标记检验项目进入执行采样 |
| `POST` | `/api/v1/exams/{id}/report` | NURSE/DOCTOR | 回填化验指标数据与上传报告图片 |
| `GET` | `/api/v1/exams/visit/{visitId}` | 登录态 | 获取就诊单关联的所有检查报告 |

### 2.13 门诊费用与退费模块 (`BillController`)
| 请求方法 | 接口路径 | 权限 | 功能描述 |
|---|---|:---:|---|
| `GET` | `/api/v1/bills/visit/{visitId}` | 登录态 | 查看就诊单生成的待缴/已缴收费账单及明细 |
| `PUT` | `/api/v1/bills/{id}/pay` | 登录态 | 模拟缴费结算（更新单据为 PAID 并解锁发药） |
| `POST` | `/api/v1/bills/{id}/refund` | NURSE/ADMIN | 办理处方退药退费（严格校验未执行项目） |
| `GET` | `/api/v1/bills/my` | OWNER | 宠物主查询本人历史门诊缴费账单列表 |

### 2.14 疫苗健康本模块 (`VaccineRecordController`)
| 请求方法 | 接口路径 | 权限 | 功能描述 |
|---|---|:---:|---|
| `POST` | `/api/v1/vaccines` | DOCTOR/NURSE | 登记宠物本次接种/驱虫（自动算法推算下次到期日） |
| `GET` | `/api/v1/vaccines/pet/{petId}` | 登录态 | 查看宠物的完整疫苗驱虫本（含历次批号与接种日） |
| `GET` | `/api/v1/vaccines/expiring` | ADMIN | 查询全院 7 天内即将到期的免疫清单 |

### 2.15 评价与质控模块 (`ReviewController`)
| 请求方法 | 接口路径 | 权限 | 功能描述 |
|---|---|:---:|---|
| `POST` | `/api/v1/reviews` | OWNER | 对已完成就诊提交星级与文字评价 |
| `GET` | `/api/v1/reviews/page` | 公开 | 分页查阅已通过审核的门诊好评列表 |
| `PUT` | `/api/v1/reviews/{id}/status` | ADMIN | 审核评价内容（通过/驳回/违规屏蔽） |

### 2.16 站内消息模块 (`NotificationController`)
| 请求方法 | 接口路径 | 权限 | 功能描述 |
|---|---|:---:|---|
| `GET` | `/api/v1/notifications/my` | 登录态 | 获取当前登录用户的消息通知列表 |
| `PUT` | `/api/v1/notifications/{id}/read`| 登录态 | 标记单条通知为已读 |
| `PUT` | `/api/v1/notifications/read-all` | 登录态 | 一键全部已读 |

### 2.17 字典与枚举模块 (`DictController`)
| 请求方法 | 接口路径 | 权限 | 功能描述 |
|---|---|:---:|---|
| `GET` | `/api/v1/dicts/type/{dictType}` | 公开 | 根据字典类型获取数据选项（科室/药品/检查/单位） |
| `GET` | `/api/v1/dicts/drugs` | 公开 | 获取在售药品字典目录与参考单价 |

---

## 3. WebSocket 实时通讯与广播契约

### 3.1 连接与握手
- **WS 端点地址**：`ws://<host>:<port>/ws/queue`
- **传输协议**：STOMP (Simple Text Oriented Messaging Protocol)
- **心跳机制**：客户端与服务端每 15 秒互发一次心跳报文。若连续 3 次心跳超时则触发前端自动重连机制。

### 3.2 订阅频道 (Subscribe Topics)
1. **全院大屏统一广播频道**：
   - 目标路径：`/topic/screen/broadcast`
   - 订阅者：大厅候诊大屏页面 (`/screen`)
   - 广播载荷格式：
     ```json
     {
       "eventType": "CALL_NEXT",
       "deptId": 1,
       "deptName": "1号内科诊室",
       "roomNumber": "101",
       "doctorName": "张医生",
       "ticketNumber": "A003",
       "petName": "豆**",
       "waitingCount": 4,
       "timestamp": 1731888120000
     }
     ```
2. **专属个人排队状态变更频道**：
   - 目标路径：`/user/queue/ticket-update`
   - 订阅者：对应正在候诊排队的宠物主 H5 端页面
   - 作用：当宠主前面仅剩 1 位等待，或医生发起叫号时，收到桌面/微信端震动提示与弹窗引导进诊室。
