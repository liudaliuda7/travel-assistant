<template>
  <div>
    <header class="front-header">
      <div class="front-header-inner">
        <div class="brand">🌏 智能旅游助手</div>
        <nav class="nav-links">
          <router-link to="/front/home" :class="{active: $route.path === '/front/home'}">首页</router-link>
          <router-link to="/front/scenic" :class="{active: $route.path.startsWith('/front/scenic')}">景点</router-link>
          <router-link to="/front/hotel" :class="{active: $route.path.startsWith('/front/hotel')}">酒店</router-link>
          <router-link to="/front/route" :class="{active: $route.path.startsWith('/front/route')}">旅游路线</router-link>
          <router-link to="/front/share" :class="{active: $route.path.startsWith('/front/share')}">地方分享</router-link>
          <router-link to="/front/note" :class="{active: $route.path.startsWith('/front/note')}">游记攻略</router-link>
          <router-link to="/front/food" :class="{active: $route.path.startsWith('/front/food')}">美食</router-link>
          <router-link to="/front/news" :class="{active: $route.path.startsWith('/front/news')}">新闻资讯</router-link>
          <router-link to="/front/ai" :class="{active: $route.path === '/front/ai'}">AI助手</router-link>
          <router-link to="/front/route-map" :class="{active: $route.path === '/front/route-map'}">路线地图</router-link>
          <router-link to="/front/coupon-center" :class="{active: $route.path === '/front/coupon-center'}">领券中心</router-link>
          <router-link to="/front/feed" :class="{active: $route.path === '/front/feed'}">好友动态</router-link>
          <router-link to="/front/room" :class="{active: $route.path.startsWith('/front/room')}">行程规划</router-link>
        </nav>
        <div class="user-area">
          <template v-if="store.isLogin">
            <el-badge :value="notifStore.unreadCount" :hidden="notifStore.unreadCount === 0" :max="99" class="notif-badge">
              <el-icon :size="20" style="cursor:pointer" @click="$router.push('/front/me/notifications')"><Bell /></el-icon>
            </el-badge>
            <el-dropdown>
              <span style="cursor:pointer">
                {{ store.user.nickname || store.user.username }} <el-icon><arrow-down /></el-icon>
              </span>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item @click="$router.push('/front/me')">个人中心</el-dropdown-item>
                  <el-dropdown-item v-if="store.isAdmin" @click="$router.push('/admin')">后台管理</el-dropdown-item>
                  <el-dropdown-item divided @click="logout">退出登录</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </template>
          <template v-else>
            <el-button text @click="$router.push('/login')">登录</el-button>
            <el-button type="primary" size="small" @click="$router.push('/login?tab=register')">注册</el-button>
          </template>
        </div>
      </div>
    </header>
    <main>
      <router-view />
    </main>
    <div class="ai-fab">
      <el-button type="primary" round circle size="large" @click="$router.push('/front/ai')" title="智能AI助手">
        🤖
      </el-button>
    </div>
    <footer class="front-footer">
      © 2026 智能旅游助手 · Demo by SpringBoot + Vue
    </footer>
  </div>
</template>

<script setup>
import { onMounted, watch } from 'vue'
import { useUserStore } from '../store/user'
import { useNotificationStore } from '../store/notification'
import { useRouter } from 'vue-router'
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
</script>

<style scoped>
.notif-badge {
  margin-right: 16px;
  display: inline-flex;
  align-items: center;
}
</style>
