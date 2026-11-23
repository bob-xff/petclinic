<template>
  <div class="pet-body-map-container">
    <div class="map-header">
      <span class="title">🐾 交互式体表触诊图 (点击部位快速标记)</span>
      <div class="species-toggle">
        <el-radio-group v-model="currentSpecies" size="small">
          <el-radio-button label="CAT">猫科体态</el-radio-button>
          <el-radio-button label="DOG">犬科体态</el-radio-button>
        </el-radio-group>
      </div>
    </div>

    <!-- 交互式 SVG 轮廓热区图 -->
    <div class="svg-map-wrapper">
      <svg viewBox="0 0 360 160" class="pet-anatomy-svg">
        <!-- 基础身体轮廓底色 (猫/狗侧视简明临床线稿) -->
        <path
          d="M40 70 C30 50, 45 35, 65 42 C75 30, 95 35, 105 50 C130 45, 180 42, 230 55 C260 50, 290 60, 310 80 C325 70, 340 75, 345 95 C335 110, 305 105, 290 100 C275 125, 260 145, 245 145 C235 145, 235 125, 240 105 C210 115, 170 115, 140 108 C130 128, 120 145, 105 145 C95 145, 100 120, 105 100 C80 98, 55 90, 40 70 Z"
          fill="#F8FAFC"
          stroke="#CBD5E1"
          stroke-width="2"
        />

        <!-- 8个可点击解剖热区 (透明带描边，悬浮高亮) -->
        <!-- 1. 眼耳口面部 -->
        <ellipse
          cx="68" cy="48" rx="22" ry="18"
          class="zone-hotspot"
          :class="{ active: selectedZone === 'head' }"
          @click="selectZone('head', '眼耳口面部')"
        />
        <text x="68" y="52" class="zone-label">耳面口</text>

        <!-- 2. 颈喉部 -->
        <ellipse
          cx="106" cy="62" rx="16" ry="14"
          class="zone-hotspot"
          :class="{ active: selectedZone === 'neck' }"
          @click="selectZone('neck', '颈项喉部')"
        />
        <text x="106" y="66" class="zone-label">颈部</text>

        <!-- 3. 胸背部 -->
        <ellipse
          cx="160" cy="60" rx="30" ry="16"
          class="zone-hotspot"
          :class="{ active: selectedZone === 'chest' }"
          @click="selectZone('chest', '胸背与脊柱')"
        />
        <text x="160" y="64" class="zone-label">胸背部</text>

        <!-- 4. 腹部软组织 -->
        <ellipse
          cx="195" cy="85" rx="32" ry="18"
          class="zone-hotspot"
          :class="{ active: selectedZone === 'abdomen' }"
          @click="selectZone('abdomen', '腹部软组织')"
        />
        <text x="195" y="89" class="zone-label">腹部</text>

        <!-- 5. 前肢关节 -->
        <ellipse
          cx="112" cy="118" rx="14" ry="24"
          class="zone-hotspot"
          :class="{ active: selectedZone === 'forelimb' }"
          @click="selectZone('forelimb', '前肢与掌部')"
        />
        <text x="112" y="122" class="zone-label">前肢</text>

        <!-- 6. 后肢髋骨 -->
        <ellipse
          cx="248" cy="115" rx="18" ry="26"
          class="zone-hotspot"
          :class="{ active: selectedZone === 'hindlimb' }"
          @click="selectZone('hindlimb', '后肢与膝髋')"
        />
        <text x="248" y="119" class="zone-label">后肢</text>

        <!-- 7. 尾臀肛门囊 -->
        <ellipse
          cx="310" cy="88" rx="18" ry="18"
          class="zone-hotspot"
          :class="{ active: selectedZone === 'tail' }"
          @click="selectZone('tail', '尾臀与肛门腺')"
        />
        <text x="310" y="92" class="zone-label">尾臀</text>

        <!-- 8. 皮肤被毛整体 (外周小标记) -->
        <circle
          cx="240" cy="38" r="14"
          class="zone-hotspot coat"
          :class="{ active: selectedZone === 'skin' }"
          @click="selectZone('skin', '全身皮肤被毛')"
        />
        <text x="240" y="42" class="zone-label">皮毛</text>

        <!-- 动态已标记点 -->
        <circle
          v-for="(pt, idx) in markedPoints"
          :key="idx"
          :cx="pt.x" :cy="pt.y"
          r="5"
          fill="#0D7A6F"
          stroke="#FFFFFF"
          stroke-width="1.5"
          class="marked-dot"
        />
      </svg>
    </div>

    <!-- 选中部位快捷体征芯片浮层 -->
    <div v-if="selectedZone" class="zone-findings-panel">
      <div class="findings-header">
        <span class="finding-zone-name">📍 已定位：{{ currentZoneName }}</span>
        <el-button link type="primary" size="small" @click="selectedZone = null">收起</el-button>
      </div>

      <div class="findings-chips-grid">
        <span
          v-for="chip in currentZoneFindings"
          :key="chip"
          class="finding-chip"
          @click="applyFinding(chip)"
        >
          + {{ chip }}
        </span>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'

const emit = defineEmits(['add-finding'])

const currentSpecies = ref('CAT')
const selectedZone = ref(null)
const currentZoneName = ref('')
const markedPoints = ref([])

const findingsDictionary = {
  head: ['双侧耳道发红伴黑褐分泌物', '结膜充血分泌物增多', '口炎伴牙结石度轻微流涎', '鼻镜干燥有微量浆液分泌物', '下颌淋巴结轻度肿大'],
  neck: ['颈部局部触诊紧张拒按', '气管触诊诱发轻度咳嗽', '甲状腺触诊无明显结节'],
  chest: ['心音听诊律齐无杂音', '肺部呼吸音清未闻及干湿啰音', '胸廓对称无压痛'],
  abdomen: ['腹软无压痛未及实质包块', '胃部触诊轻度敏感紧绷', '膀胱充盈充实膨大', '肠道触诊可及少量坚硬宿便'],
  forelimb: ['前肢步态正常无跛行', '指趾间红肿伴真菌瘙痒皮屑', '关节活动度正常'],
  hindlimb: ['后肢触诊髌骨轻度内侧脱位', '髋关节牵拉反应阴性', '爪垫无创伤刺物'],
  tail: ['肛门腺饱满需辅助清理', '肛周红肿有抓咬痕迹', '尾根部皮屑结痂脱毛'],
  skin: ['背部散在红色粟粒状丘疹', '全身被毛粗乱大量脱毛', '伍德氏灯下未见荧光阳性斑块']
}

const currentZoneFindings = computed(() => {
  return findingsDictionary[selectedZone.value] || []
})

const zoneCoordinates = {
  head: { x: 68, y: 48 },
  neck: { x: 106, y: 62 },
  chest: { x: 160, y: 60 },
  abdomen: { x: 195, y: 85 },
  forelimb: { x: 112, y: 118 },
  hindlimb: { x: 248, y: 115 },
  tail: { x: 310, y: 88 },
  skin: { x: 240, y: 38 }
}

const selectZone = (zoneKey, zoneName) => {
  selectedZone.value = zoneKey
  currentZoneName.value = zoneName
}

const applyFinding = (chipText) => {
  const coord = zoneCoordinates[selectedZone.value]
  if (coord && !markedPoints.value.some(p => p.x === coord.x && p.y === coord.y)) {
    markedPoints.value.push(coord)
  }
  emit('add-finding', `【${currentZoneName.value}】${chipText}`)
}
</script>

<style scoped lang="scss">
.pet-body-map-container {
  background: #FFFFFF;
  border: 1px solid #E5E7EB;
  border-radius: 8px;
  padding: 10px 14px;
  display: flex;
  flex-direction: column;
  gap: 8px;

  .map-header {
    display: flex;
    justify-content: space-between;
    align-items: center;

    .title {
      font-size: 12px;
      font-weight: 600;
      color: #334155;
    }
  }

  .svg-map-wrapper {
    display: flex;
    justify-content: center;
    background: #F8FAFC;
    border-radius: 6px;
    padding: 6px;

    .pet-anatomy-svg {
      width: 100%;
      max-height: 120px;

      .zone-hotspot {
        fill: rgba(13, 122, 111, 0.08);
        stroke: #94A3B8;
        stroke-width: 1;
        stroke-dasharray: 2 2;
        cursor: pointer;
        transition: all 0.2s;

        &:hover, &.active {
          fill: rgba(13, 122, 111, 0.35);
          stroke: #0D7A6F;
          stroke-width: 2;
          stroke-dasharray: none;
        }

        &.coat {
          fill: #FEF3C7;
          stroke: #F59E0B;
        }
      }

      .zone-label {
        font-size: 9px;
        fill: #475569;
        text-anchor: middle;
        pointer-events: none;
        font-weight: 600;
      }
    }
  }

  .zone-findings-panel {
    background: #F0FDF9;
    border: 1px solid #C5E5E2;
    border-radius: 6px;
    padding: 8px 10px;

    .findings-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 6px;
      font-size: 11.5px;
      font-weight: 700;
      color: #0A645B;
    }

    .findings-chips-grid {
      display: flex;
      flex-wrap: wrap;
      gap: 6px;

      .finding-chip {
        background: #FFFFFF;
        border: 1px solid #A7D7D2;
        color: #0D7A6F;
        font-size: 11px;
        padding: 3px 8px;
        border-radius: 4px;
        cursor: pointer;
        transition: all 0.15s;

        &:hover {
          background: #0D7A6F;
          color: #FFFFFF;
          transform: translateY(-1px);
        }
      }
    }
  }
}
</style>
