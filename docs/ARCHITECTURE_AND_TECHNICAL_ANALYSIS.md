# 🐾 小萌宠门诊 (MediPaw Clinic) · 项目整体架构与技术分析文档

> **版本**：v1.1  
> **代码仓库**：[https://github.com/bob-xff/petclinic.git](https://github.com/bob-xff/petclinic.git)  
> **分支规范**：`main`（合并准入发布基线） / `dev`（日常研发与 CI 集成主干）  
> **功能说明**：系统为门诊全流程数字化原型，其中在线缴费环节采用诊所窗口/沙箱模拟结算（`MOCK` 状态流转），未接入外部微信/支付宝实名商户网关。

---

## 目录
1. [系统总体概述与业务定位](#1-系统总体概述与业务定位)
2. [多端协同全景架构拓扑](#2-多端协同全景架构拓扑)
3. [核心业务领域模型与闭环铁律](#3-核心业务领域模型与闭环铁律)
4. [后端核心架构与安全工程设计](#4-后端核心架构与安全工程设计)
5. [前端多端设计体系与工程架构](#5-前端多端设计体系与工程架构)
6. [接口传输与数据安全纵深防御](#6-接口传输与数据安全纵深防御)
7. [自动化测试体系、CI 流水线与质量门禁](#7-自动化测试体系ci-流水线与质量门禁)
8. [服务部署拓扑与容器化运维](#8-服务部署拓扑与容器化运维)

---

## 1. 系统总体概述与业务定位

### 1.1 品牌定位：小萌宠门诊 (MediPaw Clinic)
「小萌宠门诊 · MediPaw Clinic」是一套面向现代宠物医疗全流程的**多端协同全链路数字化门诊系统**。
- **设计哲学**：*Clinical Precision × Biological Warmth*（医疗严谨性与生物亲和力的统一）。
- **核心角色分工**：
  1. **前台护士/导医**：分诊核销、现场挂号、排队调度、收费结算与未发药/未检退费。
  2. **门诊兽医师**：3诊室并行叫号接诊、结构化 SOAP 病历录入、体表病灶标记、处方/化验开立。
  3. **院长/系统管理**：全院运营驾驶舱（就诊量、科室占比、营收统计）、排班排号批处理、字典与药品库配置。
  4. **宠物主（H5移动端）**：预约挂号（7天时段网格）、动态航空登机牌候诊提醒、爱宠多宠数字健康护照本、电子病历与免疫驱虫记录。
  5. **公共候诊大屏（大屏看板）**：响应式宽屏自适应、3诊室并行叫号看板、脱敏姓名与语音播报提示。

```mermaid
graph TD
    subgraph 客户端表现层
        H5["📱 宠主移动端 (Uni-App H5)<br/>:5173"]
        Admin["💻 PC 医护综合工作台 (Vue 3)<br/>:3000"]
        Screen["📺 候诊大屏 (公共免登录)<br/>:3000/screen"]
    end

    subgraph 网关与接口调度层
        ViteProxy["Vite Reverse Proxy & CORS Guard"]
        WSChannel["WebSocket 实时通道 (/ws/queue)"]
        RESTChannel["RESTful API 枢纽 (/api/v1)"]
    end

    subgraph 核心业务逻辑层 (Spring Boot 3)
        AuthService["安全与认证 (JWT + Spring Security 6)"]
        AppointService["预约挂号与时段号源引擎"]
        QueueService["3诊室并行调度与过号状态机"]
        VisitService["就诊闭环流转引擎"]
        RecordService["SOAP电子病历与防篡改审计"]
        BillService["先诊后付账单结算引擎"]
    end

    subgraph 数据持久与存储底座
        DB[("MyBatis-Plus + MySQL 8.0 / H2")]
    end

    H5 --> ViteProxy
    Admin --> ViteProxy
    Screen --> ViteProxy
    ViteProxy --> RESTChannel
    ViteProxy --> WSChannel
    RESTChannel --> AuthService
    RESTChannel --> AppointService
    RESTChannel --> QueueService
    RESTChannel --> VisitService
    RESTChannel --> RecordService
    RESTChannel --> BillService
    WSChannel --> QueueService
    AuthService --> DB
    AppointService --> DB
    QueueService --> DB
    VisitService --> DB
    RecordService --> DB
    BillService --> DB
```

---

## 2. 多端协同全景架构拓扑

整个平台采用前后端分离（B/S）与多端微前端分工模式：

| 端类型 | 承载端/技术栈 | 核心职责 | 访问入口 |
| :--- | :--- | :--- | :--- |
| **PC 医护工作台** | Vue 3 + Vite + Element Plus + Pinia | 护士分诊、医生接诊 SOAP、收费结账、院长驾驶舱 | `http://localhost:3000` |
| **候诊呼叫大屏** | Vue 3 独立路由 (免登录全屏视图) | 3诊室并行叫号排队看板、脱敏展示、语音播报 | `http://localhost:3000/screen` |
| **移动端 H5 宠主端** | Uni-App (Vue 3 setup) + SCSS + Pinia | 航空登机牌、多宠滑动护照、预约挂号、就医指南 | `http://localhost:5173` |
| **后端核心服务端** | Spring Boot 3.2 + Spring Security 6 | 业务状态机、JWT 鉴权、排号调度、数据持久化 | `http://localhost:8080/api/v1` |

---

## 3. 核心业务领域模型与闭环铁律

本系统并非简单的 CRUD 管理后台，而是深度植入现代小动物临床医疗的 10 项严密业务规则：

1. **时段号源分配铁律（规则1）**：
   - 门诊开放未来 7 天预约，号源按 **30 分钟为一个时段单元（Time Slot）** 离散化切分。
   - 每个时段严格配置 **2 个预约名额**，预约即锁定名额，杜绝超卖。
2. **防爽约与梯度惩戒机制（规则2）**：
   - 就诊前 **2 小时以上** 允许宠物主自主免费无责取消；
   - 2 小时以内取消或未到店视作爽约；
   - **累计爽约 2 次自动触发风控惩戒**，锁定线上预约功能 7 天，必须前台人工核实后解封。
3. **阶梯签到取号机制（规则3）**：
   - 预约时段前 **30 分钟** 开放核销与签到取号；
   - 迟到 **15 分钟以内** 允许签到，但排号自动降级顺延插入当前队列末尾；
   - 迟到超过 **15 分钟** 系统自动作废预约单并记一次爽约。
4. **3诊室并行叫号与过号调度（规则4）**：
   - 1号全科内科诊室、2号外科与软组织诊室、3号疫苗保健诊室 **独立并行叫号**；
   - 叫号未到（过号）：系统 **自动顺延 2 位** 插队二次等待；
   - 再次叫号仍未应答：状态转入 `PENDING_REQUEUE`（待重排），需宠主联系护士台人工激活重排。
5. **一人一号一宠原则（规则5）**：
   - 同一位宠主若携带两只爱宠同时就诊，必须分别挂取两个独立号源，生成两条独立的 `ClinicVisit` 就诊记录，禁止并案。
6. **先诊后付闭环原则（规则7）**：
   - 门诊接诊全部实行「先挂号 $\rightarrow$ 医生看诊 $\rightarrow$ 检查与开药 $\rightarrow$ 一次性结算支付」。
   - **退费保护机制**：未发药、未采样的项目允许护士台直接办理退款；一旦药房确认调配出库或检验科执行采样，系统即锁定不可退款。
7. **病历法律证据级锁定（规则6）**：
   - 医生接诊录入 SOAP（主诉、客观体检、评估诊断、治疗方案）。
   - 主诉、最终诊断、宠物实时体重为必填项。
   - 病历正式提交归档后即刻**冻结不可篡改**；如有病情修正，必须走 Addendum 追加补记日志，记录修改人、时间与修改原因。

---

## 4. 后端核心架构与安全工程设计

### 4.1 目录分层规范
```
petclinic-server/src/main/java/com/petclinic/
├── common/             # 通用结果封装 Result<T>、PageResult<T>、统一错误码 ErrorCode
├── config/             # MyBatis-Plus 分页插件、Jackson 序列化、WebMvc 配置
├── controller/         # RESTful 控制器（全量正则限定，防路径劫持）
├── dto/                # 业务请求入参对象（JSR-303 验证注解）
├── entity/             # 数据库实体类（统一驼峰、逻辑删除、审计时间）
├── mapper/             # MyBatis-Plus 数据访问层
├── security/           # Spring Security 6 + JWT 认证与 RBAC 拦截链
├── service/            # 领域业务服务接口与实现（声明式事务管理）
└── websocket/          # 大屏与工作台实时叫号消息广播管道
```

### 4.2 路由防截胡与 RESTful 兼容性加固
在 Spring MVC 控制器映射中，若存在模糊详情匹配 `@GetMapping("/{id}")`，客户端请求特定子路径如 `/list`、`/page`、`/available-slots` 时，Spring MVC 的贪婪匹配常将子路径字符串传给 `Long id` 参数，引发 `MethodArgumentTypeMismatchException: For input string: "list"` 500 异常。

**加固方案**：
1. **类型限定正则化**：在所有实体详情端点均强制挂载数字限定 `@GetMapping("/{id:\\d+}")`、`@PutMapping("/{id:\\d+}")`、`@DeleteMapping("/{id:\\d+}")`。
2. **显式别名端点映射**：列表/分页查询端点统一支持数组别名，如 `@GetMapping({"", "/page", "/list"})`，杜绝因前后端路径传参微小差异导致的 404/500。

### 4.3 事务完整性设计
在所有多表联合写操作上显式配置 `@Transactional(rollbackFor = Exception.class)`：
- `AppointmentServiceImpl.createAppointment`：占用排班号源 + 写入预约流水。
- `AppointmentServiceImpl.checkIn`：变更预约单状态 + 生成候诊排队票 + 推送 WebSocket。
- `VisitServiceImpl.startConsulting`：更新排队票为 `IN_CONSULT` + 初始化接诊单 `ClinicVisit`。
- `BillServiceImpl.payBill`：变更账单 `PAID` + 状态机闭环 `ClinicVisit.finished`。

---

## 5. 前端多端设计体系与工程架构（MediPaw Aura 流体系统）

### 5.1 PC 端工作台（Vue 3 + Element Plus + Responsive Shell）
- **悬浮岛屿式流体布局框架**：采用 `min-height: 100dvh; overflow-x: clip;` 替代旧版固定 `100vh` 锁屏结构，配合 `responsive.scss` 的 `clamp()` 流体令牌实现跨设备平滑适配：
  - `>= 1240px`：深海青瓷悬浮圆角侧栏 + 毛玻璃粘性顶栏（含 `Ctrl+K` 检索与切换账号重新认证）；
  - `960px ~ 1239px`（笔记本/高 DPI 缩放）：侧栏自动收折为图标轨，ECharts 看板通过 `ResizeObserver` 自适应重绘；
  - `< 960px`（平板/窄屏）：侧栏自动退场，转为滑出抽屉菜单，所有业务分栏平滑折行。
- **组件模块化拆分与按需拆包**：将原千行级页面按领域拆分为 `components/checkin/{CheckInVerifyBar, CheckInRoomColumn}` 与 `components/consultation/{ConsultationVitalsBar, ConsultationQueueSidebar, ConsultationSoapForm, ConsultationOrderPanel}`；`src/utils/echarts.js` 采用 `echarts/core` 树摇按需引入；`vite.config.js` 禁用伪造 HTTP 200 的代理报错兜底，增加 `/uploads` 开发代理并按 `vendor-vue` / `vendor-element` / `vendor-echarts` 分离打包体积。
- **环境配置、安全交互与演示隔离**：登录页移除预填明文密码与离线 `mockUser` 兜底，演示快捷填充按钮严格限制在 `import.meta.env.DEV && VITE_DEMO_SHORTCUTS === 'true'`（`.env.production` 关闭）；PC 顶部栏与 H5「我的」页面接入真实「修改登录密码」与「全端下线」入口并移除硬编码占位统计。
- **动态 RBAC 路由鉴权**：在 `router/index.js` 全局导航守卫中校验 `meta.roles`，未授权跨端访问立即阻断并重定向。

### 5.2 候诊大屏（流体多屏自适应双通道）
- **免登录公开通路与流体缩放**：使用 `clamp()` 流体字号与响应式网格适配 720P~4K TV 及缩放窗口，底部跑马灯配置独立裁切视口防止标签重叠。
- **WebSocket + 3秒轮询双通道保活机制**：优先监听 `/ws/queue` 实时推送；断网时静默降级为 3 秒 HTTP 轮询。
- **隐私保护严格脱敏**：大屏视图对所有宠物名调用 `maskPetName()`，严格屏蔽宠主全名与手机号。

### 5.3 移动端 H5 宠主端（Uni-App 跨屏适配架构）
- **跨屏尺寸锁止与桌面居中壳**：在 `pages.json` 配置 `rpxCalcMaxDeviceWidth: 500`，防止桌面/平板下 `rpx` 等比爆炸；在 `App.vue` 为 `>= 540px` 浏览器自动启用居中 `500px` 移动视图外壳（同步约束顶栏、TabBar、底部确认条与弹窗）。
- **核心场景体验**：动态航空登机牌随就诊状态变形、多宠滑动健康护照卡、单页极速预约流（底部确认条精准锚定 `--window-bottom` 上方防遮挡）。

---

## 6. 接口传输与数据安全纵深防御

1. **凭据安全与账户生命周期**：密码采用 **BCrypt** 强哈希加密存储；自注册强制锁定 `OWNER` 角色，登录/注册响应脱敏剔除密码字段。
2. **混合式无状态 JWT 认证与状态吊销**：
   - 基于 **JWT (HMAC-SHA512)** 签发令牌，内嵌 `jti`（UUID）、单调毫秒时间戳 `iatMs`、`userId`、`role` 与业务身份 `ownerId` / `doctorId`。
   - `HybridTokenRevocationService` + `JwtAuthenticationFilter` 实现微秒级本地 TTL 黑名单拦截与可选 Redis 跨节点同步（`REDIS_REVOCATION_ENABLED=true`）：支持 `/auth/logout`（单令牌吊销）、`/auth/logout-all`（全端失效）、`/auth/password`（改密吊销旧令牌）与 `/auth/users/{userId}/revoke`（管理员强制踢线）。
3. **方法级 RBAC + SQL 层数据权限下沉**：
   - 控制器层全面挂载 `@PreAuthorize` 角色校验；
   - 持久层通过 Spring AOP `@DataScope` + MyBatis-Plus `DataPermissionInterceptor`（`ClinicDataPermissionHandler`）直接从 JWT 声明提取 `ownerId`/`doctorId` 在 SQL 执行前自动拼接行级隔离条件（涵盖宠主宠物/预约/就诊/账单/病历/处方/检验/疫苗/消息及医生接诊列表），公共脱敏大屏与公开评价通过 `@DataScope(ignore = true)` 显式放行。
4. **检验影像静态访问与路径规范化（`WebMvcConfig` + `ExamOrderController`）**：
   - 上传文件写入规范化绝对路径，返回 `/uploads/exam-reports/{uuid}.{ext}`；`WebMvcConfig` 映射本地 `uploads/` 根目录并配合 `SecurityConfig` 对 `GET /uploads/**` 只读放行，Vite 与 Nginx 均已配置 `/uploads` 反向代理。
5. **生产环境安全基线守卫（`application-prod.yml` + `ProdProfileSecurityGuard`）**：
   - 非 `local`/`test` profile 启动时强制拦截开启 `spring.h2.console.enabled=true` 或空 `CORS_ALLOWED_ORIGINS`，且 `JwtTokenProvider` 强制校验 `JWT_SECRET` 至少 32 字节并禁止降级使用开发测试密钥，服务端错误响应禁止向外输出堆栈信息。
6. **防 SQL 注入与路径劫持**：采用 MyBatis-Plus Lambda 预编译参数绑定，所有详情路径均限定 `{id:\d+}` 正则。

---

## 7. 自动化测试体系、CI 流水线与质量门禁

项目建立「后端集成测试 + Chrome CDP 端到端链路校验 + GitHub Actions CI」三层质量防线：

### 7.1 后端集成测试（`petclinic-server`）
通过 Maven Wrapper 运行 `.\mvnw.cmd test`（Linux/CI 使用 `./mvnw test -B`），覆盖：
- `DbInitTest`：Schema 与初始字典/种子数据加载完整性校验。
- `ClinicSecurityAndWorkflowTest`：无凭据访问阻断、Token 单点注销与全端注销吊销、跨宠主 SQL `@DataScope` 数据隔离、预约-签到-接诊-收费核心主链路流转。
- `BusinessRulesIntegrationTest`：覆盖全部 10 项核心业务规则（30 分钟时段容量上限 2 人次、2 小时退改免责与 30 天累计 2 次爽约锁定 7 天、阶梯迟到签到降级与超时作废、3 诊室过号顺延 2 位与 `PENDING_REQUEUE`、一人多宠分号建档、`MedRecord` 归档锁定与补记日志、先诊后付退费拦截——含已支付账单在检验已执行或已发药后严禁退款、排班/字典基础完整性）。

### 7.2 Chrome CDP 多端 E2E 测试（`scripts/test_real_e2e.js`）
用于启动真实本地后端与前后端开发服务器后，通过 Chrome DevTools Protocol 自动驱动并截取真实页面响应、校验 API 状态与控制台零未捕获错误，覆盖：
- 移动 H5 宠主端 (`http://localhost:5173/`)：`owner01` 真实登录后校验首页看板与预约页面；
- 公共候诊大屏 (`http://localhost:3000/screen`)：校验无登录大屏标题、语音开关与诊室卡片状态（对应后台当日排班诊室）；
- PC 医护/管理端 (`http://localhost:3000/`)：分别以 `nurse01`（`/checkin`、`/billing`）、`doc_internal`（`/consultation`）、`admin`（`/admin/dashboard`）登录并验证首屏加载、关键接口 2xx 响应与无前端未捕获异常。

### 7.3 GitHub Actions 持续集成模板（`docs/ci.workflow.yml.example`）
考虑到部分本地 Git OAuth Token 未授予 `workflow` 作用域时无法推送 `.github/workflows/` 目录，CI 定义保存在 `docs/ci.workflow.yml.example`；在 GitHub Web UI 或具备 `workflow` 权限的环境下复制为 `.github/workflows/ci.yml` 后，向 `main` 或 `dev` 分支推送及发起 PR 时将自动并行执行三项作业：
1. `backend-test`：Temurin JDK 17 下执行 `./mvnw test -B` 与 `./mvnw package -DskipTests -B`；
2. `frontend-admin-build`：Node 20 下执行 `npm ci && npm run build`（验证 PC 端生产构建无错误）；
3. `frontend-h5-build`：Node 20 下执行 `npm ci && npm run build:h5`（验证 H5 端生产构建无错误）。

---

## 8. 服务部署拓扑与容器化运维

### 8.1 开发与容器端口清单
- **后端服务 (`petclinic-server`)**：`http://localhost:8080/api/v1`（开发模式默认启用 `local` H2；Docker Compose 默认启用 `prod` + MySQL 8.0）
- **PC 管理端 (`petclinic-admin`)**：`http://localhost:3000`（容器内由 Nginx `:80` 托管静态产物并反向代理 `/api/`、`/ws/`、`/uploads/` 至 `server:8080`）
- **公共候诊大屏**：`http://localhost:3000/screen`
- **移动端 H5 (`petclinic-h5`)**：`http://localhost:5173`（容器内由 Nginx `:80` 托管 `dist/build/h5` 静态产物并代理后端接口）

### 8.2 测试账号一览（仅限本地/演示，统一密码：`123456`）
| 角色 | 登录账号 | 说明 |
| :--- | :--- | :--- |
| **门诊兽医师** | `doc_internal` | 内科主治兽医，接诊与开立处方/检查 |
| **前台护士** | `nurse01` | 前台导医，分诊核销、叫号与收费结算 |
| **院长/系统管理**| `admin` | 全院管理，排班与运营数据驾驶舱 |
| **宠物主 (H5)** | `owner01` | 注册宠主，预约挂号与病历查看 |

### 8.3 本地与 Docker 快速运维
- **本地一键启动（Windows 开发模式）**：双击运行根目录 `bin/start-all.bat`；前端快捷登录按钮仅在开发环境下开启（生产构建 `.env.production` 已关闭 `VITE_DEMO_SHORTCUTS`）。
- **Docker Compose 部署**：在根目录参考 `.env.example` 配置强随机 `JWT_SECRET`（>= 32 字节）、`DB_PASSWORD`、`MYSQL_ROOT_PASSWORD` 及 `CORS_ALLOWED_ORIGINS`，执行 `docker compose up -d --build` 拉起 `mysql` + `server` + `admin` + `h5` 四容器服务栈。
