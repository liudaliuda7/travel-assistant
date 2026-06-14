<template>
  <el-container style="height: 100vh">
    <el-aside width="220px" style="background:#001529;color:#fff">
      <div style="padding:18px 16px; font-size:18px; font-weight:700; border-bottom:1px solid #1f2d3d">🛠 {{ $t('admin.brand') }}</div>
      <el-menu :default-active="$route.path" router background-color="#001529" text-color="#fff" active-text-color="#67d8ef">
        <el-menu-item index="/admin/dashboard">{{ $t('admin.menu.dashboard') }}</el-menu-item>
        <el-menu-item index="/admin/data-board">{{ $t('admin.menu.dataBoard') }}</el-menu-item>
        <el-sub-menu index="g-system">
          <template #title>{{ $t('admin.menu.system') }}</template>
          <el-menu-item index="/admin/users">{{ $t('admin.menu.users') }}</el-menu-item>
          <el-menu-item index="/admin/rooms">{{ $t('admin.menu.rooms') }}</el-menu-item>
          <el-menu-item index="/admin/notifications">{{ $t('admin.menu.notifications') }}</el-menu-item>
          <el-menu-item index="/admin/reminder-manage">{{ $t('admin.menu.reminderManage') }}</el-menu-item>
          <el-menu-item index="/admin/profile">{{ $t('admin.menu.profile') }}</el-menu-item>
        </el-sub-menu>
        <el-sub-menu index="g-scenic">
          <template #title>{{ $t('admin.menu.scenic') }}</template>
          <el-menu-item index="/admin/scenic-types">{{ $t('admin.menu.scenicTypes') }}</el-menu-item>
          <el-menu-item index="/admin/scenics">{{ $t('admin.menu.scenics') }}</el-menu-item>
          <el-menu-item index="/admin/comments">{{ $t('admin.menu.comments') }}</el-menu-item>
          <el-menu-item index="/admin/ticket-orders">{{ $t('admin.menu.ticketOrders') }}</el-menu-item>
        </el-sub-menu>
        <el-sub-menu index="g-hotel">
          <template #title>{{ $t('admin.menu.hotel') }}</template>
          <el-menu-item index="/admin/hotels">{{ $t('admin.menu.hotels') }}</el-menu-item>
          <el-menu-item index="/admin/hotel-orders">{{ $t('admin.menu.hotelOrders') }}</el-menu-item>
        </el-sub-menu>
        <el-sub-menu index="g-route">
          <template #title>{{ $t('admin.menu.routeShare') }}</template>
          <el-menu-item index="/admin/routes">{{ $t('admin.menu.routes') }}</el-menu-item>
          <el-menu-item index="/admin/shares">{{ $t('admin.menu.shares') }}</el-menu-item>
          <el-menu-item index="/admin/notes">{{ $t('admin.menu.notes') }}</el-menu-item>
          <el-menu-item index="/admin/plans">{{ $t('admin.menu.plans') }}</el-menu-item>
        </el-sub-menu>
        <el-sub-menu index="g-food">
          <template #title>{{ $t('admin.menu.food') }}</template>
          <el-menu-item index="/admin/food-types">{{ $t('admin.menu.foodTypes') }}</el-menu-item>
          <el-menu-item index="/admin/foods">{{ $t('admin.menu.foods') }}</el-menu-item>
        </el-sub-menu>
        <el-menu-item index="/admin/news">{{ $t('admin.menu.news') }}</el-menu-item>
        <el-sub-menu index="g-recommend">
          <template #title>{{ $t('admin.menu.recommend') }}</template>
          <el-menu-item index="/admin/recommend">{{ $t('admin.menu.recommendAnalysis') }}</el-menu-item>
        </el-sub-menu>
        <el-sub-menu index="g-marketing">
          <template #title>{{ $t('admin.menu.marketing') }}</template>
          <el-menu-item index="/admin/coupon-manage">{{ $t('admin.menu.coupons') }}</el-menu-item>
        </el-sub-menu>
        <el-sub-menu index="g-finance">
          <template #title>{{ $t('admin.menu.finance') }}</template>
          <el-menu-item index="/admin/payment-transactions">{{ $t('admin.menu.paymentTransactions') }}</el-menu-item>
        </el-sub-menu>
        <el-sub-menu index="g-social">
          <template #title>{{ $t('admin.menu.social') }}</template>
          <el-menu-item index="/admin/social-manage">{{ $t('admin.menu.socialFollow') }}</el-menu-item>
        </el-sub-menu>
        <el-sub-menu index="g-weather">
          <template #title>{{ $t('admin.menu.weather') }}</template>
          <el-menu-item index="/admin/weather-config">{{ $t('admin.menu.weatherConfig') }}</el-menu-item>
        </el-sub-menu>
        <el-sub-menu index="g-i18n">
          <template #title>{{ $t('admin.menu.i18n') }}</template>
          <el-menu-item index="/admin/language">{{ $t('admin.menu.langManage') }}</el-menu-item>
        </el-sub-menu>
        <el-sub-menu index="g-search">
          <template #title>{{ $t('admin.menu.search') }}</template>
          <el-menu-item index="/admin/search-analytics">{{ $t('admin.menu.searchAnalytics') }}</el-menu-item>
        </el-sub-menu>
        <el-sub-menu index="g-qa">
          <template #title>{{ $t('admin.menu.qa') }}</template>
          <el-menu-item index="/admin/qa-manage">{{ $t('admin.menu.qaManage') }}</el-menu-item>
        </el-sub-menu>
      </el-menu>
    </el-aside>
    <el-container>
      <el-header style="background:#fff;display:flex;align-items:center;justify-content:space-between;border-bottom:1px solid #ebeef5">
        <span>{{ $t('admin.welcome', { name: store.user?.nickname || store.user?.username }) }}</span>
        <div style="display:flex;align-items:center;gap:12px">
          <LanguageSwitcher />
          <el-button text @click="$router.push('/front/home')">{{ $t('admin.backToFront') }}</el-button>
          <el-button text type="danger" @click="logout">{{ $t('admin.logout') }}</el-button>
        </div>
      </el-header>
      <el-main style="background:#f0f2f5">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { useUserStore } from '../store/user'
import { useRouter } from 'vue-router'
import LanguageSwitcher from '../components/LanguageSwitcher.vue'
const store = useUserStore()
const router = useRouter()
async function logout() {
  await store.logout()
  router.push('/admin/login')
}
</script>
