<template>
  <div class="page-container" v-if="item">
    <el-card>
      <img class="detail-cover" :src="item.cover" />
      <h2 style="margin:16px 0 8px">{{ item.name }}</h2>
      <div class="tag-row">
        <el-tag>{{ item.star }}{{ $t('hotel.starHotel') }}</el-tag>
        <el-tag type="info">⭐ {{ item.rating }}</el-tag>
      </div>
      <div style="color:#666"><b>{{ $t('common.address') }}：</b>{{ item.address }}</div>
      <div style="color:#666;margin:8px 0"><b>{{ $t('common.description') }}：</b>{{ item.description }}</div>
      <div><span class="price" style="font-size:22px">¥{{ item.price }}</span> {{ $t('common.perNight') }}</div>

      <el-divider />
      <h3>{{ $t('hotel.bookRoom') }}</h3>
      <el-form :model="form" inline>
        <el-form-item :label="$t('hotel.checkInDate')">
          <el-date-picker v-model="form.checkIn" type="date" value-format="YYYY-MM-DD" @change="onDateChange" />
        </el-form-item>
        <el-form-item :label="$t('hotel.checkOutDate')">
          <el-date-picker v-model="form.checkOut" type="date" value-format="YYYY-MM-DD" @change="onDateChange" />
        </el-form-item>
        <el-form-item :label="$t('common.contactName')">
          <el-input v-model="form.contactName" />
        </el-form-item>
        <el-form-item :label="$t('common.phone')">
          <el-input v-model="form.contactPhone" />
        </el-form-item>
      </el-form>
      <div style="margin:12px 0;padding:12px;background:#f9f9f9;border-radius:8px" v-if="store.isLogin">
        <div style="margin-bottom:8px">
          <span style="font-weight:600">{{ $t('coupon.label') }}</span>
          <el-select v-model="form.userCouponId" :placeholder="$t('coupon.select')" clearable style="width:280px" @change="calcPrice">
            <el-option v-for="uc in usableCoupons" :key="uc.id" :value="uc.id" :label="uc.couponName + ' (' + $t('coupon.saveMoney', { amount: calcCouponSave(uc) }) + ')'">
              <span>{{ uc.couponName }}</span>
              <span style="float:right;color:#f56c6c">-¥{{ calcCouponSave(uc) }}</span>
            </el-option>
          </el-select>
        </div>
        <div style="margin-bottom:8px">
          <span style="font-weight:600">{{ $t('coupon.pointsDeduct') }}</span>
          <el-checkbox v-model="usePoints" @change="calcPrice">{{ $t('coupon.usePoints') }}</el-checkbox>
          <span v-if="usePoints" style="margin-left:8px;color:#999">
            {{ $t('coupon.pointsAvailable', { points: myPoints, amount: (myPoints / 100).toFixed(2) }) }}
          </span>
          <el-input-number v-if="usePoints" v-model="form.pointsToUse" :min="0" :max="maxPointsForOrder" :step="100" size="small" style="margin-left:8px" @change="calcPrice" />
        </div>
        <div style="font-size:16px;font-weight:600;color:#f56c6c">
          {{ $t('coupon.finalPrice') }}¥{{ finalPrice }}
          <span v-if="totalDiscount > 0" style="font-size:12px;color:#67c23a;margin-left:8px">{{ $t('coupon.discountSaved') }} ¥{{ totalDiscount }}</span>
        </div>
      </div>
      <div style="margin-top:12px">
        <el-button type="primary" @click="book" :loading="booking">{{ $t('common.bookNow') }}</el-button>
        <el-button :type="favorited ? 'warning' : ''" @click="toggleFav">{{ favorited ? $t('common.favorited') : $t('common.favorite') }}</el-button>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import { pub, user, coupon as couponApi } from '../../api/modules'
import { useUserStore } from '../../store/user'

const { t } = useI18n()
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
    await ElMessageBox.confirm(t('common.loginRequired'), t('common.notice'), { type: 'info' })
    router.push('/login?redirect=' + route.fullPath); return false
  }
  return true
}
async function toggleFav() {
  if (!(await ensureLogin())) return
  const r = await user.toggleFavorite({ targetType: 'HOTEL', targetId: item.value.id })
  favorited.value = r.data.favorited
  ElMessage.success(favorited.value ? t('common.favAdded') : t('common.favRemoved'))
}
async function book() {
  if (!(await ensureLogin())) return
  if (!form.checkIn || !form.checkOut) return ElMessage.warning(t('hotel.selectDates'))
  booking.value = true
  try {
    const data = { hotelId: item.value.id, checkIn: form.checkIn, checkOut: form.checkOut, contactName: form.contactName, contactPhone: form.contactPhone }
    if (form.userCouponId) data.userCouponId = form.userCouponId
    if (usePoints.value && form.pointsToUse > 0) data.pointsToUse = form.pointsToUse
    await user.bookHotel(data)
    ElMessage.success(t('hotel.bookSuccess'))
    loadCouponInfo()
  } finally { booking.value = false }
}
</script>
