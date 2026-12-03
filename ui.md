# 宠物门诊全流程平台（petclinic）· 企业级多端 UI 与布局设计描述词规范（v1.0）

> **适用范围**：宠物主移动端（uni-app H5）、PC 医护工作台（Vue 3 + Element Plus）、PC 运营管理后台、大厅公共候诊大屏（`/screen`）  
> **设计语言**：**MediPaw Clinical Warmth（临床专业 × 生命温度）**  
> **文档用途**：可直接作为产品高保真原型设计规范，也可直接复制各章节的 **AI 描述词（Prompt）** 粘贴至 **Figma AI、MasterGo AI、Motiff、v0.dev、Cursor** 中生成高一致性的多端界面与前端代码。

---

## 一、 企业级全局设计系统（Design System & Tokens）

为保证「4 角色 · 3 端 + 1 大屏」在视觉基因上高度统一，同时兼顾 C 端的亲和力与 B 端的临床高效率，全平台遵循以下统一的设计令牌（Design Tokens）：

### 1.1 色彩体系（Color Palette）
* **品牌主色（医疗专业青 Teal）**：传递洁净、可靠、现代兽医医学的专业信任感。
  * 主色 Primary：`#0D9488`（主按钮、激活态、核心导航标识）
  * 悬停 Hover：`#0F766E`
  * 浅色背景 Tint：`#F0FDFA` / `#CCFBF1`（选中卡片底色、标签背景）
* **辅助强调色（暖阳活力橙 Amber）**：主要用于宠物主 H5 端，中和医疗冰冷感，突出行动号召（CTA）。
  * 强调色 Accent：`#F59E0B`（立即预约、待缴费提醒、叫号高亮）
  * 浅橙底色：`#FFFBEB`
* **语义功能色（Semantic Colors）**：
  * 成功/已完成/已支付：`#10B981`（浅底 `#ECFDF5`）
  * 警告/候诊中/即将到期：`#F59E0B`（浅底 `#FFFBEB`）
  * 危险/过号/过敏警示/爽约：`#EF4444`（浅底 `#FEF2F2`）
  * 信息/就诊中/进行中：`#3B82F6`（浅底 `#EFF6FF`）
* **中性色阶（Neutral Surfaces）**：
  * PC 端画布底色：`#F4F6F9`（低对比冷灰，缓解医护人员长时间盯屏疲劳）
  * H5 端画布底色：`#F7F8FA`
  * 卡片容器底色：`#FFFFFF`
  * 分割线与描边：`#E2E8F0`
  * 一级正文主色：`#0F172A`（深石板灰，比纯黑更柔和）
  * 二级辅助文字：`#475569`
  * 占位符/弱提示：`#94A3B8`
* **公共候诊大屏专属深色色板（TV High-Contrast Mode）**：
  * 大屏背景底色：`#0B1120`（深邃午夜蓝黑，防反光）
  * 诊室卡片底色：`#1E293B`（带 `1px solid #334155` 微光边框）
  * 正在呼叫高亮：`#FBBF24`（亮琥珀金，5 米外清晰可辨）

### 1.2 字体排印与数据对齐规范
* **字体栈**：`Inter, -apple-system, BlinkMacSystemFont, "PingFang SC", "Microsoft YaHei", sans-serif`
* **等宽数字强制要求**：所有**叫号票号（A003）、金额（¥128.00）、宠物体重（4.25 kg）、预约时段（09:30-10:00）**必须启用 `font-variant-numeric: tabular-nums`，确保表格与队列纵向严格对齐。
* **字号阶梯**：
  * PC 工作台正文：`14px`（表格密集区 `13px`），页面标题 `18px` SemiBold
  * H5 移动端正文：`14px`，卡片标题 `16px` Bold，大号数字 `24px` Bold
  * 候诊大屏叫号字体：`64px ~ 88px` ExtraBold

### 1.3 空间栅格与圆角规范
* **PC 端（高信息密度）**：`8px` 基础栅格，卡片圆角 `8px`，按钮与输入框圆角 `6px`，卡片内边距 `16px ~ 20px`，轻量边框 `1px solid #E2E8F0` 替代重阴影。
* **H5 端（现代呼吸感）**：`8px` 基础栅格，卡片圆角 `16px`，胶囊按钮圆角 `9999px`，页面左右安全边距 `16px`，弥散微阴影 `0 4px 16px rgba(15, 23, 42, 0.04)`。

### 1.4 业务状态机徽章映射（Status Badges）
* `已预约`：蓝色描边徽章（`#3B82F6`）
* `候诊中`：青色呼吸灯点徽章（`#0D9488`）
* `呼叫中`：琥珀橙脉冲高亮徽章（`#F59E0B`）
* `就诊中`：深青色实心徽章（`#0F766E`）
* `待缴费`：橙红色提示徽章（`#F97316`）
* `已过号`：红色警示徽章（`#EF4444`）
* `已完成`：翠绿色实心徽章（`#10B981`）

---

## 二、 宠物主移动端 H5（uni-app）布局与 AI 描述词

### 2.1 移动端全局架构规范
* **视口基准**：`375px × 812px`（iPhone X/14 标准逻辑分辨率，适配底部安全区 Safe Area）。
* **底部导航栏（4 Tab）**：`首页`、`预约挂号`、`健康本`、`我的`（选中态图标为 `#0D9488` 双色填充风格）。

---

### 2.2 核心页面布局与 AI 描述词

#### 页面 1：宠物主端首页（多宠卡片 + 智慧提醒 + 快捷入口）
* **布局结构**：
  1. **顶部品牌栏**：左侧“小萌宠门诊”Logo + 当前门店名；右侧消息铃铛（带红点）。
  2. **多宠档案切换主卡（Hero Card）**：渐变医疗青卡片，支持左右滑动切换宠物（如“豆豆 · 柯基 · 2岁3个月 · 11.4kg”），右上角“切换宠物 ⇄”胶囊，卡片底部内嵌“过敏史：无 | 绝育：已绝育”标签。
  3. **智能待办横幅（动态显示）**：橙色渐变提醒条（如“🔔 豆豆的狂犬疫苗还有 5 天到期，点击预约”或“🏥 排队中：内科 A003，前方还有 2 位”）。
  4. **核心功能金刚区（4列网格）**：`分时段挂号`、`电子病历`、`疫苗驱虫本`、`门诊缴费`。
  5. **近期就诊动态列表**：展示最近 2 条就诊记录卡片，显示科室、主治医生、诊断结论与“先诊后付”账单状态。

* **AI 描述词（Prompt）**：
```text
Design a modern, clean, enterprise-grade mobile app home screen (375x812px) for a veterinary clinic platform named "小萌宠门诊" (PetClinic), using a "Clinical Warmth" aesthetic.
Color Palette: Soft cool-gray background (#F7F8FA), primary medical teal (#0D9488), warm amber accent (#F59E0B), pure white cards (#FFFFFF) with 16px border radius and subtle soft shadows.
Layout from top to bottom:
1. Top header: Brand title "小萌宠门诊 · 中心院区" on the left, notification bell icon with a red badge on the right.
2. Hero Pet Profile Card: A rich medical-teal gradient card (#0D9488 to #0F766E) featuring a circular avatar of a Corgi dog, pet name "豆豆", breed tag "柯基 · 2岁3个月", weight badge "11.4 kg", and a top-right pill button "切换宠物 ⇄".
3. Smart Reminder Banner: A soft warm-amber alert card (#FFFBEB) with an icon reading "疫苗提醒：豆豆的年度联苗还有 5 天到期" and a small CTA button "去预约".
4. Quick Action Grid (4 icons in a white rounded container): "预约挂号" (Appointment), "电子病历" (EMR), "疫苗本" (Vaccines), "门诊缴费" (Billing) with clean duo-tone teal and amber line icons.
5. Recent Visits Section: Section header "近期就诊记录" with "查看全部 >". Two clean white cards showing visit date "2026-11-15", department "1号内科诊室 · 李明医生", diagnosis "急性肠胃炎", and a status pill badge "待缴费 ¥186.00" in orange.
6. Bottom Tab Bar: 4 items ("首页", "挂号", "健康本", "我的") with active teal state. High readability, crisp Chinese typography, tabular numbers.
```

---

#### 页面 2：分时段预约挂号页（科室筛选 + 30分钟号源矩阵）
* **布局结构**：
  1. **顶部确认宠物条**：明确提示“当前挂号宠物：豆豆（一人一号一宠）”，支持一键切换。
  2. **科室与医生筛选区**：横向标签（全部科室、内科、外科、疫苗保健科），下方展示出诊医生卡片（头像、职称、专长标签、挂号费 `¥20`）。
  3. **未来 7 天日期选择器**：横向滚动日历条（今天、明天、周五...），显示“有号/约满”小字。
  4. **30 分钟时段号源网格（核心交互）**：按 `08:30-09:00`、`09:00-09:30` 等 30 分钟切片排列为 3 列网格，每个格子清晰标注余号（如 `余 2`、`余 1`、`已满`置灰），底部吸底“确认预约（先诊后付）”主按钮。

* **AI 描述词（Prompt）**：
```text
Design an enterprise mobile appointment booking screen (375x812px) for a veterinary clinic H5 app, clean medical UI style with teal (#0D9488) and white (#FFFFFF) surfaces on #F7F8FA background.
Top section: A sticky pet confirmation bar reading "挂号宠物：豆豆 (柯基)" with a switch button, reinforcing the "one pet per appointment" rule.
Department filter pills: Horizontal scrollable tabs ("全部科室", "内科", "外科", "疫苗保健") with "内科" active in solid teal (#0D9488).
Doctor Card: White rounded card showing a friendly veterinarian portrait, name "李明 主任医师", specialty tags "消化内科 · 皮肤病", and consultation fee "诊金 ¥20.00".
7-Day Date Selector: Horizontal calendar strip showing dates from "11-18 今天" to "11-24 周二", with active date highlighted in teal.
30-Minute Time Slot Grid: A 3-column grid of time slot cards from "08:30-09:00" to "17:00-17:30". Each slot displays the time range in tabular numbers and remaining quota: selected slot in teal border and light teal fill (#F0FDFA) reading "09:30-10:00 / 余1号"; available slots in white reading "余2号"; full slots disabled in gray reading "已满".
Bottom sticky bar: Left side shows "预约时段：今天 09:30-10:00", right side features a full-rounded primary teal CTA button "确认预约挂号".
```

---

#### 页面 3：电子宠物档案与成长体重曲线页
* **布局结构**：
  1. **宠物基础档案头图卡**：头像、编号 `PET-20260812`、性别、毛色、芯片号、**红色高亮过敏史警示条**（如 `⚠️ 过敏史：头孢类抗生素`）。
  2. **ECharts 成长体重曲线卡片**：标题“成长体重曲线（kg）”，右上角时间筛选（近半年 / 全部），平滑面积折线图（主色 `#0D9488`），标注历次门诊称重节点及变化趋势（如 `较上次 +0.35 kg`）。
  3. **电子疫苗与驱虫本入口卡**：双列卡片，左侧展示“核心疫苗（已接种 3/3 针，下次 2027-03-10）”，右侧展示“体内外驱虫（本月已完成）”。

* **AI 描述词（Prompt）**：
```text
Design a sleek mobile pet health record & growth chart screen (375x812px) for a veterinary app.
Top Header: Back arrow and title "豆豆的健康档案".
Profile Summary Card: White card (16px radius) with pet avatar, name "豆豆", metadata grid ("品种：威尔士柯基", "性别：公 · 已绝育", "年龄：2岁3个月", "最新体重：11.40 kg"), and a distinct soft-red warning banner (#FEF2F2, text #EF4444) at the bottom of the card: "过敏史警示：对青霉素类药物过敏".
Weight Curve Card: White card titled "成长体重趋势 (kg)" featuring a clean ECharts-style smooth area line chart in medical teal (#0D9488) with data points plotted across dates ("06-10: 10.2kg", "08-15: 10.8kg", "10-02: 11.05kg", "11-18: 11.4kg") and a positive trend badge "+0.35 kg".
Vaccine & Deworming Passport Section: Two side-by-side white cards. Left card: "电子疫苗本" with a shield icon, green status pill "保护期内", and text "下次接种：2027-03-10". Right card: "驱虫记录" with a calendar icon and text "下次驱虫：12天后".
Clean medical typography, tabular numbers, soft shadows.
```

---

#### 页面 4：实时候诊排队进度页
* **布局结构**：
  1. **动态号票主视觉卡**：模拟实体医疗号票撕裂虚线设计，超大字号票号 `A003`，诊室名称 `1号内科诊室 · 李明医生`，当前状态徽章 `候诊中`。
  2. **实时排队进度指示器**：环形或横向进度条，核心数据三列展示：`当前叫号 A001` | `前方等待 2 位` | `预计候诊 15 分钟`。
  3. **就诊温馨提示与过号规则说明**：提示“请在一楼候诊大厅留意大屏叫号，过号 2 次需前往前台重新激活排队”。

* **AI 描述词（Prompt）**：
```text
Design a real-time veterinary clinic queue tracking mobile screen (375x812px) with high clarity and reassuring medical aesthetics.
Background: Soft gray (#F7F8FA) with a top medical teal header curve.
Main Ticket Card: A white ticket-shaped card with subtle perforated dashed divider line in the middle. Top half displays the department "1号内科诊室 · 李明医生", pet name "就诊宠物：豆豆", a giant bold queue ticket number "A003" in dark slate (#0F172A), and a pulsing teal status badge "● 候诊中".
Bottom half of the ticket displays a 3-column metrics grid with tabular numbers: "当前叫号: A001" (highlighted in amber #F59E0B), "前方等待: 2 位", and "预计等待: ~15分钟", accompanied by a sleek linear progress bar.
Notice Card: A clean info box below the ticket explaining clinic queue rules ("温馨提示：叫号2次未到将自动顺延2位，请留意大厅叫号屏幕").
Bottom action: A subtle secondary outline button "刷新排队状态" and "取消本次就诊".
```

---

#### 页面 5：先诊后付 · 费用清单与模拟支付页
* **布局结构**：
  1. **待支付倒计时与总额头部**：渐变暖橙/青色卡片，展示“待支付总金额 `¥268.00`”，关联就诊单号 `VIS-20261118-009` 及诊断结论摘要。
  2. **费用分类明细折叠卡片**：严格按财务表 `fin_bill_item` 分类展示：
     * `诊疗费`（专家门诊诊金 `¥20.00`）
     * `化验检查费`（血常规五分类 `¥80.00`、CRP 炎症检测 `¥60.00`）
     * `西药处方费`（速诺阿莫西林克拉维酸钾片 ×1盒 `¥68.00`、益生菌粉 ×1盒 `¥40.00`）
  3. **底部吸底结算栏**：勾选“模拟微信支付 / 模拟支付宝”，右侧高对比度“立即支付 ¥268.00”按钮（支付后解锁发药与化验执行权）。

* **AI 描述词（Prompt）**：
```text
Design a mobile medical billing and checkout screen (375x812px) illustrating a "Diagnose First, Pay Later" (先诊后付) workflow for a pet clinic app.
Top Summary Banner: A clean white-and-teal header card showing bill status badge "待缴费" in orange (#F59E0B), total amount "¥268.00" in large tabular bold digits, pet info "豆豆 · 1号内科诊室", and diagnosis "诊断：细菌性肠胃炎".
Itemized Bill Card: A structured white rounded card (16px radius) broken down into clear medical categories with subtle dividers:
- Category 1 "诊疗费用": "普通门诊诊金 x1" — "¥20.00"
- Category 2 "化验检查": "五分类血常规 x1" — "¥80.00", "犬C反应蛋白(CRP) x1" — "¥60.00"
- Category 3 "电子处方药品": "阿莫西林克拉维酸钾片 x1盒" — "¥68.00", "宠物复合益生菌 x1盒" — "¥40.00"
Payment Method Card: White card with radio selection for "微信模拟支付" (selected with teal checkmark) and "支付宝模拟支付".
Bottom Sticky Checkout Bar: Displays "合计：¥268.00" on the left and a prominent rounded CTA button "确认支付" in warm amber/teal on the right, with a micro-caption "支付后自动推送至药房配药".
```

---

## 三、 PC 医护工作台（Vue 3 + Element Plus）布局与 AI 描述词

### 3.1 PC 工作台全局架构规范
* **视口基准**：`1440px × 900px`（兼容 `1920px × 1080px` 宽屏自适应）。
* **整体框架**：
  * **左侧极简导航栏（宽度 `64px` 或 `200px` 可折叠）**：深石板蓝 `#0F172A` 或纯白侧边栏，按角色动态渲染菜单（工作台概览、分诊签到、叫号中心、门诊接诊、收费结账、检验报告）。
  * **顶部状态通栏（高度 `56px`）**：左侧面包屑与当前诊室状态切换器（如 `🟢 1号内科诊室 · 接诊中`）；右侧快捷搜索框（支持手机号/宠物名/预约码全局检索）与医生头像。

---

### 3.2 核心页面布局与 AI 描述词

#### 页面 6：前台分诊签到与 3 诊室队列调度中心
* **布局结构**：
  * **左右分栏（左侧 `360px` 签到核销台 + 右侧自适应 `3 诊室并行队列看板`）**。
  * **左侧签到核销台**：预约码/手机号输入框 + “扫码核销”按钮；检索出的预约信息卡片（宠物主、宠物名、预约时段、迟到状态自动判定标签，如 `按时到店` / `迟到10分钟-排时段末` / `超时降级`）；底部“确认签到并生成号票”按钮；下方附带“现场无预约加号”快捷入口。
  * **右侧 3 诊室并行队列看板**：横向 3 列泳道卡片，分别对应 `1号内科诊室`、`2号外科诊室`、`3号疫苗保健室`。每列顶部显示当前正在就诊患者，中部显示候诊队列列表（含票号、宠物名、状态标签），底部折叠区显示“已过号列表”并提供一键“重新排队激活”按钮。

* **AI 描述词（Prompt）**：
```text
Design an enterprise desktop medical triage & queue dispatch workbench (1440x900px) using Vue 3 + Element Plus design aesthetics, with a cool-gray canvas (#F4F6F9), crisp white cards (#FFFFFF), 8px border radius, and medical teal (#0D9488) primary accents.
Left Sidebar (200px): Clean white navigation with active item "分诊签到与调度" highlighted in soft teal (#F0FDFA) with a left teal indicator bar.
Top Header (56px): Title "前台分诊签到中心", global quick search input "输入手机号 / 预约码 / 宠物名", and nurse profile on the right.
Main Workspace (Split Layout):
- Left Panel (380px width): "到店签到核销" card. Features an input box with "扫码/检索" button, a verified appointment result card showing "预约人：张先生 (138****5678)", "宠物：豆豆 (柯基)", "预约时段：09:30-10:00", a green badge "准时到店 · 优先入队", and a full-width primary teal button "确认签到并打印号票". Below it, a secondary section "现场临时挂号".
- Right Area (3-Column Kanban Board): Three equal-width clinic room columns side by side: "1号内科诊室 (李明)", "2号外科诊室 (王芳)", "3号疫苗保健室 (陈晨)". Each column features a highlighted "当前就诊: A002 奶糖" banner at the top, followed by a scrollable waiting ticket list ("A003 豆豆 - 候诊中", "A004 招财 - 预约优先") with action buttons ("优先", "作废"), and a bottom collapsible red-tinted section "已过号 (1)" with a "重新激活" button.
```

---

#### 页面 7：门诊接诊工作台（核心三栏式临床界面）
* **布局结构（经典 HIS/EMR 三栏式人因布局）**：
  * **左栏（宽度 `260px` · 本诊室患者队列）**：顶部“呼叫下一位”超大醒目主按钮 + “再次呼叫 / 标记过号”辅助按钮；下方列表展示`就诊中`、`候诊中`、`已过号`患者卡片，点击切换当前接诊上下文。
  * **中栏（自适应核心区 · 结构化电子病历与开单）**：
    * 顶部患者体征横幅：宠物头像、名称、品种、年龄、性别、**红色醒目过敏史标签**；右侧**必填实时体重输入框**（`本次体重：[ 11.40 ] kg`，带历史对比提示 `上次 11.05kg`）。
    * 病历表单区：结构化文本域与快捷模板插入按钮，包含**主诉（必填）**、现病史、**体格检查（必填）**、**初步诊断（必填，支持 ICD/常见病字典多选）**、医嘱建议及**建议复诊周期选择器**（如 `7天后复查`）。
    * 底部固定操作栏：`保存草稿`、`+ 开立处方/检查`（唤起右侧抽屉）、`确认提交并生成账单`（提示提交后病历冻结只读，仅支持追加记录）。
  * **右栏（宽度 `320px` · 宠物全生命周期时间线与历史记录）**：Tab 切换 `历史病历时间线` | `成长体重曲线` | `疫苗免疫记录`。时间线按日期倒序展示历次就诊摘要，支持点击展开查看历史用药与检查报告。

* **AI 描述词（Prompt）**：
```text
Design an enterprise veterinary outpatient doctor workbench (EMR System, 1440x900px) styled with Element Plus clean UI components, medical teal (#0D9488) accents, and high clinical information density on a #F4F6F9 background.
Top Bar: Clinic status indicator "🟢 1号内科诊室 · 李明医生", current patient badge "正在接诊：A003 豆豆", and quick action buttons.
3-Column Clinical Workspace:
1. Left Column (260px - Patient Queue): Top prominent teal button "📢 呼叫下一位 (A004)" paired with secondary buttons "重呼" and "过号". Below is a compact list of waiting pets showing ticket number, pet name, breed, and status badges ("就诊中", "候诊中").
2. Center Column (Flexible Main EMR Form):
   - Patient Banner: Displays "豆豆 | 柯基 | 公(已绝育) | 2岁3月", a bright red allergy alert tag "⚠️ 过敏史：青霉素", and a mandatory highlighted numeric input field "本次体重(必填): [ 11.40 ] kg" (with hint "上次: 11.05kg").
   - Structured Medical Record Form: Clean white form card with template quick-fill chips. Fields include "主诉 *" (textarea), "体格检查 *" (T: 38.6℃, P: 110次/分, R: 24次/分), "临床诊断 *" (multi-select tags: "急性细菌性肠胃炎"), "治疗医嘱", and "建议复诊日期" date picker.
   - Sticky Footer Bar: "暂存草稿", secondary button "+ 开立处方与检验项目", and primary button "提交病历并生成收费单".
3. Right Column (320px - Patient Longitudinal Timeline): Tabs for "历史病历", "体重曲线", "疫苗记录". Displays a vertical timeline of past visits with dates, diagnoses, and expandable prescription tags.
```

---

#### 页面 8：电子处方与化验开单抽屉（Drawer）
* **布局结构**：
  * 从门诊接诊工作台右侧滑出（宽度 `760px`），遮罩底层，保持上下文不丢失。
  * **顶部诊断关联栏**：自动绑定当前病历诊断（体现“开具处方必须关联明确诊断”规则）。
  * **双 Tab 切换**：`药品处方开立` | `化验与影像检查`。
  * **药品检索与明细编辑表格**：顶部搜索框支持拼音首字母/药品名检索（显示库存余量与单价）；下方可编辑表格列包含：`药品名称`、`规格`、`单次剂量(联动体重参考)`、`给药途径(口服/皮下注射)`、`频次(BID/TID)`、`天数`、`总量`、`小计金额`、`删除`。
  * **底部实时汇总结算条**：展示“处方总计：`¥108.00` | 检查总计：`¥140.00` | 本次开单合计：`¥248.00`”，右侧“确认开单并同步收费单”按钮。

* **AI 描述词（Prompt）**：
```text
Design an enterprise right-side slide-over drawer (760px wide) inside a veterinary EMR desktop interface for creating electronic prescriptions and lab exam orders, using Element Plus table and form aesthetics.
Drawer Header: Title "开立电子处方与检验申请", linked diagnosis pill "关联诊断：急性细菌性肠胃炎", and close icon.
Tabs: "药品处方 (2)" (active in teal #0D9488) and "化验检查 (2)".
Search Bar: Quick drug search input "输入药品名称或拼音首字母检索 (如: 速诺 / SN)..." with stock indicator.
Editable Prescription Table: Crisp bordered table with tabular numbers. Columns: "药品名称", "规格", "用法途径" (dropdown: 口服), "频次" (dropdown: 每日2次 BID), "天数" (numeric stepper: 5), "数量" (1盒), "单价" (¥68.00), "小计" (¥68.00), and delete icon. Includes a subtle clinical dosage helper tip based on pet weight (11.4kg).
Drawer Footer: Light gray summary bar showing "药品费: ¥108.00 + 检查费: ¥140.00 = 本次开单合计: ¥248.00" in bold tabular digits, with a primary teal button "确认生成处方与账单".
```

---

## 四、 PC 运营管理后台（Admin）布局与 AI 描述词

### 4.1 管理端视觉与布局规范
* **数据可视化风格**：采用统一 ECharts 配色方案（主青 `#0D9488`、辅助蓝 `#3B82F6`、暖琥珀 `#F59E0B`、浅青填充渐变），图表去网格线噪点，突出关键数据标签。

---

### 4.2 核心页面布局与 AI 描述词

#### 页面 9：院长经营分析数据看板
* **布局结构**：
  1. **顶部时间筛选通栏**：支持切换 `今日`、`近7天`、`本月`、`自定义日期区间` + “导出经营报表”按钮。
  2. **第一行 · 4 张核心 KPI 指标卡**：`门诊总接诊量（48 例 / 环比 +12.5%）`、`今日营业总收入（¥14,820.00 / 环比 +8.3%）`、`平均客单价（¥308.75）`、`30日客户复诊率（64.2%）`。每张卡片内嵌迷你折线微图（Sparkline）。
  3. **第二行 · 双栏图表区（7:5 比例）**：
     * 左侧：近 30 日门诊量与营收趋势双轴组合图（柱状图展示门诊人次，平滑折线展示营收金额）。
     * 右侧：各科室营收与接诊占比环形图（内科 48%、外科 24%、疫苗保健 28%）。
  4. **第三行 · 医生工作量与满意度排行表**：展示全院医生接诊数、处方合规率、平均候诊时长及宠主星级评价均分。

* **AI 描述词（Prompt）**：
```text
Design an enterprise executive analytics dashboard (1440x900px) for a veterinary clinic director using Vue 3 + Element Plus and ECharts visualizations, featuring a clean white-and-cool-gray (#F4F6F9) layout with medical teal (#0D9488) and warm amber (#F59E0B) chart accents.
Top Filter Bar: Page title "院长经营数据看板", segmented date filter ("今日", "近7日", "本月" active), and an "导出报表" button.
Row 1 (4 KPI Cards):
- Card 1: "今日门诊量" — "48 例", green badge "↑ 12.5% 较昨日", mini teal sparkline.
- Card 2: "门诊总营收" — "¥14,820.00", green badge "↑ 8.3% 较昨日", mini amber sparkline.
- Card 3: "平均客单价" — "¥308.75", neutral badge "持平", mini blue sparkline.
- Card 4: "客户复诊率" — "64.2%", green badge "↑ 3.1%", mini teal sparkline.
Row 2 (Charts Grid - 60% / 40% split):
- Left Chart Card: "近30日门诊量与营收趋势" dual-axis ECharts combo chart (teal bars for visit volume, smooth amber line for revenue).
- Right Chart Card: "科室营收结构占比" ECharts donut chart showing "内科 (48%)", "疫苗保健 (28%)", "外科 (24%)" with center total label.
Row 3 (Data Table Card): "医生接诊效能与满意度排行" clean Element Plus table displaying doctor name, department, completed visits, average waiting time, and 5-star customer rating score.
```

---

#### 页面 10：医生出诊排班与时段号源矩阵
* **布局结构**：
  1. **顶部操作栏**：周次切换器（`< 上一周 | 2026年11月16日 - 11月22日 | 下一周 >`）、科室筛选下拉框、右上角“批量复制上周排班”与“新增排班”按钮。
  2. **二维周视图排班矩阵表格（核心组件）**：
     * 纵轴：按科室分组的医生列表（头像 + 姓名 + 职称）。
     * 横轴：周一至周日 7 列日期表头。
     * 单元格状态：已排班显示青色时段标签（如 `08:30-17:30 · 总号源36 / 已约24`），点击单元格弹出“30分钟时段号源容量微调弹窗”；未排班显示浅灰 `+ 添加排班`。

* **AI 描述词（Prompt）**：
```text
Design an enterprise weekly doctor scheduling & slot capacity matrix page (1440x900px) in Element Plus style for a veterinary clinic admin system.
Header Toolbar: Title "医生出诊排班管理", week navigator "< 上一周 | 2026-11-16 至 11-22 | 下一周 >", department dropdown "全部科室", and action buttons "一键复制上周排班" and "+ 批量排班" in teal (#0D9488).
Main Weekly Matrix Table: Clean bordered grid table.
- Left Sticky Column: Doctor info ("李明 · 内科主任", "王芳 · 外科主治", "陈晨 · 保健医师").
- Columns: 7 days from "周一 (11-16)" to "周日 (11-22)".
- Schedule Cells: Scheduled shifts appear as structured soft-teal cards (#F0FDFA with #0D9488 left border) reading "全天班 08:30-17:30" and a slot progress pill "已约 24/36" in tabular numbers. Afternoon-only shifts appear in soft blue. Unscheduled cells show a subtle dashed "+ 排班" hover button.
- Include a floating clean modal dialog preview in the center-right titled "时段号源容量配置 (30分钟切片)" showing time slots ("08:30-09:00", "09:00-09:30") with numeric capacity steppers set to "2".
```

---

## 五、 公共候诊大厅电视大屏（`/screen`）布局与 AI 描述词

### 5.1 大屏人因工程与隐私安全规范
* **显示比例**：`1920px × 1080px`（16:9 横屏，适配诊所大厅 55~75 寸智能电视或投影仪，全屏无浏览器地址栏）。
* **远距离高对比度设计**：采用深色高对比背景 `#0B1120`，确保在 5~10 米外的候诊座椅上依然清晰可读、不刺眼。
* **强制隐私脱敏规则（核心合规红线）**：
  * **严禁显示**宠物主全名、手机号、家庭住址或病历诊断隐私。
  * **严格展示格式**：`叫号票号（如 A003）` + `脱敏宠物昵称（如 豆* / 可**）` + `对应诊室号`。
* **网络状态感知**：右上角设置极简状态指示点（`🟢 实时同步中` 表示 WebSocket 正常；降级为轮询时平滑切换，画面不闪烁）。

---

### 5.2 候诊大屏布局与 AI 描述词

#### 页面 11：候诊大厅 3 诊室实时叫号电视大屏（`/screen`）
* **布局结构**：
  1. **顶部品牌与时间通栏（高度 `96px`）**：左侧医院 Logo + “小萌宠门诊 · 智慧门诊候诊中心”；右侧超大实时数字时钟（`2026年11月18日 星期三 10:24:35`）与 WebSocket 连接状态指示灯。
  2. **中部 3 诊室并行大卡（核心视觉区 · 3 等分横向卡片）**：
     * **左卡**：`1号内科诊室`（主治：李明医生）
     * **中卡**：`2号外科诊室`（主治：王芳医生）
     * **右卡**：`3号疫苗保健室`（主治：陈晨医生）
     * **每张诊室卡内部结构**：
       * **顶部（45% 高度 · 正在就诊/当前呼叫高亮区）**：琥珀金边框与发光背景，超大字号显示 `A003` 与脱敏宠物名 `豆*`，状态标签 `请进入诊室就诊`。
       * **底部（55% 高度 · 下一位候诊队列）**：清晰列出接下来 4 位候诊号码（如 `A004 奶*`、`A005 招*`、`A006 团*`），首行标注“请准备”。
  3. **底部过号提示与温馨公告滚动条（高度 `72px`）**：左侧醒目红色标签 `过号提醒`（展示当前过号号码如 `A001 球*（请至前台重新排队）`）；右侧柔和滚动播放就诊须知（“先就诊后缴费 · 支持手机端查看候诊进度与电子病历”）。

* **AI 描述词（Prompt）**：
```text
Design a full-screen 16:9 widescreen digital signage TV display (1920x1080px) for a modern veterinary hospital waiting room (/screen route), designed for 5-10 meter viewing distance with high contrast and strict privacy masking.
Visual Theme: Deep midnight navy-slate background (#0B1120) with elevated slate cards (#1E293B), subtle 1px borders (#334155), glowing medical cyan (#2DD4BF), and high-visibility amber-gold (#FBBF24) for active calls.
Layout Structure:
1. Top Header Bar (96px): Left displays hospital logo and title "小萌宠门诊 · 门诊实时候诊叫号屏". Right displays a large digital clock "10:24:35 | 2026-11-18 星期三" in tabular numbers and a tiny green live-sync dot.
2. Center 3-Column Clinic Room Grid (3 equal tall cards side by side):
   - Card 1: Header "1号内科诊室 · 李明医生" in medical teal. Upper highlighted box shows active call in giant bold amber digits "A003" + masked pet name "豆*" + pulsing badge "正在呼叫 · 请进诊室". Lower section "候诊队列" lists next 4 masked patients: "A004  奶* (请准备)", "A005  招*", "A006  团*", "A007  皮*".
   - Card 2: Header "2号外科诊室 · 王芳医生". Active call "B002  黑*" in giant digits, followed by waiting queue "B003  花* (请准备)", "B004  大*".
   - Card 3: Header "3号疫苗保健室 · 陈晨医生". Active call "C005  米*" in giant digits, followed by waiting queue "C006  布* (请准备)", "C007  雪*".
   (Strictly NO owner full names or phone numbers displayed anywhere).
3. Bottom Ticker Bar (72px): Left red-tinted alert badge "过号提醒：A001 球* 请至前台重新排队". Right scrolling notice in clean white text: "温馨提示：本院实行先诊后付，扫描预约单二维码可在手机实时查看排队进度与电子病历。"
```

---

## 六、 跨 AI 工具落地使用指南

为最大化发挥本套描述词的工程价值，建议按以下方式投入使用：

1. **用于前端代码直接生成（v0.dev / Cursor / Bolt / Lovable）**：
   * 先将 **第一章（Design Tokens）** 作为全局上下文（System Context / `.cursorrules`）喂给 AI；
   * 再逐个复制对应页面的 **AI 描述词**，并补充技术栈约束（例如：`Use Vue 3 <script setup> + Element Plus + Tailwind CSS` 或 `Use uni-app Vue 3 syntax`），即可直接生成高还原度、组件结构清晰的页面源码。
2. **用于高保真设计稿生成（Figma AI / MasterGo AI / Motiff / 即时设计 AI）**：
   * 直接将英文 Prompt 段落粘贴至插件输入框，选择对应的画板尺寸（移动端选 `375×812`，PC 端选 `1440×900`，大屏选 `1920×1080`），生成后微调中文字体与间距即可用于项目评审与答辩演示。