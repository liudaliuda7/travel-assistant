<template>
  <div class="page-container" v-if="item">
    <el-card>
      <img class="detail-cover" :src="item.cover" />
      <h2 style="margin:16px 0 8px">{{ item.name }}</h2>
      <div class="tag-row">
        <el-tag>{{ item.star }}星酒店</el-tag>
        <el-tag type="info">⭐ {{ item.rating }}</el-tag>
      </div>
      <div style="color:#666"><b>地址：</b>{{ item.address }}</div>
      <div style="color:#666;margin:8px 0"><b>简介：</b>{{ item.description }}</div>
      <div><span class="price" style="font-size:22px">¥{{ item.price }}</span> /晚</div>

      <el-divider />
      <h3>预订房间</h3>
      <el-form :model="form" inline>
        <el-form-item label="入住日期">
          <el-date-picker v-model="form.checkIn" type="date" value-format="YYYY-MM-DD" />
        </el-form-item>
        <el-form-item label="退房日期">
          <el-date-picker v-model="form.checkOut" type="date" value-format="YYYY-MM-DD" />
        </el-form-item>
        <el-form-item label="联系人">
          <el-input v-model="form.contactName" />
        </el-form-item>
        <el-form-item label="电话">
          <el-input v-model="form.contactPhone" />
        </el-form-item>
        <el-button type="primary" @click="book" :loading="booking">立即预订</el-button>
        <el-button :type="favorited ? 'warning' : ''" @click="toggleFav">{{ favorited ? '已收藏' : '收藏' }}</el-button>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { pub, user } from '../../api/modules'
import { useUserStore } from '../../store/user'

const route = useRoute()
const router = useRouter()
const store = useUserStore()
const item = ref(null); const booking = ref(false); const favorited = ref(false)
const form = reactive({ checkIn: '', checkOut: '', contactName: '', contactPhone: '' })

onMounted(async () => {
  item.value = (await pub.hotelDetail(route.params.id)).data
  if (store.isLogin) {
    favorited.value = (await user.checkFavorite({ targetType: 'HOTEL', targetId: route.params.id })).data
    form.contactName = store.user.nickname || store.user.username
    form.contactPhone = store.user.phone || ''
  }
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
  const r = await user.toggleFavorite({ targetType: 'HOTEL', targetId: item.value.id })
  favorited.value = r.data.favorited
  ElMessage.success(favorited.value ? '已收藏' : '已取消收藏')
}
async function book() {
  if (!(await ensureLogin())) return
  if (!form.checkIn || !form.checkOut) return ElMessage.warning('请选择入住和退房日期')
  booking.value = true
  try {
    await user.bookHotel({ hotelId: item.value.id, ...form })
    ElMessage.success('预订成功！可在「个人中心-酒店预订」查看')
  } finally { booking.value = false }
}
</script>
