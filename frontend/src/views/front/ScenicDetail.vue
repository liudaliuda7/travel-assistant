<template>
  <div class="page-container" v-if="item">
    <el-card>
      <img class="detail-cover" :src="item.cover" />
      <h2 style="margin:16px 0 8px">{{ item.name }}</h2>
      <div class="tag-row">
        <el-tag>{{ item.typeName || '景点' }}</el-tag>
        <el-tag type="success">{{ item.level }}</el-tag>
        <el-tag type="info">⭐ {{ item.rating }}</el-tag>
      </div>
      <div style="color:#666"><b>地址：</b>{{ item.address }}</div>
      <div style="color:#666"><b>开放时间：</b>{{ item.openTime }}</div>
      <div style="color:#666;margin:8px 0"><b>简介：</b>{{ item.description }}</div>
      <div style="margin-top:12px"><span class="price" style="font-size:22px">¥{{ item.ticketPrice }}</span> /人</div>

      <el-divider />
      <h3>预订门票</h3>
      <el-form :model="form" inline>
        <el-form-item label="日期">
          <el-date-picker v-model="form.visitDate" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" />
        </el-form-item>
        <el-form-item label="人数">
          <el-input-number v-model="form.num" :min="1" :max="10" />
        </el-form-item>
        <el-form-item label="联系人">
          <el-input v-model="form.contactName" placeholder="姓名" />
        </el-form-item>
        <el-form-item label="电话">
          <el-input v-model="form.contactPhone" placeholder="手机号" />
        </el-form-item>
        <el-button type="primary" @click="book" :loading="booking">立即预订</el-button>
        <el-button :icon="favorited ? 'StarFilled' : 'Star'" :type="favorited ? 'warning' : ''" @click="toggleFav">
          {{ favorited ? '已收藏' : '收藏' }}
        </el-button>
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
const item = ref(null)
const favorited = ref(false)
const booking = ref(false)
const form = reactive({ visitDate: '', num: 1, contactName: '', contactPhone: '' })

onMounted(async () => {
  const id = route.params.id
  item.value = (await pub.scenicDetail(id)).data
  if (store.isLogin) {
    favorited.value = (await user.checkFavorite({ targetType: 'SCENIC', targetId: id })).data
    form.contactName = store.user.nickname || store.user.username
    form.contactPhone = store.user.phone || ''
  }
})

async function ensureLogin() {
  if (!store.isLogin) {
    await ElMessageBox.confirm('请先登录后再操作', '提示', { type: 'info' })
    router.push('/login?redirect=' + route.fullPath)
    return false
  }
  return true
}

async function toggleFav() {
  if (!(await ensureLogin())) return
  const res = await user.toggleFavorite({ targetType: 'SCENIC', targetId: item.value.id })
  favorited.value = res.data.favorited
  ElMessage.success(favorited.value ? '已收藏' : '已取消收藏')
}

async function book() {
  if (!(await ensureLogin())) return
  if (!form.visitDate) return ElMessage.warning('请选择日期')
  booking.value = true
  try {
    await user.bookTicket({ scenicId: item.value.id, ...form })
    ElMessage.success('预订成功！可在「个人中心-门票预订」查看')
  } finally { booking.value = false }
}
</script>
