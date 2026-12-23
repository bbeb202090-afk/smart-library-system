<template>
  <div class="page loans-page">
    <header class="page-head">
      <div>
        <span class="eyebrow">My reading</span>
        <h1>我的借阅</h1>
        <p>查看在借、逾期和已归还记录。到期时间以借出时系统计算为准。</p>
      </div>
      <div class="page-actions">
        <router-link to="/catalog" class="btn btn-outline">
          <AppIcon name="book" :size="16" />去借一本书
        </router-link>
      </div>
    </header>

    <section class="stats fade-up">
      <div class="stat-card card">
        <span class="stat-icon"><AppIcon name="book" :size="20" /></span>
        <div>
          <strong>{{ activeCount }}</strong>
          <span>当前在借</span>
        </div>
      </div>
      <div class="stat-card card" :class="{ alert: overdueCount > 0 }">
        <span class="stat-icon"><AppIcon name="clock" :size="20" /></span>
        <div>
          <strong>{{ overdueCount }}</strong>
          <span>已逾期</span>
        </div>
      </div>
      <div class="stat-card card">
        <span class="stat-icon"><AppIcon name="check" :size="20" /></span>
        <div>
          <strong>{{ returnedCount }}</strong>
          <span>历史归还</span>
        </div>
      </div>
      <div class="stat-card card quote-stat">
        <p>“读书是在别人思想的帮助下，建立起自己的思想。”</p>
        <span>— 鲁巴金</span>
      </div>
    </section>

    <div v-if="error" class="error-box">
      <AppIcon name="warning" :size="18" />
      <span>{{ error }}</span>
      <button class="btn btn-outline btn-sm" @click="load">重试</button>
    </div>

    <section class="card records fade-up fade-up-delay-1">
      <div class="records-head">
        <div class="filter-tabs">
          <button
            v-for="tab in tabs"
            :key="tab.key"
            class="filter-tab"
            :class="{ active: filter === tab.key }"
            @click="filter = tab.key"
          >
            {{ tab.label }}
            <span>{{ tab.count }}</span>
          </button>
        </div>
        <span class="tiny muted">共 {{ loans.length }} 条记录</span>
      </div>

      <div v-if="loading" class="loading-rows">
        <div v-for="n in 3" :key="n" class="skeleton" style="height: 54px; border-radius: 12px"></div>
      </div>

      <div v-else-if="filtered.length" class="table-wrap">
        <table class="table">
          <thead>
            <tr>
              <th>图书</th>
              <th>条码</th>
              <th>借出时间</th>
              <th>应还时间</th>
              <th>状态</th>
              <th class="right">到期提醒</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="loan in filtered" :key="loan.id" :class="{ overdue: loan.status === 'OVERDUE' }">
              <td>
                <router-link :to="`/catalog/${loan.bookId}`" class="book-link">
                  {{ loan.bookTitle }}
                </router-link>
                <div class="tiny muted">{{ loan.readerName }} · {{ loan.readerNo }}</div>
              </td>
              <td><span class="mono barcode">{{ loan.barcode }}</span></td>
              <td class="muted">{{ formatDateTime(loan.borrowedAt) }}</td>
              <td class="muted">{{ formatDateTime(loan.dueAt) }}</td>
              <td>
                <span class="badge" :class="loanStatusClass(loan.status)">
                  {{ loanStatusLabel(loan.status) }}
                </span>
              </td>
              <td class="right">
                <span v-if="loan.status === 'RETURNED'" class="tiny muted">
                  {{ formatDateTime(loan.returnedAt) }} 已还
                </span>
                <span v-else class="due-chip" :class="dueClass(loan)">
                  {{ dueText(loan) }}
                </span>
              </td>
            </tr>
          </tbody>
        </table>
      </div>

      <EmptyState
        v-else
        icon="loan"
        :title="filter === 'all' ? '还没有借阅记录' : '这个分类下暂无记录'"
        description="到图书目录挑一本书，携带读者号和图书条码到服务台即可办理借阅。"
      >
        <router-link to="/catalog" class="btn btn-outline btn-sm">浏览馆藏</router-link>
      </EmptyState>
    </section>

    <section class="help-card fade-up fade-up-delay-2">
      <div class="help-icon"><AppIcon name="info" :size="20" /></div>
      <div>
        <strong>借阅小提示</strong>
        <p>每本实体书借期 30 天，可在到期前到一层总服务台办理归还。归还时请同时提供读者号与图书条码，馆员会在同一事务中恢复副本状态。</p>
      </div>
    </section>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import AppIcon from '../../components/AppIcon.vue'
import EmptyState from '../../components/EmptyState.vue'
import { myLoans } from '../../api/loans'
import {
  daysLeft,
  formatDateTime,
  loanStatusClass,
  loanStatusLabel
} from '../../utils/format'

const loans = ref([])
const loading = ref(false)
const error = ref('')
const filter = ref('all')

const activeCount = computed(() => loans.value.filter((loan) => loan.status !== 'RETURNED').length)
const overdueCount = computed(() => loans.value.filter((loan) => loan.status === 'OVERDUE').length)
const returnedCount = computed(() => loans.value.filter((loan) => loan.status === 'RETURNED').length)

const tabs = computed(() => [
  { key: 'all', label: '全部', count: loans.value.length },
  { key: 'active', label: '在借', count: activeCount.value },
  { key: 'overdue', label: '逾期', count: overdueCount.value },
  { key: 'returned', label: '已归还', count: returnedCount.value }
])

const filtered = computed(() => {
  if (filter.value === 'active') return loans.value.filter((loan) => loan.status !== 'RETURNED')
  if (filter.value === 'overdue') return loans.value.filter((loan) => loan.status === 'OVERDUE')
  if (filter.value === 'returned') return loans.value.filter((loan) => loan.status === 'RETURNED')
  return loans.value
})

async function load() {
  loading.value = true
  error.value = ''
  try {
    loans.value = await myLoans()
  } catch (e) {
    error.value = e.message
  } finally {
    loading.value = false
  }
}

function dueText(loan) {
  const days = daysLeft(loan.dueAt)
  if (days === null) return '—'
  if (days < 0) return `逾期 ${Math.abs(days)} 天`
  if (days === 0) return '今天到期'
  return `还剩 ${days} 天`
}

function dueClass(loan) {
  const days = daysLeft(loan.dueAt)
  if (days !== null && days < 0) return 'danger'
  if (days !== null && days <= 3) return 'warn'
  return 'ok'
}

onMounted(load)
</script>

<style scoped>
.stats {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr)) minmax(240px, 1.2fr);
  gap: 16px;
  margin-bottom: 24px;
}

.stat-card {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 20px;
}

.stat-icon {
  display: grid;
  place-items: center;
  width: 46px;
  height: 46px;
  border-radius: 14px;
  color: var(--pine);
  background: rgba(47, 107, 91, 0.1);
}

.stat-card.alert .stat-icon {
  color: var(--danger);
  background: var(--danger-soft);
}

.stat-card > div {
  display: flex;
  flex-direction: column;
  line-height: 1.15;
}

.stat-card strong {
  font-family: var(--font-serif);
  font-size: 30px;
  font-weight: 600;
  color: var(--pine);
}

.stat-card.alert strong {
  color: var(--danger);
}

.stat-card span {
  font-size: 12px;
  color: var(--muted);
}

.quote-stat {
  flex-direction: column;
  align-items: flex-start;
  justify-content: center;
  gap: 6px;
  background: linear-gradient(135deg, rgba(15, 61, 52, 0.92), rgba(21, 82, 70, 0.92));
  color: #fff;
}

.quote-stat p {
  font-family: var(--font-serif);
  font-size: 13px;
  line-height: 1.8;
  color: rgba(255, 255, 255, 0.86);
}

.quote-stat span {
  color: rgba(231, 211, 168, 0.72);
  font-size: 10px;
  letter-spacing: 0.08em;
}

.records {
  padding: 22px 24px;
}

.records-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  margin-bottom: 16px;
}

.filter-tabs {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}

.filter-tab {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  height: 34px;
  padding: 0 13px;
  border: 1px solid transparent;
  border-radius: 999px;
  background: transparent;
  color: var(--muted);
  font-size: 13px;
  cursor: pointer;
  transition: all 0.18s ease;
}

.filter-tab span {
  display: inline-grid;
  place-items: center;
  min-width: 19px;
  height: 19px;
  padding: 0 5px;
  border-radius: 999px;
  background: rgba(23, 36, 31, 0.07);
  font-size: 10px;
}

.filter-tab:hover {
  background: rgba(15, 61, 52, 0.06);
  color: var(--pine);
}

.filter-tab.active {
  background: var(--pine);
  color: #fff;
}

.filter-tab.active span {
  background: rgba(255, 255, 255, 0.18);
  color: #fff;
}

.book-link {
  font-weight: 600;
  color: var(--pine);
  font-size: 14px;
}

.book-link:hover {
  color: var(--gold-deep);
}

.barcode {
  font-size: 12px;
  font-weight: 600;
  color: var(--ink-soft);
  letter-spacing: 0.06em;
}

.right {
  text-align: right;
}

tr.overdue td {
  background: rgba(176, 71, 60, 0.035);
}

.due-chip {
  display: inline-flex;
  padding: 3px 9px;
  border-radius: 999px;
  font-size: 11px;
  font-weight: 600;
}

.due-chip.ok {
  background: var(--ok-soft);
  color: var(--ok);
}

.due-chip.warn {
  background: var(--warn-soft);
  color: var(--warn);
}

.due-chip.danger {
  background: var(--danger-soft);
  color: var(--danger);
}

.loading-rows {
  display: flex;
  flex-direction: column;
  gap: 10px;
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

.help-card {
  display: flex;
  gap: 14px;
  margin-top: 22px;
  padding: 20px 24px;
  border-radius: var(--radius);
  border: 1px dashed rgba(198, 161, 91, 0.5);
  background: rgba(198, 161, 91, 0.07);
}

.help-icon {
  display: grid;
  place-items: center;
  width: 40px;
  height: 40px;
  flex-shrink: 0;
  border-radius: 12px;
  background: rgba(198, 161, 91, 0.16);
  color: var(--gold-deep);
}

.help-card strong {
  font-size: 13px;
  color: var(--pine);
}

.help-card p {
  margin-top: 4px;
  font-size: 12px;
  line-height: 1.8;
  color: var(--muted);
}

@media (max-width: 1000px) {
  .stats {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }

  .quote-stat {
    display: none;
  }
}

@media (max-width: 640px) {
  .stats {
    grid-template-columns: 1fr;
  }

  .records {
    padding: 18px;
  }

  .records-head {
    align-items: flex-start;
    flex-direction: column;
  }
}
</style>
