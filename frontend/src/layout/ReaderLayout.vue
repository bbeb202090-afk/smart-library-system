<template>
  <div class="reader-shell">
    <header class="topbar">
      <div class="topbar-inner">
        <router-link to="/catalog" class="brand">
          <span class="brand-mark">
            <AppIcon name="book" :size="21" :stroke-width="1.7" />
          </span>
          <span class="brand-text">
            <strong>智慧图书馆</strong>
            <em>SMART LIBRARY</em>
          </span>
        </router-link>

        <nav class="nav">
          <router-link v-for="item in navs" :key="item.to" :to="item.to" class="nav-link">
            <AppIcon :name="item.icon" :size="16" />
            <span>{{ item.label }}</span>
          </router-link>
        </nav>

        <div class="user-area">
          <router-link v-if="user.isLibrarian" to="/admin/books" class="btn btn-outline btn-sm admin-entry">
            <AppIcon name="dashboard" :size="15" />
            管理端
          </router-link>
          <div class="user-chip">
            <span class="avatar">{{ user.initial }}</span>
            <span class="user-meta">
              <strong>{{ user.user?.name || '读者' }}</strong>
              <em>{{ user.isLibrarian ? '馆员' : '读者' }} · {{ user.user?.readerNo }}</em>
            </span>
          </div>
          <button class="btn btn-ghost btn-icon" title="退出登录" @click="logout">
            <AppIcon name="logout" :size="18" />
          </button>
        </div>
      </div>
    </header>

    <main class="reader-main">
      <router-view />
    </main>

    <footer class="footer">
      <div class="footer-inner">
        <div class="footer-quote">
          <span class="quote-mark">“</span>
          <p>书籍是人类进步的阶梯。愿每一次检索，都通向一段值得停留的阅读。</p>
        </div>
        <div class="footer-meta">
          <span class="footer-brand">智慧图书馆 · 馆藏与导览</span>
          <span class="footer-line"></span>
          <span class="tiny">开放时间 08:00 — 21:30 · 一层总服务台</span>
        </div>
      </div>
    </footer>
  </div>
</template>

<script setup>
import { useRouter } from 'vue-router'
import AppIcon from '../components/AppIcon.vue'
import { useUserStore } from '../stores/user'

const router = useRouter()
const user = useUserStore()

const navs = [
  { to: '/catalog', label: '图书目录', icon: 'book' },
  { to: '/loans', label: '我的借阅', icon: 'loan' },
  { to: '/guide', label: '楼层导览', icon: 'map' },
  { to: '/events', label: '馆内活动', icon: 'calendar' },
  { to: '/assistant', label: '智能咨询', icon: 'sparkles' }
]

function logout() {
  user.logout()
  router.push('/login')
}
</script>

<style scoped>
.reader-shell {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
}

.topbar {
  position: sticky;
  top: 0;
  z-index: 60;
  background: rgba(251, 248, 241, 0.82);
  border-bottom: 1px solid var(--line);
  backdrop-filter: blur(16px);
}

.topbar::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  height: 3px;
  background: linear-gradient(90deg, var(--pine), var(--gold), var(--moss));
  opacity: 0.9;
}

.topbar-inner {
  width: min(1200px, calc(100% - 48px));
  margin: 0 auto;
  height: 74px;
  display: flex;
  align-items: center;
  gap: 28px;
}

.brand {
  display: flex;
  align-items: center;
  gap: 11px;
  flex-shrink: 0;
}

.brand-mark {
  display: grid;
  place-items: center;
  width: 42px;
  height: 42px;
  border-radius: 13px;
  color: var(--gold-soft);
  background: linear-gradient(145deg, var(--pine), var(--pine-2));
  box-shadow: inset 0 0 0 1px rgba(231, 211, 168, 0.28), 0 8px 18px rgba(15, 61, 52, 0.2);
}

.brand-text {
  display: flex;
  flex-direction: column;
  line-height: 1.25;
}

.brand-text strong {
  font-family: var(--font-serif);
  font-size: 17px;
  letter-spacing: 0.08em;
  color: var(--pine);
}

.brand-text em {
  font-style: normal;
  font-size: 9px;
  letter-spacing: 0.26em;
  color: var(--muted);
}

.nav {
  display: flex;
  align-items: center;
  gap: 4px;
  flex: 1;
  overflow-x: auto;
  scrollbar-width: none;
}

.nav::-webkit-scrollbar {
  display: none;
}

.nav-link {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  height: 38px;
  padding: 0 14px;
  border-radius: 999px;
  color: var(--ink-soft);
  font-size: 14px;
  font-weight: 500;
  white-space: nowrap;
  transition: background 0.18s ease, color 0.18s ease;
}

.nav-link:hover {
  background: rgba(15, 61, 52, 0.06);
  color: var(--pine);
}

.nav-link.router-link-active {
  background: var(--pine);
  color: #fff;
  box-shadow: 0 8px 18px rgba(15, 61, 52, 0.2);
}

.user-area {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
}

.user-chip {
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 5px 12px 5px 5px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.7);
  border: 1px solid var(--line);
}

.avatar {
  display: grid;
  place-items: center;
  width: 32px;
  height: 32px;
  border-radius: 50%;
  background: linear-gradient(145deg, var(--gold-soft), #e2c98f);
  color: var(--pine);
  font-family: var(--font-serif);
  font-size: 15px;
  font-weight: 700;
}

.user-meta {
  display: flex;
  flex-direction: column;
  line-height: 1.25;
}

.user-meta strong {
  font-size: 13px;
  color: var(--ink);
}

.user-meta em {
  font-style: normal;
  font-size: 10px;
  color: var(--muted);
  letter-spacing: 0.02em;
}

.reader-main {
  flex: 1;
}

.footer {
  margin-top: 40px;
  background: linear-gradient(180deg, rgba(15, 61, 52, 0.02), rgba(15, 61, 52, 0.07));
  border-top: 1px solid var(--line);
}

.footer-inner {
  width: min(1200px, calc(100% - 48px));
  margin: 0 auto;
  padding: 34px 0;
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 28px;
}

.footer-quote {
  display: flex;
  gap: 10px;
  max-width: 560px;
}

.quote-mark {
  font-family: var(--font-serif);
  font-size: 46px;
  line-height: 0.8;
  color: var(--gold);
  opacity: 0.65;
}

.footer-quote p {
  font-family: var(--font-serif);
  font-size: 14px;
  line-height: 1.9;
  color: var(--ink-soft);
}

.footer-meta {
  display: flex;
  align-items: center;
  gap: 12px;
  color: var(--muted);
}

.footer-brand {
  font-size: 12px;
  font-weight: 600;
  color: var(--pine);
  letter-spacing: 0.04em;
}

.footer-line {
  width: 28px;
  height: 1px;
  background: var(--line-strong);
}

@media (max-width: 1080px) {
  .nav-link span {
    display: none;
  }

  .nav-link {
    width: 40px;
    justify-content: center;
    padding: 0;
  }

  .user-meta {
    display: none;
  }

  .user-chip {
    padding: 5px;
  }
}

@media (max-width: 760px) {
  .topbar-inner,
  .footer-inner {
    width: calc(100% - 28px);
  }

  .topbar-inner {
    height: auto;
    flex-wrap: wrap;
    padding: 10px 0;
    gap: 10px;
  }

  .brand-text em,
  .admin-entry {
    display: none;
  }

  .nav {
    order: 3;
    width: 100%;
    flex: auto;
    padding-bottom: 2px;
  }

  .nav-link {
    width: auto;
    padding: 0 12px;
  }

  .nav-link span {
    display: inline;
  }

  .user-area {
    margin-left: auto;
  }

  .footer-inner {
    flex-direction: column;
    align-items: flex-start;
    padding: 26px 0;
  }

  .footer-meta {
    flex-wrap: wrap;
  }
}
</style>
