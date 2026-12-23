<template>
  <div class="admin-shell">
    <aside class="sidebar">
      <router-link to="/admin/books" class="side-brand">
        <span class="side-mark"><AppIcon name="book" :size="20" /></span>
        <span class="side-brand-text">
          <strong>智慧图书馆</strong>
          <em>馆员工作台</em>
        </span>
      </router-link>

      <nav class="side-nav">
        <p class="side-label">业务管理</p>
        <router-link v-for="item in navs" :key="item.to" :to="item.to" class="side-link">
          <AppIcon :name="item.icon" :size="18" />
          <span>{{ item.label }}</span>
          <i class="side-arrow"></i>
        </router-link>
      </nav>

      <div class="side-card">
        <span class="side-card-icon"><AppIcon name="sparkles" :size="16" /></span>
        <p>验收提示</p>
        <span>图书与活动修改后，请回到读者端重新查询，确认数据已同步。</span>
      </div>

      <div class="side-user">
        <span class="side-avatar">{{ user.initial }}</span>
        <span class="side-user-meta">
          <strong>{{ user.user?.name }}</strong>
          <em>{{ user.user?.readerNo }} · 馆员</em>
        </span>
        <button class="side-logout" title="退出登录" @click="logout">
          <AppIcon name="logout" :size="17" />
        </button>
      </div>
    </aside>

    <section class="admin-main">
      <header class="admin-topbar">
        <div class="admin-heading">
          <span class="eyebrow">{{ sectionLabel }}</span>
          <h1>{{ route.meta.title }}</h1>
          <p>{{ route.meta.subtitle }}</p>
        </div>
        <div class="row">
          <router-link to="/catalog" class="btn btn-outline btn-sm">
            <AppIcon name="book" :size="15" />
            读者端
          </router-link>
          <button class="btn btn-ghost btn-icon" title="退出登录" @click="logout">
            <AppIcon name="logout" :size="18" />
          </button>
        </div>
      </header>

      <div class="admin-content">
        <router-view />
      </div>
    </section>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppIcon from '../components/AppIcon.vue'
import { useUserStore } from '../stores/user'

const route = useRoute()
const router = useRouter()
const user = useUserStore()

const navs = [
  { to: '/admin/books', label: '图书管理', icon: 'book' },
  { to: '/admin/events', label: '馆内活动', icon: 'calendar' },
  { to: '/admin/loans', label: '借还工作台', icon: 'loan' },
  { to: '/admin/spaces', label: '空间维护', icon: 'map' }
]

const sectionLabel = computed(() => {
  const map = {
    '/admin/books': 'Collection',
    '/admin/events': 'Events',
    '/admin/loans': 'Circulation',
    '/admin/spaces': 'Space'
  }
  return map[route.path] || 'Console'
})

function logout() {
  user.logout()
  router.push('/login')
}
</script>

<style scoped>
.admin-shell {
  min-height: 100vh;
  display: flex;
  background: #f2ede2;
}

.sidebar {
  position: sticky;
  top: 0;
  height: 100vh;
  width: 254px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  padding: 24px 18px;
  color: rgba(255, 255, 255, 0.72);
  background:
    radial-gradient(circle at 0% 0%, rgba(198, 161, 91, 0.18), transparent 34%),
    radial-gradient(circle at 100% 100%, rgba(47, 107, 91, 0.5), transparent 42%),
    linear-gradient(160deg, #0b2e28, #0f3d34 58%, #123b32);
  overflow-y: auto;
}

.side-brand {
  display: flex;
  align-items: center;
  gap: 11px;
  padding: 6px 8px 22px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.1);
}

.side-mark {
  display: grid;
  place-items: center;
  width: 40px;
  height: 40px;
  border-radius: 12px;
  color: var(--pine);
  background: linear-gradient(145deg, var(--gold-soft), #d9bb7b);
  box-shadow: 0 8px 18px rgba(0, 0, 0, 0.22);
}

.side-brand-text {
  display: flex;
  flex-direction: column;
  line-height: 1.3;
}

.side-brand-text strong {
  font-family: var(--font-serif);
  font-size: 16px;
  color: #fff;
  letter-spacing: 0.08em;
}

.side-brand-text em {
  font-style: normal;
  font-size: 10px;
  letter-spacing: 0.18em;
  color: rgba(231, 211, 168, 0.8);
}

.side-nav {
  padding: 22px 0;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.side-label {
  padding: 0 12px 8px;
  font-size: 10px;
  letter-spacing: 0.2em;
  text-transform: uppercase;
  color: rgba(255, 255, 255, 0.36);
}

.side-link {
  position: relative;
  display: flex;
  align-items: center;
  gap: 11px;
  height: 46px;
  padding: 0 14px;
  border-radius: 12px;
  font-size: 14px;
  color: rgba(255, 255, 255, 0.74);
  transition: background 0.18s ease, color 0.18s ease;
}

.side-link:hover {
  background: rgba(255, 255, 255, 0.07);
  color: #fff;
}

.side-link.router-link-active {
  color: #1e2b26;
  background: linear-gradient(135deg, #eddbb6, #d8b874);
  box-shadow: 0 10px 22px rgba(0, 0, 0, 0.2);
  font-weight: 600;
}

.side-arrow {
  position: absolute;
  right: 14px;
  width: 6px;
  height: 6px;
  border-right: 1.5px solid currentColor;
  border-top: 1.5px solid currentColor;
  transform: rotate(45deg);
  opacity: 0;
  transition: opacity 0.18s ease;
}

.side-link.router-link-active .side-arrow {
  opacity: 0.7;
}

.side-card {
  margin-top: auto;
  padding: 16px;
  border-radius: 14px;
  background: rgba(255, 255, 255, 0.06);
  border: 1px solid rgba(255, 255, 255, 0.09);
}

.side-card-icon {
  display: inline-grid;
  place-items: center;
  width: 28px;
  height: 28px;
  border-radius: 9px;
  color: var(--gold-soft);
  background: rgba(198, 161, 91, 0.16);
  margin-bottom: 9px;
}

.side-card p {
  font-size: 12px;
  font-weight: 600;
  color: #fff;
  margin-bottom: 4px;
}

.side-card span:last-child {
  font-size: 11px;
  line-height: 1.7;
  color: rgba(255, 255, 255, 0.5);
}

.side-user {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: 16px;
  padding: 14px 8px 2px;
  border-top: 1px solid rgba(255, 255, 255, 0.1);
}

.side-avatar {
  display: grid;
  place-items: center;
  width: 34px;
  height: 34px;
  border-radius: 50%;
  background: linear-gradient(145deg, var(--gold-soft), #d8b874);
  color: var(--pine);
  font-family: var(--font-serif);
  font-weight: 700;
}

.side-user-meta {
  display: flex;
  flex-direction: column;
  line-height: 1.3;
  flex: 1;
}

.side-user-meta strong {
  font-size: 13px;
  color: #fff;
}

.side-user-meta em {
  font-style: normal;
  font-size: 10px;
  color: rgba(255, 255, 255, 0.45);
}

.side-logout {
  display: grid;
  place-items: center;
  width: 32px;
  height: 32px;
  border: none;
  border-radius: 9px;
  background: transparent;
  color: rgba(255, 255, 255, 0.5);
  cursor: pointer;
  transition: background 0.18s ease, color 0.18s ease;
}

.side-logout:hover {
  background: rgba(255, 255, 255, 0.08);
  color: #fff;
}

.admin-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}

.admin-topbar {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 20px;
  padding: 30px 38px 22px;
  background: rgba(251, 248, 241, 0.7);
  border-bottom: 1px solid var(--line);
  backdrop-filter: blur(8px);
}

.admin-heading .eyebrow {
  margin-bottom: 6px;
}

.admin-heading h1 {
  font-family: var(--font-serif);
  font-size: 28px;
  font-weight: 600;
  color: var(--pine);
  letter-spacing: 0.02em;
}

.admin-heading p {
  margin-top: 4px;
  font-size: 13px;
  color: var(--muted);
}

.admin-content {
  flex: 1;
  padding: 28px 38px 60px;
}

@media (max-width: 900px) {
  .admin-shell {
    flex-direction: column;
  }

  .sidebar {
    position: static;
    width: 100%;
    height: auto;
    padding: 16px;
    overflow: visible;
  }

  .side-brand {
    padding-bottom: 14px;
  }

  .side-nav {
    flex-direction: row;
    overflow-x: auto;
    padding: 14px 0 0;
    scrollbar-width: none;
  }

  .side-nav::-webkit-scrollbar {
    display: none;
  }

  .side-label,
  .side-arrow,
  .side-card {
    display: none;
  }

  .side-link {
    white-space: nowrap;
    height: 40px;
  }

  .side-user {
    display: none;
  }

  .admin-topbar {
    padding: 22px 18px 18px;
    align-items: flex-start;
    flex-direction: column;
  }

  .admin-content {
    padding: 20px 18px 48px;
  }
}
</style>
