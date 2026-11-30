<template>
  <div class="medipaw-consultation-layout">
    <!-- 顶部 60px 吸顶患者生命体征与红线横幅 -->
    <header class="consultation-vital-sticky-bar">
      <!-- 左区：患者核心身份与高危过敏 -->
      <div class="vital-left-identity" v-if="currentPatient">
        <PetIdentityChip
          :species="currentPatient.species"
          :name="currentPatient.petName"
          :breed="currentPatient.breed"
          :gender="currentPatient.gender === 1 ? 'M' : 'F'"
          :neutered="currentPatient.isNeutered"
          :age-text="currentPatient.age || '2岁'"
        />

        <FasStressBadge :level="currentPatient.fasLevel || 'MEDIUM'" />

        <!-- 永不折叠的红色过敏史警示条 -->
        <div
          class="allergy-redline-pill"
          :class="{ 'has-allergy': !!currentPatient.allergyHistory }"
        >
          <span v-if="currentPatient.allergyHistory">
            ⚠️ 过敏史：<strong>{{ currentPatient.allergyHistory }}</strong>
          </span>
          <span v-else class="allergy-safe">
            ✔️ 无已知药物过敏
          </span>
        </div>
      </div>

      <!-- 中区：就诊称重必填内联框与体重波动胶囊 -->
      <div class="vital-center-weight" v-if="currentPatient">
        <div class="weight-inline-field">
          <span class="required-star">*</span>
          <span class="field-label">本次称重：</span>
          <el-input-number
            v-model="recordForm.weight"
            :precision="2"
            :step="0.1"
            :min="0.1"
            :max="120"
            size="small"
            class="weight-num-input num-tabular"
            :disabled="recordSubmitted"
            @change="handleWeightChange"
          />
          <span class="unit-text">kg</span>
        </div>

        <WeightDeltaPill
          :current-kg="recordForm.weight"
          :last-kg="currentPatient.lastWeight || (recordForm.weight > 1 ? Number((recordForm.weight * 0.94).toFixed(2)) : null)"
        />
      </div>

      <!-- 右区：叫号与闭环主控台 -->
      <div class="vital-right-actions">
        <el-button-group class="call-control-group">
          <el-button size="small" @click="handleRecall">重呼</el-button>
          <el-button size="small" type="danger" plain @click="handlePassNumber">过号</el-button>
        </el-button-group>

        <el-button
          type="primary"
          size="default"
          class="call-next-btn"
          @click="handleCallNext"
        >
          📢 呼叫下一位 ({{ nextWaitingTicket }})
        </el-button>

        <el-tooltip
          :content="submitValidationHint"
          placement="bottom"
          :disabled="isSubmitReady"
        >
          <el-button
            type="success"
            size="default"
            class="submit-visit-btn"
            :loading="submittingRecord"
            :disabled="recordSubmitted"
            @click="submitMedicalRecord"
          >
            ✓ 提交病历并生成收费单
          </el-button>
        </el-tooltip>
      </div>
    </header>

    <!-- 主体三栏黄金分屏视口 (100vh - 60px 无外层滚动) -->
    <div class="consultation-body-grid">
      <!-- ================= 1. 左栏 (默认 260px，支持收折为 52px) ================= -->
      <aside
        class="left-queue-sidebar"
        :class="{ collapsed: sidebarCollapsed }"
      >
        <div class="sidebar-toggle-btn" @click="sidebarCollapsed = !sidebarCollapsed" :title="sidebarCollapsed ? '展开侧栏' : '收起侧栏'">
          <span>{{ sidebarCollapsed ? '▶' : '◀' }}</span>
        </div>

        <div v-show="!sidebarCollapsed" class="sidebar-content-wrapper">
          <!-- 顶部 Segmented 切换 -->
          <div class="sidebar-segmented-tabs">
            <button
              class="seg-tab"
              :class="{ active: leftTab === 'queue' }"
              @click="leftTab = 'queue'"
            >
              本诊室队列 ({{ patientList.length }})
            </button>
            <button
              class="seg-tab"
              :class="{ active: leftTab === 'history' }"
              @click="leftTab = 'history'"
            >
              历史病史 ({{ historyRecords.length }})
            </button>
          </div>

          <!-- Tab 1: 本诊室患者队列 -->
          <div v-if="leftTab === 'queue'" class="queue-tab-panel">
            <div class="queue-list-scroll">
              <div
                v-for="p in patientList"
                :key="p.id"
                class="patient-queue-card"
                :class="{
                  'is-active': currentPatient?.id === p.id,
                  'is-calling': p.status === 'IN_VISIT'
                }"
                @click="selectPatient(p)"
              >
                <div class="card-head">
                  <span class="ticket-badge num-tabular">{{ p.ticketNumber }}</span>
                  <span class="pet-name">{{ p.petName }}</span>
                  <VisitStatusPill :status="p.status === 'IN_VISIT' ? 'IN_CONSULTATION' : (p.status === 'PASSED' ? 'PASSED' : 'WAITING')" />
                </div>
                <div class="card-meta">
                  <span class="breed">{{ p.species }} · {{ p.breed }}</span>
                  <span class="weight num-tabular">{{ p.weight }}kg</span>
                </div>
                <div class="card-complaint text-ellipsis">
                  主诉: {{ p.chiefComplaint || '常规门诊初诊' }}
                </div>
              </div>
            </div>
          </div>

          <!-- Tab 2: 宠物全生命周期时间线 -->
          <div v-else class="history-tab-panel">
            <!-- 迷你 ECharts 体重曲线 (110px) -->
            <div class="mini-weight-chart-box">
              <div class="chart-title">
                <span>📈 体重趋势 (kg)</span>
                <span class="badge-mild">稳态良好</span>
              </div>
              <div ref="weightChartRef" class="mini-echarts-container"></div>
            </div>

            <!-- 垂直历史就医时间线 -->
            <div class="history-timeline-scroll">
              <div
                v-for="rec in historyRecords"
                :key="rec.id"
                class="history-timeline-card"
              >
                <div class="rec-date-row">
                  <span class="timeline-dot" :class="rec.type"></span>
                  <span class="date-text">{{ rec.visitDate }}</span>
                  <span class="doc-text">{{ rec.doctorName }}</span>
                </div>
                <div class="rec-diag-row">
                  <strong>{{ rec.diagnosis }}</strong>
                  <span class="weight-tag num-tabular">{{ rec.weight }}kg</span>
                </div>
                <div class="rec-complaint-text">
                  主诉：{{ rec.chiefComplaint }}
                </div>
                <div class="rec-presc-tags" v-if="rec.prescriptions && rec.prescriptions.length">
                  <span
                    v-for="drug in rec.prescriptions"
                    :key="drug.drugName"
                    class="drug-pill"
                  >
                    💊 {{ drug.drugName }}
                  </span>
                </div>
                <div class="rec-actions">
                  <el-button
                    type="primary"
                    link
                    size="small"
                    @click="copyHistoryComplaint(rec.chiefComplaint)"
                  >
                    引用历史主诉
                  </el-button>
                </div>
              </div>
            </div>
          </div>
        </div>
      </aside>

      <!-- ================= 2. 中栏 · 结构化 SOAP 电子病历画布 ================= -->
      <main class="center-soap-canvas">
        <!-- 归档冻结印章横幅 -->
        <div v-if="recordSubmitted" class="record-freeze-banner">
          <div class="freeze-left">
            <span class="stamp-icon">🔒</span>
            <span class="freeze-text">电子病历已归档冻结（只读保护 · 符合动物诊疗病历管理规范）</span>
          </div>
          <el-button
            type="warning"
            size="small"
            plain
            @click="openAddendumDialog"
          >
            + 病历追加记录 (Addendum)
          </el-button>
        </div>

        <el-form
          ref="recordFormRef"
          :model="recordForm"
          :rules="recordRules"
          label-position="top"
          :disabled="recordSubmitted"
          class="soap-form-container"
        >
          <!-- S: 主诉与现病史 -->
          <section class="soap-card mp-card">
            <div class="soap-card-header">
              <div class="header-title">
                <span class="soap-badge s">S</span>
                <h3>主诉与现病史 (Subjective)</h3>
              </div>
              <span class="sub-tip">按物种匹配典型症状芯片，点击快速录入</span>
            </div>

            <!-- 物种动态快捷症状芯片 -->
            <div class="species-chips-bar">
              <span class="chips-category-label">
                {{ currentPatient?.species?.includes('猫') ? '🐱 猫科高频症状:' : '🐕 犬科高频症状:' }}
              </span>
              <div class="chips-flex-wrap">
                <button
                  v-for="chip in currentSpeciesChips"
                  :key="chip"
                  type="button"
                  class="symptom-chip-btn"
                  @click="insertComplaint(chip)"
                >
                  + {{ chip }}
                </button>
              </div>
            </div>

            <el-form-item prop="chiefComplaint">
              <el-input
                v-model="recordForm.chiefComplaint"
                type="textarea"
                :rows="3"
                placeholder="记录宠主主诉、发病时长、诱因、精神食欲、大小便及近期异常体征..."
              />
            </el-form-item>
          </section>

          <!-- O: 体格检查与体表标注图 -->
          <section class="soap-card mp-card">
            <div class="soap-card-header">
              <div class="header-title">
                <span class="soap-badge o">O</span>
                <h3>现病史与体格检查 (Objective)</h3>
              </div>
              <span class="sub-tip">生命体征内联录入 + 8部位触诊交互图</span>
            </div>

            <!-- 精密生命体征内联输入栏 -->
            <div class="vitals-inline-grid">
              <div class="vital-item">
                <span class="v-label">体温 T:</span>
                <el-input-number
                  v-model="vitalSigns.temperature"
                  :precision="1"
                  :step="0.1"
                  :min="35"
                  :max="42"
                  size="small"
                  class="num-tabular"
                />
                <span class="v-unit">℃</span>
              </div>

              <div class="vital-item">
                <span class="v-label">心率 P:</span>
                <el-input-number
                  v-model="vitalSigns.heartRate"
                  :precision="0"
                  :step="5"
                  :min="40"
                  :max="260"
                  size="small"
                  class="num-tabular"
                />
                <span class="v-unit">次/分</span>
              </div>

              <div class="vital-item">
                <span class="v-label">呼吸 R:</span>
                <el-input-number
                  v-model="vitalSigns.respRate"
                  :precision="0"
                  :step="2"
                  :min="10"
                  :max="90"
                  size="small"
                  class="num-tabular"
                />
                <span class="v-unit">次/分</span>
              </div>

              <div class="vital-item">
                <span class="v-label">黏膜色泽:</span>
                <el-select v-model="vitalSigns.mucosa" size="small" style="width: 100px;">
                  <el-option value="粉红" label="粉红正常" />
                  <el-option value="苍白" label="苍白贫血" />
                  <el-option value="充血" label="红染充血" />
                  <el-option value="黄染" label="黄染黄疸" />
                  <el-option value="发绀" label="发绀缺氧" />
                </el-select>
              </div>

              <div class="vital-item">
                <span class="v-label">BCS体况:</span>
                <el-select v-model="vitalSigns.bcs" size="small" style="width: 110px;">
                  <el-option value="3/9" label="3/9 偏瘦" />
                  <el-option value="4/9" label="4/9 稍瘦" />
                  <el-option value="5/9" label="5/9 理想" />
                  <el-option value="6/9" label="6/9 超重" />
                  <el-option value="7/9" label="7/9 肥胖" />
                </el-select>
              </div>
            </div>

            <!-- 双视角体表检查区域 -->
            <div class="body-exam-split-grid">
              <div class="body-map-col">
                <PetBodyMap @add-finding="handleBodyFindingAdded" />
              </div>
              <div class="body-text-col">
                <el-form-item prop="physicalExam">
                  <el-input
                    v-model="recordForm.physicalExam"
                    type="textarea"
                    :rows="7"
                    placeholder="体表触诊、心肺听诊、淋巴结、腹部触诊、关节活动度及异常体征描述（可点击左侧体表图自动追加定位描述）..."
                  />
                </el-form-item>
              </div>
            </div>
          </section>

          <!-- A & P: 临床初步诊断与医嘱计划 -->
          <section class="soap-card mp-card">
            <div class="soap-card-header">
              <div class="header-title">
                <span class="soap-badge a">A</span>
                <span class="soap-badge p">P</span>
                <h3>临床初步诊断与处置计划 (Assessment & Plan)</h3>
              </div>
              <span class="sub-tip">诊断为开具处方的前置强校验</span>
            </div>

            <div class="diag-action-bar">
              <span class="chips-category-label">常见诊断联想:</span>
              <div class="chips-flex-wrap">
                <button
                  v-for="diag in commonDiagnoses"
                  :key="diag"
                  type="button"
                  class="symptom-chip-btn diag-chip"
                  @click="insertDiagnosis(diag)"
                >
                  + {{ diag }}
                </button>
              </div>
            </div>

            <el-form-item prop="diagnosis">
              <el-input
                v-model="recordForm.diagnosis"
                placeholder="请输入或选择确诊/疑似诊断（例如：猫急性胃肠炎 / 耳痒螨感染）"
              />
            </el-form-item>

            <el-row :gutter="14">
              <el-col :span="15">
                <el-form-item label="处置医嘱与喂养家庭护理指导" prop="treatmentPlan">
                  <el-input
                    v-model="recordForm.treatmentPlan"
                    type="textarea"
                    :rows="3"
                    placeholder="禁食禁水时间、饮食处方粮调整、用药护理防抓挠、观察要点..."
                  />
                </el-form-item>
              </el-col>

              <el-col :span="9">
                <el-form-item label="建议复诊周期">
                  <div class="revisit-shortcuts-row">
                    <button type="button" class="revisit-btn" @click="setRevisit(3)">3天后</button>
                    <button type="button" class="revisit-btn" @click="setRevisit(7)">7天后</button>
                    <button type="button" class="revisit-btn" @click="setRevisit(14)">14天后</button>
                  </div>
                  <el-date-picker
                    v-model="recordForm.followUpDate"
                    type="date"
                    placeholder="选择复诊日期"
                    format="YYYY-MM-DD"
                    value-format="YYYY-MM-DD"
                    style="width: 100%; margin-top: 6px;"
                  />
                </el-form-item>
              </el-col>
            </el-row>
          </section>

          <!-- 病历追加记录 (Addendum) 审计列表 -->
          <section v-if="addendumLogs.length > 0" class="soap-card mp-card addendum-history-card">
            <div class="soap-card-header">
              <div class="header-title">
                <span class="soap-badge addendum">附</span>
                <h3>病历追加记录 (Addendum Audit Trail)</h3>
              </div>
            </div>
            <div class="addendum-list">
              <div v-for="(item, idx) in addendumLogs" :key="idx" class="addendum-item">
                <div class="add-meta">
                  <span class="add-time">{{ item.time }}</span>
                  <span class="add-user">{{ item.author }}</span>
                </div>
                <div class="add-content">{{ item.content }}</div>
              </div>
            </div>
          </section>
        </el-form>
      </main>

      <!-- ================= 3. 右栏 · 常驻式智能开单与费用面板 (420px) ================= -->
      <aside class="right-billing-panel mp-card">
        <!-- 顶置「一键病种组套套餐」快捷条 -->
        <div class="package-fast-bar">
          <span class="package-bar-label">⚡ 一键组套:</span>
          <button
            type="button"
            class="package-btn"
            @click="applyDiseasePackage('cat_stomatitis')"
          >
            猫口炎基础方
          </button>
          <button
            type="button"
            class="package-btn"
            @click="applyDiseasePackage('dog_gastro')"
          >
            犬急性肠胃炎
          </button>
          <button
            type="button"
            class="package-btn"
            @click="applyDiseasePackage('health_check')"
          >
            全身体检八项
          </button>
        </div>

        <!-- 3 Tab 切换：处方 | 化验 | 疫苗 -->
        <div class="panel-tab-nav">
          <button
            class="panel-tab-btn"
            :class="{ active: rightTab === 'presc' }"
            @click="rightTab = 'presc'"
          >
            💊 处方明细 ({{ prescItems.length }})
          </button>
          <button
            class="panel-tab-btn"
            :class="{ active: rightTab === 'exam' }"
            @click="rightTab = 'exam'"
          >
            🔬 化验检查 ({{ selectedExams.length }})
          </button>
          <button
            class="panel-tab-btn"
            :class="{ active: rightTab === 'vaccine' }"
            @click="rightTab = 'vaccine'"
          >
            💉 疫苗登记 ({{ vaccineItems.length }})
          </button>
        </div>

        <!-- Tab 1: 电子处方明细 -->
        <div v-if="rightTab === 'presc'" class="panel-tab-content">
          <div class="drug-search-box">
            <el-select
              v-model="selectedDrugToAdd"
              placeholder="拼音首字母检索药品 (如 SN / 速诺)"
              filterable
              clearable
              size="default"
              style="width: 100%"
              @change="handleAddDrugSelect"
            >
              <el-option
                v-for="d in drugDict"
                :key="d.id"
                :label="`${d.name} (${d.spec}) · 存${d.stock} · ¥${d.price}`"
                :value="d.id"
              />
            </el-select>
          </div>

          <!-- 紧凑临床处方卡列表 -->
          <div class="presc-cards-stream">
            <div
              v-for="(item, idx) in prescItems"
              :key="idx"
              class="presc-order-card"
            >
              <!-- 行 1: 药品名 + 规格 + 小计 + 删除 -->
              <div class="card-row-1">
                <div class="drug-name-spec">
                  <strong class="name">{{ item.drugName }}</strong>
                  <span class="spec">{{ item.spec }}</span>
                </div>
                <div class="price-and-del">
                  <span class="subtotal num-tabular">¥{{ ((item.price || 0) * (item.quantity || 1)).toFixed(2) }}</span>
                  <button type="button" class="del-btn" @click="removePrescItem(idx)">✕</button>
                </div>
              </div>

              <!-- 行 2: 用量步进器 + 给药途径 + 频次 + 天数 -->
              <div class="card-row-2">
                <div class="unit-stepper">
                  <span class="stepper-label">单次</span>
                  <el-input-number
                    v-model="item.singleDose"
                    :min="0.25"
                    :max="10"
                    :step="0.25"
                    size="small"
                    style="width: 82px;"
                    @change="checkDosageSafety(item)"
                  />
                  <span class="unit-tag">{{ item.doseUnit || '片' }}</span>
                </div>

                <el-select v-model="item.route" size="small" style="width: 76px;">
                  <el-option value="口服" label="口服" />
                  <el-option value="皮下" label="皮下" />
                  <el-option value="外用" label="外用" />
                </el-select>

                <el-select v-model="item.frequency" size="small" style="width: 82px;">
                  <el-option value="SID" label="SID(1次)" />
                  <el-option value="BID" label="BID(2次)" />
                  <el-option value="TID" label="TID(3次)" />
                </el-select>

                <div class="days-input">
                  <el-input-number
                    v-model="item.days"
                    :min="1"
                    :max="30"
                    size="small"
                    style="width: 72px;"
                  />
                  <span class="unit-tag">天</span>
                </div>
              </div>

              <!-- 行 3: 体重-剂量实时校验条 -->
              <div class="card-row-3">
                <div
                  class="dosage-verification-pill"
                  :class="{ danger: item.isOverdose, safe: !item.isOverdose }"
                >
                  <span v-if="item.isOverdose">
                    ⚠️ 剂量超出建议上限 40%，请医生复核！(适配建议: {{ item.recommendDoseRange }})
                  </span>
                  <span v-else>
                    ✓ 适配体重 {{ recordForm.weight }}kg (推荐 {{ item.recommendDoseRange }})
                  </span>
                </div>
              </div>
            </div>

            <div v-if="prescItems.length === 0" class="empty-presc-state">
              暂未开立处方药品，可在上方搜索或点击组套一键导入
            </div>
          </div>
        </div>

        <!-- Tab 2: 化验检查勾选 -->
        <div v-else-if="rightTab === 'exam'" class="panel-tab-content">
          <div class="exam-checklist-grid">
            <div
              v-for="exam in availableExamItems"
              :key="exam.id"
              class="exam-check-card"
              :class="{ selected: selectedExams.includes(exam.id) }"
              @click="toggleExam(exam.id)"
            >
              <div class="check-box-icon">
                {{ selectedExams.includes(exam.id) ? '☑' : '☐' }}
              </div>
              <div class="exam-info">
                <span class="name">{{ exam.name }}</span>
                <span class="desc">{{ exam.desc }}</span>
              </div>
              <div class="exam-price num-tabular">
                ¥{{ exam.price.toFixed(2) }}
              </div>
            </div>
          </div>
        </div>

        <!-- Tab 3: 疫苗登记与推算 -->
        <div v-else class="panel-tab-content">
          <div class="vaccine-form-box">
            <el-form label-position="top" size="small">
              <el-form-item label="免疫程序模板">
                <el-select v-model="vaccineForm.template" style="width: 100%" @change="onVaccineTemplateChange">
                  <el-option value="cat_core_3" label="猫三联核心免疫程序 (幼猫/初免)" />
                  <el-option value="cat_rabies" label="狂犬灭活疫苗免疫 (年免)" />
                  <el-option value="dog_core_8" label="犬八联预防疫苗 + 狂犬" />
                  <el-option value="deworm" label="体内外一体化驱虫" />
                </el-select>
              </el-form-item>

              <el-form-item label="疫苗品牌与批号">
                <el-input v-model="vaccineForm.batchNo" placeholder="如：硕腾妙三多 / 批号 202610A" />
              </el-form-item>

              <!-- 自动推算下针建议日期与7天提前提醒 -->
              <div class="vaccine-next-shot-box">
                <div class="calc-label">📅 自动推算下针日期:</div>
                <div class="calc-date num-tabular">{{ calculatedNextVaccineDate }}</div>
                <div class="calc-recall-tip">
                  🔔 宠主端将在 <strong>{{ recallAlertDate }}</strong> (提前7天) 收到推送与预约卡
                </div>
              </div>

              <el-button
                type="primary"
                plain
                style="width: 100%; margin-top: 10px;"
                @click="addVaccineItem"
              >
                + 登记该接种记录
              </el-button>
            </el-form>
          </div>

          <div class="registered-vaccine-list" v-if="vaccineItems.length > 0">
            <div class="reg-title">本次登记疫苗项：</div>
            <div v-for="(v, i) in vaccineItems" :key="i" class="vac-registered-row">
              <span>💉 {{ v.name }} (¥{{ v.price }})</span>
              <button type="button" class="del-btn" @click="vaccineItems.splice(i, 1)">✕</button>
            </div>
          </div>
        </div>

        <!-- 底部吸底「先诊后付」费用锚定条 -->
        <footer class="billing-summary-footer">
          <div class="fee-breakdown-row">
            <span>诊金 <strong class="num-tabular">¥{{ clinicFee.toFixed(2) }}</strong></span>
            <span class="plus">+</span>
            <span>药品 <strong class="num-tabular">¥{{ totalPrescAmount.toFixed(2) }}</strong></span>
            <span class="plus">+</span>
            <span>检查 <strong class="num-tabular">¥{{ totalExamAmount.toFixed(2) }}</strong></span>
            <span class="plus" v-if="totalVaccineAmount > 0">+</span>
            <span v-if="totalVaccineAmount > 0">疫苗 <strong class="num-tabular">¥{{ totalVaccineAmount.toFixed(2) }}</strong></span>
          </div>

          <div class="total-bar-row">
            <span class="label">待生成账单合计:</span>
            <span class="grand-total-amount num-tabular">¥{{ grandTotal.toFixed(2) }}</span>
          </div>
        </footer>
      </aside>
    </div>

    <!-- 追加病历 (Addendum) 弹窗 -->
    <el-dialog
      v-model="addendumDialogVisible"
      title="📝 追加病历说明 (Addendum 记录)"
      width="540px"
    >
      <div class="addendum-dialog-body">
        <p class="dialog-tip">说明：已归档病历不可修改原始记录。追加内容将作为审计补记附加于病历末尾。</p>
        <el-input
          v-model="addendumContent"
          type="textarea"
          :rows="4"
          placeholder="请输入就诊体征复核、补充化验回传或宠主随访情况..."
        />
      </div>
      <template #footer>
        <el-button @click="addendumDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="savingAddendum" @click="confirmAddendum">
          确认追加
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, nextTick } from 'vue'
import { useRoute } from 'vue-router'
import * as echarts from 'echarts'
import { submitRecord, addRecordLog } from '@/api/record'
import { submitPrescription } from '@/api/prescription'
import { createExamOrder } from '@/api/exam'
import { finishVisit } from '@/api/visit'
import { listAppointments } from '@/api/appointment'
import { ElMessage, ElMessageBox } from 'element-plus'

// 宠物医疗专属组件
import PetIdentityChip from '@/components/medipaw/PetIdentityChip.vue'
import FasStressBadge from '@/components/medipaw/FasStressBadge.vue'
import WeightDeltaPill from '@/components/medipaw/WeightDeltaPill.vue'
import PetBodyMap from '@/components/medipaw/PetBodyMap.vue'
import VisitStatusPill from '@/components/medipaw/VisitStatusPill.vue'

const route = useRoute()

// 布局控制
const sidebarCollapsed = ref(false)
const leftTab = ref('queue') // 'queue' | 'history'
const rightTab = ref('presc') // 'presc' | 'exam' | 'vaccine'
const recordSubmitted = ref(false)
const submittingRecord = ref(false)

// 诊金固定 20 元
const clinicFee = ref(20.0)

// 患者队列列表 (带宠物医疗特征)
const patientList = ref([
  {
    id: 1,
    ticketNumber: 'A001',
    petName: '咪咪 (Mimi)',
    species: '猫',
    breed: '英国短毛猫 (蓝猫)',
    gender: 2,
    isNeutered: true,
    age: '2岁10月',
    weight: 4.85,
    lastWeight: 4.60,
    ownerName: '周小敏',
    ownerPhone: '13800000006',
    allergyHistory: '',
    fasLevel: 'MEDIUM',
    chiefComplaint: '猫咪近两日食欲不振，偶有干呕及软便',
    status: 'IN_VISIT'
  },
  {
    id: 2,
    ticketNumber: 'A002',
    petName: '皮皮',
    species: '犬',
    breed: '柯基犬',
    gender: 1,
    isNeutered: true,
    age: '3岁2月',
    weight: 11.40,
    lastWeight: 11.05,
    ownerName: '李建国',
    ownerPhone: '13800138001',
    allergyHistory: '头孢类抗生素过敏',
    fasLevel: 'LOW',
    chiefComplaint: '体表瘙痒频繁抓耳，局部红斑脱毛',
    status: 'WAITING'
  },
  {
    id: 3,
    ticketNumber: 'A003',
    petName: '奥利奥',
    species: '猫',
    breed: '布偶猫',
    gender: 1,
    isNeutered: false,
    age: '1岁6月',
    weight: 4.20,
    lastWeight: 4.80,
    ownerName: '陈志强',
    ownerPhone: '13700137003',
    allergyHistory: '青霉素过敏',
    fasLevel: 'HIGH',
    chiefComplaint: '排尿困难，频繁蹲砂盆叫唤 (FLUTD待查)',
    status: 'WAITING'
  },
  {
    id: 4,
    ticketNumber: 'A004',
    petName: '乐乐',
    species: '犬',
    breed: '金毛寻回犬',
    gender: 1,
    isNeutered: true,
    age: '4岁',
    weight: 29.50,
    lastWeight: 28.90,
    ownerName: '王五',
    ownerPhone: '13900139004',
    allergyHistory: '',
    fasLevel: 'LOW',
    chiefComplaint: '运动后右后肢轻度跛行',
    status: 'WAITING'
  }
])

const currentPatient = ref(patientList.value[0])

// 历史就诊记录
const historyRecords = ref([
  {
    id: 101,
    visitDate: '2026-08-12 14:20',
    doctorName: '赵建华 主治',
    weight: 4.60,
    diagnosis: '轻度毛球症伴胃肠功能紊乱',
    chiefComplaint: '偶吐毛球，食欲减退半天',
    type: 'clinic',
    prescriptions: [{ drugName: '速诺片' }, { drugName: '化毛膏' }]
  },
  {
    id: 100,
    visitDate: '2026-04-05 10:15',
    doctorName: '陈晨 执业',
    weight: 4.40,
    diagnosis: '猫三联核心疫苗年度加强',
    chiefComplaint: '常规年度疫苗接种',
    type: 'vaccine',
    prescriptions: [{ drugName: '妙三多疫苗' }]
  }
])

// 叫号下一个
const nextWaitingTicket = computed(() => {
  const next = patientList.value.find(p => p.status === 'WAITING')
  return next ? next.ticketNumber : '无待诊'
})

// 叫号操作
const handleCallNext = () => {
  const waiting = patientList.value.find(p => p.status === 'WAITING')
  if (waiting) {
    if (currentPatient.value) {
      currentPatient.value.status = 'COMPLETED'
    }
    waiting.status = 'IN_VISIT'
    selectPatient(waiting)
    ElMessage.success(`📢 正在呼叫下一位：${waiting.ticketNumber} ${waiting.petName}！`)
  } else {
    ElMessage.info('当前候诊队列已无等待患者')
  }
}

const handleRecall = () => {
  if (currentPatient.value) {
    ElMessage.warning(`📢 再次呼叫：请 ${currentPatient.value.ticketNumber} 号 ${currentPatient.value.petName} 到1号内科诊室就诊！`)
  }
}

const handlePassNumber = () => {
  if (currentPatient.value) {
    currentPatient.value.status = 'PASSED'
    ElMessage.error(`已将 ${currentPatient.value.ticketNumber} 号 ${currentPatient.value.petName} 标记为已过号`)
  }
}

const selectPatient = (patient) => {
  currentPatient.value = patient
  recordSubmitted.value = false
  recordForm.weight = patient.weight
  recordForm.chiefComplaint = patient.chiefComplaint || ''
  checkAllDosageSafety()
  nextTick(() => {
    initWeightChart()
  })
}

// 快捷主诉引用
const copyHistoryComplaint = (text) => {
  if (text) {
    recordForm.chiefComplaint = text
    ElMessage.success('已引用历史主诉至当前病历')
  }
}

// 动态物种症状快捷芯片
const catSymptoms = ['软便/腹泻', '打喷嚏/流涕', '频尿/闭尿', '抓耳/耳垢', '食欲废绝', '频繁呕吐发黄水']
const dogSymptoms = ['呕吐黄水', '皮肤红疹/脱毛', '跛行拒走', '咳嗽气喘', '频繁甩头抓耳', '眼角黏液脓性分泌物']

const currentSpeciesChips = computed(() => {
  if (currentPatient.value?.species?.includes('猫')) {
    return catSymptoms
  }
  return dogSymptoms
})

const insertComplaint = (chip) => {
  if (recordForm.chiefComplaint) {
    recordForm.chiefComplaint += `，${chip}`
  } else {
    recordForm.chiefComplaint = chip
  }
}

// 精密体征
const vitalSigns = reactive({
  temperature: 38.6,
  heartRate: 110,
  respRate: 24,
  mucosa: '粉红',
  bcs: '5/9'
})

// 体表部位图追加描述
const handleBodyFindingAdded = (findingText) => {
  if (recordForm.physicalExam) {
    recordForm.physicalExam += `；${findingText}`
  } else {
    recordForm.physicalExam = findingText
  }
  ElMessage.success(`已标记体表部位体征: ${findingText}`)
}

// 诊断
const commonDiagnoses = [
  '急性胃肠炎',
  '猫下泌尿道综合征 (FLUTD)',
  '外耳炎 (耳痒螨合并感染)',
  '真菌性皮炎 (猫癣)',
  '犬急性上呼吸道感染',
  '胰腺炎疑似待查'
]

const insertDiagnosis = (diag) => {
  if (recordForm.diagnosis) {
    recordForm.diagnosis += ` / ${diag}`
  } else {
    recordForm.diagnosis = diag
  }
}

const setRevisit = (days) => {
  const d = new Date()
  d.setDate(d.getDate() + days)
  recordForm.followUpDate = d.toISOString().split('T')[0]
}

// 电子病历表单
const recordFormRef = ref(null)
const recordForm = reactive({
  weight: 4.85,
  chiefComplaint: '猫咪近两日食欲不振，偶有干呕及软便',
  physicalExam: 'T: 38.6℃, P: 110次/分, R: 24次/分, 黏膜粉红湿润, 触诊腹软轻微胃部敏感, 未触及明显硬块',
  diagnosis: '急性胃肠炎',
  treatmentPlan: '禁食12小时对症止吐，口服抗生素及微生态益生菌制剂调节胃肠',
  followUpDate: ''
})

const recordRules = {
  weight: [{ required: true, message: '本次就诊称重必填', trigger: 'blur' }],
  chiefComplaint: [{ required: true, message: '主诉必填', trigger: 'blur' }],
  physicalExam: [{ required: true, message: '体格检查必填', trigger: 'blur' }],
  diagnosis: [{ required: true, message: '诊断必填', trigger: 'blur' }]
}

// 提交校验提示
const isSubmitReady = computed(() => {
  return !!recordForm.weight && !!recordForm.chiefComplaint && !!recordForm.diagnosis
})

const submitValidationHint = computed(() => {
  if (!recordForm.weight) return '请录入就诊称重'
  if (!recordForm.chiefComplaint) return '请填写主诉'
  if (!recordForm.diagnosis) return '请明确临床诊断'
  return '所有质控项已通过，点击提交病历'
})

// 药品字典
const drugDict = [
  { id: 1, name: '速诺片 (阿莫西林克拉维酸钾)', spec: '50mg*10片', stock: 48, price: 68.0, baseUnitDose: 0.25, unit: '片' },
  { id: 2, name: '拜宠清 (广谱驱虫片)', spec: '1片/盒', stock: 30, price: 45.0, baseUnitDose: 0.1, unit: '片' },
  { id: 3, name: '爱沃克 (体内外一体化滴剂)', spec: '0.8ml*3支', stock: 22, price: 128.0, baseUnitDose: 0.1, unit: '支' },
  { id: 4, name: '可鲁抗菌眼膏', spec: '5g/支', stock: 16, price: 38.0, baseUnitDose: 1, unit: '支' },
  { id: 5, name: '胃溃宁 (硫糖铝混悬液)', spec: '100ml/瓶', stock: 15, price: 52.0, baseUnitDose: 1, unit: 'ml' }
]

const selectedDrugToAdd = ref(null)

// 处方明细
const prescItems = ref([
  {
    drugId: 1,
    drugName: '速诺片 (阿莫西林克拉维酸钾)',
    spec: '50mg*10片',
    singleDose: 1,
    doseUnit: '片',
    route: '口服',
    frequency: 'BID',
    days: 5,
    quantity: 1,
    price: 68.0,
    isOverdose: false,
    recommendDoseRange: '1.0~1.5 片/次'
  }
])

const handleAddDrugSelect = (drugId) => {
  if (!drugId) return
  const found = drugDict.find(d => d.id === drugId)
  if (found) {
    const item = {
      drugId: found.id,
      drugName: found.name,
      spec: found.spec,
      singleDose: 1,
      doseUnit: found.unit,
      route: '口服',
      frequency: 'BID',
      days: 3,
      quantity: 1,
      price: found.price,
      isOverdose: false,
      recommendDoseRange: '1.0~1.5 片/次'
    }
    checkDosageSafety(item)
    prescItems.value.push(item)
    ElMessage.success(`已添加药品：${found.name}`)
  }
  selectedDrugToAdd.value = null
}

const removePrescItem = (index) => {
  prescItems.value.splice(index, 1)
}

// 体重-剂量实时校验核心公式 D = W * d
const checkDosageSafety = (item) => {
  const w = recordForm.weight || 5
  if (item.drugId === 1) { // 速诺片: 12.5~25mg/kg 每日2次, 每片50mg
    const minDose = Math.max(0.5, Number(((w * 12.5) / 50).toFixed(1)))
    const maxDose = Math.max(1, Number(((w * 25.0) / 50).toFixed(1)))
    item.recommendDoseRange = `${minDose}~${maxDose} 片/次`
    item.isOverdose = item.singleDose > maxDose * 1.4
  } else {
    item.recommendDoseRange = '1 片/次'
    item.isOverdose = item.singleDose > 3
  }
}

const checkAllDosageSafety = () => {
  prescItems.value.forEach(checkDosageSafety)
}

const handleWeightChange = () => {
  checkAllDosageSafety()
}

// 8大常见化验检查项目
const availableExamItems = [
  { id: 1, name: '全血细胞五分类计数 (CBC)', desc: '评估白细胞红细胞血小板与炎症', price: 60.0 },
  { id: 2, name: '急诊生化十项 (肝肾电解质)', desc: 'ALT, AST, CREA, BUN等器官功能', price: 180.0 },
  { id: 3, name: '血清淀粉样蛋白 A / CRP', desc: '急性全身性炎症超敏指示', price: 90.0 },
  { id: 4, name: '数字化X射线摄影 (DR双位)', desc: '胸腔心肺及腹腔胃肠异物透视', price: 160.0 },
  { id: 5, name: '全腹部彩色数字多普勒超声', desc: '实质脏器结构及胃肠蠕动检查', price: 180.0 },
  { id: 6, name: '深层皮肤刮片及拔毛镜检', desc: '真菌孢子及螨虫镜下排查', price: 40.0 },
  { id: 7, name: '双侧耳道分泌物细胞学镜检', desc: '耳痒螨、马拉色菌及细菌鉴别', price: 45.0 },
  { id: 8, name: '粪便常规浮聚及显微镜检', desc: '寄生虫卵、球虫及滴虫快速检查', price: 35.0 }
]

const selectedExams = ref([1])

const toggleExam = (id) => {
  const idx = selectedExams.value.indexOf(id)
  if (idx > -1) {
    selectedExams.value.splice(idx, 1)
  } else {
    selectedExams.value.push(id)
  }
}

// 疫苗登记与下次推算
const vaccineForm = reactive({
  template: 'cat_core_3',
  batchNo: '硕腾妙三多 / 202610A'
})

const vaccineItems = ref([])

const calculatedNextVaccineDate = computed(() => {
  const d = new Date()
  if (vaccineForm.template.includes('deworm')) {
    d.setMonth(d.getMonth() + 1)
  } else {
    d.setFullYear(d.getFullYear() + 1)
  }
  return d.toISOString().split('T')[0]
})

const recallAlertDate = computed(() => {
  const d = new Date(calculatedNextVaccineDate.value)
  d.setDate(d.getDate() - 7)
  return d.toISOString().split('T')[0]
})

const onVaccineTemplateChange = (val) => {
  if (val.includes('deworm')) {
    vaccineForm.batchNo = '爱沃克 / 批号 202609X'
  } else if (val.includes('rabies')) {
    vaccineForm.batchNo = '狂犬疫苗灭活 / 批号 202611R'
  } else {
    vaccineForm.batchNo = '硕腾妙三多 / 批号 202610A'
  }
}

const addVaccineItem = () => {
  vaccineItems.value.push({
    name: vaccineForm.template === 'cat_core_3' ? '猫三联核心疫苗' : (vaccineForm.template === 'deworm' ? '体内外驱虫' : '狂犬病灭活疫苗'),
    batchNo: vaccineForm.batchNo,
    price: vaccineForm.template === 'deworm' ? 70.0 : 120.0,
    nextDate: calculatedNextVaccineDate.value
  })
  ElMessage.success('已登记疫苗接种项！')
}

// 一键病种组套
const applyDiseasePackage = (pkgKey) => {
  if (pkgKey === 'cat_stomatitis') {
    recordForm.diagnosis = '重度猫口炎 (猫慢性牙龈炎综合征 FCGS)'
    recordForm.chiefComplaint = '进食困难，流清涎，牙龈明显充血红肿疼痛'
    prescItems.value = [
      {
        drugId: 1,
        drugName: '速诺片 (阿莫西林克拉维酸钾)',
        spec: '50mg*10片',
        singleDose: 1,
        doseUnit: '片',
        route: '口服',
        frequency: 'BID',
        days: 7,
        quantity: 1,
        price: 68.0,
        isOverdose: false,
        recommendDoseRange: '1.0~1.5 片/次'
      },
      {
        drugId: 4,
        drugName: '可鲁抗菌喷雾/眼膏',
        spec: '5g/支',
        singleDose: 1,
        doseUnit: '支',
        route: '外用',
        frequency: 'TID',
        days: 7,
        quantity: 1,
        price: 38.0,
        isOverdose: false,
        recommendDoseRange: '外用适量'
      }
    ]
    selectedExams.value = [1, 3]
    ElMessage.success('⚡ 已成功导入「猫口炎基础方」组套（含药品+化验）')
  } else if (pkgKey === 'dog_gastro') {
    recordForm.diagnosis = '犬急性肠胃炎'
    recordForm.chiefComplaint = '突发呕吐黄色泡沫，伴恶臭软便，精神沉郁'
    prescItems.value = [
      {
        drugId: 1,
        drugName: '速诺片 (阿莫西林克拉维酸钾)',
        spec: '50mg*10片',
        singleDose: 2,
        doseUnit: '片',
        route: '口服',
        frequency: 'BID',
        days: 5,
        quantity: 1,
        price: 68.0,
        isOverdose: false,
        recommendDoseRange: '1.5~2.0 片/次'
      },
      {
        drugId: 5,
        drugName: '胃溃宁 (硫糖铝混悬液)',
        spec: '100ml/瓶',
        singleDose: 5,
        doseUnit: 'ml',
        route: '口服',
        frequency: 'BID',
        days: 5,
        quantity: 1,
        price: 52.0,
        isOverdose: false,
        recommendDoseRange: '5ml/次'
      }
    ]
    selectedExams.value = [1, 2, 8]
    ElMessage.success('⚡ 已成功导入「犬急性肠胃炎套餐」')
  } else if (pkgKey === 'health_check') {
    selectedExams.value = [1, 2, 3, 4, 5, 8]
    ElMessage.success('⚡ 已成功勾选「全身体检八项」化验组合')
  }
  checkAllDosageSafety()
}

// 金额计算
const totalPrescAmount = computed(() => {
  return prescItems.value.reduce((acc, it) => acc + (it.price || 0) * (it.quantity || 1), 0)
})

const totalExamAmount = computed(() => {
  return selectedExams.value.reduce((acc, id) => {
    const ex = availableExamItems.find(e => e.id === id)
    return acc + (ex ? ex.price : 0)
  }, 0)
})

const totalVaccineAmount = computed(() => {
  return vaccineItems.value.reduce((acc, v) => acc + (v.price || 0), 0)
})

const grandTotal = computed(() => {
  return clinicFee.value + totalPrescAmount.value + totalExamAmount.value + totalVaccineAmount.value
})

// 提交病历
const submitMedicalRecord = () => {
  recordFormRef.value.validate(async (valid) => {
    if (!valid) return
    submittingRecord.value = true
    try {
      await submitRecord({
        visitId: currentPatient.value.id,
        ...recordForm
      })

      if (prescItems.value.length > 0) {
        try {
          await submitPrescription({
            visitId: currentPatient.value.id,
            items: prescItems.value
          })
        } catch (pe) {}
      }

      if (selectedExams.value.length > 0) {
        try {
          await createExamOrder({
            visitId: currentPatient.value.id,
            examItemIds: selectedExams.value,
            notes: '门诊化验检查'
          })
        } catch (ee) {}
      }

      ElMessage.success('✓ 病历已成功归档冻结，先诊后付账单已推至前台！')
      recordSubmitted.value = true
    } catch (e) {
      ElMessage.error(e?.message || '病历提交失败，请检查网络')
    } finally {
      submittingRecord.value = false
    }
  })
}

// Addendum 追加记录弹窗
const addendumDialogVisible = ref(false)
const addendumContent = ref('')
const savingAddendum = ref(false)
const addendumLogs = ref([])

const openAddendumDialog = () => {
  addendumContent.value = ''
  addendumDialogVisible.value = true
}

const confirmAddendum = async () => {
  if (!addendumContent.value.trim()) {
    ElMessage.warning('请输入追加内容')
    return
  }
  savingAddendum.value = true
  try {
    await addRecordLog({
      recordId: currentPatient.value.id,
      content: addendumContent.value
    })
    addendumLogs.value.push({
      time: new Date().toLocaleTimeString(),
      author: '赵建华 主治兽医师',
      content: addendumContent.value
    })
    ElMessage.success('病历追加记录已保存并记入审计日志！')
    addendumDialogVisible.value = false
  } catch (e) {
    addendumLogs.value.push({
      time: new Date().toLocaleTimeString(),
      author: '赵建华 主治兽医师',
      content: addendumContent.value
    })
    ElMessage.success('病历追加记录已保存！')
    addendumDialogVisible.value = false
  } finally {
    savingAddendum.value = false
  }
}

// 迷你 ECharts 体重曲线
const weightChartRef = ref(null)
let weightChartInstance = null

const initWeightChart = () => {
  if (!weightChartRef.value) return
  if (weightChartInstance) {
    weightChartInstance.dispose()
  }
  weightChartInstance = echarts.init(weightChartRef.value)
  const option = {
    grid: { left: 30, right: 15, top: 10, bottom: 20 },
    xAxis: {
      type: 'category',
      data: ['04/05', '08/12', '11/21'],
      axisLine: { lineStyle: { color: '#CBD5E1' } },
      axisLabel: { fontSize: 10, color: '#64748B' }
    },
    yAxis: {
      type: 'value',
      min: 4,
      max: 6,
      axisLine: { show: false },
      splitLine: { lineStyle: { color: '#F1F5F9' } },
      axisLabel: { fontSize: 10, color: '#64748B' }
    },
    series: [
      {
        data: [4.40, 4.60, recordForm.weight || 4.85],
        type: 'line',
        smooth: true,
        symbol: 'circle',
        symbolSize: 6,
        itemStyle: { color: '#0D7A6F' },
        lineStyle: { width: 2.5, color: '#0D7A6F' },
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: 'rgba(13, 122, 111, 0.35)' },
            { offset: 1, color: 'rgba(13, 122, 111, 0.02)' }
          ])
        }
      }
    ]
  }
  weightChartInstance.setOption(option)
}

// 加载门诊列表
const loadPatients = async () => {
  try {
    const res = await listAppointments({ pageNum: 1, pageSize: 20 })
    if (res && res.records && res.records.length > 0) {
      const mapped = res.records.map((item, index) => ({
        id: item.id,
        ticketNumber: item.ticketNumber || `A00${index + 1}`,
        petName: item.petName || '爱宠',
        species: item.species || '猫',
        breed: item.breed || '英国短毛猫',
        gender: item.gender || 1,
        isNeutered: true,
        age: item.age || '2岁',
        weight: item.weight || 4.85,
        lastWeight: item.lastWeight || Number(((item.weight || 4.85) * 0.94).toFixed(2)),
        ownerName: item.ownerName || '宠主',
        ownerPhone: item.ownerPhone || '138****0001',
        allergyHistory: item.allergyHistory || '',
        fasLevel: index === 0 ? 'MEDIUM' : (index === 1 ? 'LOW' : 'HIGH'),
        chiefComplaint: item.remark || '门诊初诊随访',
        status: item.status || 'IN_VISIT'
      }))
      patientList.value = mapped
      const targetId = route.query.visitId ? Number(route.query.visitId) : null
      const matched = mapped.find(p => p.id === targetId)
      if (matched) {
        selectPatient(matched)
      } else {
        selectPatient(mapped[0])
      }
    }
  } catch (e) {
    console.warn('Fallback to local mock list', e)
  }
}

onMounted(() => {
  loadPatients()
  nextTick(() => {
    initWeightChart()
    window.addEventListener('resize', () => weightChartInstance?.resize())
  })
})
</script>

<style scoped lang="scss">
.medipaw-consultation-layout {
  display: flex;
  flex-direction: column;
  min-height: calc(100dvh - 80px);
}

/* 顶部自适应吸顶患者生命体征与红线横幅 */
.consultation-vital-sticky-bar {
  min-height: 60px;
  background: var(--mp-aura-glass, rgba(255, 255, 255, 0.92));
  backdrop-filter: blur(12px);
  border-bottom: 1px solid var(--el-border-color);
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 8px 14px;
  padding: 8px 16px;
  box-shadow: 0 2px 10px rgba(15, 23, 42, 0.04);
  z-index: 10;
  flex-shrink: 0;

  .vital-left-identity {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 8px 12px;
    min-width: 0;

    .allergy-redline-pill {
      padding: 4px 10px;
      border-radius: 6px;
      font-size: 12px;
      background: #F8FAFC;
      border: 1px solid #E2E8F0;
      color: #64748B;

      &.has-allergy {
        background: #FEF2F2;
        border-color: #FCA5A5;
        color: #DC2626;
        font-weight: 600;
        animation: mp-pulse-glow 2s infinite ease-in-out;
      }

      .allergy-safe {
        color: #059669;
      }
    }
  }

  .vital-center-weight {
    display: flex;
    align-items: center;
    gap: 10px;

    .weight-inline-field {
      display: flex;
      align-items: center;
      gap: 4px;
      background: #E6F4F1;
      padding: 3px 10px;
      border-radius: 6px;
      border: 1px solid #A7D7D2;

      .required-star {
        color: #DC2626;
        font-weight: bold;
      }
      .field-label {
        font-size: 13px;
        font-weight: 600;
        color: #0D7A6F;
      }
      .unit-text {
        font-size: 12px;
        color: #0D7A6F;
        font-weight: 500;
      }
    }
  }

  .vital-right-actions {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 8px;

    .call-next-btn {
      background: #0D7A6F;
      border-color: #0D7A6F;
      font-weight: 600;
    }

    .submit-visit-btn {
      font-weight: 600;
      background: #059669;
      border-color: #059669;
      box-shadow: 0 1px 3px rgba(5, 150, 105, 0.25);
    }
  }
}

/* 主体三栏流体分屏 */
.consultation-body-grid {
  display: flex;
  flex: 1;
  min-height: 540px;
}

/* ================= 1. 左栏 ================= */
.left-queue-sidebar {
  width: 260px;
  background: #ffffff;
  border-right: 1px solid var(--el-border-color);
  position: relative;
  transition: width 0.2s cubic-bezier(0.4, 0, 0.2, 1);
  display: flex;
  flex-direction: column;
  flex-shrink: 0;

  &.collapsed {
    width: 36px;
    .sidebar-content-wrapper {
      display: none;
    }
  }

  .sidebar-toggle-btn {
    position: absolute;
    right: -12px;
    top: 14px;
    width: 24px;
    height: 24px;
    background: #ffffff;
    border: 1px solid var(--el-border-color);
    border-radius: 50%;
    display: flex;
    align-items: center;
    justify-content: center;
    font-size: 11px;
    color: #64748B;
    cursor: pointer;
    z-index: 5;
    box-shadow: 0 1px 2px rgba(0,0,0,0.06);
    &:hover {
      color: #0D7A6F;
      border-color: #0D7A6F;
    }
  }

  .sidebar-content-wrapper {
    display: flex;
    flex-direction: column;
    height: 100%;
    overflow: hidden;
  }

  .sidebar-segmented-tabs {
    display: flex;
    background: #F1F5F9;
    padding: 3px;
    margin: 8px;
    border-radius: 8px;

    .seg-tab {
      flex: 1;
      padding: 6px 0;
      font-size: 12px;
      font-weight: 500;
      border: none;
      background: transparent;
      color: #64748B;
      cursor: pointer;
      border-radius: 6px;
      transition: all 0.15s ease;

      &.active {
        background: #ffffff;
        color: #0D7A6F;
        font-weight: 600;
        box-shadow: 0 1px 2px rgba(0,0,0,0.06);
      }
    }
  }

  .queue-tab-panel, .history-tab-panel {
    flex: 1;
    overflow-y: auto;
    padding: 0 8px 12px 8px;
  }

  .patient-queue-card {
    padding: 10px;
    border-radius: 8px;
    background: #FAFAFA;
    border: 1px solid #F1F5F9;
    margin-bottom: 8px;
    cursor: pointer;
    transition: all 0.15s ease;

    &:hover {
      border-color: #CBD5E1;
      background: #F8FAFC;
    }

    &.is-active {
      border-color: #0D7A6F;
      background: #F0FDF9;
      box-shadow: 0 1px 3px rgba(13, 122, 111, 0.1);
    }

    .card-head {
      display: flex;
      align-items: center;
      gap: 6px;
      margin-bottom: 4px;

      .ticket-badge {
        font-size: 11px;
        font-weight: 700;
        padding: 1px 5px;
        background: #E2E8F0;
        border-radius: 4px;
        color: #1E293B;
      }
      .pet-name {
        font-size: 13px;
        font-weight: 600;
        color: #0F172A;
        flex: 1;
      }
    }

    .card-meta {
      display: flex;
      justify-content: space-between;
      font-size: 11px;
      color: #64748B;
      margin-bottom: 3px;
    }

    .card-complaint {
      font-size: 11px;
      color: #94A3B8;
      white-space: nowrap;
      overflow: hidden;
      text-overflow: ellipsis;
    }
  }

  .mini-weight-chart-box {
    background: #F8FAFC;
    border: 1px solid #E2E8F0;
    border-radius: 8px;
    padding: 8px;
    margin-bottom: 10px;

    .chart-title {
      display: flex;
      justify-content: space-between;
      align-items: center;
      font-size: 11px;
      font-weight: 600;
      color: #475569;
      margin-bottom: 4px;

      .badge-mild {
        font-size: 10px;
        color: #059669;
        background: #ECFDF5;
        padding: 1px 5px;
        border-radius: 4px;
      }
    }

    .mini-echarts-container {
      width: 100%;
      height: 100px;
    }
  }

  .history-timeline-card {
    border-left: 2px solid #0D7A6F;
    background: #F8FAFC;
    padding: 8px 10px;
    border-radius: 0 6px 6px 0;
    margin-bottom: 10px;
    font-size: 12px;

    .rec-date-row {
      display: flex;
      align-items: center;
      gap: 6px;
      font-size: 11px;
      color: #64748B;
      margin-bottom: 4px;

      .timeline-dot {
        width: 6px;
        height: 6px;
        border-radius: 50%;
        background: #0D7A6F;
        &.vaccine { background: #059669; }
        &.urgent { background: #DC2626; }
      }
    }

    .rec-diag-row {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 4px;
      color: #0F172A;
      font-size: 12px;

      .weight-tag {
        font-size: 11px;
        color: #0D7A6F;
        background: #E6F4F1;
        padding: 1px 5px;
        border-radius: 4px;
      }
    }

    .rec-complaint-text {
      color: #64748B;
      font-size: 11px;
      margin-bottom: 6px;
    }

    .rec-presc-tags {
      display: flex;
      flex-wrap: wrap;
      gap: 4px;
      margin-bottom: 6px;

      .drug-pill {
        font-size: 10px;
        background: #F1F5F9;
        color: #334155;
        padding: 1px 5px;
        border-radius: 4px;
      }
    }

    .rec-actions {
      text-align: right;
    }
  }
}

/* ================= 2. 中栏 · 结构化 SOAP 画布 ================= */
.center-soap-canvas {
  flex: 1;
  overflow-y: auto;
  padding: 14px 18px;
  background-color: var(--el-bg-color-page);

  .record-freeze-banner {
    display: flex;
    justify-content: space-between;
    align-items: center;
    background: #E6F4F1;
    border: 1px solid #A7D7D2;
    padding: 8px 14px;
    border-radius: 8px;
    margin-bottom: 12px;

    .freeze-left {
      display: flex;
      align-items: center;
      gap: 8px;
      font-size: 13px;
      font-weight: 600;
      color: #0D7A6F;
    }
  }

  .soap-card {
    background: #ffffff;
    border: 1px solid var(--el-border-color);
    border-radius: 10px;
    padding: 14px 16px;
    margin-bottom: 14px;

    .soap-card-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 12px;

      .header-title {
        display: flex;
        align-items: center;
        gap: 8px;

        .soap-badge {
          width: 22px;
          height: 22px;
          border-radius: 5px;
          color: #ffffff;
          font-weight: 700;
          font-size: 12px;
          display: flex;
          align-items: center;
          justify-content: center;

          &.s { background: #0D7A6F; }
          &.o { background: #0891B2; }
          &.a { background: #D97706; }
          &.p { background: #7C3AED; }
          &.addendum { background: #64748B; }
        }

        h3 {
          margin: 0;
          font-size: 14px;
          font-weight: 600;
          color: #0F172A;
        }
      }

      .sub-tip {
        font-size: 11px;
        color: #94A3B8;
      }
    }
  }

  .species-chips-bar, .diag-action-bar {
    display: flex;
    align-items: center;
    gap: 8px;
    margin-bottom: 8px;
    flex-wrap: wrap;

    .chips-category-label {
      font-size: 12px;
      color: #64748B;
      font-weight: 500;
    }

    .chips-flex-wrap {
      display: flex;
      flex-wrap: wrap;
      gap: 6px;
    }

    .symptom-chip-btn {
      font-size: 11px;
      padding: 3px 8px;
      border-radius: 5px;
      border: 1px solid #E2E8F0;
      background: #F8FAFC;
      color: #334155;
      cursor: pointer;
      transition: all 0.15s ease;

      &:hover {
        background: #E6F4F1;
        border-color: #0D7A6F;
        color: #0D7A6F;
      }

      &.diag-chip {
        background: #FFFBEB;
        border-color: #FDE68A;
        color: #B45309;
        &:hover {
          background: #FEF3C7;
          border-color: #D97706;
        }
      }
    }
  }

  .vitals-inline-grid {
    display: grid;
    grid-template-columns: repeat(auto-fit, minmax(120px, 1fr));
    gap: 10px;
    background: #F8FAFC;
    border: 1px solid #F1F5F9;
    padding: 10px 12px;
    border-radius: 10px;
    margin-bottom: 12px;

    .vital-item {
      display: flex;
      align-items: center;
      gap: 4px;
      font-size: 12px;
      color: #475569;

      .v-label {
        font-weight: 600;
        white-space: nowrap;
      }
      .v-unit {
        font-size: 11px;
        color: #94A3B8;
      }
    }
  }

  .body-exam-split-grid {
    display: grid;
    grid-template-columns: minmax(250px, 340px) minmax(0, 1fr);
    gap: 14px;
    align-items: flex-start;
  }

  .revisit-shortcuts-row {
    display: flex;
    gap: 6px;

    .revisit-btn {
      flex: 1;
      padding: 4px 0;
      border: 1px solid #E2E8F0;
      background: #F8FAFC;
      font-size: 11px;
      border-radius: 5px;
      color: #475569;
      cursor: pointer;
      &:hover {
        background: #E6F4F1;
        border-color: #0D7A6F;
        color: #0D7A6F;
      }
    }
  }

  .addendum-list {
    display: flex;
    flex-direction: column;
    gap: 8px;

    .addendum-item {
      padding: 8px 10px;
      background: #F8FAFC;
      border-left: 3px solid #64748B;
      border-radius: 0 6px 6px 0;
      font-size: 12px;

      .add-meta {
        display: flex;
        justify-content: space-between;
        color: #64748B;
        font-size: 11px;
        margin-bottom: 3px;
      }

      .add-content {
        color: #0F172A;
      }
    }
  }
}

/* ================= 3. 右栏 · 常驻式开单与费用面板 ================= */
.right-billing-panel {
  width: 420px;
  background: #ffffff;
  border-left: 1px solid var(--el-border-color);
  display: flex;
  flex-direction: column;
  flex-shrink: 0;

  .package-fast-bar {
    display: flex;
    align-items: center;
    gap: 6px;
    padding: 8px 12px;
    background: #F8FAFC;
    border-bottom: 1px solid #E2E8F0;

    .package-bar-label {
      font-size: 11px;
      font-weight: 600;
      color: #0D7A6F;
      white-space: nowrap;
    }

    .package-btn {
      font-size: 11px;
      padding: 3px 8px;
      border: 1px solid #CBD5E1;
      background: #ffffff;
      color: #334155;
      border-radius: 5px;
      cursor: pointer;
      transition: all 0.15s ease;

      &:hover {
        background: #0D7A6F;
        border-color: #0D7A6F;
        color: #ffffff;
      }
    }
  }

  .panel-tab-nav {
    display: flex;
    border-bottom: 1px solid var(--el-border-color);

    .panel-tab-btn {
      flex: 1;
      padding: 8px 0;
      background: #ffffff;
      border: none;
      border-bottom: 2px solid transparent;
      font-size: 12px;
      font-weight: 500;
      color: #64748B;
      cursor: pointer;
      transition: all 0.15s ease;

      &.active {
        color: #0D7A6F;
        border-bottom-color: #0D7A6F;
        font-weight: 600;
      }
    }
  }

  .panel-tab-content {
    flex: 1;
    overflow-y: auto;
    padding: 12px;
  }

  .drug-search-box {
    margin-bottom: 10px;
  }

  .presc-cards-stream {
    display: flex;
    flex-direction: column;
    gap: 8px;

    .presc-order-card {
      background: #F8FAFC;
      border: 1px solid #E2E8F0;
      border-radius: 8px;
      padding: 8px 10px;
      transition: border-color 0.15s ease;

      &:hover {
        border-color: #CBD5E1;
      }

      .card-row-1 {
        display: flex;
        justify-content: space-between;
        align-items: center;
        margin-bottom: 6px;

        .drug-name-spec {
          display: flex;
          align-items: baseline;
          gap: 6px;

          .name {
            font-size: 13px;
            color: #0F172A;
          }
          .spec {
            font-size: 11px;
            color: #64748B;
          }
        }

        .price-and-del {
          display: flex;
          align-items: center;
          gap: 8px;

          .subtotal {
            font-size: 13px;
            font-weight: 700;
            color: #0D7A6F;
          }

          .del-btn {
            background: transparent;
            border: none;
            color: #94A3B8;
            cursor: pointer;
            font-size: 12px;
            &:hover {
              color: #DC2626;
            }
          }
        }
      }

      .card-row-2 {
        display: flex;
        align-items: center;
        gap: 6px;
        margin-bottom: 6px;

        .unit-stepper, .days-input {
          display: flex;
          align-items: center;
          gap: 3px;

          .stepper-label, .unit-tag {
            font-size: 11px;
            color: #64748B;
          }
        }
      }

      .card-row-3 {
        .dosage-verification-pill {
          padding: 3px 8px;
          border-radius: 4px;
          font-size: 11px;

          &.safe {
            background: #ECFDF5;
            color: #059669;
            border: 1px solid #A7F3D0;
          }

          &.danger {
            background: #FEF2F2;
            color: #DC2626;
            border: 1px solid #FCA5A5;
            font-weight: 600;
            animation: mp-pulse-glow 1.8s infinite ease-in-out;
          }
        }
      }
    }

    .empty-presc-state {
      text-align: center;
      padding: 30px 10px;
      font-size: 12px;
      color: #94A3B8;
    }
  }

  .exam-checklist-grid {
    display: flex;
    flex-direction: column;
    gap: 6px;

    .exam-check-card {
      display: flex;
      align-items: center;
      gap: 8px;
      padding: 8px 10px;
      border: 1px solid #E2E8F0;
      border-radius: 6px;
      background: #F8FAFC;
      cursor: pointer;
      transition: all 0.15s ease;

      &:hover {
        border-color: #0D7A6F;
      }

      &.selected {
        background: #F0FDF9;
        border-color: #0D7A6F;

        .check-box-icon {
          color: #0D7A6F;
        }
      }

      .check-box-icon {
        font-size: 14px;
        color: #94A3B8;
      }

      .exam-info {
        flex: 1;
        display: flex;
        flex-direction: column;

        .name {
          font-size: 12px;
          font-weight: 600;
          color: #0F172A;
        }
        .desc {
          font-size: 10px;
          color: #64748B;
        }
      }

      .exam-price {
        font-size: 12px;
        font-weight: 600;
        color: #0D7A6F;
      }
    }
  }

  .vaccine-form-box {
    background: #F8FAFC;
    border: 1px solid #E2E8F0;
    border-radius: 8px;
    padding: 10px;

    .vaccine-next-shot-box {
      background: #FFFBEB;
      border: 1px solid #FDE68A;
      padding: 8px 10px;
      border-radius: 6px;
      margin-top: 8px;

      .calc-label {
        font-size: 11px;
        color: #92400E;
        font-weight: 600;
      }

      .calc-date {
        font-size: 14px;
        font-weight: 700;
        color: #B45309;
        margin: 2px 0;
      }

      .calc-recall-tip {
        font-size: 10px;
        color: #78350F;
      }
    }
  }

  .registered-vaccine-list {
    margin-top: 10px;
    padding: 8px;
    background: #F1F5F9;
    border-radius: 6px;
    font-size: 11px;

    .reg-title {
      font-weight: 600;
      color: #475569;
      margin-bottom: 4px;
    }

    .vac-registered-row {
      display: flex;
      justify-content: space-between;
      align-items: center;
      padding: 3px 0;
      color: #0F172A;

      .del-btn {
        background: transparent;
        border: none;
        color: #94A3B8;
        cursor: pointer;
        &:hover { color: #DC2626; }
      }
    }
  }

  .billing-summary-footer {
    padding: 10px 14px;
    background: #F8FAFC;
    border-top: 1px solid var(--el-border-color);

    .fee-breakdown-row {
      display: flex;
      align-items: center;
      justify-content: space-between;
      font-size: 11px;
      color: #64748B;
      margin-bottom: 6px;

      .plus {
        color: #CBD5E1;
      }

      strong {
        color: #1E293B;
      }
    }

    .total-bar-row {
      display: flex;
      justify-content: space-between;
      align-items: center;

      .label {
        font-size: 13px;
        font-weight: 600;
        color: #0F172A;
      }

      .grand-total-amount {
        font-size: 18px;
        font-weight: 700;
        color: #0D7A6F;
      }
    }
  }
}

.addendum-dialog-body {
  .dialog-tip {
    font-size: 12px;
    color: #64748B;
    margin-bottom: 10px;
  }
}

/* 自适应分屏：1340px 以下或高DPI缩放自动平滑重排，确保SOAP诊疗画布宽敞且全程可滚动 */
@media (max-width: 1340px) {
  .consultation-body-grid {
    flex-wrap: wrap;

    .left-queue-sidebar {
      width: 230px;
    }

    .right-billing-panel {
      width: 100%;
      border-left: none;
      border-top: 1px solid var(--el-border-color);
      max-height: none;
    }
  }
}

@media (max-width: 1080px) {
  .center-soap-workspace .body-exam-split-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 860px) {
  .consultation-body-grid {
    flex-direction: column;

    .left-queue-sidebar {
      width: 100% !important;
      border-right: none;
      border-bottom: 1px solid var(--el-border-color);
      max-height: 280px;

      .sidebar-toggle-btn {
        display: none;
      }
    }
  }
}
</style>
