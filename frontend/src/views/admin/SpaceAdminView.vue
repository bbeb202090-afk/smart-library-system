<template>
  <div class="admin-page space-page">
    <div class="summary-row fade-up">
      <div class="summary-card card">
        <span class="summary-icon"><AppIcon name="building" :size="19" /></span>
        <div><strong>{{ areas.length }}</strong><span>本层区域</span></div>
      </div>
      <div class="summary-card card">
        <span class="summary-icon green"><AppIcon name="check" :size="19" /></span>
        <div><strong>{{ openCount }}</strong><span>开放中</span></div>
      </div>
      <div class="summary-card card">
        <span class="summary-icon gold"><AppIcon name="lock" :size="19" /></span>
        <div><strong>{{ restrictedCount }}</strong><span>限馆员</span></div>
      </div>
      <div class="summary-tip card">
        <AppIcon name="info" :size="17" />
        <span>修改区域名称、类型或开放状态后，读者端楼层导览会同步更新开放判定。</span>
      </div>
    </div>

    <div class="floor-bar fade-up">
      <div class="floor-tabs">
        <button
          v-for="floor in floors"
          :key="floor.id"
          class="floor-tab"
          :class="{ active: floor.id === floorId }"
          @click="selectFloor(floor.id)"
        >
          <AppIcon name="building" :size="15" />{{ floor.name }}
        </button>
      </div>
      <span class="floor-note tiny muted">
        点击平面图区域可定位，右侧编辑后保存
      </span>
    </div>

    <div v-if="error" class="inline-error">
      <AppIcon name="warning" :size="16" />{{ error }}
      <button class="btn btn-outline btn-sm" @click="loadGuide">重试</button>
    </div>

    <div class="space-grid fade-up fade-up-delay-1">
      <section class="card map-card">
        <div class="map-head">
          <div>
            <h2>{{ currentFloor?.name || '楼层' }}空间布局</h2>
            <p class="tiny muted">区域按开放状态着色，书架与设施点位实时读取自业务库。</p>
          </div>
          <span class="badge badge-gold">
            <AppIcon name="map" :size="13" />{{ areas.length }} 个区域
          </span>
        </div>

        <div v-if="loading" class="skeleton" style="height: 440px; border-radius: 18px"></div>
        <FloorMap
          v-else-if="currentFloor"
          :floor="currentFloor"
          :areas="areas"
          :selected-id="selected?.id"
          @select="selectArea"
        />

        <div class="area-strip">
          <button
            v-for="area in areas"
            :key="area.id"
            class="area-chip"
            :class="{ active: area.id === selected?.id, closed: area.status === 'CLOSED' }"
            @click="selectArea(area)"
          >
            <span class="chip-dot" :class="area.openState.toLowerCase()"></span>
            <span class="chip-name">{{ area.name }}</span>
            <span class="chip-kind">{{ kindLabel(area.kind) }}</span>
          </button>
          <div v-if="!areas.length" class="empty-inline">该楼层暂无区域。</div>
        </div>
      </section>

      <aside class="card editor-card">
        <template v-if="selected">
          <div class="editor-head">
            <div>
              <span class="eyebrow">Edit area</span>
              <h2>{{ selected.name }}</h2>
            </div>
            <span class="badge" :class="openStateClass(selected.openState)">
              {{ openStateLabel(selected.openState) }}
            </span>
          </div>

          <div class="quick-actions">
            <button
              v-if="selected.status !== 'CLOSED'"
              class="btn btn-danger btn-sm"
              :disabled="saving"
              @click="toggleStatus('CLOSED')"
            >
              <AppIcon name="lock" :size="14" />临时关闭
            </button>
            <button
              v-else
              class="btn btn-gold btn-sm"
              :disabled="saving"
              @click="toggleStatus('OPEN')"
            >
              <AppIcon name="lockOpen" :size="14" />重新开放
            </button>
            <span class="tiny muted">{{ selected.openReason }}</span>
          </div>

          <form class="editor-form" @submit.prevent="save">
            <div class="field">
              <label>区域名称</label>
              <input v-model.trim="form.name" class="input" placeholder="例如 静音自习区" />
            </div>

            <div class="field-row">
              <div class="field">
                <label>区域类型</label>
                <select v-model="form.kind" class="select">
                  <option v-for="kind in kindOptions" :key="kind.value" :value="kind.value">
                    {{ kind.label }}
                  </option>
                </select>
              </div>
              <div class="field">
                <label>开放状态</label>
                <select v-model="form.status" class="select">
                  <option value="OPEN">开放</option>
                  <option value="CLOSED">临时关闭</option>
                </select>
              </div>
            </div>

            <div class="field">
              <label>区域边界（0~1 相对坐标）</label>
              <textarea
                v-model.trim="form.polygon"
                class="textarea polygon-input"
                spellcheck="false"
                placeholder="[[0.1,0.2],[0.3,0.2],[0.3,0.4]]"
              ></textarea>
              <span v-if="polygonError" class="polygon-error">
                <AppIcon name="warning" :size="13" />{{ polygonError }}
              </span>
              <span v-else class="form-hint">
                使用 JSON 数组保存多边形顶点，X/Y 均为 0~1 的相对比例。
              </span>
            </div>

            <p v-if="formError" class="form-error">
              <AppIcon name="warning" :size="15" />{{ formError }}
            </p>

            <div class="editor-actions">
              <button type="button" class="btn btn-ghost btn-sm" @click="resetForm">撤销修改</button>
              <button class="btn btn-primary btn-sm" :disabled="saving">
                <span v-if="saving" class="spinner"></span>
                <template v-else><AppIcon name="check" :size="15" />保存区域</template>
              </button>
            </div>
          </form>

          <div class="detail-blocks">
            <div class="detail-block">
              <h3>开放规则 <span>{{ selected.rules.length }}</span></h3>
              <div v-for="rule in selected.rules" :key="rule.id" class="rule-row">
                <span class="rule-day">{{ weekdayLabel(rule.weekday) }}</span>
                <span class="rule-time mono">{{ formatTime(rule.startTime) }} — {{ formatTime(rule.endTime) }}</span>
                <span class="tag">{{ roleLabel(rule.accessRole) }}</span>
              </div>
              <p v-if="!selected.rules.length" class="tiny muted">未配置规则时默认为全天开放。</p>
            </div>

            <div v-if="selected.facilities.length" class="detail-block">
              <h3>设施 <span>{{ selected.facilities.length }}</span></h3>
              <div class="facility-list">
                <span
                  v-for="facility in selected.facilities"
                  :key="facility.id"
                  class="facility-chip"
                  :class="{ off: facility.status === 'MAINTENANCE' }"
                >
                  <AppIcon :name="facilityIcon(facility.type)" :size="13" />
                  {{ facility.name }}
                </span>
              </div>
            </div>

            <div v-if="selected.shelves.length" class="detail-block">
              <h3>书架 <span>{{ selected.shelves.length }}</span></h3>
              <div class="shelf-chips">
                <span v-for="shelf in selected.shelves" :key="shelf.id" class="shelf-chip">
                  <AppIcon name="shelf" :size="12" />{{ shelf.code }}
                </span>
              </div>
            </div>
          </div>
        </template>

        <div v-else class="editor-empty">
          <span class="empty-icon"><AppIcon name="map" :size="26" /></span>
          <strong>选择一个区域开始编辑</strong>
          <p>点击左侧平面图中的区域或下方区域标签，即可修改名称、类型、边界与开放状态。</p>
        </div>
      </aside>
    </div>

    <Transition name="notice">
      <div v-if="notice" class="notice" :class="{ error: noticeError }">
        <AppIcon :name="noticeError ? 'warning' : 'check'" :size="16" />
        {{ notice }}
      </div>
    </Transition>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import AppIcon from '../../components/AppIcon.vue'
import FloorMap from '../../components/FloorMap.vue'
import { getFloorGuide, getFloors, updateArea } from '../../api/guide'
import {
  facilityIcon,
  formatTime,
  kindLabel,
  openStateClass,
  openStateLabel,
  roleLabel,
  weekdayLabel
} from '../../utils/format'

const floors = ref([])
const floorId = ref(null)
const guide = ref(null)
const selected = ref(null)
const loading = ref(false)
const error = ref('')

const saving = ref(false)
const formError = ref('')
const polygonError = ref('')
const form = reactive(emptyForm())

const notice = ref('')
const noticeError = ref(false)
let noticeTimer = null

const kindOptions = [
  { value: 'READING_ROOM', label: '阅览区' },
  { value: 'SEMINAR', label: '研讨室' },
  { value: 'SERVICE', label: '服务台' },
  { value: 'PRINT', label: '打印区' },
  { value: 'EXHIBITION', label: '展览区' },
  { value: 'CORRIDOR', label: '走廊' }
]

const areas = computed(() => guide.value?.areas || [])
const currentFloor = computed(
  () => guide.value?.floor || floors.value.find((floor) => floor.id === floorId.value) || null
)
const openCount = computed(() => areas.value.filter((area) => area.openState === 'OPEN').length)
const restrictedCount = computed(() => areas.value.filter((area) => area.openState === 'RESTRICTED').length)

function emptyForm() {
  return { name: '', kind: 'READING_ROOM', status: 'OPEN', polygon: '' }
}

function notify(message, isError = false) {
  notice.value = message
  noticeError.value = isError
  clearTimeout(noticeTimer)
  noticeTimer = setTimeout(() => {
    notice.value = ''
  }, 3000)
}

async function init() {
  try {
    floors.value = await getFloors()
    floorId.value = floors.value[0]?.id ?? null
    if (floorId.value) await loadGuide()
  } catch (e) {
    error.value = e.message
  }
}

async function loadGuide() {
  if (!floorId.value) return
  loading.value = true
  error.value = ''
  try {
    const data = await getFloorGuide(floorId.value)
    guide.value = data
    const keepId = selected.value?.id
    if (keepId) {
      const next = data.areas.find((area) => area.id === keepId)
      selected.value = next || null
    }
    if (selected.value) fillForm(selected.value)
  } catch (e) {
    error.value = e.message
  } finally {
    loading.value = false
  }
}

async function selectFloor(id) {
  if (id === floorId.value) return
  floorId.value = id
  selected.value = null
  guide.value = null
  await loadGuide()
}

function selectArea(area) {
  selected.value = area
  formError.value = ''
  fillForm(area)
}

function fillForm(area) {
  form.name = area.name || ''
  form.kind = area.kind || 'READING_ROOM'
  form.status = area.status || 'OPEN'
  form.polygon = area.polygon || ''
  polygonError.value = ''
}

function resetForm() {
  if (selected.value) fillForm(selected.value)
  formError.value = ''
}

function validatePolygon(raw) {
  if (!raw) return { ok: true, value: '' }
  try {
    const data = JSON.parse(raw)
    if (!Array.isArray(data) || data.length < 3) {
      return { ok: false, message: '至少需要 3 个顶点才能构成区域' }
    }
    const valid = data.every(
      (point) =>
        Array.isArray(point) &&
        point.length >= 2 &&
        Number.isFinite(Number(point[0])) &&
        Number.isFinite(Number(point[1])) &&
        Number(point[0]) >= 0 &&
        Number(point[0]) <= 1 &&
        Number(point[1]) >= 0 &&
        Number(point[1]) <= 1
    )
    if (!valid) {
      return { ok: false, message: '每个顶点需为 [x, y]，且 x、y 都在 0~1 之间' }
    }
    return { ok: true, value: JSON.stringify(data.map((point) => [Number(point[0]), Number(point[1])])) }
  } catch {
    return { ok: false, message: '边界不是合法的 JSON，请检查括号与逗号' }
  }
}

async function save() {
  formError.value = ''
  polygonError.value = ''
  if (!form.name) {
    formError.value = '区域名称不能为空'
    return
  }
  const polygon = validatePolygon(form.polygon)
  if (!polygon.ok) {
    polygonError.value = polygon.message
    return
  }
  saving.value = true
  try {
    await updateArea(selected.value.id, {
      name: form.name,
      kind: form.kind,
      status: form.status,
      polygon: polygon.value
    })
    notify('区域信息已保存，读者端导览同步更新')
    await loadGuide()
  } catch (e) {
    formError.value = e.message
    notify(e.message, true)
  } finally {
    saving.value = false
  }
}

async function toggleStatus(status) {
  saving.value = true
  try {
    await updateArea(selected.value.id, { status })
    notify(status === 'CLOSED' ? '区域已临时关闭' : '区域已重新开放')
    await loadGuide()
  } catch (e) {
    notify(e.message, true)
  } finally {
    saving.value = false
  }
}

onMounted(init)
onBeforeUnmount(() => clearTimeout(noticeTimer))
</script>

<style scoped>
.summary-row {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr)) minmax(260px, 1.5fr);
  gap: 14px;
  margin-bottom: 18px;
}

.summary-card {
  display: flex;
  align-items: center;
  gap: 13px;
  padding: 17px 18px;
}

.summary-icon {
  display: grid;
  place-items: center;
  width: 42px;
  height: 42px;
  border-radius: 12px;
  background: rgba(15, 61, 52, 0.08);
  color: var(--pine);
}

.summary-icon.gold {
  background: rgba(198, 161, 91, 0.17);
  color: var(--gold-deep);
}

.summary-icon.green {
  background: rgba(47, 125, 94, 0.12);
  color: var(--ok);
}

.summary-card div {
  display: flex;
  flex-direction: column;
  line-height: 1.15;
}

.summary-card strong {
  font-family: var(--font-serif);
  font-size: 24px;
  color: var(--pine);
}

.summary-card span {
  font-size: 11px;
  color: var(--muted);
}

.summary-tip {
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 16px 18px;
  font-size: 11px;
  line-height: 1.7;
  color: var(--muted);
  background: rgba(198, 161, 91, 0.09);
  border: 1px dashed rgba(198, 161, 91, 0.42);
}

.summary-tip svg {
  flex-shrink: 0;
  color: var(--gold-deep);
}

.floor-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  margin-bottom: 18px;
}

.floor-tabs {
  display: flex;
  gap: 8px;
  padding: 5px;
  border-radius: 14px;
  background: rgba(255, 255, 255, 0.6);
  border: 1px solid var(--line);
}

.floor-tab {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  height: 36px;
  padding: 0 16px;
  border: none;
  border-radius: 10px;
  background: transparent;
  color: var(--muted);
  font-size: 13px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.18s ease;
}

.floor-tab:hover {
  color: var(--pine);
  background: rgba(15, 61, 52, 0.06);
}

.floor-tab.active {
  background: var(--pine);
  color: #fff;
  box-shadow: 0 8px 18px rgba(15, 61, 52, 0.2);
}

.space-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.2fr) minmax(360px, 0.8fr);
  gap: 18px;
  align-items: start;
}

.map-card {
  padding: 20px;
}

.map-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 14px;
}

.map-head h2,
.editor-head h2 {
  font-family: var(--font-serif);
  font-size: 20px;
  font-weight: 600;
  color: var(--pine);
}

.map-head p {
  margin-top: 3px;
  line-height: 1.6;
}

.area-strip {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 14px;
  padding-top: 14px;
  border-top: 1px solid var(--line);
}

.area-chip {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  height: 34px;
  padding: 0 12px;
  border: 1px solid var(--line);
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.66);
  color: var(--ink-soft);
  font-size: 12px;
  cursor: pointer;
  transition: all 0.18s ease;
}

.area-chip:hover {
  border-color: var(--moss);
  background: #fff;
}

.area-chip.active {
  border-color: var(--pine);
  background: var(--pine);
  color: #fff;
  box-shadow: 0 8px 16px rgba(15, 61, 52, 0.18);
}

.area-chip.closed {
  opacity: 0.72;
}

.chip-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  flex-shrink: 0;
}

.chip-dot.open {
  background: var(--ok);
}

.chip-dot.restricted {
  background: var(--gold-deep);
}

.chip-dot.closed {
  background: var(--muted);
}

.chip-kind {
  font-size: 10px;
  opacity: 0.6;
}

.area-chip.active .chip-kind {
  opacity: 0.75;
}

/* ---------- 编辑卡 ---------- */
.editor-card {
  position: sticky;
  top: 20px;
  padding: 22px;
}

.editor-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 10px;
}

.editor-head h2 {
  margin-top: 6px;
}

.quick-actions {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
  margin: 15px 0 16px;
  padding-bottom: 16px;
  border-bottom: 1px solid var(--line);
}

.editor-form {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.polygon-input {
  min-height: 82px;
  font-family: ui-monospace, "SFMono-Regular", Consolas, monospace;
  font-size: 12px;
  letter-spacing: 0.02em;
}

.polygon-error {
  display: flex;
  align-items: center;
  gap: 5px;
  font-size: 11px;
  color: var(--danger);
}

.editor-actions {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  margin-top: 2px;
}

.form-error {
  display: flex;
  align-items: center;
  gap: 7px;
  padding: 10px 13px;
  border-radius: 10px;
  background: var(--danger-soft);
  color: var(--danger);
  font-size: 12px;
}

.detail-blocks {
  margin-top: 18px;
  padding-top: 16px;
  border-top: 1px solid var(--line);
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.detail-block h3 {
  display: flex;
  align-items: center;
  gap: 7px;
  margin-bottom: 8px;
  font-size: 11px;
  font-weight: 600;
  letter-spacing: 0.08em;
  color: var(--muted);
  text-transform: uppercase;
}

.detail-block h3 span {
  display: inline-grid;
  place-items: center;
  min-width: 18px;
  height: 18px;
  border-radius: 999px;
  background: rgba(23, 36, 31, 0.07);
  font-size: 10px;
}

.rule-row {
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 5px 0;
  font-size: 12px;
}

.rule-day {
  width: 34px;
  font-weight: 600;
  color: var(--ink-soft);
}

.rule-time {
  flex: 1;
  color: var(--muted);
}

.facility-list,
.shelf-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 7px;
}

.facility-chip,
.shelf-chip {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 4px 10px;
  border-radius: 8px;
  font-size: 11px;
  font-weight: 500;
}

.facility-chip {
  background: rgba(47, 107, 91, 0.09);
  color: var(--moss);
}

.facility-chip.off {
  background: var(--warn-soft);
  color: var(--warn);
}

.shelf-chip {
  background: var(--gold-soft);
  color: var(--gold-deep);
  font-weight: 600;
}

.editor-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 10px;
  padding: 60px 20px;
  text-align: center;
}

.editor-empty strong {
  font-family: var(--font-serif);
  font-size: 16px;
  color: var(--pine);
}

.editor-empty p {
  max-width: 260px;
  font-size: 12px;
  line-height: 1.7;
  color: var(--muted);
}

.inline-error {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 16px;
  padding: 11px 14px;
  border-radius: 10px;
  background: var(--danger-soft);
  color: var(--danger);
  font-size: 12px;
}

.inline-error .btn {
  margin-left: auto;
}

.empty-inline {
  padding: 18px 0;
  text-align: center;
  font-size: 12px;
  color: var(--muted);
}

@media (max-width: 1180px) {
  .summary-row {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }

  .summary-tip {
    display: none;
  }

  .space-grid {
    grid-template-columns: 1fr;
  }

  .editor-card {
    position: static;
  }
}

@media (max-width: 760px) {
  .summary-row {
    grid-template-columns: 1fr;
  }

  .floor-bar {
    flex-direction: column;
    align-items: stretch;
  }

  .map-card,
  .editor-card {
    padding: 16px;
  }
}
</style>
