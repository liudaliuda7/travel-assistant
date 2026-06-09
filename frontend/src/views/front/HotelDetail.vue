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
          <el-date-picker v-model="form.checkIn" type="date" value-format="YYYY-MM-DD" @change="onDateChange" />
        </el-form-item>
        <el-form-item label="退房日期">
          <el-date-picker v-model="form.checkOut" type="date" value-format="YYYY-MM-DD" @change="onDateChange" />
        </el-form-item>
        <el-form-item label="联系人">
          <el-input v-model="form.contactName" />
        </el-form-item>
        <el-form-item label="电话">
          <el-input v-model="form.contactPhone" />
        </el-form-item>
      </el-form>
      <div style="margin:12px 0;padding:12px;background:#f9f9f9;border-radius:8px" v-if="store.isLogin">
        <div style="margin-bottom:8px">
          <span style="font-weight:600">优惠券：</span>
          <el-select v-model="form.userCouponId" placeholder="选择优惠券" clearable style="width:280px" @change="calcPrice">
            <el-option v-for="uc in usableCoupons" :key="uc.id" :value="uc.id" :label="uc.couponName + ' (省¥' + calcCouponSave(uc) + ')'">
              <span>{{ uc.couponName }}</span>
              <span style="float:right;color:#f56c6c">-¥{{ calcCouponSave(uc) }}</span>
            </el-option>
          </el-select>
        </div>
        <div style="margin-bottom:8px">
          <span style="font-weight:600">积分抵扣：</span>
          <el-checkbox v-model="usePoints" @change="calcPrice">使用积分</el-checkbox>
          <span v-if="usePoints" style="margin-left:8px;color:#999">
            可用 {{ myPoints }} 积分（抵 ¥{{ (myPoints / 100).toFixed(2) }}）
          </span>
          <el-input-number v-if="usePoints" v-model="form.pointsToUse" :min="0" :max="maxPointsForOrder" :step="100" size="small" style="margin-left:8px" @change="calcPrice" />
        </div>
        <div style="font-size:16px;font-weight:600;color:#f56c6c">
          实付金额：¥{{ finalPrice }}
          <span v-if="totalDiscount > 0" style="font-size:12px;color:#67c23a;margin-left:8px">已优惠 ¥{{ totalDiscount }}</span>
        </div>
      </div>
      <div style="margin-top:12px">
        <el-button type="primary" @click="book" :loading="booking">立即预订</el-button>
        <el-button :type="favorited ? 'warning' : ''" @click="toggleFav">{{ favorited ? '已收藏' : '收藏' }}</el-button>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { pub, user, coupon as couponApi } from '../../api/modules'
import { useUserStore } from '../../store/user'

const route = useRoute()
const router = useRouter()
const store = useUserStore()
const item = ref(null); const booking = ref(false); const favorited = ref(false)
const form = reactive({ checkIn: '', checkOut: '', contactName: '', contactPhone: '', userCouponId: null, pointsToUse: 0 })

const usableCoupons = ref([])
const myPoints = ref(0)
const usePoints = ref(false)
const finalPrice = ref(0)
const totalDiscount = ref(0)
const maxPointsForOrder = ref(0)

onMounted(async () => {
  item.value = (await pub.hotelDetail(route.params.id)).data
  if (store.isLogin) {
    favorited.value = (await user.checkFavorite({ targetType: 'HOTEL', targetId: route.params.id })).data
    form.contactName = store.user.nickname || store.user.username
    form.contactPhone = store.user.phone || ''
    loadCouponInfo()
  }
  calcPrice()
})

function getNights() {
  if (!form.checkIn || !form.checkOut) return 0
  const diff = (new Date(form.checkOut) - new Date(form.checkIn)) / 86400000
  return Math.max(diff, 0)
}

function onDateChange() {
  loadCouponInfo()
  calcPrice()
}

async function loadCouponInfo() {
  try {
    const nights = getNights()
    const orderAmount = (item.value?.price || 0) * (nights || 1)
    const r = await couponApi.usable({ orderType: 'HOTEL', orderAmount })
    usableCoupons.value = r.data
    const p = await couponApi.points()
    myPoints.value = p.data.points
    calcPrice()
  } catch (e) {}
}

function calcCouponSave(uc) {
  const nights = getNights() || 1
  const orderAmount = (item.value?.price || 0) * nights
  if (uc.couponType === 'FULL_REDUCTION') return Number(uc.discountValue).toFixed(2)
  if (uc.couponType === 'DISCOUNT') return (orderAmount * (1 - uc.discountValue)).toFixed(2)
  return '0.00'
}

function calcPrice() {
  if (!item.value) return
  const nights = getNights() || 1
  const basePrice = (item.value.price || 0) * nights
  let discount = 0
  if (form.userCouponId) {
    const uc = usableCoupons.value.find(c => c.id === form.userCouponId)
    if (uc) discount += Number(calcCouponSave(uc))
  }
  const afterCoupon = Math.max(basePrice - discount, 0)
  maxPointsForOrder.value = Math.min(myPoints.value, Math.floor(afterCoupon * 100))
  if (form.pointsToUse > maxPointsForOrder.value) form.pointsToUse = maxPointsForOrder.value
  const pointsDeduct = usePoints.value ? (form.pointsToUse / 100) : 0
  discount += pointsDeduct
  finalPrice.value = Math.max(basePrice - discount, 0).toFixed(2)
  totalDiscount.value = discount.toFixed(2)
}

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
    const data = { hotelId: item.value.id, checkIn: form.checkIn, checkOut: form.checkOut, contactName: form.contactName, contactPhone: form.contactPhone }
    if (form.userCouponId) data.userCouponId = form.userCouponId
    if (usePoints.value && form.pointsToUse > 0) data.pointsToUse = form.pointsToUse
    await user.bookHotel(data)
    ElMessage.success('预订成功！可在「个人中心-酒店预订」查看')
    loadCouponInfo()
  } finally { booking.value = false }
}
</script>
