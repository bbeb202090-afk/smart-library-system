<template>
  <div class="page events-page">
    <header class="page-head">
      <div>
        <span class="eyebrow">Events calendar</span>
        <h1>馆内活动</h1>
        <p>讲座、展览、分享会与培训，按日期和区域筛选；点击活动可跳到楼层导览中的举办地点。</p>
      </div>
      <div class="page-actions">
        <router-link to="/guide" class="btn btn-outline">
          <AppIcon name="map" :size="16" />查看楼层图
        </router-link>
      </div>
    </header>

    <section class="filter-card card fade-up">
      <div class="filter-grid">
        <div class="field">
          <label>开始日期</label>
          <input v-model="filters.from" type="date" class="input" />
        </div>
        <div class="field">
          <label>结束日期</label>
          <input v-model="filters.to" type="date" class="input" />
        </div>
        <div class="field">
          <label>举办区域</label>
          <select v-model="filters.areaId" class="select">
            <option value="">全部区域</option>
            <option v-for="area in areas" :key="area.id" :value="area.id">
              {{ area.floorName }} · {{ area.name }}
            </option>
          </select>
        </div>
        <div class="field keyword-field">
          <label>关键词</label>
          <input
            v-model.trim="filters.keyword"
            class="input"
            placeholder="活动名称或简介"
            @keyup.enter="load"
          />
        </div>
        <div class="filter-actions">
          <button class="btn btn-primary" @click="load">
            <AppIcon name="search" :size="16" />查询
          </button>
          <button class="btn btn-ghost" @click="reset">重置</button>
        </div>
      </div>
    </section>

    <div v-if="error" class="error-box">
      <AppIcon name="warning" :size="18" />
      <span>{{ error }}</span>
      <button class="btn btn-outline btn-sm" @click="load">重试</button>
    </div>

    <section class="events-section fade-up fade-up-delay-1">
      <div class="section-head">
        <div>
          <h2>活动日历</h2>
          <p class="tiny muted">共 {{ events.length }} 场活动 · 活动时间为演示数据生成的近期安排</p>
        </div>
        <span class="calendar-note">
          <AppIcon name="calendar" :size="14" />
          {{ todayText }}
        </span>
      </div>

      <div v-if="loading" class="event-grid">
        <div v-for="n in 4" :key="n" class="skeleton" style="height: 210px; border-radius: 18px"></div>
      </div>

      <div v-else-if="events.length" class="event-grid">
        <article v-for="event in events" :key="event.id" class="event-card card">
          <div class="date-block">
            <span class="month">{{ dateParts(event.startsAt).month }}月</span>
            <strong>{{ dateParts(event.startsAt).day }}</strong>
            <span class="weekday">{{ weekdayOf(event.startsAt) }}</span>
          </div>

          <div class="event-body">
            <div class="event-top">
              <span class="badge" :class="eventStatusClass(event.status)">
                {{ eventStatusLabel(event.status) }}
              </span>
              <span class="tiny muted mono">{{ eventDateRange(event) }}</span>
            </div>

            <h3>{{ event.title }}</h3>
            <p class="desc">{{ event.description || '暂无活动介绍。' }}</p>

            <div class="event-meta">
              <span><AppIcon name="pin" :size="14" />{{ event.floorName }} · {{ event.areaName }}</span>
              <span><AppIcon name="clock" :size="14" />{{ eventTimeRange(event) }}</span>
            </div>

            <div class="event-foot">
              <span class="tag">{{ event.areaName }}</span>
              <router-link
                :to="`/guide?floor=${event.floorId}&area=${event.areaId}`"
                class="btn btn-outline btn-sm"
              >
                在导览中查看<AppIcon name="arrowRight" :size="14" />
              </router-link>
            </div>
          </div>
        </article>
      </div>

      <EmptyState
        v-else
        icon="calendar"
        title="这段时间没有活动"
        description="调整日期范围或清空关键词再查一次。馆员发布新活动后，这里会立即同步。"
      >
        <button class="btn btn-outline btn-sm" @click="reset">查看全部活动</button>
      </EmptyState>
    </section>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import AppIcon from '../../components/AppIcon.vue'
import EmptyState from '../../components/EmptyState.vue'
import { getAreas } from '../../api/guide'
import { searchEvents } from '../../api/events'
import {
  eventStatusClass,
  eventStatusLabel,
  formatDate,
  formatDateTime,
  formatTime
} from '../../utils/format'

const filters = reactive({
  from: '',
  to: '',
  areaId: '',
  keyword: ''
})

const events = ref([])
const areas = ref([])
const loading = ref(false)
const error = ref('')

const todayText = computed(() => {
  const now = new Date()
  const weekdays = ['周日', '周一', '周二', '周三', '周四', '周五', '周六']
  return `${now.getFullYear()} 年 ${now.getMonth() + 1} 月 ${now.getDate()} 日 · ${weekdays[now.getDay()]}`
})

async function load() {
  loading.value = true
  error.value = ''
  const params = {}
  if (filters.from) params.from = filters.from
  if (filters.to) params.to = filters.to
  if (filters.areaId) params.areaId = filters.areaId
  if (filters.keyword) params.keyword = filters.keyword
  try {
    events.value = await searchEvents(params)
  } catch (e) {
    error.value = e.message
  } finally {
    loading.value = false
  }
}

async function loadAreas() {
  try {
    areas.value = await getAreas()
  } catch {
    areas.value = []
  }
}

function reset() {
  filters.from = ''
  filters.to = ''
  filters.areaId = ''
  filters.keyword = ''
  load()
}

function dateParts(value) {
  const text = String(value || '')
  return {
    month: Number(text.slice(5, 7)) || '—',
    day: Number(text.slice(8, 10)) || '—'
  }
}

function weekdayOf(value) {
  if (!value) return ''
  const date = new Date(String(value).replace(' ', 'T'))
  return ['周日', '周一', '周二', '周三', '周四', '周五', '周六'][date.getDay()] || ''
}

function eventDateRange(event) {
  if (formatDate(event.startsAt) === formatDate(event.endsAt)) {
    return formatDate(event.startsAt)
  }
  return `${formatDate(event.startsAt)} — ${formatDate(event.endsAt)}`
}

function eventTimeRange(event) {
  if (formatDate(event.startsAt) === formatDate(event.endsAt)) {
    return `${formatTime(event.startsAt)} — ${formatTime(event.endsAt)}`
  }
  return `${formatDateTime(event.startsAt)} — ${formatDateTime(event.endsAt)}`
}

onMounted(() => {
  loadAreas()
  load()
})
</script>

<style scoped>
.filter-card {
  padding: 20px 22px;
  margin-bottom: 28px;
}

.filter-grid {
  display: grid;
  grid-template-columns: 1fr 1fr 1.2fr 1.4fr auto;
  gap: 14px;
  align-items: end;
}

.filter-actions {
  display: flex;
  gap: 8px;
}

.calendar-note {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 6px 12px;
  border-radius: 999px;
  background: rgba(198, 161, 91, 0.12);
  color: var(--gold-deep);
  font-size: 11px;
  font-weight: 600;
}

.event-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 18px;
}

.event-card {
  display: flex;
  gap: 0;
  overflow: hidden;
  transition: transform 0.22s ease, box-shadow 0.22s ease;
}

.event-card:hover {
  transform: translateY(-4px);
  box-shadow: var(--shadow-md);
}

.date-block {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 1px;
  width: 96px;
  flex-shrink: 0;
  padding: 18px 10px;
  color: #fff;
  background:
    radial-gradient(circle at 50% 0%, rgba(255, 255, 255, 0.12), transparent 60%),
    linear-gradient(165deg, var(--pine), var(--pine-2));
}

.date-block .month {
  font-size: 10px;
  letter-spacing: 0.14em;
  color: rgba(231, 211, 168, 0.8);
}

.date-block strong {
  font-family: var(--font-serif);
  font-size: 36px;
  line-height: 1.15;
  font-weight: 600;
  color: var(--gold-soft);
}

.date-block .weekday {
  font-size: 10px;
  color: rgba(255, 255, 255, 0.5);
}

.event-body {
  display: flex;
  flex-direction: column;
  min-width: 0;
  padding: 17px 19px;
  flex: 1;
}

.event-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.event-body h3 {
  margin-top: 10px;
  font-family: var(--font-serif);
  font-size: 18px;
  font-weight: 600;
  color: var(--pine);
  line-height: 1.45;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.desc {
  margin-top: 6px;
  font-size: 12px;
  line-height: 1.75;
  color: var(--muted);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.event-meta {
  display: flex;
  flex-direction: column;
  gap: 5px;
  margin-top: 11px;
  padding-top: 11px;
  border-top: 1px dashed var(--line);
  font-size: 12px;
  color: var(--ink-soft);
}

.event-meta span {
  display: flex;
  align-items: center;
  gap: 6px;
}

.event-meta svg {
  color: var(--gold-deep);
  flex-shrink: 0;
}

.event-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-top: 12px;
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

@media (max-width: 1080px) {
  .filter-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .filter-actions {
    grid-column: 1 / -1;
  }
}

@media (max-width: 820px) {
  .event-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 540px) {
  .filter-grid {
    grid-template-columns: 1fr;
  }

  .date-block {
    width: 76px;
  }

  .date-block strong {
    font-size: 30px;
  }
}
</style>
