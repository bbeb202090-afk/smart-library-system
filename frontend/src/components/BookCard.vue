<template>
  <router-link :to="`/catalog/${book.id}`" class="book-card">
    <div class="cover" :style="coverStyle">
      <span class="cover-spine"></span>
      <span class="cover-category">{{ book.category || '馆藏' }}</span>
      <span class="cover-title">{{ book.title }}</span>
      <span class="cover-footer">
        <span class="cover-author">{{ book.author }}</span>
        <span class="cover-year">{{ book.publishYear || '' }}</span>
      </span>
      <span class="cover-sheen"></span>
    </div>

    <div class="card-body">
      <h3 class="title">{{ book.title }}</h3>
      <p class="author">{{ book.author }}</p>
      <div class="meta">
        <span class="tag">{{ book.category || '未分类' }}</span>
        <span class="isbn mono">{{ book.isbn }}</span>
      </div>
      <div class="foot">
        <span class="badge" :class="book.availableCopies > 0 ? 'badge-ok' : 'badge-muted'">
          <span v-if="book.availableCopies > 0" class="dot"></span>
          {{ book.availableCopies > 0 ? `可借 ${book.availableCopies} 本` : '暂无可借' }}
        </span>
        <span class="total tiny muted">馆藏 {{ book.totalCopies }} 本</span>
        <span class="go"><AppIcon name="arrowRight" :size="16" /></span>
      </div>
    </div>
  </router-link>
</template>

<script setup>
import { computed } from 'vue'
import AppIcon from './AppIcon.vue'

const props = defineProps({
  book: { type: Object, required: true }
})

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
  const seed = [...(props.book.title || '')].reduce((acc, char) => acc + char.charCodeAt(0), 0)
  const pair = palettes[seed % palettes.length]
  return {
    background: `linear-gradient(150deg, ${pair[0]} 0%, ${pair[1]} 100%)`
  }
})
</script>

<style scoped>
.book-card {
  display: flex;
  flex-direction: column;
  overflow: hidden;
  border-radius: var(--radius);
  background: rgba(255, 255, 255, 0.84);
  border: 1px solid rgba(255, 255, 255, 0.7);
  box-shadow: var(--shadow-sm);
  transition: transform 0.25s ease, box-shadow 0.25s ease;
}

.book-card:hover {
  transform: translateY(-6px);
  box-shadow: var(--shadow-md);
}

.cover {
  position: relative;
  min-height: 172px;
  padding: 20px 22px 18px 30px;
  display: flex;
  flex-direction: column;
  color: #fff;
  overflow: hidden;
}

.cover-spine {
  position: absolute;
  left: 13px;
  top: 0;
  bottom: 0;
  width: 2px;
  background: rgba(255, 255, 255, 0.22);
  box-shadow: 4px 0 0 rgba(0, 0, 0, 0.08);
}

.cover-category {
  font-size: 10px;
  letter-spacing: 0.2em;
  text-transform: uppercase;
  color: rgba(255, 255, 255, 0.66);
}

.cover-title {
  margin-top: 12px;
  font-family: var(--font-serif);
  font-size: 24px;
  line-height: 1.32;
  font-weight: 600;
  letter-spacing: 0.03em;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.cover-footer {
  margin-top: auto;
  padding-top: 16px;
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 10px;
  font-size: 11px;
  color: rgba(255, 255, 255, 0.72);
}

.cover-author {
  letter-spacing: 0.04em;
}

.cover-year {
  font-variant-numeric: tabular-nums;
  opacity: 0.7;
}

.cover-sheen {
  position: absolute;
  right: -45px;
  bottom: -60px;
  width: 160px;
  height: 160px;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(255, 255, 255, 0.22), transparent 68%);
  pointer-events: none;
}

.card-body {
  padding: 16px 18px 18px;
  display: flex;
  flex-direction: column;
  gap: 7px;
  flex: 1;
}

.title {
  font-family: var(--font-serif);
  font-size: 17px;
  font-weight: 600;
  color: var(--pine);
  line-height: 1.45;
  display: -webkit-box;
  -webkit-line-clamp: 1;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.author {
  font-size: 13px;
  color: var(--muted);
  display: -webkit-box;
  -webkit-line-clamp: 1;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-top: 2px;
}

.isbn {
  font-size: 10px;
  color: #9aa39e;
}

.foot {
  margin-top: auto;
  padding-top: 13px;
  display: flex;
  align-items: center;
  gap: 9px;
}

.total {
  margin-left: auto;
}

.go {
  display: grid;
  place-items: center;
  width: 28px;
  height: 28px;
  border-radius: 50%;
  background: rgba(15, 61, 52, 0.06);
  color: var(--pine);
  transition: background 0.2s ease, color 0.2s ease, transform 0.2s ease;
}

.book-card:hover .go {
  background: var(--pine);
  color: #fff;
  transform: translateX(2px);
}
</style>
