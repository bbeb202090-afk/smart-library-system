<template>
  <div class="admin-page">
    <div class="summary-row fade-up">
      <div class="summary-card card">
        <span class="summary-icon"><AppIcon name="book" :size="19" /></span>
        <div><strong>{{ total }}</strong><span>种书目</span></div>
      </div>
      <div class="summary-card card">
        <span class="summary-icon gold"><AppIcon name="copy" :size="19" /></span>
        <div><strong>{{ pageCopies }}</strong><span>本页馆藏副本</span></div>
      </div>
      <div class="summary-card card">
        <span class="summary-icon green"><AppIcon name="check" :size="19" /></span>
        <div><strong>{{ pageAvailable }}</strong><span>本页可借副本</span></div>
      </div>
      <div class="summary-tip card">
        <AppIcon name="info" :size="17" />
        <span>新增或修改书目后，可回到读者端检索，确认数据已同步。</span>
      </div>
    </div>

    <div class="admin-grid fade-up fade-up-delay-1">
      <section class="card table-card">
        <div class="table-toolbar">
          <div class="search-box">
            <AppIcon name="search" :size="16" />
            <input
              v-model.trim="filters.keyword"
              placeholder="按书名、作者或 ISBN 搜索"
              @keyup.enter="search"
            />
            <button v-if="filters.keyword" class="search-clear" @click="clearSearch">
              <AppIcon name="close" :size="13" />
            </button>
          </div>
          <div class="toolbar-actions">
            <button class="btn btn-outline btn-sm" @click="search">
              <AppIcon name="search" :size="15" />查询
            </button>
            <button class="btn btn-primary btn-sm" @click="openCreate">
              <AppIcon name="plus" :size="15" />新增书目
            </button>
          </div>
        </div>

        <div v-if="error" class="inline-error">
          <AppIcon name="warning" :size="16" />{{ error }}
          <button class="btn btn-outline btn-sm" @click="loadBooks">重试</button>
        </div>

        <div v-if="loading" class="loading-rows">
          <div v-for="n in 5" :key="n" class="skeleton" style="height: 46px; border-radius: 10px"></div>
        </div>

        <div v-else class="table-wrap">
          <table class="table">
            <thead>
              <tr>
                <th>书目</th>
                <th>ISBN</th>
                <th>分类</th>
                <th>出版年</th>
                <th>馆藏 / 可借</th>
                <th class="right">操作</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="book in books" :key="book.id">
                <td>
                  <div class="book-cell">
                    <span class="book-dot"></span>
                    <div>
                      <strong>{{ book.title }}</strong>
                      <em>{{ book.author }}</em>
                    </div>
                  </div>
                </td>
                <td><span class="mono tiny">{{ book.isbn }}</span></td>
                <td><span class="tag">{{ book.category || '未分类' }}</span></td>
                <td class="muted">{{ book.publishYear || '—' }}</td>
                <td>
                  <span class="count-pair">
                    <span class="badge badge-muted">{{ book.totalCopies }}</span>
                    <span class="slash">/</span>
                    <span class="badge badge-ok">{{ book.availableCopies }}</span>
                  </span>
                </td>
                <td class="right">
                  <button class="btn btn-outline btn-sm" @click="openEdit(book)">
                    <AppIcon name="edit" :size="14" />编辑
                  </button>
                </td>
              </tr>
              <tr v-if="!books.length">
                <td colspan="6">
                  <div class="empty-inline">没有匹配的书目，尝试更换关键词或新增一本。</div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>

        <div class="table-foot">
          <span class="tiny muted">共 {{ total }} 条 · 第 {{ filters.page }} / {{ pages }} 页</span>
          <div class="row">
            <button class="btn btn-outline btn-sm" :disabled="filters.page <= 1" @click="goPage(filters.page - 1)">
              <AppIcon name="arrowLeft" :size="14" />上一页
            </button>
            <button class="btn btn-outline btn-sm" :disabled="filters.page >= pages" @click="goPage(filters.page + 1)">
              下一页<AppIcon name="arrowRight" :size="14" />
            </button>
          </div>
        </div>
      </section>

      <aside class="side-tools">
        <div class="card card-pad tool-card">
          <h3 class="card-title"><AppIcon name="copy" :size="17" />登记馆藏副本</h3>
          <p class="tiny muted tool-sub">为书目新增一本实体书，条码必须唯一。</p>
          <form class="form-grid" @submit.prevent="registerCopy">
            <div class="field">
              <label>所属书目</label>
              <select v-model="copyForm.bookId" class="select">
                <option value="">请选择书目</option>
                <option v-for="book in books" :key="book.id" :value="book.id">
                  {{ book.title }}
                </option>
              </select>
            </div>
            <div class="field">
              <label>图书条码</label>
              <input v-model.trim="copyForm.barcode" class="input" placeholder="例如 BC0101" />
            </div>
            <div class="field">
              <label>书架 ID</label>
              <input v-model.number="copyForm.shelfId" type="number" class="input" placeholder="例如 1（可留空）" />
            </div>
            <button class="btn btn-gold btn-block btn-sm" :disabled="copySaving">
              <span v-if="copySaving" class="spinner"></span>
              <template v-else><AppIcon name="plus" :size="15" />登记副本</template>
            </button>
          </form>
        </div>

        <div class="card card-pad tool-card">
          <h3 class="card-title"><AppIcon name="refresh" :size="17" />调整副本状态</h3>
          <p class="tiny muted tool-sub">用于调架、维修或纠正库存状态。</p>
          <form class="form-grid" @submit.prevent="updateCopyStatus">
            <div class="field-row">
              <div class="field">
                <label>副本 ID</label>
                <input v-model.number="copyUpdateForm.copyId" type="number" class="input" placeholder="例如 1" />
              </div>
              <div class="field">
                <label>新状态</label>
                <select v-model="copyUpdateForm.status" class="select">
                  <option value="AVAILABLE">可借</option>
                  <option value="BORROWED">已借出</option>
                  <option value="MAINTENANCE">维护中</option>
                </select>
              </div>
            </div>
            <button class="btn btn-outline btn-block btn-sm" :disabled="copyUpdating">
              <span v-if="copyUpdating" class="spinner spinner-dark"></span>
              <template v-else>保存状态</template>
            </button>
          </form>
        </div>

        <div class="tool-note">
          <span class="dot"></span>
          验收建议：新增书目 → 修改分类 → 回到读者目录检索，确认列表与详情同步。
        </div>
      </aside>
    </div>

    <Transition name="fade">
      <div v-if="drawerOpen" class="drawer-backdrop" @click.self="closeDrawer"></div>
    </Transition>
    <Transition name="slide">
      <aside v-if="drawerOpen" class="drawer">
        <header class="drawer-head">
          <div>
            <span class="eyebrow">{{ editingId ? 'Edit book' : 'New book' }}</span>
            <h2>{{ editingId ? '编辑书目' : '新增书目' }}</h2>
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
              <label>书名 *</label>
              <input v-model.trim="form.title" class="input" placeholder="例如 算法导论" />
            </div>
            <div class="field">
              <label>作者 *</label>
              <input v-model.trim="form.author" class="input" placeholder="例如 Thomas H. Cormen" />
            </div>
            <div class="field-row">
              <div class="field">
                <label>ISBN *</label>
                <input v-model.trim="form.isbn" class="input" placeholder="13 位 ISBN" />
              </div>
              <div class="field">
                <label>分类</label>
                <input v-model.trim="form.category" class="input" placeholder="例如 计算机" />
              </div>
            </div>
            <div class="field-row">
              <div class="field">
                <label>出版社</label>
                <input v-model.trim="form.publisher" class="input" placeholder="例如 机械工业出版社" />
              </div>
              <div class="field">
                <label>出版年份</label>
                <input v-model.number="form.publishYear" type="number" class="input" placeholder="2020" />
              </div>
            </div>
            <div class="field">
              <label>内容简介</label>
              <textarea v-model.trim="form.summary" class="textarea" placeholder="一句话介绍这本书…"></textarea>
            </div>
          </div>
        </div>

        <footer class="drawer-foot">
          <button class="btn btn-ghost" @click="closeDrawer">取消</button>
          <button class="btn btn-primary" :disabled="saving" @click="saveBook">
            <span v-if="saving" class="spinner"></span>
            <template v-else><AppIcon name="check" :size="16" />保存书目</template>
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
import { createBook, searchBooks, updateBook } from '../../api/books'
import { createCopy, updateCopy } from '../../api/copies'

const books = ref([])
const total = ref(0)
const loading = ref(false)
const error = ref('')
const filters = reactive({ keyword: '', page: 1, size: 10 })

const drawerOpen = ref(false)
const editingId = ref(null)
const saving = ref(false)
const formError = ref('')
const form = reactive(emptyBookForm())

const copyForm = reactive({ bookId: '', barcode: '', shelfId: '' })
const copySaving = ref(false)
const copyUpdateForm = reactive({ copyId: '', status: 'AVAILABLE' })
const copyUpdating = ref(false)

const notice = ref('')
const noticeError = ref(false)
let noticeTimer = null

const pages = computed(() => Math.max(1, Math.ceil(total.value / filters.size)))
const pageCopies = computed(() => books.value.reduce((sum, book) => sum + (book.totalCopies || 0), 0))
const pageAvailable = computed(() => books.value.reduce((sum, book) => sum + (book.availableCopies || 0), 0))

function emptyBookForm() {
  return {
    title: '',
    author: '',
    isbn: '',
    category: '',
    publisher: '',
    publishYear: null,
    summary: ''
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

async function loadBooks() {
  loading.value = true
  error.value = ''
  try {
    const data = await searchBooks({
      keyword: filters.keyword,
      page: filters.page,
      size: filters.size
    })
    books.value = data.records
    total.value = data.total
  } catch (e) {
    error.value = e.message
  } finally {
    loading.value = false
  }
}

function search() {
  filters.page = 1
  loadBooks()
}

function clearSearch() {
  filters.keyword = ''
  search()
}

function goPage(page) {
  if (page < 1 || page > pages.value) return
  filters.page = page
  loadBooks()
}

function openCreate() {
  editingId.value = null
  Object.assign(form, emptyBookForm())
  formError.value = ''
  drawerOpen.value = true
}

function openEdit(book) {
  editingId.value = book.id
  Object.assign(form, {
    title: book.title || '',
    author: book.author || '',
    isbn: book.isbn || '',
    category: book.category || '',
    publisher: book.publisher || '',
    publishYear: book.publishYear ?? null,
    summary: book.summary || ''
  })
  formError.value = ''
  drawerOpen.value = true
}

function closeDrawer() {
  drawerOpen.value = false
  formError.value = ''
}

async function saveBook() {
  formError.value = ''
  if (!form.title || !form.author || !form.isbn) {
    formError.value = '书名、作者和 ISBN 为必填项'
    return
  }
  saving.value = true
  try {
    const payload = {
      ...form,
      publishYear: form.publishYear ? Number(form.publishYear) : null
    }
    if (editingId.value) {
      await updateBook(editingId.value, payload)
      notify('书目已更新，读者端检索可看到新内容')
    } else {
      const created = await createBook(payload)
      copyForm.bookId = created.id
      notify('书目已新增，可继续登记副本')
    }
    closeDrawer()
    await loadBooks()
  } catch (e) {
    formError.value = e.message
  } finally {
    saving.value = false
  }
}

async function registerCopy() {
  if (!copyForm.bookId || !copyForm.barcode) {
    notify('请选择书目并填写条码', true)
    return
  }
  copySaving.value = true
  try {
    await createCopy({
      bookId: Number(copyForm.bookId),
      barcode: copyForm.barcode,
      shelfId: copyForm.shelfId ? Number(copyForm.shelfId) : null
    })
    notify(`副本 ${copyForm.barcode} 已登记`)
    copyForm.barcode = ''
    copyForm.shelfId = ''
    await loadBooks()
  } catch (e) {
    notify(e.message, true)
  } finally {
    copySaving.value = false
  }
}

async function updateCopyStatus() {
  if (!copyUpdateForm.copyId) {
    notify('请输入副本 ID', true)
    return
  }
  copyUpdating.value = true
  try {
    await updateCopy(copyUpdateForm.copyId, { status: copyUpdateForm.status })
    notify('副本状态已更新')
    await loadBooks()
  } catch (e) {
    notify(e.message, true)
  } finally {
    copyUpdating.value = false
  }
}

onMounted(loadBooks)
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

.admin-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 310px;
  gap: 18px;
  align-items: start;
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

.book-cell {
  display: flex;
  align-items: center;
  gap: 10px;
}

.book-dot {
  width: 9px;
  height: 30px;
  border-radius: 3px;
  background: linear-gradient(180deg, var(--gold), var(--moss));
  opacity: 0.7;
  flex-shrink: 0;
}

.book-cell div {
  display: flex;
  flex-direction: column;
  line-height: 1.4;
}

.book-cell strong {
  font-size: 13px;
  color: var(--ink);
}

.book-cell em {
  font-style: normal;
  font-size: 11px;
  color: var(--muted);
}

.count-pair {
  display: inline-flex;
  align-items: center;
  gap: 5px;
}

.slash {
  color: var(--line-strong);
  font-size: 11px;
}

.right {
  text-align: right;
}

.table-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 13px 18px;
  border-top: 1px solid var(--line);
  background: rgba(250, 247, 240, 0.5);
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

.side-tools {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.tool-card {
  padding: 20px;
}

.tool-card .card-title {
  font-size: 15px;
}

.tool-sub {
  margin: 5px 0 14px;
  line-height: 1.65;
}

.tool-note {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  padding: 5px 6px;
  font-size: 11px;
  line-height: 1.7;
  color: var(--muted);
}

.tool-note .dot {
  margin-top: 6px;
  flex-shrink: 0;
}

/* ---------- 抽屉 ---------- */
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

  .admin-grid {
    grid-template-columns: minmax(0, 1fr);
  }

  .side-tools {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .tool-note {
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

  .side-tools {
    grid-template-columns: 1fr;
  }
}
</style>
