<template>
  <div>
    <header class="front-header">
      <div class="front-header-inner">
        <div class="brand">🌏 {{ $t('nav.brand') }}</div>
        <nav class="nav-links">
          <router-link to="/front/home" :class="{active: $route.path.endsWith('/front/home')}">{{ $t('nav.home') }}</router-link>
          <router-link to="/front/scenic" :class="{active: $route.path.includes('/front/scenic')}">{{ $t('nav.scenic') }}</router-link>
          <router-link to="/front/hotel" :class="{active: $route.path.includes('/front/hotel')}">{{ $t('nav.hotel') }}</router-link>
          <router-link to="/front/route" :class="{active: $route.path.includes('/front/route')}">{{ $t('nav.route') }}</router-link>
          <router-link to="/front/share" :class="{active: $route.path.includes('/front/share')}">{{ $t('nav.share') }}</router-link>
          <router-link to="/front/note" :class="{active: $route.path.includes('/front/note')}">{{ $t('nav.note') }}</router-link>
          <router-link to="/front/food" :class="{active: $route.path.includes('/front/food')}">{{ $t('nav.food') }}</router-link>
          <router-link to="/front/news" :class="{active: $route.path.includes('/front/news')}">{{ $t('nav.news') }}</router-link>
          <router-link to="/front/qa" :class="{active: $route.path.includes('/front/qa')}">{{ $t('nav.qa') }}</router-link>
          <router-link to="/front/ai" :class="{active: $route.path.endsWith('/front/ai')}">{{ $t('nav.ai') }}</router-link>
          <router-link to="/front/route-map" :class="{active: $route.path.endsWith('/front/route-map')}">{{ $t('nav.routeMap') }}</router-link>
          <router-link to="/front/coupon-center" :class="{active: $route.path.endsWith('/front/coupon-center')}">{{ $t('nav.couponCenter') }}</router-link>
          <router-link to="/front/feed" :class="{active: $route.path.endsWith('/front/feed')}">{{ $t('nav.feed') }}</router-link>
          <router-link to="/front/room" :class="{active: $route.path.includes('/front/room')}">{{ $t('nav.room') }}</router-link>
        </nav>
        <div class="user-area">
          <LanguageSwitcher />
          <template v-if="store.isLogin">
            <el-badge :value="notifStore.unreadCount" :hidden="notifStore.unreadCount === 0" :max="99" class="notif-badge">
              <el-icon :size="20" style="cursor:pointer" @click="$router.push('/front/me/notifications')"><Bell /></el-icon>
            </el-badge>
            <el-dropdown @command="handleDropdown">
              <span style="cursor:pointer">
                {{ store.user.nickname || store.user.username }} <el-icon><arrow-down /></el-icon>
              </span>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="me">{{ $t('nav.personalCenter') }}</el-dropdown-item>
                  <el-dropdown-item v-if="store.isAdmin" command="admin">{{ $t('nav.adminPanel') }}</el-dropdown-item>
                  <el-dropdown-item divided command="logout">{{ $t('nav.logout') }}</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </template>
          <template v-else>
            <el-button text @click="$router.push('/login')">{{ $t('common.login') }}</el-button>
            <el-button type="primary" size="small" @click="$router.push('/login?tab=register')">{{ $t('common.register') }}</el-button>
          </template>
        </div>
      </div>
    </header>
    <main>
      <router-view />
    </main>
    <div class="ai-fab">
      <el-button type="primary" round circle size="large" @click="$router.push('/front/ai')" :title="$t('nav.aiFab')">
        🤖
      </el-button>
    </div>
    <footer class="front-footer">
      {{ $t('nav.footer') }}
    </footer>
  </div>
</template>

<script setup>
import { onMounted, watch } from 'vue'
import { useUserStore } from '../store/user'
import { useNotificationStore } from '../store/notification'
import { useRouter } from 'vue-router'
import LanguageSwitcher from '../components/LanguageSwitcher.vue'
const store = useUserStore()
const notifStore = useNotificationStore()
const router = useRouter()

onMounted(() => {
  if (store.isLogin) {
    notifStore.fetchUnreadCount()
    notifStore.connectWebSocket(store.token, store.user.id)
  }
})

watch(() => store.isLogin, (val) => {
  if (val) {
    notifStore.fetchUnreadCount()
    notifStore.connectWebSocket(store.token, store.user.id)
  } else {
    notifStore.disconnectWebSocket()
  }
})

async function logout() {
  notifStore.disconnectWebSocket()
  await store.logout()
  router.push('/front/home')
}

function handleDropdown(command) {
  if (command === 'me') router.push('/front/me')
  else if (command === 'admin') window.location.href = '/admin/dashboard'
  else if (command === 'logout') logout()
}
</script>

<style scoped>
.notif-badge {
  margin-right: 16px;
  display: inline-flex;
  align-items: center;
}
.user-area {
  display: flex;
  align-items: center;
  gap: 12px;
}
</style>
