<template>
  <div class="page-container" v-if="item">
    <el-card>
      <img class="detail-cover" :src="item.cover" />
      <h2 style="margin:16px 0 8px">{{ item.title }}</h2>
      <div class="tag-row">
        <el-tag>{{ item.city }}</el-tag>
        <el-tag type="success">{{ item.days }}{{ $t('route.dayTrip') }}</el-tag>
        <el-tag type="info">⭐ {{ item.rating }}</el-tag>
      </div>
      <div style="color:#666;margin:8px 0"><b>{{ $t('common.description') }}：</b>{{ item.description }}</div>
      <div style="color:#666;margin:8px 0;white-space:pre-wrap"><b>{{ $t('route.itinerary') }}</b>{{ item.detail }}</div>
      <div><span class="price" style="font-size:22px">¥{{ item.price }}</span> {{ $t('common.startingFrom') }}</div>
      <el-divider />
      <el-button type="primary" @click="addToPlan">{{ $t('route.addToPlan') }}</el-button>
      <el-button :type="favorited ? 'warning' : ''" @click="toggleFav">{{ favorited ? $t('common.favorited') : $t('common.favorite') }}</el-button>
      <el-button type="success" @click="exportCalendar">{{ $t('route.exportCalendar') }}</el-button>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import { pub, user } from '../../api/modules'
import { useUserStore } from '../../store/user'

const { t } = useI18n()
const route = useRoute(); const router = useRouter(); const store = useUserStore()
const item = ref(null); const favorited = ref(false)
onMounted(async () => {
  item.value = (await pub.routeDetail(route.params.id)).data
  if (store.isLogin) favorited.value = (await user.checkFavorite({ targetType: 'ROUTE', targetId: route.params.id })).data
})
async function ensureLogin() {
  if (!store.isLogin) {
    await ElMessageBox.confirm(t('common.loginRequired'), t('common.notice'), { type: 'info' })
    router.push('/login?redirect=' + route.fullPath); return false
  }
  return true
}
async function toggleFav() {
  if (!(await ensureLogin())) return
  const r = await user.toggleFavorite({ targetType: 'ROUTE', targetId: item.value.id })
  favorited.value = r.data.favorited
  ElMessage.success(favorited.value ? t('common.favAdded') : t('common.favRemoved'))
}
async function addToPlan() {
  if (!(await ensureLogin())) return
  await user.savePlan({
    title: item.value.title + t('route.myPlanSuffix'),
    city: item.value.city,
    detail: item.value.detail,
    status: 'DRAFT'
  })
  ElMessage.success(t('route.addedToPlan'))
  router.push('/front/me/plans')
}
async function exportCalendar() {
  if (!(await ensureLogin())) return
  const planRes = await user.savePlan({
    title: item.value.title + t('route.myPlanSuffix'),
    city: item.value.city,
    detail: item.value.detail,
    startDate: new Date().toISOString().slice(0, 10),
    status: 'DRAFT'
  })
  const planId = planRes.data.id
  const res = await user.exportCalendar(planId)
  const blob = new Blob([res.data], { type: 'text/calendar;charset=utf-8' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = `trip-${planId}.ics`
  a.click()
  URL.revokeObjectURL(url)
  ElMessage.success(t('route.exportSuccess'))
}
</script>
