<template>
  <div class="login-page">
    <section class="visual">
      <div class="visual-glow"></div>

      <div class="visual-top">
        <span class="brand-mark"><AppIcon name="book" :size="22" /></span>
        <span class="brand-text">
          <strong>智慧图书馆</strong>
          <em>SMART LIBRARY</em>
        </span>
      </div>

      <div class="visual-body">
        <span class="eyebrow light">Library, reimagined</span>
        <h1>在书页之间<br /><em>找到你的下一站</em></h1>
        <p class="lead">
          从馆藏检索到楼层导览，从借阅记录到馆内活动，
          一套系统串联读者的每一次到访。
        </p>

        <div class="shelf-art" aria-hidden="true">
          <div v-for="row in 3" :key="row" class="shelf-row">
            <span
              v-for="n in 15"
              :key="n"
              :style="{
                height: 20 + ((n * 11 + row * 9) % 46) + 'px',
                opacity: 0.35 + ((n + row) % 4) * 0.14
              }"
            ></span>
          </div>
        </div>

        <div class="quote-card">
          <p>“图书馆是大学的心脏，也是城市安静的客厅。”</p>
          <span>今日开放 08:00 — 21:30 · 一层总服务台</span>
        </div>
      </div>

      <div class="visual-foot">
        <div><strong>12</strong><span>种演示馆藏</span></div>
        <div><strong>2</strong><span>个开放楼层</span></div>
        <div><strong>6</strong><span>场近期活动</span></div>
      </div>
    </section>

    <section class="form-side">
      <div class="form-card fade-up">
        <span class="eyebrow">Welcome back</span>
        <h2>登录智慧图书馆</h2>
        <p class="sub">使用读者号或馆员号进入系统，登录后将按身份展示菜单。</p>

        <form @submit.prevent="submit">
          <div class="field">
            <label for="readerNo">读者号 / 馆员号</label>
            <div class="input-icon">
              <AppIcon name="user" :size="17" />
              <input
                id="readerNo"
                v-model.trim="form.readerNo"
                class="input"
                placeholder="例如 R1001"
                autocomplete="username"
              />
            </div>
          </div>

          <div class="field">
            <label for="password">密码</label>
            <div class="input-icon">
              <AppIcon name="lock" :size="17" />
              <input
                id="password"
                v-model="form.password"
                class="input"
                :type="showPassword ? 'text' : 'password'"
                placeholder="请输入密码"
                autocomplete="current-password"
              />
              <button type="button" class="toggle" @click="showPassword = !showPassword">
                {{ showPassword ? '隐藏' : '显示' }}
              </button>
            </div>
          </div>

          <p v-if="error" class="error">
            <AppIcon name="warning" :size="15" />
            {{ error }}
          </p>

          <button class="btn btn-primary btn-block submit" :disabled="loading">
            <span v-if="loading" class="spinner"></span>
            <template v-else>
              进入图书馆
              <AppIcon name="arrowRight" :size="17" />
            </template>
          </button>
        </form>

        <div class="demo">
          <span class="demo-title">体验账号</span>
          <div class="demo-chips">
            <button type="button" class="demo-chip" @click="fill('R1001')">
              <AppIcon name="user" :size="14" />读者 R1001
            </button>
            <button type="button" class="demo-chip" @click="fill('L2001')">
              <AppIcon name="shield" :size="14" />馆员 L2001
            </button>
          </div>
          <em>密码均为 123456，也可使用 R1002 / L2002</em>
        </div>
      </div>

      <p class="copyright">智慧图书馆管理与馆内导览系统 · 课程设计演示</p>
    </section>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppIcon from '../../components/AppIcon.vue'
import { useUserStore } from '../../stores/user'

const route = useRoute()
const router = useRouter()
const user = useUserStore()

const form = reactive({ readerNo: 'R1001', password: '123456' })
const showPassword = ref(false)
const loading = ref(false)
const error = ref('')

function fill(readerNo) {
  form.readerNo = readerNo
  form.password = '123456'
  error.value = ''
}

async function submit() {
  error.value = ''
  if (!form.readerNo || !form.password) {
    error.value = '请填写读者号和密码'
    return
  }
  loading.value = true
  try {
    await user.login({ readerNo: form.readerNo, password: form.password })
    const redirect = route.query.redirect
    if (typeof redirect === 'string' && redirect.startsWith('/')) {
      router.replace(redirect)
    } else {
      router.replace(user.isLibrarian ? '/admin/books' : '/catalog')
    }
  } catch (e) {
    error.value = e.message
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  display: grid;
  grid-template-columns: minmax(0, 1.08fr) minmax(440px, 0.92fr);
  background: var(--paper);
}

/* ---------- 左侧视觉 ---------- */
.visual {
  position: relative;
  display: flex;
  flex-direction: column;
  padding: 42px clamp(38px, 5vw, 76px) 34px;
  color: #fff;
  overflow: hidden;
  background:
    radial-gradient(circle at 85% 8%, rgba(198, 161, 91, 0.24), transparent 34%),
    radial-gradient(circle at 10% 92%, rgba(47, 107, 91, 0.5), transparent 44%),
    linear-gradient(155deg, #0a2b26 0%, #0f3d34 52%, #123f35 100%);
}

.visual::before {
  content: '';
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(rgba(255, 255, 255, 0.035) 1px, transparent 1px),
    linear-gradient(90deg, rgba(255, 255, 255, 0.035) 1px, transparent 1px);
  background-size: 54px 54px;
  mask-image: radial-gradient(circle at 40% 40%, #000 10%, transparent 74%);
  pointer-events: none;
}

.visual-glow {
  position: absolute;
  right: -160px;
  top: 22%;
  width: 420px;
  height: 420px;
  border-radius: 50%;
  border: 1px solid rgba(231, 211, 168, 0.18);
  box-shadow:
    0 0 0 40px rgba(231, 211, 168, 0.04),
    0 0 0 90px rgba(231, 211, 168, 0.03);
  pointer-events: none;
}

.visual-top {
  position: relative;
  display: flex;
  align-items: center;
  gap: 12px;
  z-index: 1;
}

.brand-mark {
  display: grid;
  place-items: center;
  width: 46px;
  height: 46px;
  border-radius: 14px;
  color: var(--pine);
  background: linear-gradient(145deg, #f3e6c8, #d5b573);
  box-shadow: 0 12px 26px rgba(0, 0, 0, 0.28);
}

.brand-text {
  display: flex;
  flex-direction: column;
  line-height: 1.3;
}

.brand-text strong {
  font-family: var(--font-serif);
  font-size: 18px;
  letter-spacing: 0.1em;
}

.brand-text em {
  font-style: normal;
  font-size: 9px;
  letter-spacing: 0.3em;
  color: rgba(231, 211, 168, 0.72);
}

.visual-body {
  position: relative;
  z-index: 1;
  margin: auto 0;
  padding: 40px 0;
  max-width: 560px;
}

.eyebrow.light {
  color: var(--gold-soft);
}

.eyebrow.light::before {
  background: var(--gold-soft);
}

.visual-body h1 {
  margin: 18px 0 18px;
  font-family: var(--font-serif);
  font-size: clamp(34px, 4.2vw, 52px);
  line-height: 1.32;
  font-weight: 600;
  letter-spacing: 0.03em;
}

.visual-body h1 em {
  font-style: normal;
  color: var(--gold-soft);
}

.lead {
  max-width: 430px;
  font-size: 14px;
  line-height: 1.9;
  color: rgba(255, 255, 255, 0.62);
}

.shelf-art {
  margin-top: 38px;
  max-width: 430px;
}

.shelf-row {
  display: flex;
  align-items: flex-end;
  gap: 6px;
  padding-bottom: 7px;
  border-bottom: 1px solid rgba(231, 211, 168, 0.22);
  margin-bottom: 11px;
}

.shelf-row span {
  width: 12px;
  border-radius: 2px 2px 0 0;
  background: linear-gradient(180deg, #e7d3a8, #c6a15b);
}

.shelf-row span:nth-child(3n) {
  background: linear-gradient(180deg, rgba(255, 255, 255, 0.5), rgba(255, 255, 255, 0.14));
}

.shelf-row span:nth-child(4n + 1) {
  background: linear-gradient(180deg, #8fbfae, #2f6b5b);
}

.quote-card {
  margin-top: 30px;
  padding: 18px 22px;
  max-width: 430px;
  border-radius: 16px;
  border: 1px solid rgba(231, 211, 168, 0.18);
  background: rgba(255, 255, 255, 0.055);
  backdrop-filter: blur(6px);
}

.quote-card p {
  font-family: var(--font-serif);
  font-size: 14px;
  line-height: 1.8;
  color: rgba(255, 255, 255, 0.84);
}

.quote-card span {
  display: block;
  margin-top: 7px;
  font-size: 10px;
  letter-spacing: 0.12em;
  color: rgba(231, 211, 168, 0.6);
}

.visual-foot {
  position: relative;
  z-index: 1;
  display: flex;
  gap: 46px;
}

.visual-foot div {
  display: flex;
  flex-direction: column;
}

.visual-foot strong {
  font-family: var(--font-serif);
  font-size: 26px;
  font-weight: 600;
  color: var(--gold-soft);
}

.visual-foot span {
  font-size: 10px;
  letter-spacing: 0.14em;
  color: rgba(255, 255, 255, 0.45);
}

/* ---------- 右侧表单 ---------- */
.form-side {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 44px 34px;
  position: relative;
}

.form-card {
  width: min(420px, 100%);
}

.form-card h2 {
  margin: 12px 0 8px;
  font-family: var(--font-serif);
  font-size: 30px;
  font-weight: 600;
  color: var(--pine);
  letter-spacing: 0.02em;
}

.form-card .sub {
  margin-bottom: 26px;
  font-size: 13px;
  line-height: 1.8;
  color: var(--muted);
}

form {
  display: flex;
  flex-direction: column;
  gap: 17px;
}

.input-icon {
  position: relative;
  display: flex;
  align-items: center;
}

.input-icon > svg {
  position: absolute;
  left: 15px;
  color: var(--moss);
  pointer-events: none;
}

.input-icon .input {
  height: 50px;
  padding-left: 44px;
  border-radius: 14px;
  background: rgba(255, 255, 255, 0.72);
}

.toggle {
  position: absolute;
  right: 12px;
  border: none;
  background: transparent;
  color: var(--muted);
  font-size: 12px;
  cursor: pointer;
  padding: 4px;
}

.toggle:hover {
  color: var(--pine);
}

.error {
  display: flex;
  align-items: center;
  gap: 7px;
  padding: 10px 13px;
  border-radius: 11px;
  background: var(--danger-soft);
  color: var(--danger);
  font-size: 13px;
}

.submit {
  height: 50px;
  margin-top: 4px;
  border-radius: 14px;
}

.demo {
  margin-top: 28px;
  padding-top: 22px;
  border-top: 1px solid var(--line);
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.demo-title {
  font-size: 11px;
  font-weight: 600;
  letter-spacing: 0.14em;
  color: var(--muted);
  text-transform: uppercase;
}

.demo-chips {
  display: flex;
  gap: 9px;
  flex-wrap: wrap;
}

.demo-chip {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 7px 13px;
  border: 1px solid var(--line-strong);
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.66);
  color: var(--ink-soft);
  font-size: 12px;
  cursor: pointer;
  transition: all 0.18s ease;
}

.demo-chip:hover {
  border-color: var(--gold);
  background: var(--gold-soft);
  color: var(--gold-deep);
}

.demo em {
  font-style: normal;
  font-size: 11px;
  color: var(--muted);
}

.copyright {
  position: absolute;
  bottom: 22px;
  font-size: 10px;
  letter-spacing: 0.08em;
  color: #a5aea9;
}

@media (max-width: 980px) {
  .login-page {
    grid-template-columns: 1fr;
  }

  .visual {
    padding: 28px 24px 30px;
  }

  .visual-body {
    margin: 0;
    padding: 34px 0 0;
  }

  .visual-body h1 {
    font-size: 34px;
  }

  .lead,
  .shelf-art,
  .quote-card {
    display: none;
  }

  .visual-foot {
    display: none;
  }

  .form-side {
    padding: 38px 24px 70px;
  }

  .copyright {
    position: static;
    margin-top: 30px;
    text-align: center;
  }
}
</style>
