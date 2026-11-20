# 宠物门诊全流程平台（petclinic）· 宠物主移动端 H5

小萌兽宠物医院（`petclinic-h5`）是面向宠物主人的移动端服务平台，基于 **uni-app (Vue 3 script-setup + Pinia + SCSS)** 技术栈构建。

---

## 🛠 技术栈与核心架构
- **框架**：uni-app (Vue 3 + Composition API `script setup`)
- **状态管理**：Pinia 2.x (`store/user.js`)
- **构建工具**：Vite 5.x + `@dcloudio/vite-plugin-uni`
- **样式与适配**：SCSS 全局规范体系 (`uni.scss`)，品牌主色 `#FF9A3C`（暖橙黄），rpx 响应式单位
- **实时通信**：`uni.connectSocket` 封装 (`utils/websocket.js`)，内置 15 秒心跳保活、指数退避重连、3秒无缝降级轮询
- **网络层**：`uni.request` 统一封装 (`utils/request.js`)，JWT Bearer 拦截、统一返回结构解析、全局 Loading 与业务状态码拦截 (1001/1002/1003/1004)

---

## 📋 10 条已锁定业务规则在前端的落地体现

| 业务规则 | 核心落地页面与逻辑 |
|---|---|
| **1. 号源规则** (每30分钟1slot，每slot 2名额；可约未来7天) | `pages/appointment/appointment.vue`：日期栏动态计算未来 7 天，网格展示 08:30~17:30 各 30 分钟 slot，实时标识余量 `余2/2`、`约满` |
| **2. 取消/爽约** (提前2小时可取消；爽约2次限约7天) | `pages/appointment/detail.vue`：就诊前 2 小时才可取消；`pages/mine/mine.vue` 与挂号页拦截 `missedCount >= 2` 账号限制挂号 7 天 |
| **3. 签到规则** (预约前30分钟可签到；迟到15分保留，超时转普通队列) | `pages/appointment/detail.vue`：生成核销条形码与二维码，预约前 30 分钟开放一键自助签到 |
| **4. 叫号规则** (3诊室并行；过号顺延2位，再叫不到转"待重排") | `pages/queue/progress.vue`：展示 1号内科/2号外科/3号疫苗室并行呼叫大屏，过号顺延状态与呼吸脉冲动画 |
| **5. 接诊规则** (一次诊次=一只宠物) | `pages/appointment/appointment.vue`：单次挂号必选且仅限单只宠物，杜绝混诊 |
| **6. 病历规则** (主诉/诊断/体重必填；处方关联诊断；提交后不可改，只能追加修正) | `pages/record/detail.vue`：就诊实时体重高亮标红作为安全给药依据，病历归档物理只读，提供 Addendum 质控追加日志 |
| **7. 收费规则** (先诊后付；未发药可退，已执行不可退) | `pages/bill/pay.vue`：诊查、化验、处方分项结算，模拟微信/支付宝在线缴费，已执行化验锁定不可退 |
| **8. 疫苗规则** (程序模板化；按上次接种推算；提前7天提醒) | `pages/vaccine/list.vue`：展示标准国际免疫程序模板，按前针接种日自动推算并高亮展示剩余到期天数 |
| **9. 复诊规则** (医生设复诊日期，到期提醒；需重新预约) | `pages/record/detail.vue`：医生指定复诊日期与复诊目的，提供一键重新预约挂号入口 |
| **10. 数据权限** (宠主只看自己的宠物/预约/账单) | `store/user.js` & 各 API 请求头自动附带当前宠主 Bearer Token，后端与前端双向行级数据隔离 |

---

## 🗂 页面架构清单（共 12 页 + 5 个分包优化）

```text
petclinic-h5/
├── pages/                          # 主包页面
│   ├── home/home.vue               # 1. 首页 (宠物横滑卡片+4宫格快捷+今日提醒+科普)
│   ├── appointment/                # 2. 预约挂号相关
│   │   ├── appointment.vue         # 选科室→选医生→选日期时段→确认预约 (步骤条)
│   │   └── detail.vue              # 预约挂号详情 (核销码+状态标签+取消预约)
│   ├── message/message.vue         # 3. 消息通知中心 (疫苗/预约/叫号/系统4类分类Tab)
│   ├── mine/mine.vue               # 4. 个人中心 (头像+昵称+爽约记录+功能列表)
│   └── login/login.vue             # 5. 宠主登录页 (品牌橙黄背景+白色卡片+测试号一键填入)
│
├── subPackages/                    # 性能分包目录 (按 pages.json 配置)
│   ├── pages/pet/
│   │   ├── list.vue                # 6. 我的宠物列表 (卡片展示 + 右下角悬浮添加FAB)
│   │   └── detail.vue              # 7. 宠物健康档案 (头像+体况+Canvas体重曲线+生命线)
│   ├── pages/vaccine/
│   │   └── list.vue                # 8. 电子疫苗本 (接种流水+倒计时卡片+WSAVA免疫模板)
│   ├── pages/queue/
│   │   └── progress.vue            # 9. 实时候诊进度 (叫号票+等候人数+3诊室大屏+呼吸动效)
│   ├── pages/record/
│   │   └── detail.vue              # 10. 电子病历详情 (主诉/诊断/体重+处方+检验+追加日志)
│   └── pages/bill/
│       └── pay.vue                 # 11. 门诊费用缴费 (费用分类核算+模拟支付渠道+退费政策)
│
├── components/                     # 通用组件库
│   ├── PetCard.vue                 # 宠物信息小卡片 (物种图标+昵称+年龄+体重+绝育状态)
│   ├── AppointmentCard.vue         # 门诊预约卡片 (科室诊室+兽医+状态胶囊+操作按钮)
│   └── RecordTimeline.vue          # 全生命诊疗时间线组件 (门诊/疫苗/驱虫/化验轴线)
│
├── api/                            # RESTful 接口规范 (8 个业务接口模块)
│   ├── auth.js                     # 登录/个人资料/爽约状态
│   ├── pet.js                      # 宠物 CRUD / 体重历史记录
│   ├── appointment.js              # 科室/医生/7天排班号源/预约/取消
│   ├── queue.js                    # 签到取号/排队详情/3诊室进度
│   ├── record.js                   # 电子病历详情/生命周期时间线
│   ├── bill.js                     # 门诊收费单/费用明细/模拟结算
│   ├── vaccine.js                  # 疫苗接种记录/标准免疫模板/到期预警
│   └── notification.js             # 站内消息/未读数/标为已读
│
├── store/
│   └── user.js                     # Pinia 用户与宠物状态中心
├── utils/
│   ├── request.js                  # uni.request 封装
│   └── websocket.js                # 叫号 WebSocket + 心跳保活 + 降级轮询客户端
├── static/
│   └── tabbar/                     # 81x81 PNG 规范底部导航栏图标 (4组常规与激活态)
├── App.vue                         # 全局生命周期与全局工具样式
├── main.js                         # Vue 3 应用实例与 Pinia 挂载
├── manifest.json                   # 应用与 H5 配置
├── pages.json                      # 路由、TabBar与分包配置
├── uni.scss                        # 全局 SCSS 色彩与尺寸规范
└── vite.config.js                  # Vite 构建与反向代理配置
```

---

## 🚀 启动与调试方法

### 方式一：命令行运行 (Vite CLI)
```bash
# 1. 进入项目根目录
cd c:\Users\hwff\Desktop\web实训项目\petclinic\petclinic-h5

# 2. 安装依赖 (使用 pnpm 或 npm)
pnpm install

# 3. 启动本地 H5 调试服务器
pnpm run dev:h5
```
启动后在浏览器中打开：`http://localhost:5173` 即可查看。

### 方式二：HBuilderX 可视化运行
1. 打开 HBuilderX，选择 **文件 -> 导入 -> 从本地目录导入**；
2. 选择目录 `c:\Users\hwff\Desktop\web实训项目\petclinic\petclinic-h5`；
3. 点击顶部菜单 **运行 -> 运行到浏览器 -> Chrome**。
