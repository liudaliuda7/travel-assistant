<template>
  <div class="page-container" v-if="item">
    <el-card>
      <img class="detail-cover" :src="item.cover" />
      <h2 style="margin:16px 0 8px">{{ item.title }}</h2>
      <div class="tag-row">
        <el-tag>{{ item.city }}</el-tag>
        <el-tag type="success">{{ item.days }}日游</el-tag>
        <el-tag type="info">⭐ {{ item.rating }}</el-tag>
        <el-tag v-if="item.source === 'AI' || item.aiGenerated === 1" type="warning">🤖 AI生成</el-tag>
      </div>
      <div style="color:#666;margin:8px 0"><b>简介：</b>{{ item.description }}</div>
      <div style="color:#666;margin:8px 0;white-space:pre-wrap"><b>行程：</b>{{ item.detail }}</div>
      <div><span class="price" style="font-size:22px">¥{{ item.price }}</span> 起</div>
      <el-divider />
      <el-button type="primary" @click="addToPlan">加入我的路线规划</el-button>
      <el-button :type="favorited ? 'warning' : ''" @click="toggleFav">{{ favorited ? '已收藏' : '收藏' }}</el-button>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { pub, user } from '../../api/modules'
import { useUserStore } from '../../store/user'

const route = useRoute(); const router = useRouter(); const store = useUserStore()
const item = ref(null); const favorited = ref(false)
onMounted(async () => {
  item.value = (await pub.routeDetail(route.params.id)).data
  if (store.isLogin) favorited.value = (await user.checkFavorite({ targetType: 'ROUTE', targetId: route.params.id })).data
})
async function ensureLogin() {
  if (!store.isLogin) {
    await ElMessageBox.confirm('请先登录后再操作', '提示', { type: 'info' })
    router.push('/login?redirect=' + route.fullPath); return false
  }
  return true
}
async function toggleFav() {
  if (!(await ensureLogin())) return
  const r = await user.toggleFavorite({ targetType: 'ROUTE', targetId: item.value.id })
  favorited.value = r.data.favorited
  ElMessage.success(favorited.value ? '已收藏' : '已取消收藏')
}
async function addToPlan() {
  if (!(await ensureLogin())) return
  await user.savePlan({
    title: item.value.title + ' (我的计划)',
    city: item.value.city,
    detail: item.value.detail,
    status: 'DRAFT'
  })
  ElMessage.success('已加入我的路线规划')
  router.push('/front/me/plans')
}
</script>
