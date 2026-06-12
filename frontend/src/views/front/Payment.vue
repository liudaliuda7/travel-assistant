<template>
  <div class="payment-page">
    <el-card v-if="loading" class="pay-card"><el-skeleton :rows="6" animated /></el-card>
    <el-card v-else-if="info" class="pay-card">
      <div v-if="info.status === 'SUCCESS'" class="pay-result success">
        <el-icon :size="64" color="#67c23a"><CircleCheckFilled /></el-icon>
        <h2>{{ $t('payment.success') }}</h2>
        <p>{{ $t('common.orderNo') }}: {{ info.orderNo }}</p>
        <el-button type="primary" @click="goOrders">{{ $t('payment.viewOrders') }}</el-button>
      </div>
      <div v-else-if="info.status === 'FAILED' || expired" class="pay-result failed">
        <el-icon :size="64" color="#f56c6c"><CircleCloseFilled /></el-icon>
        <h2>{{ $t('payment.expired') }}</h2>
        <el-button @click="$router.push('/front/home')">{{ $t('payment.backHome') }}</el-button>
      </div>
      <div v-else class="pay-content">
        <h2 style="text-align:center;margin-bottom:24px">{{ $t('payment.title') }}</h2>
        <div class="pay-info">
          <div class="info-row"><span>{{ $t('payment.orderNo') }}</span><span>{{ info.orderNo }}</span></div>
          <div class="info-row"><span>{{ $t('payment.merchant') }}</span><span>{{ info.merchant || '智慧旅游平台' }}</span></div>
          <div class="info-row"><span>{{ $t('payment.subject') }}</span><span>{{ info.subject }}</span></div>
          <div class="info-row amount"><span>{{ $t('payment.amount') }}</span><span class="price">¥{{ info.amount }}</span></div>
        </div>
        <div class="pay-method">
          <div class="method-tab" :class="{ active: method === 'ALIPAY' }" @click="method='ALIPAY'">
            <div class="method-icon alipay">支付宝</div>
          </div>
          <div class="method-tab" :class="{ active: method === 'WECHAT' }" @click="method='WECHAT'">
            <div class="method-icon wechat">微信支付</div>
          </div>
        </div>
        <div class="qr-area">
          <div v-if="qrCodeUrl" class="qr-display">
            <img :src="qrImageUrl" alt="QR Code" class="qr-img" />
            <p class="qr-hint">{{ $t('payment.scanToPay') }}</p>
            <p class="gateway-info">{{ gatewayLabel }}</p>
          </div>
          <div v-else class="qr-placeholder">
            <el-icon :size="80" color="#ddd"><CreditCard /></el-icon>
            <p>{{ $t('payment.scanToPay') }}</p>
          </div>
        </div>
        <div class="countdown" v-if="remaining > 0">
          {{ $t('payment.countdown', { time: formatTime(remaining) }) }}
        </div>
        <div style="text-align:center;margin-top:20px">
          <el-button type="primary" size="large" :loading="paying" @click="confirmPay">
            {{ $t('payment.confirmPay') }}
          </el-button>
          <el-button size="large" @click="cancelPay">{{ $t('payment.cancelPay') }}</el-button>
        </div>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import { CircleCheckFilled, CircleCloseFilled, CreditCard } from '@element-plus/icons-vue'
import { payment } from '../../api/modules'

const { t } = useI18n()
const route = useRoute()
const router = useRouter()

const loading = ref(true)
const info = ref(null)
const method = ref('ALIPAY')
const paying = ref(false)
const remaining = ref(0)
const qrCodeUrl = ref('')
const gateway = ref('')
let timer = null
let pollTimer = null

const expired = computed(() => remaining.value <= 0 && info.value?.status === 'PENDING')

const qrImageUrl = computed(() => {
  if (!qrCodeUrl.value) return ''
  return `https://api.qrserver.com/v1/create-qr-code/?size=200x200&data=${encodeURIComponent(qrCodeUrl.value)}`
})

const gatewayLabel = computed(() => {
  if (!gateway.value) return ''
  if (gateway.value.includes('FALLBACK')) return t('payment.sandboxFallback') || '沙箱回退模式'
  if (gateway.value.includes('ALIPAY')) return t('payment.alipaySandbox') || '支付宝沙箱'
  if (gateway.value.includes('WECHAT')) return t('payment.wechatSandbox') || '微信支付沙箱'
  return gateway.value
})

onMounted(async () => {
  const paymentNo = route.params.paymentNo
  try {
    const res = await payment.status(paymentNo)
    info.value = res.data
    method.value = info.value.payMethod || 'ALIPAY'
    if (info.value.qrCode) qrCodeUrl.value = info.value.qrCode
    if (info.value.codeUrl) qrCodeUrl.value = info.value.codeUrl
    if (info.value.gateway) gateway.value = info.value.gateway
    if (info.value.status === 'PENDING') {
      startCountdown()
      startPoll()
    }
  } catch (e) {
    ElMessage.error(t('payment.loadFailed'))
  } finally {
    loading.value = false
  }
})

onUnmounted(() => {
  if (timer) clearInterval(timer)
  if (pollTimer) clearInterval(pollTimer)
})

function startCountdown() {
  const expire = new Date(info.value.expireTime).getTime()
  timer = setInterval(() => {
    const diff = Math.floor((expire - Date.now()) / 1000)
    remaining.value = Math.max(0, diff)
    if (remaining.value <= 0) clearInterval(timer)
  }, 1000)
  remaining.value = Math.max(0, Math.floor((expire - Date.now()) / 1000))
}

function startPoll() {
  pollTimer = setInterval(async () => {
    try {
      const res = await payment.status(route.params.paymentNo)
      if (res.data.status === 'SUCCESS') {
        info.value.status = 'SUCCESS'
        clearInterval(pollTimer)
        clearInterval(timer)
      } else if (res.data.status === 'FAILED') {
        info.value.status = 'FAILED'
        clearInterval(pollTimer)
        clearInterval(timer)
      }
    } catch (e) {}
  }, 2000)
}

function formatTime(sec) {
  const m = Math.floor(sec / 60)
  const s = sec % 60
  return `${m.toString().padStart(2, '0')}:${s.toString().padStart(2, '0')}`
}

async function confirmPay() {
  paying.value = true
  try {
    const res = await payment.confirmPay({ paymentNo: route.params.paymentNo, success: true })
    if (res.data.status === 'SUCCESS') {
      info.value.status = 'SUCCESS'
      clearInterval(pollTimer)
      clearInterval(timer)
      ElMessage.success(t('payment.success'))
    }
  } catch (e) {
    ElMessage.error(e.response?.data?.message || t('payment.failed'))
  } finally {
    paying.value = false
  }
}

function cancelPay() {
  router.back()
}

function goOrders() {
  if (info.value.orderType === 'TICKET') {
    router.push('/front/me/tickets')
  } else {
    router.push('/front/me/hotels')
  }
}
</script>

<style scoped>
.payment-page { max-width: 520px; margin: 40px auto; padding: 0 16px; }
.pay-card { border-radius: 12px; }
.pay-result { text-align: center; padding: 40px 0; }
.pay-result h2 { margin: 16px 0 8px; }
.pay-result .el-button { margin-top: 20px; }
.pay-info { background: #f9f9f9; border-radius: 8px; padding: 16px; margin-bottom: 20px; }
.info-row { display: flex; justify-content: space-between; padding: 8px 0; border-bottom: 1px solid #eee; }
.info-row:last-child { border-bottom: none; }
.info-row.amount { font-size: 16px; font-weight: bold; }
.price { color: #f56c6c; font-size: 24px; }
.pay-method { display: flex; gap: 12px; margin-bottom: 20px; }
.method-tab { flex: 1; border: 2px solid #eee; border-radius: 8px; padding: 12px; text-align: center; cursor: pointer; transition: all .2s; }
.method-tab.active { border-color: #409eff; background: #ecf5ff; }
.method-icon { font-size: 14px; font-weight: bold; }
.method-icon.alipay { color: #1677ff; }
.method-icon.wechat { color: #07c160; }
.qr-area { text-align: center; padding: 20px; background: #fafafa; border-radius: 8px; margin-bottom: 16px; }
.qr-placeholder p { color: #999; margin-top: 8px; }
.qr-display { display: flex; flex-direction: column; align-items: center; }
.qr-img { width: 200px; height: 200px; border: 1px solid #eee; border-radius: 4px; }
.qr-hint { color: #666; margin-top: 8px; font-size: 14px; }
.gateway-info { color: #999; font-size: 12px; margin-top: 4px; }
.countdown { text-align: center; color: #e6a23c; font-size: 14px; }
</style>
