<template>
  <div class="page assistant-page">
    <div class="assistant-layout">
      <aside class="assistant-side fade-up">
        <div class="side-glow"></div>
        <span class="eyebrow light">Smart assistant</span>
        <h1>智能馆藏咨询</h1>
        <p>
          用自然语言描述你的需求，助手会把它转成馆藏检索条件，返回图书、场所或活动结果。
        </p>

        <div class="side-badge">
          <span class="dot"></span>
          只读查询 · 数据来自业务库
        </div>

        <div class="suggestions">
          <p class="side-label">可以这样问</p>
          <button
            v-for="item in suggestions"
            :key="item.text"
            class="suggestion"
            :disabled="loading"
            @click="send(item.text)"
          >
            <span class="suggestion-icon"><AppIcon :name="item.icon" :size="15" /></span>
            <span>{{ item.text }}</span>
            <AppIcon name="arrowRight" :size="14" class="suggestion-go" />
          </button>
        </div>

        <div class="side-foot">
          <AppIcon name="info" :size="15" />
          <span>无法识别楼层或意图时，助手会请你补充条件，不会编造库存和开放时间。</span>
        </div>
      </aside>

      <section class="chat-card card fade-up fade-up-delay-1">
        <header class="chat-head">
          <div class="chat-identity">
            <span class="assistant-avatar"><AppIcon name="sparkles" :size="19" /></span>
            <div>
              <strong>图书馆助手</strong>
              <span>在线 · 已连接馆藏与导览数据</span>
            </div>
          </div>
          <span class="chat-tag">Beta</span>
        </header>

        <div ref="chatBody" class="chat-body">
          <div
            v-for="(message, index) in messages"
            :key="index"
            class="message"
            :class="message.role"
          >
            <span v-if="message.role === 'assistant'" class="msg-avatar">
              <AppIcon name="book" :size="15" />
            </span>
            <div class="bubble">
              <p class="msg-text">{{ message.text }}</p>

              <div v-if="message.data?.books?.length" class="result-block">
                <p class="result-label">相关馆藏</p>
                <router-link
                  v-for="book in message.data.books"
                  :key="book.id"
                  :to="`/catalog/${book.id}`"
                  class="book-result"
                >
                  <span class="mini-cover">{{ book.title.slice(0, 1) }}</span>
                  <span class="mini-info">
                    <strong>{{ book.title }}</strong>
                    <em>{{ book.author }} · {{ locationText(book) }}</em>
                  </span>
                  <span class="badge" :class="book.availableCopies > 0 ? 'badge-ok' : 'badge-muted'">
                    {{ book.availableCopies > 0 ? `可借 ${book.availableCopies}` : '暂无可借' }}
                  </span>
                </router-link>
              </div>

              <div v-if="message.data?.places?.length" class="result-block">
                <p class="result-label">相关场所</p>
                <div v-for="place in message.data.places" :key="`${place.type}-${place.id}`" class="place-result">
                  <span class="place-ico"><AppIcon :name="place.type === 'AREA' ? 'building' : 'pin'" :size="14" /></span>
                  <span class="mini-info">
                    <strong>{{ place.name }}</strong>
                    <em>{{ place.floorName }} · {{ place.areaName || place.description }}</em>
                  </span>
                  <span class="badge" :class="place.status === 'MAINTENANCE' || place.status === 'CLOSED' ? 'badge-muted' : 'badge-ok'">
                    {{ place.status === 'MAINTENANCE' ? '维护中' : place.status === 'CLOSED' ? '已关闭' : '可用' }}
                  </span>
                </div>
              </div>

              <div v-if="message.data?.events?.length" class="result-block">
                <p class="result-label">相关活动</p>
                <div v-for="event in message.data.events" :key="event.id" class="event-result">
                  <span class="event-date">
                    <strong>{{ eventDay(event.startsAt) }}</strong>
                    <em>{{ eventMonth(event.startsAt) }}月</em>
                  </span>
                  <span class="mini-info">
                    <strong>{{ event.title }}</strong>
                    <em>{{ event.floorName }} · {{ event.areaName }} · {{ formatTime(event.startsAt) }}</em>
                  </span>
                </div>
              </div>

              <div v-if="message.data?.links?.length" class="msg-links">
                <router-link
                  v-for="link in message.data.links"
                  :key="link.path"
                  :to="link.path"
                  class="msg-link"
                >
                  {{ link.label }}<AppIcon name="arrowRight" :size="13" />
                </router-link>
              </div>
            </div>
          </div>

          <div v-if="loading" class="message assistant">
            <span class="msg-avatar"><AppIcon name="book" :size="15" /></span>
            <div class="bubble typing">
              <i></i><i></i><i></i>
            </div>
          </div>
        </div>

        <footer class="chat-input">
          <AppIcon name="sparkles" :size="17" />
          <input
            v-model.trim="input"
            placeholder="例如：二楼有可以外借的 Java 书吗？"
            :disabled="loading"
            @keyup.enter="send()"
          />
          <button class="btn btn-primary btn-sm send-btn" :disabled="loading || !input" @click="send()">
            <AppIcon name="arrowRight" :size="16" />
            发送
          </button>
        </footer>
      </section>
    </div>
  </div>
</template>

<script setup>
import { nextTick, ref } from 'vue'
import AppIcon from '../../components/AppIcon.vue'
import { askAssistant } from '../../api/assistant'
import { formatTime } from '../../utils/format'

const suggestions = [
  { text: '二楼有可以外借的 Java 书吗？', icon: 'book' },
  { text: '哪里有打印机？', icon: 'printer' },
  { text: '最近有什么活动？', icon: 'calendar' },
  { text: '二层自习区现在开放吗？', icon: 'clock' }
]

const input = ref('')
const loading = ref(false)
const chatBody = ref(null)
const messages = ref([
  {
    role: 'assistant',
    text: '你好，我是图书馆智能助手。可以帮你在馆藏中找书、查询楼层里的场所设施，或看看近期活动。试试左侧的问题吧。',
    data: null
  }
])

async function send(text) {
  const question = (text ?? input.value).trim()
  if (!question || loading.value) return
  input.value = ''
  messages.value.push({ role: 'user', text: question })
  loading.value = true
  scrollToBottom()
  try {
    const data = await askAssistant(question)
    messages.value.push({ role: 'assistant', text: data.answer, data })
  } catch (e) {
    messages.value.push({ role: 'assistant', text: e.message, data: null })
  } finally {
    loading.value = false
    scrollToBottom()
  }
}

function scrollToBottom() {
  nextTick(() => {
    if (chatBody.value) {
      chatBody.value.scrollTop = chatBody.value.scrollHeight
    }
  })
}

function locationText(book) {
  const copy = (book.copies || []).find((item) => item.status === 'AVAILABLE' && item.floorName)
  if (!copy) return '暂无上架位置'
  return `${copy.floorName} ${copy.areaName || ''}${copy.shelfCode ? ` · ${copy.shelfCode}` : ''}`
}

function eventDay(value) {
  return String(value || '').slice(8, 10)
}

function eventMonth(value) {
  return Number(String(value || '').slice(5, 7)) || '—'
}
</script>

<style scoped>
.assistant-layout {
  display: grid;
  grid-template-columns: 340px minmax(0, 1fr);
  gap: 22px;
  align-items: stretch;
  min-height: calc(100vh - 220px);
}

/* ---------- 左侧 ---------- */
.assistant-side {
  position: relative;
  display: flex;
  flex-direction: column;
  padding: 32px 28px;
  border-radius: var(--radius-lg);
  overflow: hidden;
  color: #fff;
  background:
    radial-gradient(circle at 100% 0%, rgba(198, 161, 91, 0.26), transparent 36%),
    radial-gradient(circle at 0% 100%, rgba(47, 107, 91, 0.5), transparent 44%),
    linear-gradient(160deg, #0a2b26, #0f3d34 60%, #143f35);
  box-shadow: var(--shadow-lg);
}

.assistant-side::before {
  content: '';
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(rgba(255, 255, 255, 0.035) 1px, transparent 1px),
    linear-gradient(90deg, rgba(255, 255, 255, 0.035) 1px, transparent 1px);
  background-size: 48px 48px;
  mask-image: radial-gradient(circle at 30% 20%, #000, transparent 76%);
  pointer-events: none;
}

.side-glow {
  position: absolute;
  right: -90px;
  top: 26%;
  width: 220px;
  height: 220px;
  border-radius: 50%;
  border: 1px solid rgba(231, 211, 168, 0.16);
  box-shadow: 0 0 0 30px rgba(231, 211, 168, 0.035), 0 0 0 64px rgba(231, 211, 168, 0.025);
  pointer-events: none;
}

.assistant-side > * {
  position: relative;
  z-index: 1;
}

.assistant-side h1 {
  margin: 14px 0 10px;
  font-family: var(--font-serif);
  font-size: 27px;
  font-weight: 600;
  letter-spacing: 0.03em;
}

.assistant-side > p {
  font-size: 12px;
  line-height: 1.9;
  color: rgba(255, 255, 255, 0.58);
}

.side-badge {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  margin-top: 16px;
  padding: 7px 12px;
  border-radius: 999px;
  border: 1px solid rgba(255, 255, 255, 0.12);
  background: rgba(255, 255, 255, 0.05);
  font-size: 10px;
  letter-spacing: 0.04em;
  color: rgba(255, 255, 255, 0.62);
}

.suggestions {
  margin-top: 28px;
}

.side-label {
  margin-bottom: 9px;
  font-size: 10px;
  letter-spacing: 0.18em;
  text-transform: uppercase;
  color: rgba(231, 211, 168, 0.62);
}

.suggestion {
  display: flex;
  align-items: center;
  gap: 10px;
  width: 100%;
  margin-bottom: 8px;
  padding: 11px 12px;
  border: 1px solid rgba(255, 255, 255, 0.1);
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.045);
  color: rgba(255, 255, 255, 0.82);
  font-size: 12px;
  text-align: left;
  cursor: pointer;
  transition: all 0.18s ease;
}

.suggestion:hover:not(:disabled) {
  border-color: rgba(231, 211, 168, 0.42);
  background: rgba(231, 211, 168, 0.1);
  transform: translateX(2px);
}

.suggestion:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.suggestion-icon {
  display: grid;
  place-items: center;
  width: 28px;
  height: 28px;
  flex-shrink: 0;
  border-radius: 8px;
  background: rgba(198, 161, 91, 0.16);
  color: var(--gold-soft);
}

.suggestion span:nth-child(2) {
  flex: 1;
}

.suggestion-go {
  opacity: 0.4;
}

.side-foot {
  margin-top: auto;
  padding-top: 22px;
  display: flex;
  align-items: flex-start;
  gap: 8px;
  border-top: 1px solid rgba(255, 255, 255, 0.1);
  font-size: 10px;
  line-height: 1.7;
  color: rgba(255, 255, 255, 0.4);
}

.side-foot svg {
  flex-shrink: 0;
  margin-top: 2px;
  color: var(--gold-soft);
}

/* ---------- 聊天 ---------- */
.chat-card {
  display: flex;
  flex-direction: column;
  min-height: 620px;
  overflow: hidden;
}

.chat-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 18px 22px;
  border-bottom: 1px solid var(--line);
  background: rgba(255, 255, 255, 0.5);
}

.chat-identity {
  display: flex;
  align-items: center;
  gap: 11px;
}

.assistant-avatar {
  display: grid;
  place-items: center;
  width: 40px;
  height: 40px;
  border-radius: 13px;
  color: var(--gold-soft);
  background: linear-gradient(145deg, var(--pine), var(--pine-2));
  box-shadow: 0 8px 16px rgba(15, 61, 52, 0.2);
}

.chat-identity div {
  display: flex;
  flex-direction: column;
  line-height: 1.3;
}

.chat-identity strong {
  font-size: 14px;
  color: var(--pine);
}

.chat-identity span {
  font-size: 10px;
  color: var(--muted);
}

.chat-tag {
  padding: 3px 10px;
  border-radius: 999px;
  background: var(--gold-soft);
  color: var(--gold-deep);
  font-size: 10px;
  font-weight: 700;
  letter-spacing: 0.08em;
}

.chat-body {
  flex: 1;
  overflow-y: auto;
  padding: 24px 22px;
  display: flex;
  flex-direction: column;
  gap: 18px;
  background:
    radial-gradient(circle at 100% 0%, rgba(198, 161, 91, 0.06), transparent 30%),
    rgba(250, 247, 240, 0.6);
  max-height: 62vh;
}

.message {
  display: flex;
  gap: 9px;
  align-items: flex-start;
}

.message.user {
  justify-content: flex-end;
}

.msg-avatar {
  display: grid;
  place-items: center;
  width: 30px;
  height: 30px;
  flex-shrink: 0;
  border-radius: 9px;
  background: rgba(15, 61, 52, 0.1);
  color: var(--pine);
}

.bubble {
  max-width: min(600px, 82%);
  padding: 13px 16px;
  border-radius: 4px 16px 16px 16px;
  background: #fff;
  border: 1px solid var(--line);
  box-shadow: 0 5px 14px rgba(15, 61, 52, 0.05);
}

.message.user .bubble {
  border-radius: 16px 4px 16px 16px;
  background: linear-gradient(140deg, var(--pine), var(--pine-2));
  border-color: transparent;
  color: #fff;
  box-shadow: 0 10px 22px rgba(15, 61, 52, 0.18);
}

.msg-text {
  font-size: 13px;
  line-height: 1.85;
  white-space: pre-wrap;
}

.message.user .msg-text {
  color: rgba(255, 255, 255, 0.94);
}

.result-block {
  margin-top: 13px;
  padding-top: 12px;
  border-top: 1px dashed var(--line);
}

.result-label {
  margin-bottom: 8px;
  font-size: 10px;
  font-weight: 600;
  letter-spacing: 0.12em;
  color: var(--muted);
  text-transform: uppercase;
}

.book-result,
.place-result,
.event-result {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 9px;
  border-radius: 11px;
  transition: background 0.16s ease;
}

.book-result:hover,
.place-result:hover {
  background: rgba(47, 107, 91, 0.06);
}

.mini-cover {
  display: grid;
  place-items: center;
  width: 34px;
  height: 42px;
  flex-shrink: 0;
  border-radius: 5px 3px 3px 5px;
  background: linear-gradient(145deg, var(--pine), var(--moss));
  color: var(--gold-soft);
  font-family: var(--font-serif);
  font-size: 15px;
  box-shadow: inset 3px 0 0 rgba(255, 255, 255, 0.16);
}

.mini-info {
  display: flex;
  flex-direction: column;
  flex: 1;
  min-width: 0;
  line-height: 1.4;
}

.mini-info strong {
  font-size: 12px;
  color: var(--ink);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.mini-info em {
  font-style: normal;
  font-size: 10px;
  color: var(--muted);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.place-ico {
  display: grid;
  place-items: center;
  width: 32px;
  height: 32px;
  flex-shrink: 0;
  border-radius: 9px;
  background: rgba(198, 161, 91, 0.15);
  color: var(--gold-deep);
}

.event-date {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  width: 40px;
  height: 40px;
  flex-shrink: 0;
  border-radius: 9px;
  background: rgba(15, 61, 52, 0.08);
  line-height: 1.1;
}

.event-date strong {
  font-family: var(--font-serif);
  font-size: 16px;
  color: var(--pine);
}

.event-date em {
  font-style: normal;
  font-size: 9px;
  color: var(--muted);
}

.msg-links {
  display: flex;
  flex-wrap: wrap;
  gap: 7px;
  margin-top: 12px;
}

.msg-link {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 5px 11px;
  border-radius: 999px;
  background: rgba(198, 161, 91, 0.14);
  color: var(--gold-deep);
  font-size: 11px;
  font-weight: 600;
  transition: background 0.16s ease;
}

.msg-link:hover {
  background: rgba(198, 161, 91, 0.24);
}

.typing {
  display: flex;
  align-items: center;
  gap: 5px;
  padding: 16px 18px;
}

.typing i {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--moss);
  opacity: 0.4;
  animation: typing 1s infinite ease-in-out;
}

.typing i:nth-child(2) {
  animation-delay: 0.15s;
}

.typing i:nth-child(3) {
  animation-delay: 0.3s;
}

@keyframes typing {
  0%,
  100% {
    opacity: 0.3;
    transform: translateY(0);
  }
  50% {
    opacity: 1;
    transform: translateY(-3px);
  }
}

.chat-input {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 14px 18px;
  border-top: 1px solid var(--line);
  background: rgba(255, 255, 255, 0.72);
  color: var(--moss);
}

.chat-input input {
  flex: 1;
  height: 42px;
  border: none;
  background: transparent;
  font-size: 13px;
  color: var(--ink);
}

.chat-input input:focus {
  outline: none;
}

.chat-input input::placeholder {
  color: #a5aea9;
}

.send-btn {
  height: 38px;
  padding: 0 16px;
  border-radius: 11px;
}

@media (max-width: 1000px) {
  .assistant-layout {
    grid-template-columns: 1fr;
    min-height: auto;
  }

  .assistant-side {
    padding: 26px;
  }

  .suggestions {
    margin-top: 20px;
  }

  .side-foot {
    margin-top: 18px;
  }

  .chat-body {
    max-height: 56vh;
  }
}

@media (max-width: 600px) {
  .bubble {
    max-width: 88%;
  }

  .chat-body {
    padding: 18px 14px;
  }

  .chat-card {
    min-height: 540px;
  }
}
</style>
