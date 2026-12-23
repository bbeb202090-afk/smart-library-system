<template>
  <div class="admin-page loan-desk">
    <div class="summary-row fade-up">
      <div class="summary-card card">
        <span class="summary-icon"><AppIcon name="loan" :size="19" /></span>
        <div><strong>{{ activeCount }}</strong><span>当前在借</span></div>
      </div>
      <div class="summary-card card" :class="{ alert: overdueCount > 0 }">
        <span class="summary-icon"><AppIcon name="clock" :size="19" /></span>
        <div><strong>{{ overdueCount }}</strong><span>已逾期</span></div>
      </div>
      <div class="summary-card card">
        <span class="summary-icon gold"><AppIcon name="check" :size="19" /></span>
        <div><strong>{{ returnedCount }}</strong><span>已归还</span></div>
      </div>
      <div class="summary-tip card">
        <AppIcon name="shield" :size="17" />
        <span>借出与归还均在事务中完成；同一副本被并发借出时，条件更新只会成功一次。</span>
      </div>
    </div>

    <div class="desk-grid fade-up fade-up-delay-1">
      <section class="card checkout-card">
        <div class="checkout-head">
          <div>
            <span class="eyebrow">Circulation desk</span>
            <h2>快速借出</h2>
            <p class="tiny muted">输入读者号与图书条码，系统自动校验副本可借状态并写入借阅记录。</p>
          </div>
          <span class="desk-badge">
            <AppIcon name="scan" :size="15" />扫码 / 手输
          </span>
        </div>

        <form class="checkout-form" @submit.prevent="submitBorrow">
          <div class="field">
            <label>读者号</label>
            <div class="input-icon">
              <AppIcon name="user" :size="16" />
              <input
                ref="readerInput"
                v-model.trim="borrowForm.readerNo"
                class="input"
                placeholder="例如 R1001"
                autocomplete="off"
              />
            </div>
          </div>

          <div class="field">
            <label>图书条码</label>
            <div class="input-icon">
              <AppIcon name="copy" :size="16" />
              <input
                ref="barcodeInput"
                v-model.trim="borrowForm.barcode"
                class="input"
                placeholder="例如 BC0001"
                autocomplete="off"
              />
            </div>
          </div>

          <div class="field">
            <label>借期（天）</label>
            <input v-model.number="borrowForm.days" type="number" min="1" max="90" class="input" />
          </div>

          <p v-if="formError" class="form-error">
            <AppIcon name="warning" :size="15" />{{ formError }}
          </p>

          <button class="btn btn-primary btn-block checkout-btn" :disabled="borrowing">
            <span v-if="borrowing" class="spinner"></span>
            <template v-else>
              <AppIcon name="check" :size="16" />确认借出
            </template>
          </button>
        </form>

        <div class="desk-help">
          <span class="dot"></span>
          借阅成功后，读者端“我的借阅”会立即出现该记录，副本状态同步为已借出。
        </div>
      </section>

      <section class="card records-card">
        <div class="records-toolbar">
          <div class="tabs">
            <button
              class="tab"
              :class="{ active: activeOnly }"
              @click="switchScope(true)"
            >
              在借记录
              <span>{{ activeCount }}</span>
            </button>
            <button
              class="tab"
              :class="{ active: !activeOnly }"
              @click="switchScope(false)"
            >
              全部记录
              <span>{{ loans.length }}</span>
            </button>
          </div>
          <button class="btn btn-ghost btn-sm" :disabled="loading" @click="load">
            <AppIcon name="refresh" :size="15" />刷新
          </button>
        </div>

        <div class="search-box">
          <AppIcon name="search" :size="16" />
          <input
            v-model.trim="keyword"
            placeholder="搜索读者、书名或条码"
          />
          <button v-if="keyword" class="search-clear" @click="keyword = ''">
            <AppIcon name="close" :size="13" />
          </button>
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
                <th>借阅人</th>
                <th>图书</th>
                <th>条码</th>
                <th>借出 / 应还</th>
                <th>状态</th>
                <th class="right">操作</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="loan in filteredLoans" :key="loan.id" :class="{ overdue: loan.status === 'OVERDUE' }">
                <td>
                  <div class="person-cell">
                    <span class="person-avatar">{{ (loan.readerName || '读').slice(0, 1) }}</span>
                    <div>
                      <strong>{{ loan.readerName }}</strong>
                      <em class="mono">{{ loan.readerNo }}</em>
                    </div>
                  </div>
                </td>
                <td>
                  <router-link :to="`/catalog/${loan.bookId}`" class="book-name">
                    {{ loan.bookTitle }}
                  </router-link>
                </td>
                <td><span class="mono barcode">{{ loan.barcode }}</span></td>
                <td class="muted date-cell">
                  <span>{{ formatDateTime(loan.borrowedAt) }}</span>
                  <span class="tiny">应还 {{ formatDateTime(loan.dueAt) }}</span>
                </td>
                <td>
                  <span class="badge" :class="loanStatusClass(loan.status)">
                    {{ loanStatusLabel(loan.status) }}
                  </span>
                </td>
                <td class="right">
                  <button
                    v-if="loan.status !== 'RETURNED'"
                    class="btn btn-outline btn-sm"
                    :disabled="returningId === loan.id"
                    @click="handleReturn(loan)"
                  >
                    <span v-if="returningId === loan.id" class="spinner spinner-dark"></span>
                    <template v-else><AppIcon name="return" :size="14" />归还</template>
                  </button>
                  <span v-else class="tiny muted">
                    {{ formatDateTime(loan.returnedAt) }} 已还
                  </span>
                </td>
              </tr>
              <tr v-if="!filteredLoans.length">
                <td colspan="6">
                  <div class="empty-inline">
                    {{ keyword ? '没有匹配的记录，换个关键词试试。' : activeOnly ? '当前没有在借记录。' : '暂无借阅记录。' }}
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </section>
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
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import AppIcon from '../../components/AppIcon.vue'
import { allLoans, borrowBook, returnLoan } from '../../api/loans'
import { formatDateTime, loanStatusClass, loanStatusLabel } from '../../utils/format'

const loans = ref([])
const activeOnly = ref(true)
const loading = ref(false)
const error = ref('')
const keyword = ref('')

const borrowForm = reactive({ readerNo: '', barcode: '', days: 30 })
const borrowing = ref(false)
const formError = ref('')
const returningId = ref(null)

const readerInput = ref(null)
const barcodeInput = ref(null)

const notice = ref('')
const noticeError = ref(false)
let noticeTimer = null

const activeCount = computed(() => loans.value.filter((loan) => loan.status !== 'RETURNED').length)
const overdueCount = computed(() => loans.value.filter((loan) => loan.status === 'OVERDUE').length)
const returnedCount = computed(() => loans.value.filter((loan) => loan.status === 'RETURNED').length)

const filteredLoans = computed(() => {
  const kw = keyword.value.trim().toLowerCase()
  if (!kw) return loans.value
  return loans.value.filter((loan) =>
    [loan.readerName, loan.readerNo, loan.bookTitle, loan.barcode]
      .filter(Boolean)
      .some((value) => String(value).toLowerCase().includes(kw))
  )
})

function notify(message, isError = false) {
  notice.value = message
  noticeError.value = isError
  clearTimeout(noticeTimer)
  noticeTimer = setTimeout(() => {
    notice.value = ''
  }, 3000)
}

async function load() {
  loading.value = true
  error.value = ''
  try {
    loans.value = await allLoans({ activeOnly: activeOnly.value })
  } catch (e) {
    error.value = e.message
  } finally {
    loading.value = false
  }
}

async function switchScope(nextActiveOnly) {
  if (activeOnly.value === nextActiveOnly) return
  activeOnly.value = nextActiveOnly
  keyword.value = ''
  await load()
}

async function submitBorrow() {
  formError.value = ''
  if (!borrowForm.readerNo || !borrowForm.barcode) {
    formError.value = '请填写读者号与图书条码'
    return
  }
  borrowing.value = true
  try {
    const loan = await borrowBook({
      readerNo: borrowForm.readerNo,
      barcode: borrowForm.barcode,
      days: borrowForm.days ? Number(borrowForm.days) : null
    })
    notify(`《${loan.bookTitle}》已借给 ${loan.readerName}，应还 ${formatDateTime(loan.dueAt)}`)
    borrowForm.barcode = ''
    await load()
    await nextTick()
    barcodeInput.value?.focus()
  } catch (e) {
    formError.value = e.message
    notify(e.message, true)
  } finally {
    borrowing.value = false
  }
}

async function handleReturn(loan) {
  returningId.value = loan.id
  try {
    await returnLoan(loan.id)
    notify(`《${loan.bookTitle}》已归还，副本恢复可借`)
    await load()
  } catch (e) {
    notify(e.message, true)
  } finally {
    returningId.value = null
  }
}

onMounted(load)
onBeforeUnmount(() => clearTimeout(noticeTimer))
</script>

<style scoped>
.summary-row {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr)) minmax(260px, 1.5fr);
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

.summary-card.alert .summary-icon {
  background: var(--danger-soft);
  color: var(--danger);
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

.summary-card.alert strong {
  color: var(--danger);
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

.desk-grid {
  display: grid;
  grid-template-columns: 330px minmax(0, 1fr);
  gap: 18px;
  align-items: start;
}

/* ---------- 借出卡 ---------- */
.checkout-card {
  padding: 24px;
  position: sticky;
  top: 20px;
  background:
    radial-gradient(circle at 100% 0%, rgba(198, 161, 91, 0.1), transparent 40%),
    rgba(255, 255, 255, 0.84);
}

.checkout-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 10px;
  margin-bottom: 20px;
}

.checkout-head h2 {
  margin: 8px 0 5px;
  font-family: var(--font-serif);
  font-size: 22px;
  font-weight: 600;
  color: var(--pine);
}

.checkout-head p {
  line-height: 1.7;
}

.desk-badge {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 5px 10px;
  border-radius: 999px;
  background: rgba(47, 107, 91, 0.09);
  color: var(--moss);
  font-size: 10px;
  font-weight: 600;
  white-space: nowrap;
}

.checkout-form {
  display: flex;
  flex-direction: column;
  gap: 15px;
}

.input-icon {
  position: relative;
  display: flex;
  align-items: center;
}

.input-icon > svg {
  position: absolute;
  left: 13px;
  color: var(--moss);
  pointer-events: none;
}

.input-icon .input {
  padding-left: 40px;
}

.checkout-btn {
  height: 46px;
  margin-top: 3px;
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

.desk-help {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  margin-top: 20px;
  padding-top: 16px;
  border-top: 1px dashed var(--line);
  font-size: 11px;
  line-height: 1.7;
  color: var(--muted);
}

.desk-help .dot {
  margin-top: 6px;
  flex-shrink: 0;
}

/* ---------- 记录表 ---------- */
.records-card {
  overflow: hidden;
}

.records-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 15px 18px;
  border-bottom: 1px solid var(--line);
}

.tabs {
  display: flex;
  gap: 6px;
}

.tab {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  height: 34px;
  padding: 0 14px;
  border: 1px solid transparent;
  border-radius: 999px;
  background: transparent;
  color: var(--muted);
  font-size: 13px;
  cursor: pointer;
  transition: all 0.18s ease;
}

.tab span {
  display: inline-grid;
  place-items: center;
  min-width: 19px;
  height: 19px;
  padding: 0 5px;
  border-radius: 999px;
  background: rgba(23, 36, 31, 0.07);
  font-size: 10px;
}

.tab:hover {
  background: rgba(15, 61, 52, 0.06);
  color: var(--pine);
}

.tab.active {
  background: var(--pine);
  color: #fff;
}

.tab.active span {
  background: rgba(255, 255, 255, 0.18);
  color: #fff;
}

.search-box {
  position: relative;
  display: flex;
  align-items: center;
  margin: 14px 18px 0;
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

.person-cell {
  display: flex;
  align-items: center;
  gap: 9px;
}

.person-avatar {
  display: grid;
  place-items: center;
  width: 32px;
  height: 32px;
  flex-shrink: 0;
  border-radius: 50%;
  background: linear-gradient(145deg, var(--gold-soft), #e0c78c);
  color: var(--pine);
  font-family: var(--font-serif);
  font-size: 13px;
  font-weight: 700;
}

.person-cell div {
  display: flex;
  flex-direction: column;
  line-height: 1.35;
}

.person-cell strong {
  font-size: 13px;
  color: var(--ink);
}

.person-cell em {
  font-style: normal;
  font-size: 10px;
  color: var(--muted);
}

.book-name {
  font-size: 13px;
  font-weight: 600;
  color: var(--pine);
}

.book-name:hover {
  color: var(--gold-deep);
}

.barcode {
  font-size: 12px;
  font-weight: 600;
  color: var(--ink-soft);
  letter-spacing: 0.06em;
}

.date-cell {
  display: flex;
  flex-direction: column;
  font-size: 12px;
  line-height: 1.5;
}

tr.overdue td {
  background: rgba(176, 71, 60, 0.035);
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
  padding: 34px 0;
  text-align: center;
  font-size: 12px;
  color: var(--muted);
}

@media (max-width: 1100px) {
  .summary-row {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }

  .summary-tip {
    display: none;
  }

  .desk-grid {
    grid-template-columns: 1fr;
  }

  .checkout-card {
    position: static;
  }

  .checkout-form {
    display: grid;
    grid-template-columns: repeat(3, minmax(0, 1fr)) auto;
    gap: 12px;
    align-items: end;
  }

  .checkout-form .form-error {
    grid-column: 1 / -1;
  }

  .checkout-form .checkout-btn {
    margin-top: 0;
  }
}

@media (max-width: 760px) {
  .summary-row {
    grid-template-columns: 1fr;
  }

  .checkout-form {
    grid-template-columns: 1fr;
  }

  .checkout-btn {
    width: 100%;
  }

  .records-toolbar {
    flex-direction: column;
    align-items: stretch;
  }
}
</style>
