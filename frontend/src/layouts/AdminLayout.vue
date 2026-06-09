<template>
  <el-container style="height: 100vh">
    <el-aside width="220px" style="background:#001529;color:#fff">
      <div style="padding:18px 16px; font-size:18px; font-weight:700; border-bottom:1px solid #1f2d3d">🛠 旅游助手后台</div>
      <el-menu :default-active="$route.path" router background-color="#001529" text-color="#fff" active-text-color="#67d8ef">
        <el-menu-item index="/admin/dashboard">系统首页</el-menu-item>
        <el-menu-item index="/admin/data-board">数据大盘</el-menu-item>
        <el-sub-menu index="g-system">
          <template #title>系统管理</template>
          <el-menu-item index="/admin/users">用户管理</el-menu-item>
          <el-menu-item index="/admin/rooms">房间管理</el-menu-item>
          <el-menu-item index="/admin/notifications">通知管理</el-menu-item>
          <el-menu-item index="/admin/profile">个人中心</el-menu-item>
        </el-sub-menu>
        <el-sub-menu index="g-scenic">
          <template #title>景点管理</template>
          <el-menu-item index="/admin/scenic-types">景点类型</el-menu-item>
          <el-menu-item index="/admin/scenics">景点信息</el-menu-item>
          <el-menu-item index="/admin/comments">评论管理</el-menu-item>
          <el-menu-item index="/admin/ticket-orders">门票预订</el-menu-item>
        </el-sub-menu>
        <el-sub-menu index="g-hotel">
          <template #title>酒店管理</template>
          <el-menu-item index="/admin/hotels">酒店信息</el-menu-item>
          <el-menu-item index="/admin/hotel-orders">酒店预订</el-menu-item>
        </el-sub-menu>
        <el-sub-menu index="g-route">
          <template #title>路线与分享</template>
          <el-menu-item index="/admin/routes">旅游路线</el-menu-item>
          <el-menu-item index="/admin/shares">旅游分享</el-menu-item>
          <el-menu-item index="/admin/notes">游记管理</el-menu-item>
          <el-menu-item index="/admin/plans">路线规划</el-menu-item>
        </el-sub-menu>
        <el-sub-menu index="g-food">
          <template #title>美食管理</template>
          <el-menu-item index="/admin/food-types">美食分类</el-menu-item>
          <el-menu-item index="/admin/foods">地方美食</el-menu-item>
        </el-sub-menu>
        <el-menu-item index="/admin/news">新闻资讯</el-menu-item>
        <el-sub-menu index="g-recommend">
          <template #title>推荐管理</template>
          <el-menu-item index="/admin/recommend">推荐分析</el-menu-item>
        </el-sub-menu>
        <el-sub-menu index="g-marketing">
          <template #title>营销管理</template>
          <el-menu-item index="/admin/coupon-manage">优惠券/积分</el-menu-item>
        </el-sub-menu>
        <el-sub-menu index="g-social">
          <template #title>社交管理</template>
          <el-menu-item index="/admin/social-manage">关注与好友</el-menu-item>
        </el-sub-menu>
        <el-sub-menu index="g-weather">
          <template #title>天气管理</template>
          <el-menu-item index="/admin/weather-config">天气配置</el-menu-item>
        </el-sub-menu>
      </el-menu>
    </el-aside>
    <el-container>
      <el-header style="background:#fff;display:flex;align-items:center;justify-content:space-between;border-bottom:1px solid #ebeef5">
        <span>欢迎回来，{{ store.user?.nickname || store.user?.username }}</span>
        <div>
          <el-button text @click="$router.push('/front/home')">返回前台</el-button>
          <el-button text type="danger" @click="logout">退出</el-button>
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
const store = useUserStore()
const router = useRouter()
async function logout() {
  await store.logout()
  router.push('/admin/login')
}
</script>
