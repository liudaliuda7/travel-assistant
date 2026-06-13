<template>
  <div class="page-container" v-if="item">
    <el-card>
      <img class="detail-cover" :src="item.cover" />
      <h2 style="margin:16px 0 8px">{{ item.name }}</h2>
      <div class="tag-row">
        <el-tag>{{ item.typeName || $t('common.type.scenic') }}</el-tag>
        <el-tag type="success">{{ item.level }}</el-tag>
        <el-tag type="info">⭐ {{ item.rating }}</el-tag>
      </div>
      <div style="color:#666"><b>{{ $t('common.address') }}：</b>{{ item.address }}</div>
      <div style="color:#666"><b>{{ $t('scenic.openTime') }}：</b>{{ item.openTime }}</div>
      <div style="color:#666;margin:8px 0"><b>{{ $t('common.description') }}：</b>{{ item.description }}</div>
      <div style="margin-top:12px"><span class="price" style="font-size:22px">¥{{ item.ticketPrice }}</span> {{ $t('scenic.perPerson') }}</div>

      <!-- Weather Card -->
      <div class="weather-card" v-if="weatherData">
        <div class="weather-card-header">
          <span class="weather-title">🌤 {{ $t('scenic.weather.realtime') }}</span>
          <span class="weather-city">{{ weatherData.current?.city }}</span>
        </div>
        <div class="weather-current" v-if="weatherData.current">
          <div class="weather-temp">{{ weatherData.current.temp }}°C</div>
          <div class="weather-info">
            <div class="weather-text">{{ weatherData.current.text }}</div>
            <div class="weather-detail">{{ $t('scenic.weather.feelsLike') }} {{ weatherData.current.feelsLike }}°C · {{ weatherData.current.windDir }} {{ weatherData.current.windScale }}{{ $t('common.level') }} · {{ $t('scenic.weather.humidity') }} {{ weatherData.current.humidity }}%</div>
          </div>
          <div class="weather-aqi" v-if="weatherData.air">
            <el-tag :type="aqiTagType(weatherData.air.level)" size="small">AQI {{ weatherData.air.aqi }} {{ weatherData.air.category }}</el-tag>
          </div>
        </div>
        <div class="weather-forecast" v-if="weatherData.forecast && weatherData.forecast.length">
          <div class="forecast-title">{{ $t('scenic.weather.forecast3days') }}</div>
          <div class="forecast-list">
            <div class="forecast-item" v-for="f in weatherData.forecast" :key="f.date">
              <div class="forecast-date">{{ formatForecastDate(f.date) }}</div>
              <div class="forecast-text">{{ f.textDay }}</div>
              <div class="forecast-temp">{{ f.tempMin }}° ~ {{ f.tempMax }}°</div>
              <div class="forecast-wind">{{ f.windDirDay }} {{ f.windScaleDay }}{{ $t('common.level') }}</div>
            </div>
          </div>
        </div>
      </div>

      <el-divider />
      <h3>{{ $t('scenic.bookTicket') }}</h3>
      <el-form :model="form" inline>
        <el-form-item :label="$t('common.date')">
          <el-date-picker v-model="form.visitDate" type="date" value-format="YYYY-MM-DD" :placeholder="$t('common.selectDate')" />
        </el-form-item>
        <el-form-item :label="$t('scenic.personCount')">
          <el-input-number v-model="form.num" :min="1" :max="10" />
        </el-form-item>
        <el-form-item :label="$t('common.contactName')">
          <el-input v-model="form.contactName" />
        </el-form-item>
        <el-form-item :label="$t('common.phone')">
          <el-input v-model="form.contactPhone" :placeholder="$t('common.phoneNumber')" />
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
        <el-button :icon="favorited ? 'StarFilled' : 'Star'" :type="favorited ? 'warning' : ''" @click="toggleFav">
          {{ favorited ? $t('common.favorited') : $t('common.favorite') }}
        </el-button>
      </div>
    </el-card>

    <!-- Comment Section -->
    <el-card style="margin-top:16px">
      <h3>{{ $t('scenic.comments.title') }} <span style="font-size:14px;color:#999">({{ commentTotal }}{{ $t('scenic.comments.stats') }} {{ avgRating }})</span></h3>
      <div class="comment-form" style="margin-bottom:20px;padding:16px;background:#f9f9f9;border-radius:8px">
        <div style="margin-bottom:8px">
          <span style="margin-right:8px">{{ $t('scenic.comments.myRating') }}</span>
          <el-rate v-model="commentForm.rating" :colors="['#99A9BF','#F7BA2A','#FF9900']" />
        </div>
        <el-input v-model="commentForm.content" type="textarea" :rows="3" :placeholder="$t('scenic.comments.placeholder')" maxlength="500" show-word-limit />
        <div style="margin-top:8px;text-align:right">
          <el-button type="primary" @click="submitComment" :loading="submitting">{{ $t('scenic.comments.submit') }}</el-button>
        </div>
      </div>
      <div v-if="comments.length === 0" style="text-align:center;padding:40px 20px">
        <el-icon :size="48" style="color:#c0c4cc;margin-bottom:12px"><ChatDotSquare /></el-icon>
        <div style="color:#999;margin-bottom:12px">{{ $t('scenic.comments.empty') }}</div>
        <el-button type="primary" size="small" @click="scrollToForm">{{ $t('scenic.comments.write') }}</el-button>
      </div>
      <div v-for="c in comments" :key="c.id" style="padding:12px 0;border-bottom:1px solid #f0f0f0">
        <div style="display:flex;align-items:center;margin-bottom:6px">
          <el-avatar :size="32" :src="c.avatar" style="margin-right:8px">{{ (c.nickname || c.username || '').charAt(0) }}</el-avatar>
          <span style="font-weight:500">{{ c.nickname || c.username }}</span>
          <el-rate v-model="c.rating" disabled :size="'small'" style="margin-left:12px" />
          <span style="margin-left:auto;font-size:12px;color:#999">{{ c.createTime?.replace('T', ' ').substring(0, 16) }}</span>
          <template v-if="store.isLogin && store.user.id === c.userId">
            <el-button link type="primary" size="small" style="margin-left:8px" @click="startEditComment(c)">{{ $t('common.edit') }}</el-button>
            <el-button link type="danger" size="small" @click="handleDeleteComment(c.id)">{{ $t('common.delete') }}</el-button>
          </template>
        </div>
        <div v-if="editingCommentId !== c.id" style="padding-left:40px;color:#333">{{ c.content }}</div>
        <div v-else style="padding-left:40px">
          <el-input v-model="editCommentForm.content" type="textarea" :rows="2" maxlength="500" show-word-limit />
          <div style="margin-top:6px;display:flex;align-items:center;gap:8px">
            <span>{{ $t('scenic.comments.myRating') }}</span>
            <el-rate v-model="editCommentForm.rating" :colors="['#99A9BF','#F7BA2A','#FF9900']" />
            <el-button type="primary" size="small" @click="submitEditComment(c.id)" :loading="editSubmitting">{{ $t('common.save') }}</el-button>
            <el-button size="small" @click="editingCommentId = null">{{ $t('common.cancel') }}</el-button>
          </div>
        </div>
      </div>
      <div style="text-align:center;margin-top:16px" v-if="commentTotal > commentQuery.size">
        <el-pagination layout="prev, pager, next" :total="commentTotal" :page-size="commentQuery.size" :current-page="commentQuery.page" @current-change="loadComments" />
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ChatDotSquare } from '@element-plus/icons-vue'
import { pub, user, coupon as couponApi, weather } from '../../api/modules'
import { useUserStore } from '../../store/user'

const { t } = useI18n()
const route = useRoute()
const router = useRouter()
const store = useUserStore()
const item = ref(null)
const favorited = ref(false)
const booking = ref(false)
const form = reactive({ visitDate: '', num: 1, contactName: '', contactPhone: '', userCouponId: null, pointsToUse: 0 })

const usableCoupons = ref([])
const myPoints = ref(0)
const usePoints = ref(false)
const finalPrice = ref(0)
const totalDiscount = ref(0)
const maxPointsForOrder = ref(0)

const comments = ref([])
const commentTotal = ref(0)
const commentQuery = reactive({ page: 1, size: 10 })
const commentForm = reactive({ rating: 5, content: '' })
const submitting = ref(false)
const editingCommentId = ref(null)
const editCommentForm = reactive({ rating: 5, content: '' })
const editSubmitting = ref(false)
const avgRating = ref(0)
const weatherData = ref(null)

onMounted(async () => {
  const id = route.params.id
  item.value = (await pub.scenicDetail(id)).data
  if (store.isLogin) {
    favorited.value = (await user.checkFavorite({ targetType: 'SCENIC', targetId: id })).data
    form.contactName = store.user.nickname || store.user.username
    form.contactPhone = store.user.phone || ''
    loadCouponInfo()
  }
  loadComments(1)
  refreshRating()
  calcPrice()
  loadWeather()
})

async function loadCouponInfo() {
  try {
    const orderAmount = (item.value?.ticketPrice || 0) * form.num
    const r = await couponApi.usable({ orderType: 'SCENIC', orderAmount })
    usableCoupons.value = r.data
    const p = await couponApi.points()
    myPoints.value = p.data.points
    calcPrice()
  } catch (e) {}
}

function calcCouponSave(uc) {
  const orderAmount = (item.value?.ticketPrice || 0) * form.num
  if (uc.couponType === 'FULL_REDUCTION') return Number(uc.discountValue).toFixed(2)
  if (uc.couponType === 'DISCOUNT') return (orderAmount * (1 - uc.discountValue)).toFixed(2)
  return '0.00'
}

function calcPrice() {
  if (!item.value) return
  const basePrice = (item.value.ticketPrice || 0) * form.num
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

async function loadComments(page) {
  commentQuery.page = page
  const res = await pub.scenicComments(route.params.id, commentQuery)
  comments.value = res.data.records
  commentTotal.value = res.data.total
}

async function ensureLogin() {
  if (!store.isLogin) {
    await ElMessageBox.confirm(t('common.loginRequired'), t('common.notice'), { type: 'info' })
    router.push('/login?redirect=' + route.fullPath)
    return false
  }
  return true
}

async function toggleFav() {
  if (!(await ensureLogin())) return
  const res = await user.toggleFavorite({ targetType: 'SCENIC', targetId: item.value.id })
  favorited.value = res.data.favorited
  ElMessage.success(favorited.value ? t('common.favAdded') : t('common.favRemoved'))
}

async function book() {
  if (!(await ensureLogin())) return
  if (!form.visitDate) return ElMessage.warning(t('scenic.selectDate'))
  booking.value = true
  try {
    const data = { scenicId: item.value.id, visitDate: form.visitDate, num: form.num, contactName: form.contactName, contactPhone: form.contactPhone }
    if (form.userCouponId) data.userCouponId = form.userCouponId
    if (usePoints.value && form.pointsToUse > 0) data.pointsToUse = form.pointsToUse
    await user.bookTicket(data)
    ElMessage.success(t('scenic.bookSuccess'))
    loadCouponInfo()
  } finally { booking.value = false }
}

async function submitComment() {
  if (!(await ensureLogin())) return
  if (!commentForm.content.trim()) return ElMessage.warning(t('scenic.comments.contentRequired'))
  if (!commentForm.rating) return ElMessage.warning(t('scenic.comments.ratingRequired'))
  submitting.value = true
  try {
    await user.postComment({ scenicId: item.value.id, rating: commentForm.rating, content: commentForm.content })
    ElMessage.success(t('scenic.comments.submitSuccess'))
    commentForm.content = ''
    commentForm.rating = 5
    loadComments(1)
    refreshRating()
  } finally { submitting.value = false }
}

function startEditComment(c) {
  editingCommentId.value = c.id
  editCommentForm.rating = c.rating
  editCommentForm.content = c.content
}

async function submitEditComment(id) {
  if (!editCommentForm.content.trim()) return ElMessage.warning(t('scenic.comments.contentRequired'))
  editSubmitting.value = true
  try {
    await user.updateComment(id, { rating: editCommentForm.rating, content: editCommentForm.content })
    ElMessage.success(t('common.saveSuccess'))
    editingCommentId.value = null
    loadComments(commentQuery.page)
    refreshRating()
  } finally { editSubmitting.value = false }
}

async function handleDeleteComment(id) {
  await ElMessageBox.confirm(t('scenic.comments.deleteConfirm'), t('common.notice'), { type: 'warning' })
  await user.deleteComment(id)
  ElMessage.success(t('common.deleteSuccess'))
  loadComments(commentQuery.page)
  refreshRating()
}

async function refreshRating() {
  const stats = (await pub.scenicCommentStats(route.params.id)).data
  avgRating.value = stats.avgRating || 0
  if (stats.avgRating) item.value.rating = stats.avgRating
}

function scrollToForm() {
  document.querySelector('.comment-form')?.scrollIntoView({ behavior: 'smooth' })
}

async function loadWeather() {
  if (!item.value?.city) return
  try {
    const res = await weather.full(item.value.city)
    weatherData.value = res.data
  } catch (e) {}
}

function aqiTagType(level) {
  if (level === '1') return 'success'
  if (level === '2') return ''
  if (level === '3') return 'warning'
  return 'danger'
}

function formatForecastDate(dateStr) {
  if (!dateStr) return ''
  const d = new Date(dateStr)
  const days = [t('common.weekdays.sun'), t('common.weekdays.mon'), t('common.weekdays.tue'), t('common.weekdays.wed'), t('common.weekdays.thu'), t('common.weekdays.fri'), t('common.weekdays.sat')]
  return (d.getMonth() + 1) + '/' + d.getDate() + ' ' + days[d.getDay()]
}
</script>

<style scoped>
.weather-card {
  margin-top: 16px;
  padding: 16px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  border-radius: 12px;
  color: #fff;
}
.weather-card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}
.weather-title { font-size: 16px; font-weight: 700; }
.weather-city { font-size: 13px; opacity: 0.8; }
.weather-current {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 16px;
}
.weather-temp { font-size: 36px; font-weight: 700; }
.weather-info { flex: 1; }
.weather-text { font-size: 15px; font-weight: 600; margin-bottom: 4px; }
.weather-detail { font-size: 12px; opacity: 0.85; }
.weather-aqi { margin-left: auto; }
.forecast-title { font-size: 13px; font-weight: 600; margin-bottom: 8px; opacity: 0.9; }
.forecast-list { display: flex; gap: 8px; }
.forecast-item {
  flex: 1;
  background: rgba(255,255,255,0.15);
  border-radius: 8px;
  padding: 10px;
  text-align: center;
  font-size: 12px;
}
.forecast-date { font-weight: 600; margin-bottom: 4px; }
.forecast-text { margin-bottom: 4px; }
.forecast-temp { font-weight: 600; margin-bottom: 2px; }
.forecast-wind { opacity: 0.8; font-size: 11px; }
</style>
