# 🐾 小萌宠门诊 · MediPaw Clinic 门诊全流程平台 (v1.1)

> **面向中小型宠物门诊的多端协同数字化诊疗与运营系统**（注：支付环节当前采用模拟/窗口结算状态流转，未接入第三方微信/支付宝商业网关）  
> 核心品牌：**小萌宠门诊 · MediPaw Clinic**（设计哲学：**Clinical Precision × Biological Warmth**）  
> 核心特色：**先诊后付闭环 · 零抽屉心流接诊工作台 · FAS防应激分级 · 空管塔台式签到 · 3 诊室深松石夜色叫号大屏 · 拟物化宠物健康护照与登机牌动态岛 · 严格角色权限隔离**

---

## 🌿 一、 分支管理与发布规范 (Branching Strategy)

为确保系统代码资产的安全、高质量交付与长期稳定演进，本项目严格遵循 Git 分支开发与发布规范：

```mermaid
gitGraph
   commit id: "Initial Repository Structure"
   branch dev
   checkout dev
   commit id: "feat: 后端架构与20张核心表 DDL 闭环"
   commit id: "feat: 医护三角色工作台与RBAC权限隔离"
   commit id: "feat: 电子病历锁定与处方字典联动"
   commit id: "feat: 3诊室 WebSocket 叫号大屏"
   commit id: "feat: 移动端 H5 宠主预约与健康档案"
   commit id: "fix: 全链路端到端真实校验与健壮性加固"
   checkout main
   merge dev tag: "v1.0.0" id: "release: v1.0.0 稳定可用版本"
   checkout dev
   commit id: "feat(v1.1): MediPaw 多端UI与工作台重构"
   commit id: "security(v1.1): 认证加固、Hybrid JWT 吊销与 SQL 层 @DataScope 数据隔离"
   commit id: "ui(v1.1): 流体响应式 Aura 布局框架多端同步升级"
   checkout main
   merge dev tag: "v1.1" id: "release: v1.1 正式版本交付"
```

### 1.1 分支职责与准入规则

* **`main`（主分支 / 生产稳定分支）**：
  * **唯一基准**：代表当前线上可稳定运行、经真实环境端到端验证的稳定版本。
  * **只接受合并**：**严禁直接在 `main` 分支上提交代码**，防止主干被改崩。
  * **版本标签**：**每一次合并进 `main`，就代表产出一个正式可用版本**，合并后立即在 `main` 打上 Git Release Tag（如 `v1.0.0`、`v1.1.0`）。
* **`dev`（开发分支 / 特性集成主分支）**：
  * **开发基准**：日常所有新功能研发、缺陷修复、原型验证的主干分支。
  * **后续改进**：后续的所有二次开发、体验优化或从 `dev` 派生的 `feature/*`、`fix/*` 分支均最终汇聚于 `dev` 分支。
  * **合并检验**：在 `dev` 上完成全链路自动化测试与业务跑通校验后，方可通过合并请求（PR/Merge）汇入 `main`。

---

## 📝 二、 版本更新历程 (Changelog)

### [v1.1] - 2026-12-03 ~ 2026-12 (流体响应式全端重塑 · 认证吊销、SQL 数据隔离与工程化治理)

在 v1.0 稳定闭环的基础上，v1.1 版本完成了从界面视觉、跨屏布局、认证授权纵深防御到工程化与自动化门禁的升级：

* **1. 流体响应式多端 UI 与组件模块化（MediPaw Aura 设计系统）**：
  * **PC 管理与医护工作台（`petclinic-admin`）**：重构悬浮岛屿式深海青瓷侧栏 + 毛玻璃粘性顶栏 + `clamp()` 流体令牌体系（[responsive.scss](petclinic-admin/src/styles/responsive.scss)），移除锁死视口的 `100vh + overflow: hidden`，实现 `>=1240px` 宽屏、`960px~1239px` 高倍缩放/小屏本自动收折、`<960px` 抽屉式导航无缝适配；`AdminDashboard` 接入 `ResizeObserver` 自适应重绘图表。
  * **超长单文件组件拆分与按需打包**：将 `CheckIn.vue` 拆分为 `CheckInVerifyBar` / `CheckInRoomColumn`，将 `Consultation.vue` 拆分为 `ConsultationVitalsBar` / `ConsultationQueueSidebar` / `ConsultationSoapForm` / `ConsultationOrderPanel`；采用 `echarts/core` 按需树摇引入并配合 Vite `manualChunks` 拆分构建产物。
  * **公共候诊大屏（`ScreenView.vue`）**：升级 `clamp()` 流体大字号与多屏栅格重排，为底部温馨关怀跑马灯增加 `.marquee-viewport` 防重叠裁切，支持宽屏与平板展示。
  * **移动端 H5 宠主端（`petclinic-h5`）**：在 `pages.json` 配置 `rpxCalcMaxDeviceWidth: 500`，并在 `App.vue` 构筑桌面/平板自适应居中移动视口容器；重排首页登机牌/健康护照/3×2 宫格与预约流底部悬浮确认条（对齐 `--window-bottom` 防 TabBar 遮挡），新增「检验检查与化验报告」独立页面（`pages/exam/list` 对接 `/api/v1/exams/my`）及宠主登录/注册双模式改版。
* **2. 认证与授权体系纵深加固**：
  * **清除后门与生产环境守卫**：彻底移除旧测试后门逻辑，统一使用 BCrypt 密文核验；强制自注册固定为 `OWNER`；控制器全量挂载 `@PreAuthorize` 与 `SecurityUtils` 权限校验，所有实体详情接口路径正则限定 `{id:\d+}`；新增 `application-prod.yml` 与 `ProdProfileSecurityGuard`，禁止非 `local/test` 环境启用 H2 控制台或空 CORS 配置。
  * **去除前端演示假数据兜底**：清理 PC 端与 H5 端各页面 `catch` 静默假数据与离线 `mockUser` 兜底，清理登录页预填明文密码；演示账号快捷填充按钮严格限制为 `import.meta.env.DEV && VITE_DEMO_SHORTCUTS === 'true'`，生产构建（`.env.production`）自动禁用；侧边栏改用真实注销重登替代前端角色切换。
  * **混合式 JWT 状态吊销机制（[HybridTokenRevocationService.java](petclinic-server/src/main/java/com/petclinic/security/HybridTokenRevocationService.java)）**：为 JWT 引入 `jti`（UUID）与单调递增毫秒签发时间戳 `iatMs`；支持单令牌注销（`POST /api/v1/auth/logout`）、全端失效（`POST /api/v1/auth/logout-all`）、改密吊销旧令牌（`PUT /api/v1/auth/password`）与管理员强制踢出（`POST /api/v1/auth/users/{userId}/revoke`），默认本地 TTL 黑名单零依赖启动，支持通过 `REDIS_REVOCATION_ENABLED=true` 开启 Redis 分布式同步。PC 端顶部栏与 H5「我的」页均已接入「修改登录密码」与「下线所有设备」交互。
  * **检验影像静态资源映射与权限控制**：新增 `WebMvcConfig` 映射 `/uploads/**` 绝对路径并配合 `SecurityConfig` 只读放行与 Vite `/uploads` 代理，保证检验报告影像在开发与容器环境下可正常上传与回显。
  * **SQL 层数据权限下沉（[ClinicDataPermissionHandler.java](petclinic-server/src/main/java/com/petclinic/security/datascope/ClinicDataPermissionHandler.java)）**：基于 Spring AOP `@DataScope` 与 MyBatis-Plus `DataPermissionInterceptor` 在 SQL 执行层自动注入 `OWNER` 全域行级数据隔离条件及 `DOCTOR` 接诊隔离条件（从 JWT 声明直取 `ownerId`/`doctorId` 避免二次查库递归），并为公共候诊大屏与公开评价标注 `@DataScope(ignore = true)` 豁免。
* **3. 工程质量治理、CI 流水线与容器化交付**：
  * 修复预约并发/幂等、退费前检验/发药 live 校验、`GET /vaccines/pet/{id}` 排序字段异常、疫苗新增非空默认回填、PC/H5 登录页视觉与 401 并发防抖、H5 物种/性别/账单/病历解析及 N+1 批量查询问题。
  * 构建后端集成测试套件（`ClinicSecurityAndWorkflowTest` + `BusinessRulesIntegrationTest` + `DbInitTest`，使用 `application-test.yml` 内存 H2 隔离，覆盖 10 大业务规则、影像上传与安全隔离）以及 Chrome CDP 多端 E2E 测试脚本（`scripts/test_real_e2e.js`）。
  * 引入 Maven Wrapper（`mvnw` / `mvnw.cmd`）、前后端 + MySQL 8.0 `docker-compose.yml` 容器化部署配置，以及 GitHub Actions CI 工作流模板（[ci.workflow.yml.example](docs/ci.workflow.yml.example)）。
* **4. 小萌宠门诊业务特色与专业组件**：
  * **色彩与品牌**：定名**「小萌宠门诊 · MediPaw Clinic」**，内置矢量 `<BrandLogo />`、`<PetIdentityChip />`、`<FasStressBadge />`、`<WeightDeltaPill />`、`<PetBodyMap />` 与 `<VisitStatusPill />`；完善零抽屉 SOAP 接诊工作台、空管塔台式签到核销、先诊后付状态锁与 H5 登机牌/健康护照交互。

### [v1.0.0] - 2026-11-20 (首个正式稳定可用版本)

* **后端服务与数据枢纽 (petclinic-server)**：
  * 基于 Spring Boot 3.2 + JDK 17 + MyBatis-Plus 构建稳固的数据枢纽。
  * 实现了 20 张核心业务表与种子数据的生命周期闭环（系统字典、排班号源、就诊单、电子病历、处方明细、化验检查、账单流水等）。
  * 严格实现 10 大核心业务规则：号源 30 分钟分时切片、爽约惩罚（30 天累计 2 次限制 7 天）、先诊后付闭环、病历提交物理锁定不可逆改、已执行检验与已发药品不可退款等。
  * 加固所有控制器接口与 DDL 约束：支持路径变量正则安全隔离、参数缺失自动回填关联诊次数据、药品处方多别名字段兼容。
* **PC 医护协同与管理中台 (petclinic-admin)**：
  * **三角色严格隔离**：重构护士（`nurse01`）、兽医（`doc_internal`）、管理员（`admin`）三端工作台，各司其职，彻底杜绝数据越权与隐私泄露。
  * **精简冗杂**：移除护士端无用置灰入口，清理早期演示 Mock 数据，接入后端数据库接口。
  * **诊疗工作台**：支持 SOAP 结构化病历采集与历史病历时间轴；药品字典联想开方与自动计价；多选化验检查单开立与指标报告回填。
  * **科室与药品管理**：科室/医生维护与 15 种常用药品目录实现真实增删改查。
* **实时候诊大屏 (petclinic-screen)**：
  * 基于 STOMP/WebSocket 构建实时推送通道，3 个诊室（内科、外科、疫苗绝育科）状态全双工实时同步。
  * 支持医生叫号广播、语音播报合成、顺延过号与断网自动降级轮询机制。
  * 宠主与爱宠信息严格隐私脱敏（如 `可** (金毛犬)`），确保候诊合规。
* **移动端 H5 宠主服务 (petclinic-h5)**：
  * 基于 Uni-App + Vue 3 开发，适配移动端自适应排版。
  * 支持多宠建档切换、未来 7 天分时段预约挂号、就诊历史查阅、电子疫苗本推算提醒。
* **全流程真实验证**：
  * 编写自动化全流程校验脚本，覆盖「护士登录 -> 签到分诊 -> 医生接诊 -> 叫号 -> 电子病历归档 -> 处方开立 -> 化验申请/回填 -> 费用清算 -> 字典维护」核心业务链路。

---

## 📖 三、 业务角色与端形态矩阵

| 端形态 | 对应角色 | 访问地址 | 核心功能覆盖与职责边界 |
|---|---|---|---|
| **PC 护士工作台** | 前台分诊护士 (`nurse01`) | `http://localhost:3000/dashboard` | 现场签到取号、候诊排队叫号调度、门诊收费与退款、化验检验报告查看、客户与宠物档案 |
| **PC 医生工作台** | 门诊主治兽医 (`doc_internal`) | `http://localhost:3000/dashboard` | 诊室专属接诊、结构化病历 (SOAP)、处方开立、检验申请、历史病历调阅、化验结果核查 |
| **PC 运营管理端** | 院长 / 管理员 (`admin`) | `http://localhost:3000/dashboard` | 全院运营经营看板 (ECharts)、医生排班管理、科室与诊室配置、药品与收费字典、评价质控审核 |
| **公共候诊大屏** | 大厅公众看板 | `http://localhost:3000/screen` | 3 诊室并行叫号展示、候诊队列动态滚动、脱敏隐私保护（爱宠/宠主姓名脱敏） |
| **移动 H5 宠主端** | 宠物主人 (`owner01`) | `http://localhost:5173/` | 多宠建档切换、30分钟时段预约挂号、实时候诊进度、先诊后付在线缴费、电子疫苗本、满意度评价 |

---

## 🔐 四、 角色权限与职责隔离体系 (RBAC)

系统针对 PC 医护与管理端实施了严格的**基于角色的访问控制 (RBAC)**，在**菜单侧边栏 (Sidebar)、路由守卫 (Route Guard)、页面操作按钮**三层实现深度防御，杜绝权责越界与商业隐私泄露：

| 功能模块 | 对应路由 | 前台护士 (`nurse`) | 门诊兽医 (`doctor`) | 院长管理 (`admin`) |
|---|---|:---:|:---:|:---:|
| **首页工作台** | `/dashboard` | ✅ (前台视图) | ✅ (诊疗视图) | ✅ (全景视图) |
| **签到分诊** | `/checkin` | ✅ 可签到取号 | ❌ 隐藏且路由拦截 | ✅ 可管理 |
| **叫号调度** | `/queue` | ✅ 现场叫号/过号 | ✅ 诊室叫号接诊 | ✅ 全局叫号调度 |
| **接诊工作台** | `/consultation` | ❌ 隐藏且路由拦截 | ✅ SOAP病历/开方/化验 | ✅ 质控巡查 |
| **门诊收费** | `/billing` | ✅ 收费结账/退费 | ❌ 隐藏且路由拦截 | ✅ 财务监管 |
| **检验报告** | `/exam-report` | ✅ 查看化验进度 | ✅ 查看/审核化验单 | ✅ 质控查看 |
| **客户档案** | `/customers` | ✅ 基础档案维护 | ✅ 患者健康档案 | ✅ 包含限制解除 |
| **运营看板** | `/admin/dashboard` | ❌ 隐私保护隐藏 | ❌ 商业机密隐藏 | ✅ 全院营收大盘 |
| **排班管理** | `/admin/schedule` | ❌ 隐藏且拦截 | ❌ 隐藏且拦截 | ✅ 周排班切片配置 |
| **科室医生** | `/admin/department` | ❌ 隐藏且拦截 | ❌ 隐藏且拦截 | ✅ 科室医生管理 |
| **药品字典** | `/admin/drugs` | ❌ 隐藏且拦截 | ❌ 隐藏且拦截 | ✅ 药品与价格字典 |
| **评价管理** | `/admin/reviews` | ❌ 隐藏且拦截 | ❌ 隐藏且拦截 | ✅ 宠主评价审核 |

---

## 🧪 五、 本地演示测试账号清单

以下测试账号仅用于 `local` / 开发环境验证；生产部署前应清理或重置全部初始账号密码。初始密码均为 **`123456`**（后端统一 BCrypt 哈希存储；前端快捷填充按钮仅在开发模式且 `VITE_DEMO_SHORTCUTS=true` 时显示）：

| 端 | 登录账号 | 用户姓名 | 角色代码 | 职责定位 |
|---|---|---|---|---|
| **PC 端** | `nurse01` | 李婷婷 (前台分诊) | `NURSE` | 前台签到分诊、大厅叫号、窗口门诊收费 |
| **PC 端** | `doc_internal` | 赵建华 (内科医生) | `DOCTOR` | 1号内科诊室主治、病历书写、处方化验开立 |
| **PC 端** | `admin` | 张宏远 (院长) | `ADMIN` | 医院经营决策、排班、科室与药品维护 |
| **H5 端** | `owner01` | 周小敏 (宠主) | `OWNER` | 拥有爱宠「咪咪 (英短猫)」与「旺财 (柯基犬)」 |

---

## 🚀 六、 快速启动、测试与容器部署

### 6.1 本地开发启动 (`local` + 嵌入式 H2)

首次切换至 MySQL 生产环境 (`prod`) 或开启跨节点 Redis 令牌吊销同步前，可参考根目录 `.env.example` 配置环境变量（`SPRING_PROFILES_ACTIVE`、`JWT_SECRET`、`DB_*`、`REDIS_REVOCATION_ENABLED`、`CORS_ALLOWED_ORIGINS`）；默认 `local` 模式自带嵌入式 H2，支持零外部依赖启动：

```cmd
bin\start-all.bat
```

或使用 Maven Wrapper / npm 分模块启动与构建：
- **后端**：`cd petclinic-server && .\mvnw.cmd spring-boot:run`（Linux/macOS 使用 `./mvnw spring-boot:run`）
- **后端集成测试**：`cd petclinic-server && .\mvnw.cmd test`（覆盖权限隔离、Token 吊销及 10 大业务规则集成测试）
- **PC 管理端**：`cd petclinic-admin && npm run dev` / 生产构建 `npm run build`
- **移动 H5 端**：`cd petclinic-h5 && npm run dev:h5` / 生产构建 `npm run build:h5`

### 6.2 Docker Compose 一键编排 (`prod` + MySQL 8.0 + Nginx)

生产前建议在根目录创建 `.env`（覆盖强随机 `JWT_SECRET` >= 32 字节、高强度 `DB_PASSWORD` / `MYSQL_ROOT_PASSWORD` 及 `CORS_ALLOWED_ORIGINS`），然后启动四容器栈（`mysql` + `server` + `admin` + `h5`）：

```bash
docker compose up -d --build
```

### 6.3 启用 GitHub Actions CI 流水线（可选）

为避免本地 Git OAuth 凭据因缺少 `workflow` 作用域而无法向远程仓库推送 `.github/workflows/` 目录，CI 工作流配置已以模板形式存放在 [`docs/ci.workflow.yml.example`](docs/ci.workflow.yml.example)（涵盖 `backend-test`、`frontend-admin-build` 与 `frontend-h5-build` 三项作业）。如需在 GitHub 仓库启用自动构建，可通过以下任一安全方式激活：
1. 在 GitHub 仓库网页端 **Actions -> New workflow** 中将 [`docs/ci.workflow.yml.example`](docs/ci.workflow.yml.example) 内容保存为 `.github/workflows/ci.yml`；
2. 或在本地使用 SSH / 包含 `workflow` 权限的 PAT 复制该模板至 `.github/workflows/ci.yml` 后推送。

### 6.4 访问入口列表

| 服务 | 端口 | 访问入口 | 说明 |
|---|---|---|---|
| **Spring Boot 后端 API** | `8080` | `http://localhost:8080/api/v1` | 核心 REST 与 STOMP 服务 |
| **PC 医护与管理端** | `3000` | `http://localhost:3000/` | 医护工作台与管理后台 |
| **公共候诊大屏** | `3000` | `http://localhost:3000/screen` | 免登录候诊看板 |
| **H5 移动宠主端** | `5173` | `http://localhost:5173/` | 宠主移动端 H5 |
| **H2 Database Console** | `8080` | `http://localhost:8080/h2-console` | 仅 `local` 环境启用（JDBC: `jdbc:h2:file:./data/petclinic_db`）；`prod` 环境由 `ProdProfileSecurityGuard` 强制禁止 |
