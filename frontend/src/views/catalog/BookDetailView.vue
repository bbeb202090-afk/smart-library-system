<template>
  <div class="page detail-page">
    <router-link to="/catalog" class="crumbs">
      <AppIcon name="arrowLeft" :size="15" />
      返回图书目录
    </router-link>

    <div v-if="loading" class="detail-grid">
      <div class="skeleton" style="height: 430px; border-radius: 22px"></div>
      <div class="skeleton" style="height: 430px; border-radius: 22px"></div>
    </div>

    <template v-else-if="book">
      <div class="detail-grid fade-up">
        <aside class="cover-wrap">
          <div class="big-cover" :style="coverStyle">
            <span class="cover-spine"></span>
            <span class="cover-category">{{ book.category || '馆藏' }}</span>
            <h2>{{ book.title }}</h2>
            <p class="cover-author">{{ book.author }}</p>
            <span class="cover-year">{{ book.publishYear || '' }}</span>
            <span class="cover-sheen"></span>
          </div>
          <div class="cover-foot">
            <span class="badge" :class="book.availableCopies > 0 ? 'badge-ok' : 'badge-muted'">
              <span v-if="book.availableCopies > 0" class="dot"></span>
              {{ book.availableCopies > 0 ? `可借 ${book.availableCopies} 本` : '暂无可借' }}
            </span>
            <span class="tiny muted mono">ISBN {{ book.isbn }}</span>
          </div>
        </aside>

        <section class="info">
          <div class="card card-pad info-card">
            <span class="eyebrow">{{ book.category || '馆藏' }}</span>
            <h1>{{ book.title }}</h1>
            <p class="author-line">{{ book.author }}</p>

            <div class="meta-grid">
              <div>
                <span>ISBN</span>
                <strong class="mono">{{ book.isbn }}</strong>
              </div>
              <div>
                <span>出版社</span>
                <strong>{{ book.publisher || '—' }}</strong>
              </div>
              <div>
                <span>出版年份</span>
                <strong>{{ book.publishYear || '—' }}</strong>
              </div>
              <div>
                <span>分类</span>
                <strong>{{ book.category || '未分类' }}</strong>
              </div>
            </div>

            <p class="summary">{{ book.summary || '暂无简介。' }}</p>

            <div class="availability">
              <div class="avail-item">
                <strong>{{ book.availableCopies }}</strong>
                <span>可借副本</span>
              </div>
              <div class="avail-item">
                <strong>{{ book.totalCopies }}</strong>
                <span>馆藏副本</span>
              </div>
              <div class="avail-bar">
                <div class="bar-track">
                  <i :style="{ width: availablePercent + '%' }"></i>
                </div>
                <span class="tiny muted">可借率 {{ availablePercent }}%</span>
              </div>
            </div>

            <div class="tip">
              <AppIcon name="pin" :size="15" />
              每本实体书独立管理，点击下方副本的“定位”即可在楼层图中查看书架位置。
            </div>
          </div>
        </section>
      </div>

      <section class="card copies fade-up fade-up-delay-1">
        <div class="section-head copies-head">
          <div>
            <h2>馆藏副本</h2>
            <p class="tiny muted">共 {{ book.totalCopies }} 本实体书，状态实时同步</p>
          </div>
          <span class="badge badge-gold">
            <AppIcon name="copy" :size="13" />
            {{ book.availableCopies }} / {{ book.totalCopies }} 可借
          </span>
        </div>
        <CopyList :copies="book.copies" @locate="locate" />
      </section>
    </template>

    <EmptyState v-else icon="search" title="没有找到这本书" :description="error || '书目可能已被移除，请返回目录重新检索。'">
      <router-link to="/catalog" class="btn btn-outline btn-sm">返回目录</router-link>
    </EmptyState>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppIcon from '../../components/AppIcon.vue'
import CopyList from '../../components/CopyList.vue'
import EmptyState from '../../components/EmptyState.vue'
import { getBook } from '../../api/books'

const route = useRoute()
const router = useRouter()

const book = ref(null)
const loading = ref(false)
const error = ref('')

const palettes = [
  ['#0f3d34', '#2f6b5b'],
  ['#4b2f22', '#8c5b3e'],
  ['#1f3448', '#3f6280'],
  ['#46304a', '#7d567f'],
  ['#3c3c25', '#75754a'],
  ['#5b3030', '#9a5550'],
  ['#28404f', '#54768c'],
  ['#4d3d26', '#8f7445']
]

const coverStyle = computed(() => {
  const seed = [...(book.value?.title || '')].reduce((acc, char) => acc + char.charCodeAt(0), 0)
  const pair = palettes[seed % palettes.length]
  return { background: `linear-gradient(150deg, ${pair[0]} 0%, ${pair[1]} 100%)` }
})

const availablePercent = computed(() => {
  if (!book.value?.totalCopies) return 0
  return Math.round((book.value.availableCopies / book.value.totalCopies) * 100)
})

async function load() {
  loading.value = true
  error.value = ''
  try {
    book.value = await getBook(route.params.id)
  } catch (e) {
    error.value = e.message
    book.value = null
  } finally {
    loading.value = false
  }
}

function locate(copy) {
  router.push({
    path: '/guide',
    query: {
      floor: copy.floorId,
      area: copy.areaId,
      shelf: copy.shelfCode || ''
    }
  })
}

onMounted(load)
</script>

<style scoped>
.detail-page {
  padding-top: 26px;
}

.crumbs {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  margin-bottom: 20px;
  font-size: 13px;
  color: var(--muted);
  transition: color 0.18s ease;
}

.crumbs:hover {
  color: var(--pine);
}

.detail-grid {
  display: grid;
  grid-template-columns: 330px minmax(0, 1fr);
  gap: 24px;
  align-items: start;
}

.cover-wrap {
  position: sticky;
  top: 100px;
}

.big-cover {
  position: relative;
  display: flex;
  flex-direction: column;
  min-height: 430px;
  padding: 34px 30px 28px 42px;
  border-radius: 22px;
  color: #fff;
  overflow: hidden;
  box-shadow: var(--shadow-lg);
}

.cover-spine {
  position: absolute;
  left: 18px;
  top: 0;
  bottom: 0;
  width: 2px;
  background: rgba(255, 255, 255, 0.22);
  box-shadow: 5px 0 0 rgba(0, 0, 0, 0.08);
}

.cover-category {
  font-size: 10px;
  letter-spacing: 0.24em;
  text-transform: uppercase;
  color: rgba(255, 255, 255, 0.62);
}

.big-cover h2 {
  margin-top: 26px;
  font-family: var(--font-serif);
  font-size: 34px;
  line-height: 1.4;
  font-weight: 600;
  letter-spacing: 0.04em;
}

.cover-author {
  margin-top: 16px;
  font-size: 14px;
  color: rgba(255, 255, 255, 0.72);
}

.cover-year {
  margin-top: auto;
  padding-top: 30px;
  font-family: var(--font-serif);
  font-size: 13px;
  letter-spacing: 0.1em;
  color: rgba(255, 255, 255, 0.5);
}

.cover-sheen {
  position: absolute;
  right: -60px;
  bottom: -50px;
  width: 220px;
  height: 220px;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(255, 255, 255, 0.2), transparent 66%);
}

.cover-foot {
  margin-top: 14px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding: 0 4px;
}

.info-card h1 {
  margin: 10px 0 8px;
  font-family: var(--font-serif);
  font-size: clamp(26px, 3vw, 36px);
  font-weight: 600;
  line-height: 1.35;
  color: var(--pine);
  letter-spacing: 0.02em;
}

.author-line {
  font-size: 15px;
  color: var(--moss);
  font-weight: 500;
}

.meta-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 1px;
  margin: 22px 0;
  background: var(--line);
  border-radius: 14px;
  overflow: hidden;
}

.meta-grid div {
  display: flex;
  flex-direction: column;
  gap: 5px;
  padding: 14px 17px;
  background: rgba(255, 255, 255, 0.7);
}

.meta-grid span {
  font-size: 11px;
  color: var(--muted);
  letter-spacing: 0.06em;
}

.meta-grid strong {
  font-size: 13px;
  font-weight: 600;
  color: var(--ink-soft);
}

.summary {
  font-size: 14px;
  line-height: 1.95;
  color: var(--ink-soft);
}

.availability {
  display: flex;
  align-items: center;
  gap: 28px;
  margin-top: 24px;
  padding: 18px 20px;
  border-radius: 16px;
  background: linear-gradient(135deg, rgba(47, 107, 91, 0.08), rgba(198, 161, 91, 0.08));
  border: 1px solid rgba(47, 107, 91, 0.1);
}

.avail-item {
  display: flex;
  flex-direction: column;
  line-height: 1.2;
}

.avail-item strong {
  font-family: var(--font-serif);
  font-size: 28px;
  font-weight: 600;
  color: var(--pine);
}

.avail-item span {
  font-size: 11px;
  color: var(--muted);
}

.avail-bar {
  flex: 1;
  min-width: 100px;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.bar-track {
  height: 7px;
  border-radius: 999px;
  background: rgba(15, 61, 52, 0.12);
  overflow: hidden;
}

.bar-track i {
  display: block;
  height: 100%;
  border-radius: inherit;
  background: linear-gradient(90deg, var(--moss), var(--gold));
  transition: width 0.6s ease;
}

.tip {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  margin-top: 18px;
  font-size: 12px;
  line-height: 1.7;
  color: var(--muted);
}

.tip svg {
  flex-shrink: 0;
  margin-top: 3px;
  color: var(--gold-deep);
}

.copies {
  margin-top: 26px;
  padding: 24px;
}

.copies-head {
  margin-bottom: 14px;
}

.copies-head .badge {
  align-self: flex-start;
}

@media (max-width: 900px) {
  .detail-grid {
    grid-template-columns: 1fr;
  }

  .cover-wrap {
    position: static;
    display: grid;
    grid-template-columns: 1fr;
  }

  .big-cover {
    min-height: 260px;
  }

  .big-cover h2 {
    font-size: 28px;
  }
}

@media (max-width: 600px) {
  .meta-grid {
    grid-template-columns: 1fr;
  }

  .availability {
    flex-wrap: wrap;
    gap: 16px;
  }

  .avail-bar {
    flex-basis: 100%;
  }
}
</style>
