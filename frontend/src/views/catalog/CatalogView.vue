<template>
  <div class="page catalog-page">
    <section class="hero fade-up">
      <div class="hero-ring hero-ring-1"></div>
      <div class="hero-ring hero-ring-2"></div>

      <div class="hero-text">
        <span class="eyebrow light">Collection</span>
        <h1>在馆藏中，遇见<br /><em>下一本好书</em></h1>
        <p>
          按书名、作者或 ISBN 检索，展开每一本实体书的条码、可借状态与馆藏位置。
        </p>

        <div class="search-bar">
          <AppIcon name="search" :size="19" />
          <input
            v-model.trim="query.keyword"
            placeholder="搜索书名、作者或关键词…"
            @keyup.enter="search"
          />
          <button class="btn btn-gold search-btn" @click="search">开始检索</button>
        </div>

        <div class="hero-chips">
          <span>试试</span>
          <button v-for="chip in quickChips" :key="chip" @click="quickSearch(chip)">
            {{ chip }}
          </button>
        </div>
      </div>

      <aside class="hero-panel">
        <div class="panel-top">
          <span class="panel-label">馆藏实时数据</span>
          <span class="live"><i></i>MySQL</span>
        </div>
        <div class="panel-number">
          <strong>{{ result.total }}</strong>
          <span>种书目</span>
        </div>
        <div class="panel-grid">
          <div>
            <span>本页可借</span>
            <strong>{{ pageAvailable }}</strong>
          </div>
          <div>
            <span>当前检索</span>
            <strong class="ellipsis">{{ query.keyword || '全部馆藏' }}</strong>
          </div>
        </div>
        <div class="panel-bars" aria-hidden="true">
          <span v-for="n in 18" :key="n" :style="{ height: 14 + ((n * 13) % 52) + 'px' }"></span>
        </div>
        <p class="panel-note">数据来自业务库，借阅状态以副本实时记录为准。</p>
      </aside>
    </section>

    <section class="filters card fade-up fade-up-delay-1">
      <div class="filter-head">
        <span class="card-title"><AppIcon name="filter" :size="17" />细化检索</span>
        <span class="tiny muted">支持组合条件，留空表示不限</span>
      </div>
      <div class="filter-row">
        <div class="field">
          <label>作者</label>
          <input v-model.trim="query.author" class="input" placeholder="例如 刘慈欣" @keyup.enter="search" />
        </div>
        <div class="field">
          <label>ISBN</label>
          <input v-model.trim="query.isbn" class="input" placeholder="例如 9787536692930" @keyup.enter="search" />
        </div>
        <div class="filter-actions">
          <button class="btn btn-primary" @click="search">
            <AppIcon name="search" :size="16" />检索
          </button>
          <button class="btn btn-ghost" @click="reset">重置</button>
        </div>
      </div>
    </section>

    <section class="results fade-up fade-up-delay-2">
      <div class="section-head">
        <div>
          <h2>检索结果</h2>
          <p class="tiny muted">
            共 {{ result.total }} 条记录
            <template v-if="query.keyword">· 关键词“{{ query.keyword }}”</template>
          </p>
        </div>
        <span v-if="result.total" class="tiny muted mono">第 {{ result.current }} / {{ pages }} 页</span>
      </div>

      <div v-if="error" class="error-box">
        <AppIcon name="warning" :size="18" />
        <span>{{ error }}</span>
        <button class="btn btn-outline btn-sm" @click="fetchBooks">重试</button>
      </div>

      <div v-if="loading" class="book-grid">
        <div v-for="n in 4" :key="n" class="skeleton-card card">
          <div class="skeleton" style="height: 172px; border-radius: 0"></div>
          <div style="padding: 18px; display: flex; flex-direction: column; gap: 10px">
            <div class="skeleton" style="height: 18px; width: 72%"></div>
            <div class="skeleton" style="height: 13px; width: 46%"></div>
            <div class="skeleton" style="height: 26px; width: 56%; margin-top: 16px"></div>
          </div>
        </div>
      </div>

      <div v-else-if="result.records.length" class="book-grid">
        <BookCard v-for="book in result.records" :key="book.id" :book="book" />
      </div>

      <EmptyState
        v-else
        icon="search"
        title="没有找到匹配的馆藏"
        description="换一个关键词试试，或检查 ISBN 是否完整。也可以到智能咨询中用自然语言提问。"
      >
        <router-link to="/assistant" class="btn btn-outline btn-sm">
          <AppIcon name="sparkles" :size="15" />去智能咨询
        </router-link>
      </EmptyState>

      <div v-if="result.total > query.size" class="pager">
        <button class="btn btn-outline btn-sm" :disabled="query.page <= 1" @click="goPage(query.page - 1)">
          <AppIcon name="arrowLeft" :size="15" />上一页
        </button>
        <div class="page-dots">
          <button
            v-for="p in pageList"
            :key="p"
            class="page-dot"
            :class="{ active: p === query.page }"
            @click="goPage(p)"
          >{{ p }}</button>
        </div>
        <button class="btn btn-outline btn-sm" :disabled="query.page >= pages" @click="goPage(query.page + 1)">
          下一页<AppIcon name="arrowRight" :size="15" />
        </button>
      </div>
    </section>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import AppIcon from '../../components/AppIcon.vue'
import BookCard from '../../components/BookCard.vue'
import EmptyState from '../../components/EmptyState.vue'
import { searchBooks } from '../../api/books'

const query = reactive({
  keyword: '',
  author: '',
  isbn: '',
  page: 1,
  size: 8
})

const result = ref({ records: [], total: 0, current: 1, size: 8 })
const loading = ref(false)
const error = ref('')

const quickChips = ['Java', '三体', '文学', '算法', '历史']

const pages = computed(() => Math.max(1, Math.ceil(result.value.total / query.size)))

const pageAvailable = computed(() =>
  result.value.records.reduce((sum, book) => sum + (book.availableCopies || 0), 0)
)

const pageList = computed(() => {
  const total = pages.value
  const current = query.page
  const list = []
  const start = Math.max(1, Math.min(current - 2, total - 4))
  const end = Math.min(total, start + 4)
  for (let p = start; p <= end; p += 1) list.push(p)
  return list
})

async function fetchBooks() {
  loading.value = true
  error.value = ''
  try {
    const data = await searchBooks({
      keyword: query.keyword,
      author: query.author,
      isbn: query.isbn,
      page: query.page,
      size: query.size
    })
    result.value = data
  } catch (e) {
    error.value = e.message
  } finally {
    loading.value = false
  }
}

function search() {
  query.page = 1
  fetchBooks()
}

function quickSearch(keyword) {
  query.keyword = keyword
  search()
}

function reset() {
  query.keyword = ''
  query.author = ''
  query.isbn = ''
  query.page = 1
  fetchBooks()
}

function goPage(page) {
  if (page < 1 || page > pages.value) return
  query.page = page
  fetchBooks()
  window.scrollTo({ top: 0, behavior: 'smooth' })
}

onMounted(fetchBooks)
</script>

<style scoped>
.catalog-page {
  padding-top: 28px;
}

/* ---------- Hero ---------- */
.hero {
  position: relative;
  display: grid;
  grid-template-columns: minmax(0, 1.45fr) minmax(280px, 0.75fr);
  gap: 38px;
  padding: 42px 44px;
  border-radius: var(--radius-lg);
  overflow: hidden;
  color: #fff;
  background:
    radial-gradient(circle at 88% 10%, rgba(198, 161, 91, 0.26), transparent 34%),
    radial-gradient(circle at 6% 100%, rgba(47, 107, 91, 0.55), transparent 40%),
    linear-gradient(150deg, #0a2b26, #0f3d34 55%, #14453a);
  box-shadow: var(--shadow-lg);
}

.hero::before {
  content: '';
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(rgba(255, 255, 255, 0.04) 1px, transparent 1px),
    linear-gradient(90deg, rgba(255, 255, 255, 0.04) 1px, transparent 1px);
  background-size: 46px 46px;
  mask-image: radial-gradient(circle at 30% 30%, #000, transparent 72%);
  pointer-events: none;
}

.hero-ring {
  position: absolute;
  border-radius: 50%;
  border: 1px solid rgba(231, 211, 168, 0.14);
  pointer-events: none;
}

.hero-ring-1 {
  width: 360px;
  height: 360px;
  right: -100px;
  bottom: -140px;
  box-shadow: 0 0 0 38px rgba(231, 211, 168, 0.03), 0 0 0 84px rgba(231, 211, 168, 0.025);
}

.hero-ring-2 {
  width: 150px;
  height: 150px;
  right: 26%;
  top: -78px;
}

.hero-text {
  position: relative;
  z-index: 1;
}

.hero-text h1 {
  margin: 15px 0 13px;
  font-family: var(--font-serif);
  font-size: clamp(30px, 3.6vw, 44px);
  line-height: 1.35;
  font-weight: 600;
  letter-spacing: 0.03em;
}

.hero-text h1 em {
  font-style: normal;
  color: var(--gold-soft);
}

.hero-text > p {
  max-width: 480px;
  font-size: 13px;
  line-height: 1.9;
  color: rgba(255, 255, 255, 0.6);
}

.search-bar {
  margin-top: 24px;
  display: flex;
  align-items: center;
  gap: 10px;
  width: min(560px, 100%);
  padding: 7px 7px 7px 17px;
  border-radius: 16px;
  background: rgba(255, 255, 255, 0.96);
  box-shadow: 0 18px 40px rgba(0, 0, 0, 0.22);
  color: var(--muted);
}

.search-bar input {
  flex: 1;
  min-width: 0;
  border: none;
  background: transparent;
  height: 40px;
  font-size: 14px;
  color: var(--ink);
}

.search-bar input:focus {
  outline: none;
}

.search-bar input::placeholder {
  color: #a4ada8;
}

.search-btn {
  height: 40px;
  padding: 0 18px;
  border-radius: 12px;
  font-size: 13px;
}

.hero-chips {
  margin-top: 16px;
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.hero-chips span {
  font-size: 11px;
  color: rgba(255, 255, 255, 0.42);
  letter-spacing: 0.06em;
}

.hero-chips button {
  padding: 4px 11px;
  border: 1px solid rgba(255, 255, 255, 0.16);
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.05);
  color: rgba(255, 255, 255, 0.7);
  font-size: 11px;
  cursor: pointer;
  transition: all 0.18s ease;
}

.hero-chips button:hover {
  border-color: var(--gold);
  color: var(--gold-soft);
  background: rgba(198, 161, 91, 0.12);
}

/* ---------- Hero 数据面板 ---------- */
.hero-panel {
  position: relative;
  z-index: 1;
  align-self: stretch;
  display: flex;
  flex-direction: column;
  padding: 22px;
  border-radius: 18px;
  border: 1px solid rgba(231, 211, 168, 0.16);
  background: rgba(255, 255, 255, 0.06);
  backdrop-filter: blur(8px);
}

.panel-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.panel-label {
  font-size: 10px;
  letter-spacing: 0.16em;
  text-transform: uppercase;
  color: rgba(231, 211, 168, 0.75);
}

.live {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  font-size: 10px;
  color: rgba(255, 255, 255, 0.5);
}

.live i {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #6fce9d;
  box-shadow: 0 0 0 4px rgba(111, 206, 157, 0.16);
}

.panel-number {
  display: flex;
  align-items: baseline;
  gap: 9px;
  margin-top: 14px;
}

.panel-number strong {
  font-family: var(--font-serif);
  font-size: 52px;
  font-weight: 600;
  line-height: 1;
  color: var(--gold-soft);
}

.panel-number span {
  font-size: 12px;
  color: rgba(255, 255, 255, 0.5);
}

.panel-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
  margin-top: 18px;
}

.panel-grid div {
  display: flex;
  flex-direction: column;
  gap: 3px;
  padding-top: 12px;
  border-top: 1px solid rgba(255, 255, 255, 0.1);
}

.panel-grid span {
  font-size: 10px;
  color: rgba(255, 255, 255, 0.4);
}

.panel-grid strong {
  font-size: 13px;
  font-weight: 600;
  color: rgba(255, 255, 255, 0.86);
}

.ellipsis {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.panel-bars {
  display: flex;
  align-items: flex-end;
  gap: 5px;
  height: 66px;
  margin-top: auto;
  padding-top: 16px;
}

.panel-bars span {
  flex: 1;
  border-radius: 2px 2px 0 0;
  background: linear-gradient(180deg, rgba(231, 211, 168, 0.7), rgba(231, 211, 168, 0.12));
}

.panel-note {
  margin-top: 10px;
  font-size: 10px;
  line-height: 1.6;
  color: rgba(255, 255, 255, 0.38);
}

/* ---------- 过滤 ---------- */
.filters {
  margin-top: 22px;
  padding: 20px 24px;
}

.filter-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 15px;
}

.filter-row {
  display: grid;
  grid-template-columns: 1fr 1fr auto;
  gap: 14px;
  align-items: end;
}

.filter-actions {
  display: flex;
  gap: 8px;
  padding-bottom: 1px;
}

/* ---------- 结果 ---------- */
.results {
  margin-top: 34px;
}

.section-head p {
  margin-top: 3px;
}

.book-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 20px;
}

.skeleton-card {
  overflow: hidden;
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

.pager {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 14px;
  margin-top: 32px;
}

.page-dots {
  display: flex;
  gap: 6px;
}

.page-dot {
  width: 34px;
  height: 34px;
  border: 1px solid var(--line);
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.6);
  color: var(--muted);
  font-size: 12px;
  cursor: pointer;
  transition: all 0.18s ease;
}

.page-dot:hover {
  border-color: var(--moss);
  color: var(--pine);
}

.page-dot.active {
  background: var(--pine);
  border-color: var(--pine);
  color: #fff;
  box-shadow: 0 8px 18px rgba(15, 61, 52, 0.2);
}

@media (max-width: 1080px) {
  .hero {
    grid-template-columns: 1fr;
  }

  .hero-panel {
    display: none;
  }

  .book-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}

@media (max-width: 860px) {
  .book-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .filter-row {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 620px) {
  .hero {
    padding: 28px 22px;
  }

  .search-bar {
    flex-wrap: wrap;
    padding: 12px;
    border-radius: 18px;
  }

  .search-bar input {
    flex: 1 1 100%;
    padding-left: 6px;
  }

  .search-btn {
    width: 100%;
  }

  .book-grid {
    grid-template-columns: 1fr;
  }
}
</style>
