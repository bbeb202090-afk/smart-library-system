<template>
  <div class="admin-page">
    <div class="summary-row fade-up">
      <div class="summary-card card">
        <span class="summary-icon"><AppIcon name="calendar" :size="19" /></span>
        <div><strong>{{ events.length }}</strong><span>活动总数</span></div>
      </div>
      <div class="summary-card card">
        <span class="summary-icon green"><AppIcon name="check" :size="19" /></span>
        <div><strong>{{ publishedCount }}</strong><span>已发布</span></div>
      </div>
      <div class="summary-card card">
        <span class="summary-icon gold"><AppIcon name="clock" :size="19" /></span>
        <div><strong>{{ draftCount }}</strong><span>筹备中</span></div>
      </div>
      <div class="summary-tip card">
        <AppIcon name="info" :size="17" />
        <span>修改活动场地后，读者从日历点击活动会定位到新的楼层与区域。</span>
      </div>
    </div>

    <section class="card table-card fade-up fade-up-delay-1">
      <div class="table-toolbar">
        <div class="search-box">
          <AppIcon name="search" :size="16" />
          <input
            v-model.trim="filters.keyword"
            placeholder="按活动名称或简介搜索"
            @keyup.enter="load"
          />
          <button v-if="filters.keyword" class="search-clear" @click="clearSearch">
            <AppIcon name="close" :size="13" />
          </button>
        </div>
        <div class="toolbar-actions">
          <button class="btn btn-outline btn-sm" @click="load">
            <AppIcon name="refresh" :size="15" />刷新
          </button>
          <button class="btn btn-primary btn-sm" @click="openCreate">
            <AppIcon name="plus" :size="15" />发布活动
          </button>
        </div>
      </div>

      <div v-if="error" class="inline-error">
        <AppIcon name="warning" :size="16" />{{ error }}
        <button class="btn btn-outline btn-sm" @click="load">重试</button>
      </div>

      <div v-if="loading" class="loading-rows">
        <div v-for="n in 5" :key="n" class="skeleton" style="height: 46px; border-radius: 10px"></div>
      </div>

      <div v-else class="table-wrap">
        <table class="table">
          <thead>
            <tr>
              <th>活动</th>
              <th>时间</th>
              <th>地点</th>
              <th>状态</th>
              <th class="right">操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="event in events" :key="event.id">
              <td>
                <div class="event-cell">
                  <span class="event-date">
                    <strong>{{ dayOf(event.startsAt) }}</strong>
                    <em>{{ monthOf(event.startsAt) }}月</em>
                  </span>
                  <div>
                    <strong>{{ event.title }}</strong>
                    <em>{{ event.description || '暂无简介' }}</em>
                  </div>
                </div>
              </td>
              <td class="muted">
                <div class="time-cell">
                  <span>{{ formatDateTime(event.startsAt) }}</span>
                  <span class="tiny">至 {{ formatDateTime(event.endsAt) }}</span>
                </div>
              </td>
              <td>
                <span class="place-chip">
                  <AppIcon name="pin" :size="13" />{{ event.floorName }} · {{ event.areaName }}
                </span>
              </td>
              <td>
                <span class="badge" :class="eventStatusClass(event.status)">
                  {{ eventStatusLabel(event.status) }}
                </span>
              </td>
              <td class="right">
                <button class="btn btn-outline btn-sm" @click="openEdit(event)">
                  <AppIcon name="edit" :size="14" />编辑
                </button>
              </td>
            </tr>
            <tr v-if="!events.length">
              <td colspan="5">
                <div class="empty-inline">暂无活动，点击“发布活动”新增一场讲座或展览。</div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>

    <Transition name="fade">
      <div v-if="drawerOpen" class="drawer-backdrop" @click.self="closeDrawer"></div>
    </Transition>
    <Transition name="slide">
      <aside v-if="drawerOpen" class="drawer">
        <header class="drawer-head">
          <div>
            <span class="eyebrow">{{ editingId ? 'Edit event' : 'New event' }}</span>
            <h2>{{ editingId ? '编辑馆内活动' : '发布馆内活动' }}</h2>
          </div>
          <button class="btn btn-ghost btn-icon" @click="closeDrawer">
            <AppIcon name="close" :size="19" />
          </button>
        </header>

        <div class="drawer-body">
          <p v-if="formError" class="form-error">
            <AppIcon name="warning" :size="15" />{{ formError }}
          </p>
          <div class="form-grid">
            <div class="field">
              <label>活动标题 *</label>
              <input v-model.trim="form.title" class="input" placeholder="例如 编程入门讲座" />
            </div>
            <div class="field">
              <label>举办区域 *</label>
              <select v-model="form.areaId" class="select">
                <option value="">请选择楼层与区域</option>
                <option v-for="area in areas" :key="area.id" :value="area.id">
                  {{ area.floorName }} · {{ area.name }}
                </option>
              </select>
            </div>
            <div class="field-row">
              <div class="field">
                <label>开始时间 *</label>
                <input v-model="form.startsAt" type="datetime-local" class="input" />
              </div>
              <div class="field">
                <label>结束时间 *</label>
                <input v-model="form.endsAt" type="datetime-local" class="input" />
              </div>
            </div>
            <div class="field">
              <label>活动状态</label>
              <select v-model="form.status" class="select">
                <option value="PUBLISHED">已发布</option>
                <option value="DRAFT">筹备中</option>
                <option value="CANCELLED">已取消</option>
              </select>
            </div>
            <div class="field">
              <label>活动简介</label>
              <textarea v-model.trim="form.description" class="textarea" placeholder="介绍活动内容、适合人群或参与方式…"></textarea>
            </div>
          </div>
        </div>

        <footer class="drawer-foot">
          <button class="btn btn-ghost" @click="closeDrawer">取消</button>
          <button class="btn btn-primary" :disabled="saving" @click="save">
            <span v-if="saving" class="spinner"></span>
            <template v-else><AppIcon name="check" :size="16" />保存活动</template>
          </button>
        </footer>
      </aside>
    </Transition>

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
import { getAreas } from '../../api/guide'
import { createEvent, searchEvents, updateEvent } from '../../api/events'
import {
  eventStatusClass,
  eventStatusLabel,
  formatDateTime
} from '../../utils/format'

const events = ref([])
const areas = ref([])
const loading = ref(false)
const error = ref('')
const filters = reactive({ keyword: '' })

const drawerOpen = ref(false)
const editingId = ref(null)
const saving = ref(false)
const formError = ref('')
const form = reactive(emptyForm())

const notice = ref('')
const noticeError = ref(false)
let noticeTimer = null

const publishedCount = computed(() => events.value.filter((event) => event.status === 'PUBLISHED').length)
const draftCount = computed(() => events.value.filter((event) => event.status === 'DRAFT').length)

function emptyForm() {
  return {
    title: '',
    areaId: '',
    startsAt: '',
    endsAt: '',
    description: '',
    status: 'PUBLISHED'
  }
}

function notify(message, isError = false) {
  notice.value = message
  noticeError.value = isError
  clearTimeout(noticeTimer)
  noticeTimer = setTimeout(() => {
    notice.value = ''
  }, 2800)
}

async function load() {
  loading.value = true
  error.value = ''
  try {
    events.value = await searchEvents(filters.keyword ? { keyword: filters.keyword } : {})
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

function clearSearch() {
  filters.keyword = ''
  load()
}

function openCreate() {
  editingId.value = null
  Object.assign(form, emptyForm())
  formError.value = ''
  drawerOpen.value = true
}

function openEdit(event) {
  editingId.value = event.id
  Object.assign(form, {
    title: event.title || '',
    areaId: event.areaId || '',
    startsAt: toLocalInput(event.startsAt),
    endsAt: toLocalInput(event.endsAt),
    description: event.description || '',
    status: event.status || 'PUBLISHED'
  })
  formError.value = ''
  drawerOpen.value = true
}

function closeDrawer() {
  drawerOpen.value = false
  formError.value = ''
}

async function save() {
  formError.value = ''
  if (!form.title || !form.areaId || !form.startsAt || !form.endsAt) {
    formError.value = '标题、举办区域和起止时间为必填项'
    return
  }
  if (new Date(form.endsAt) <= new Date(form.startsAt)) {
    formError.value = '结束时间必须晚于开始时间'
    return
  }
  saving.value = true
  try {
    const payload = {
      title: form.title,
      areaId: Number(form.areaId),
      startsAt: form.startsAt,
      endsAt: form.endsAt,
      description: form.description,
      status: form.status
    }
    if (editingId.value) {
      await updateEvent(editingId.value, payload)
      notify('活动已更新，读者端日历与楼层定位同步生效')
    } else {
      await createEvent(payload)
      notify('活动已发布')
    }
    closeDrawer()
    await load()
  } catch (e) {
    formError.value = e.message
  } finally {
    saving.value = false
  }
}

function toLocalInput(value) {
  return String(value || '').slice(0, 16)
}

function dayOf(value) {
  return String(value || '').slice(8, 10)
}

function monthOf(value) {
  return Number(String(value || '').slice(5, 7)) || '—'
}

onMounted(() => {
  loadAreas()
  load()
})
onBeforeUnmount(() => clearTimeout(noticeTimer))
</script>

<style scoped>
.summary-row {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr)) minmax(240px, 1.4fr);
  gap: 14px;
  margin-bottom: 20px;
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

.table-card {
  overflow: hidden;
}

.table-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 15px 18px;
  border-bottom: 1px solid var(--line);
}

.search-box {
  position: relative;
  display: flex;
  align-items: center;
  flex: 1;
  max-width: 380px;
}

.search-box > svg {
  position: absolute;
  left: 12px;
  color: var(--muted);
  pointer-events: none;
}

.search-box input {
  width: 100%;
  height: 38px;
  padding: 0 34px 0 36px;
  border: 1px solid var(--line-strong);
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.7);
  font-size: 13px;
}

.search-box input:focus {
  outline: none;
  border-color: var(--moss);
  box-shadow: 0 0 0 3px rgba(47, 107, 91, 0.1);
}

.search-clear {
  position: absolute;
  right: 8px;
  display: grid;
  place-items: center;
  width: 22px;
  height: 22px;
  border: none;
  border-radius: 50%;
  background: rgba(23, 36, 31, 0.06);
  color: var(--muted);
  cursor: pointer;
}

.toolbar-actions {
  display: flex;
  gap: 8px;
}

.event-cell {
  display: flex;
  align-items: center;
  gap: 11px;
}

.event-date {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  width: 42px;
  height: 46px;
  flex-shrink: 0;
  border-radius: 9px;
  background: rgba(15, 61, 52, 0.07);
  line-height: 1.1;
}

.event-date strong {
  font-family: var(--font-serif);
  font-size: 18px;
  color: var(--pine);
}

.event-date em {
  font-style: normal;
  font-size: 9px;
  color: var(--muted);
}

.event-cell div {
  display: flex;
  flex-direction: column;
  line-height: 1.4;
  max-width: 280px;
}

.event-cell div strong {
  font-size: 13px;
  color: var(--ink);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.event-cell div em {
  font-style: normal;
  font-size: 11px;
  color: var(--muted);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.time-cell {
  display: flex;
  flex-direction: column;
  font-size: 12px;
  line-height: 1.6;
  /* 日期时间不换行，避免窄屏时逐字折行 */
  white-space: nowrap;
  font-variant-numeric: tabular-nums;
}

.place-chip {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 4px 9px;
  border-radius: 8px;
  background: rgba(47, 107, 91, 0.08);
  color: var(--moss);
  font-size: 11px;
  font-weight: 500;
  white-space: nowrap;
}

.right {
  text-align: right;
}

.loading-rows {
  display: flex;
  flex-direction: column;
  gap: 9px;
  padding: 16px 18px;
}

.inline-error {
  display: flex;
  align-items: center;
  gap: 8px;
  margin: 14px 18px;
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
  padding: 30px 0;
  text-align: center;
  font-size: 12px;
  color: var(--muted);
}

.drawer-backdrop {
  position: fixed;
  inset: 0;
  z-index: 90;
  background: rgba(12, 30, 26, 0.42);
  backdrop-filter: blur(3px);
}

.drawer {
  position: fixed;
  top: 0;
  right: 0;
  z-index: 91;
  display: flex;
  flex-direction: column;
  width: min(520px, 100vw);
  height: 100vh;
  background: var(--paper-2);
  box-shadow: -30px 0 80px rgba(12, 30, 26, 0.26);
}

.drawer-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 14px;
  padding: 26px 28px 18px;
  border-bottom: 1px solid var(--line);
}

.drawer-head h2 {
  margin-top: 6px;
  font-family: var(--font-serif);
  font-size: 24px;
  font-weight: 600;
  color: var(--pine);
}

.drawer-body {
  flex: 1;
  overflow-y: auto;
  padding: 24px 28px;
}

.drawer-foot {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  padding: 16px 28px;
  border-top: 1px solid var(--line);
  background: rgba(255, 255, 255, 0.5);
}

.form-error {
  display: flex;
  align-items: center;
  gap: 7px;
  margin-bottom: 16px;
  padding: 10px 13px;
  border-radius: 10px;
  background: var(--danger-soft);
  color: var(--danger);
  font-size: 12px;
}

.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.22s ease;
}

.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}

.slide-enter-active,
.slide-leave-active {
  transition: transform 0.28s cubic-bezier(0.22, 0.7, 0.3, 1);
}

.slide-enter-from,
.slide-leave-to {
  transform: translateX(100%);
}

@media (max-width: 1180px) {
  .summary-row {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }

  .summary-tip {
    display: none;
  }
}

@media (max-width: 720px) {
  .summary-row {
    grid-template-columns: 1fr;
  }

  .table-toolbar {
    flex-direction: column;
    align-items: stretch;
  }

  .search-box {
    max-width: none;
  }

  .toolbar-actions {
    justify-content: flex-end;
  }
}
</style>
