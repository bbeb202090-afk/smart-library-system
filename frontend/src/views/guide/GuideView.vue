<template>
  <div class="page guide-page">
    <header class="page-head">
      <div>
        <span class="eyebrow">Indoor guide</span>
        <h1>楼层导览</h1>
        <p>选择楼层与区域，查看开放时段、书架位置和设施点位；开放状态按当前时间与身份实时判定。</p>
      </div>
      <div class="floor-tabs">
        <button
          v-for="floor in floors"
          :key="floor.id"
          class="floor-tab"
          :class="{ active: floor.id === floorId }"
          @click="selectFloor(floor.id)"
        >
          <AppIcon name="building" :size="16" />
          {{ floor.name }}
        </button>
      </div>
    </header>

    <div v-if="error" class="error-box">
      <AppIcon name="warning" :size="18" />
      <span>{{ error }}</span>
      <button class="btn btn-outline btn-sm" @click="loadGuide">重试</button>
    </div>

    <div class="guide-layout">
      <section class="map-card card fade-up">
        <div class="map-head">
          <div>
            <h2>{{ currentFloor?.name || '楼层' }}平面图</h2>
            <p class="tiny muted">点击平面图区域查看详情，或使用下方搜索定位场所。</p>
          </div>
          <div class="map-stats">
            <span class="badge badge-ok">开放 {{ openCount }}</span>
            <span class="badge badge-warn">限馆员 {{ restrictedCount }}</span>
            <span class="badge badge-muted">关闭 {{ closedCount }}</span>
          </div>
        </div>

        <div v-if="loading" class="skeleton" style="height: 470px; border-radius: 20px"></div>
        <FloorMap
          v-else-if="currentFloor"
          :floor="currentFloor"
          :areas="areas"
          :selected-id="selected?.id"
          @select="selectArea"
        />

        <div class="place-search">
          <div class="search-input">
            <AppIcon name="search" :size="17" />
            <input
              v-model.trim="keyword"
              placeholder="搜索场所或设施，例如：打印、自习、服务台"
              @keyup.enter="runSearch"
            />
          </div>
          <button class="btn btn-primary btn-sm" :disabled="searching" @click="runSearch">
            <span v-if="searching" class="spinner"></span>
            <template v-else>搜索场所</template>
          </button>
          <button v-if="placeMode" class="btn btn-ghost btn-sm" @click="clearSearch">清除</button>
        </div>

        <div v-if="placeMode" class="place-results">
          <div class="place-results-head">
            <strong>搜索结果</strong>
            <span class="tiny muted">找到 {{ places.length }} 处，点击可定位</span>
          </div>
          <button
            v-for="place in places"
            :key="`${place.type}-${place.id}`"
            class="place-result"
            @click="choosePlace(place)"
          >
            <span class="place-icon">
              <AppIcon :name="place.type === 'AREA' ? 'building' : facilityIcon(place.kind)" :size="15" />
            </span>
            <span class="place-text">
              <strong>{{ place.name }}</strong>
              <em>{{ place.floorName }} · {{ place.areaName || '—' }} · {{ place.description }}</em>
            </span>
            <span class="badge" :class="placeStatusClass(place.status)">
              {{ placeStatusLabel(place.status) }}
            </span>
          </button>
          <div v-if="!places.length" class="empty-inline">没有找到匹配的场所，换一个关键词试试。</div>
        </div>
      </section>

      <aside class="side-panel card fade-up fade-up-delay-1">
        <template v-if="selected">
          <div class="detail-head">
            <button class="back" @click="selected = null">
              <AppIcon name="arrowLeft" :size="14" />全部区域
            </button>
            <span class="badge" :class="openStateClass(selected.openState)">
              {{ openStateLabel(selected.openState) }}
            </span>
          </div>
          <h2 class="detail-title">{{ selected.name }}</h2>
          <p class="detail-kind">{{ kindLabel(selected.kind) }} · {{ selected.openReason }}</p>

          <div class="quick-stats">
            <div><strong>{{ selected.shelves.length }}</strong><span>书架</span></div>
            <div><strong>{{ selected.facilities.length }}</strong><span>设施</span></div>
            <div><strong>{{ selected.rules.length }}</strong><span>时段</span></div>
          </div>

          <div class="detail-section">
            <h3>开放规则</h3>
            <div v-for="rule in selected.rules" :key="rule.id" class="rule-row">
              <span class="rule-day">{{ weekdayLabel(rule.weekday) }}</span>
              <span class="rule-time mono">{{ formatTime(rule.startTime) }} — {{ formatTime(rule.endTime) }}</span>
              <span class="tag">{{ roleLabel(rule.accessRole) }}</span>
            </div>
            <p v-if="!selected.rules.length" class="tiny muted">未配置开放规则，默认全天开放。</p>
          </div>

          <div v-if="selected.shelves.length" class="detail-section">
            <h3>书架 <span>{{ selected.shelves.length }}</span></h3>
            <div class="chips">
              <span v-for="shelf in selected.shelves" :key="shelf.id" class="shelf-chip">
                <AppIcon name="shelf" :size="12" />{{ shelf.code }}
              </span>
            </div>
          </div>

          <div v-if="selected.facilities.length" class="detail-section">
            <h3>设施 <span>{{ selected.facilities.length }}</span></h3>
            <div v-for="facility in selected.facilities" :key="facility.id" class="facility-row">
              <span class="facility-ico">
                <AppIcon :name="facilityIcon(facility.type)" :size="15" />
              </span>
              <span class="grow">{{ facility.name }}</span>
              <span class="badge" :class="facility.status === 'AVAILABLE' ? 'badge-ok' : 'badge-muted'">
                {{ facility.status === 'AVAILABLE' ? '可用' : '维护中' }}
              </span>
            </div>
          </div>
        </template>

        <template v-else>
          <div class="side-head">
            <h2>本层区域</h2>
            <span class="badge badge-gold">{{ areas.length }} 处</span>
          </div>
          <p class="side-sub">开放状态按当前时间与身份实时计算，点击区域查看详情。</p>

          <div class="area-list">
            <button v-for="area in areas" :key="area.id" class="area-item" @click="selectArea(area)">
              <span class="area-state" :class="area.openState.toLowerCase()"></span>
              <span class="area-text">
                <strong>{{ area.name }}</strong>
                <em>{{ kindLabel(area.kind) }} · {{ area.openReason }}</em>
              </span>
              <span class="badge" :class="openStateClass(area.openState)">
                {{ openStateLabel(area.openState) }}
              </span>
            </button>
            <div v-if="!areas.length" class="empty-inline">该楼层暂无区域。</div>
          </div>

          <div class="side-foot">
            <span class="dot"></span>
            今日开放 {{ openCount }} 处 · 限馆员 {{ restrictedCount }} 处
          </div>
        </template>
      </aside>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import AppIcon from '../../components/AppIcon.vue'
import FloorMap from '../../components/FloorMap.vue'
import { getFloorGuide, getFloors, searchPlaces } from '../../api/guide'
import {
  facilityIcon,
  formatTime,
  kindLabel,
  openStateClass,
  openStateLabel,
  roleLabel,
  weekdayLabel
} from '../../utils/format'

const route = useRoute()

const floors = ref([])
const floorId = ref(null)
const guide = ref(null)
const selected = ref(null)
const loading = ref(false)
const error = ref('')

const keyword = ref('')
const places = ref([])
const searching = ref(false)
const placeMode = ref(false)
const pendingAreaId = ref(Number(route.query.area) || null)

const areas = computed(() => guide.value?.areas || [])
const currentFloor = computed(
  () => guide.value?.floor || floors.value.find((floor) => floor.id === floorId.value) || null
)
const openCount = computed(() => areas.value.filter((area) => area.openState === 'OPEN').length)
const restrictedCount = computed(() => areas.value.filter((area) => area.openState === 'RESTRICTED').length)
const closedCount = computed(() => areas.value.filter((area) => area.openState === 'CLOSED').length)

async function init() {
  try {
    const data = await getFloors()
    floors.value = data
    const queryFloor = Number(route.query.floor)
    floorId.value = data.some((floor) => floor.id === queryFloor) ? queryFloor : data[0]?.id ?? null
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
    if (pendingAreaId.value) {
      const target = data.areas.find((area) => area.id === pendingAreaId.value)
      if (target) selected.value = target
      pendingAreaId.value = null
    } else if (selected.value && !data.areas.some((area) => area.id === selected.value.id)) {
      selected.value = null
    }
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
  placeMode.value = false
  places.value = []
  await loadGuide()
}

function selectArea(area) {
  selected.value = area
}

async function runSearch() {
  if (!keyword.value) {
    clearSearch()
    return
  }
  searching.value = true
  try {
    places.value = await searchPlaces({ keyword: keyword.value, floorId: floorId.value })
    placeMode.value = true
  } catch (e) {
    error.value = e.message
  } finally {
    searching.value = false
  }
}

function clearSearch() {
  keyword.value = ''
  places.value = []
  placeMode.value = false
}

async function choosePlace(place) {
  if (place.floorId && place.floorId !== floorId.value) {
    floorId.value = place.floorId
    await loadGuide()
  }
  const targetId = place.type === 'AREA' ? place.id : place.areaId
  const target = areas.value.find((area) => area.id === targetId)
  if (target) selected.value = target
}

function placeStatusLabel(status) {
  if (status === 'MAINTENANCE') return '维护中'
  if (status === 'CLOSED') return '已关闭'
  if (status === 'OPEN' || status === 'AVAILABLE') return '可用'
  return status
}

function placeStatusClass(status) {
  return status === 'MAINTENANCE' || status === 'CLOSED' ? 'badge-muted' : 'badge-ok'
}

onMounted(init)
</script>

<style scoped>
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
  height: 38px;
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

.guide-layout {
  display: grid;
  grid-template-columns: minmax(0, 1.65fr) minmax(320px, 0.85fr);
  gap: 20px;
  align-items: start;
}

.map-card {
  padding: 20px;
}

.map-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 14px;
  margin-bottom: 15px;
}

.map-head h2 {
  font-family: var(--font-serif);
  font-size: 20px;
  font-weight: 600;
  color: var(--pine);
}

.map-head p {
  margin-top: 3px;
}

.map-stats {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}

.place-search {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 15px;
}

.search-input {
  position: relative;
  flex: 1;
  display: flex;
  align-items: center;
}

.search-input svg {
  position: absolute;
  left: 13px;
  color: var(--muted);
  pointer-events: none;
}

.search-input input {
  width: 100%;
  height: 40px;
  padding: 0 14px 0 38px;
  border: 1px solid var(--line-strong);
  border-radius: 11px;
  background: rgba(255, 255, 255, 0.8);
  font-size: 13px;
}

.search-input input:focus {
  outline: none;
  border-color: var(--moss);
  box-shadow: 0 0 0 4px rgba(47, 107, 91, 0.1);
}

.place-results {
  margin-top: 12px;
  padding: 14px;
  border-radius: 14px;
  background: rgba(47, 107, 91, 0.045);
  border: 1px dashed rgba(47, 107, 91, 0.22);
}

.place-results-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
}

.place-results-head strong {
  font-size: 12px;
  color: var(--pine);
}

.place-result {
  display: flex;
  align-items: center;
  gap: 10px;
  width: 100%;
  padding: 9px 10px;
  border: none;
  border-radius: 10px;
  background: transparent;
  text-align: left;
  cursor: pointer;
  transition: background 0.16s ease;
}

.place-result:hover {
  background: rgba(255, 255, 255, 0.7);
}

.place-icon {
  display: grid;
  place-items: center;
  width: 30px;
  height: 30px;
  flex-shrink: 0;
  border-radius: 9px;
  background: rgba(198, 161, 91, 0.16);
  color: var(--gold-deep);
}

.place-text {
  display: flex;
  flex-direction: column;
  flex: 1;
  min-width: 0;
}

.place-text strong {
  font-size: 13px;
  color: var(--ink);
}

.place-text em {
  font-style: normal;
  font-size: 11px;
  color: var(--muted);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.side-panel {
  padding: 22px;
  position: sticky;
  top: 96px;
}

.side-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}

.side-head h2,
.detail-title {
  font-family: var(--font-serif);
  font-size: 21px;
  font-weight: 600;
  color: var(--pine);
}

.side-sub {
  margin: 5px 0 15px;
  font-size: 12px;
  line-height: 1.7;
  color: var(--muted);
}

.area-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.area-item {
  display: flex;
  align-items: center;
  gap: 11px;
  width: 100%;
  padding: 12px 12px;
  border: 1px solid var(--line);
  border-radius: 13px;
  background: rgba(255, 255, 255, 0.55);
  text-align: left;
  cursor: pointer;
  transition: all 0.18s ease;
}

.area-item:hover {
  border-color: var(--moss);
  background: #fff;
  transform: translateX(2px);
}

.area-state {
  width: 8px;
  height: 8px;
  flex-shrink: 0;
  border-radius: 50%;
}

.area-state.open {
  background: var(--ok);
  box-shadow: 0 0 0 4px rgba(47, 125, 94, 0.12);
}

.area-state.restricted {
  background: var(--gold-deep);
  box-shadow: 0 0 0 4px rgba(169, 129, 58, 0.14);
}

.area-state.closed {
  background: var(--muted);
  box-shadow: 0 0 0 4px rgba(113, 128, 121, 0.12);
}

.area-text {
  display: flex;
  flex-direction: column;
  flex: 1;
  min-width: 0;
}

.area-text strong {
  font-size: 13px;
  color: var(--ink);
}

.area-text em {
  font-style: normal;
  font-size: 11px;
  color: var(--muted);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.side-foot {
  display: flex;
  align-items: center;
  gap: 9px;
  margin-top: 16px;
  padding-top: 14px;
  border-top: 1px solid var(--line);
  font-size: 11px;
  color: var(--muted);
}

.detail-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-bottom: 14px;
}

.back {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  border: none;
  background: transparent;
  padding: 0;
  color: var(--muted);
  font-size: 12px;
  cursor: pointer;
}

.back:hover {
  color: var(--pine);
}

.detail-kind {
  margin-top: 4px;
  font-size: 12px;
  color: var(--muted);
}

.quick-stats {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 1px;
  margin: 18px 0;
  border-radius: 12px;
  overflow: hidden;
  background: var(--line);
}

.quick-stats div {
  display: flex;
  flex-direction: column;
  gap: 2px;
  padding: 12px 8px;
  background: rgba(255, 255, 255, 0.72);
  text-align: center;
}

.quick-stats strong {
  font-family: var(--font-serif);
  font-size: 21px;
  color: var(--pine);
  line-height: 1;
}

.quick-stats span {
  font-size: 10px;
  color: var(--muted);
}

.detail-section {
  padding-top: 15px;
  margin-top: 15px;
  border-top: 1px solid var(--line);
}

.detail-section h3 {
  display: flex;
  align-items: center;
  gap: 7px;
  margin-bottom: 10px;
  font-size: 12px;
  font-weight: 600;
  letter-spacing: 0.08em;
  color: var(--muted);
  text-transform: uppercase;
}

.detail-section h3 span {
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
  padding: 6px 0;
  font-size: 12px;
}

.rule-day {
  width: 34px;
  color: var(--ink-soft);
  font-weight: 600;
}

.rule-time {
  flex: 1;
  color: var(--muted);
}

.chips {
  display: flex;
  flex-wrap: wrap;
  gap: 7px;
}

.shelf-chip {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 4px 10px;
  border-radius: 8px;
  background: var(--gold-soft);
  color: var(--gold-deep);
  font-size: 11px;
  font-weight: 600;
}

.facility-row {
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 7px 0;
  font-size: 12px;
}

.facility-ico {
  display: grid;
  place-items: center;
  width: 28px;
  height: 28px;
  border-radius: 8px;
  background: rgba(47, 107, 91, 0.09);
  color: var(--moss);
}

.empty-inline {
  padding: 18px 0;
  text-align: center;
  font-size: 12px;
  color: var(--muted);
}

.error-box {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 14px 18px;
  margin-bottom: 18px;
  border-radius: 14px;
  background: var(--danger-soft);
  color: var(--danger);
  font-size: 13px;
}

.error-box .btn {
  margin-left: auto;
}

@media (max-width: 1000px) {
  .guide-layout {
    grid-template-columns: 1fr;
  }

  .side-panel {
    position: static;
  }
}

@media (max-width: 640px) {
  .map-card {
    padding: 14px;
  }

  .map-head {
    flex-direction: column;
  }

  .place-search {
    flex-wrap: wrap;
  }

  .search-input {
    flex-basis: 100%;
  }
}
</style>
