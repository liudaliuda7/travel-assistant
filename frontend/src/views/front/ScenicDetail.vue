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

      <!-- Weather Card -->
      <div class="weather-card" v-if="weatherData">
        <div class="weather-card-header">
          <span class="weather-title">🌤 实时天气</span>
          <span class="weather-city">{{ weatherData.current?.city }}</span>
        </div>
        <div class="weather-current" v-if="weatherData.current">
          <div class="weather-temp">{{ weatherData.current.temp }}°C</div>
          <div class="weather-info">
            <div class="weather-text">{{ weatherData.current.text }}</div>
            <div class="weather-detail">体感 {{ weatherData.current.feelsLike }}°C · {{ weatherData.current.windDir }} {{ weatherData.current.windScale }}级 · 湿度 {{ weatherData.current.humidity }}%</div>
          </div>
          <div class="weather-aqi" v-if="weatherData.air">
            <el-tag :type="aqiTagType(weatherData.air.level)" size="small">AQI {{ weatherData.air.aqi }} {{ weatherData.air.category }}</el-tag>
          </div>
        </div>
        <div class="weather-forecast" v-if="weatherData.forecast && weatherData.forecast.length">
          <div class="forecast-title">未来3天预报</div>
          <div class="forecast-list">
            <div class="forecast-item" v-for="f in weatherData.forecast" :key="f.date">
              <div class="forecast-date">{{ formatForecastDate(f.date) }}</div>
              <div class="forecast-text">{{ f.textDay }}</div>
              <div class="forecast-temp">{{ f.tempMin }}° ~ {{ f.tempMax }}°</div>
              <div class="forecast-wind">{{ f.windDirDay }} {{ f.windScaleDay }}级</div>
            </div>
          </div>
        </div>
      </div>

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
        <el-button :icon="favorited ? 'StarFilled' : 'Star'" :type="favorited ? 'warning' : ''" @click="toggleFav">
          {{ favorited ? '已收藏' : '收藏' }}
        </el-button>
      </div>
    </el-card>

    <!-- Comment Section -->
    <el-card style="margin-top:16px">
      <h3>景点评论 <span style="font-size:14px;color:#999">({{ commentTotal }}条 · 均分 {{ avgRating }})</span></h3>
      <div class="comment-form" style="margin-bottom:20px;padding:16px;background:#f9f9f9;border-radius:8px">
        <div style="margin-bottom:8px">
          <span style="margin-right:8px">我的评分：</span>
          <el-rate v-model="commentForm.rating" :colors="['#99A9BF','#F7BA2A','#FF9900']" />
        </div>
        <el-input v-model="commentForm.content" type="textarea" :rows="3" placeholder="分享您对这个景点的感受..." maxlength="500" show-word-limit />
        <div style="margin-top:8px;text-align:right">
          <el-button type="primary" @click="submitComment" :loading="submitting">提交评论</el-button>
        </div>
      </div>
      <div v-if="comments.length === 0" style="text-align:center;padding:40px 20px">
        <el-icon :size="48" style="color:#c0c4cc;margin-bottom:12px"><ChatDotSquare /></el-icon>
        <div style="color:#999;margin-bottom:12px">暂无评论，快来发表第一条评论吧！</div>
        <el-button type="primary" size="small" @click="scrollToForm">写评论</el-button>
      </div>
      <div v-for="c in comments" :key="c.id" style="padding:12px 0;border-bottom:1px solid #f0f0f0">
        <div style="display:flex;align-items:center;margin-bottom:6px">
          <el-avatar :size="32" :src="c.avatar" style="margin-right:8px">{{ (c.nickname || c.username || '').charAt(0) }}</el-avatar>
          <span style="font-weight:500">{{ c.nickname || c.username }}</span>
          <el-rate v-model="c.rating" disabled :size="'small'" style="margin-left:12px" />
          <span style="margin-left:auto;font-size:12px;color:#999">{{ c.createTime?.replace('T', ' ').substring(0, 16) }}</span>
        </div>
        <div style="padding-left:40px;color:#333">{{ c.content }}</div>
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
import { ElMessage, ElMessageBox } from 'element-plus'
import { ChatDotSquare } from '@element-plus/icons-vue'
import { pub, user, coupon as couponApi, weather } from '../../api/modules'
import { useUserStore } from '../../store/user'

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
    const data = { scenicId: item.value.id, visitDate: form.visitDate, num: form.num, contactName: form.contactName, contactPhone: form.contactPhone }
    if (form.userCouponId) data.userCouponId = form.userCouponId
    if (usePoints.value && form.pointsToUse > 0) data.pointsToUse = form.pointsToUse
    await user.bookTicket(data)
    ElMessage.success('预订成功！可在「个人中心-门票预订」查看')
    loadCouponInfo()
  } finally { booking.value = false }
}

async function submitComment() {
  if (!(await ensureLogin())) return
  if (!commentForm.content.trim()) return ElMessage.warning('请输入评论内容')
  if (!commentForm.rating) return ElMessage.warning('请选择评分')
  submitting.value = true
  try {
    await user.postComment({ scenicId: item.value.id, rating: commentForm.rating, content: commentForm.content })
    ElMessage.success('评论提交成功')
    commentForm.content = ''
    commentForm.rating = 5
    loadComments(1)
    refreshRating()
  } finally { submitting.value = false }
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
  const days = ['周日', '周一', '周二', '周三', '周四', '周五', '周六']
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
