<template>
  <div>
    <header class="front-header">
      <div class="front-header-inner">
        <div class="brand">🌏 {{ $t('nav.brand') }}</div>
        
        <nav class="nav-links">
          <router-link to="/front/home" :class="{active: $route.path.endsWith('/front/home')}">{{ $t('nav.home') }}</router-link>
          <router-link to="/front/scenic" :class="{active: $route.path.includes('/front/scenic')}">{{ $t('nav.scenic') }}</router-link>
          <router-link to="/front/hotel" :class="{active: $route.path.includes('/front/hotel')}">{{ $t('nav.hotel') }}</router-link>
          <router-link to="/front/food" :class="{active: $route.path.includes('/front/food')}">{{ $t('nav.food') }}</router-link>
          
          <el-dropdown @command="handleNavDropdown">
            <span class="nav-more">
              {{ $t('nav.more') }} <el-icon><arrow-down /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item disabled>{{ $t('nav.categoryRoutes') }}</el-dropdown-item>
                <el-dropdown-item command="/front/route">{{ $t('nav.route') }}</el-dropdown-item>
                <el-dropdown-item command="/front/route-map">{{ $t('nav.routeMap') }}</el-dropdown-item>
                
                <el-dropdown-item disabled>{{ $t('nav.categoryCommunity') }}</el-dropdown-item>
                <el-dropdown-item command="/front/share">{{ $t('nav.share') }}</el-dropdown-item>
                <el-dropdown-item command="/front/note">{{ $t('nav.note') }}</el-dropdown-item>
                <el-dropdown-item command="/front/qa">{{ $t('nav.qa') }}</el-dropdown-item>
                <el-dropdown-item command="/front/feed">{{ $t('nav.feed') }}</el-dropdown-item>
                
                <el-dropdown-item disabled>{{ $t('nav.categoryServices') }}</el-dropdown-item>
                <el-dropdown-item command="/front/news">{{ $t('nav.news') }}</el-dropdown-item>
                <el-dropdown-item command="/front/ai">{{ $t('nav.ai') }}</el-dropdown-item>
                <el-dropdown-item command="/front/coupon-center">{{ $t('nav.couponCenter') }}</el-dropdown-item>
                <el-dropdown-item command="/front/room">{{ $t('nav.room') }}</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </nav>
        
        <div class="user-area">
          <LanguageSwitcher />
          <template v-if="store.isLogin">
            <el-badge :value="notifStore.unreadCount" :hidden="notifStore.unreadCount === 0" :max="99" class="notif-badge">
              <el-icon :size="20" style="cursor:pointer" @click="$router.push('/front/me/notifications')"><Bell /></el-icon>
            </el-badge>
            <div class="custom-dropdown">
              <span style="cursor:pointer" class="nav-user-trigger" @mouseenter="showUserMenu" @mouseleave="hideUserMenu">
                {{ store.user.nickname || store.user.username }} <el-icon><arrow-down /></el-icon>
              </span>
              <div v-show="userMenuOpen" class="custom-dropdown-menu" @mouseenter="showUserMenu" @mouseleave="hideUserMenu">
                <div class="custom-dropdown-item" @click="goToPersonalCenter">{{ $t('nav.personalCenter') }}</div>
                <div class="custom-dropdown-item" v-if="store.isAdmin" @click="goToAdmin">{{ $t('nav.adminPanel') }}</div>
                <div class="custom-dropdown-divider"></div>
                <div class="custom-dropdown-item" @click="logout">{{ $t('nav.logout') }}</div>
              </div>
            </div>
          </template>
          <template v-else>
            <el-button text @click="$router.push('/login')">{{ $t('common.login') }}</el-button>
            <el-button type="primary" size="small" @click="$router.push('/login?tab=register')">{{ $t('common.register') }}</el-button>
          </template>
        </div>
        
        <button class="mobile-menu-btn" @click="mobileMenuOpen = !mobileMenuOpen">
          <el-icon :size="24"><Menu /></el-icon>
        </button>
      </div>
      
      <div v-if="mobileMenuOpen" class="mobile-menu">
        <div class="mobile-menu-section">
          <div class="mobile-menu-title">{{ $t('nav.categoryCore') }}</div>
          <router-link to="/front/home" @click="mobileMenuOpen = false">{{ $t('nav.home') }}</router-link>
          <router-link to="/front/scenic" @click="mobileMenuOpen = false">{{ $t('nav.scenic') }}</router-link>
          <router-link to="/front/hotel" @click="mobileMenuOpen = false">{{ $t('nav.hotel') }}</router-link>
          <router-link to="/front/food" @click="mobileMenuOpen = false">{{ $t('nav.food') }}</router-link>
        </div>
        <div class="mobile-menu-section">
          <div class="mobile-menu-title">{{ $t('nav.categoryRoutes') }}</div>
          <router-link to="/front/route" @click="mobileMenuOpen = false">{{ $t('nav.route') }}</router-link>
          <router-link to="/front/route-map" @click="mobileMenuOpen = false">{{ $t('nav.routeMap') }}</router-link>
        </div>
        <div class="mobile-menu-section">
          <div class="mobile-menu-title">{{ $t('nav.categoryCommunity') }}</div>
          <router-link to="/front/share" @click="mobileMenuOpen = false">{{ $t('nav.share') }}</router-link>
          <router-link to="/front/note" @click="mobileMenuOpen = false">{{ $t('nav.note') }}</router-link>
          <router-link to="/front/qa" @click="mobileMenuOpen = false">{{ $t('nav.qa') }}</router-link>
          <router-link to="/front/feed" @click="mobileMenuOpen = false">{{ $t('nav.feed') }}</router-link>
        </div>
        <div class="mobile-menu-section">
          <div class="mobile-menu-title">{{ $t('nav.categoryServices') }}</div>
          <router-link to="/front/news" @click="mobileMenuOpen = false">{{ $t('nav.news') }}</router-link>
          <router-link to="/front/ai" @click="mobileMenuOpen = false">{{ $t('nav.ai') }}</router-link>
          <router-link to="/front/coupon-center" @click="mobileMenuOpen = false">{{ $t('nav.couponCenter') }}</router-link>
          <router-link to="/front/room" @click="mobileMenuOpen = false">{{ $t('nav.room') }}</router-link>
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
import { ref, onMounted, watch } from 'vue'
import { useUserStore } from '../store/user'
import { useNotificationStore } from '../store/notification'
import { useRouter } from 'vue-router'
import LanguageSwitcher from '../components/LanguageSwitcher.vue'
const store = useUserStore()
const notifStore = useNotificationStore()
const router = useRouter()
const mobileMenuOpen = ref(false)
const userMenuOpen = ref(false)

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
  if (command === 'me') router.push('/front/me/profile')
  else if (command === 'admin') window.location.href = '/admin/dashboard'
  else if (command === 'logout') logout()
}

function handleNavDropdown(command) {
  router.push(command)
}

let menuTimer = null

function showUserMenu() {
  if (menuTimer) {
    clearTimeout(menuTimer)
    menuTimer = null
  }
  userMenuOpen.value = true
}

function hideUserMenu() {
  menuTimer = setTimeout(() => {
    userMenuOpen.value = false
    menuTimer = null
  }, 200)
}

function goToPersonalCenter() {
  userMenuOpen.value = false
  router.push('/front/me/profile')
}

function goToAdmin() {
  userMenuOpen.value = false
  window.location.href = '/admin/dashboard'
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
