<template>
  <div class="page-container">
    <div class="section-title">{{ $t('coupon.center.title') }}</div>
    <el-row :gutter="16" v-if="pointsInfo" style="margin-bottom:20px">
      <el-col :span="24">
        <el-card shadow="hover">
          <div style="display:flex;align-items:center;justify-content:space-between">
            <div>
              <span style="font-size:14px;color:#666">{{ $t('coupon.center.myPoints') }}</span>
              <span style="font-size:24px;font-weight:700;color:#e6a23c">{{ pointsInfo.points }}</span>
              <span style="font-size:12px;color:#999;margin-left:8px">{{ $t('coupon.center.cashValue', { amount: pointsInfo.cashValue }) }}</span>
            </div>
            <el-button size="small" @click="$router.push('/front/me/coupons')">{{ $t('coupon.center.myCouponsBtn') }}</el-button>
          </div>
        </el-card>
      </el-col>
    </el-row>
    <el-row :gutter="16">
      <el-col :span="8" v-for="c in coupons" :key="c.id" style="margin-bottom:16px">
        <el-card shadow="hover" :body-style="{padding:'0'}">
          <div class="coupon-card" :class="couponStyle(c)">
            <div class="coupon-left">
              <div class="coupon-value" v-if="c.type === 'FULL_REDUCTION'">
                <span class="symbol">¥</span>{{ c.discountValue }}
              </div>
              <div class="coupon-value" v-else>
                {{ (c.discountValue * 10).toFixed(0) }}<span class="symbol">{{ $t('coupon.discount') }}</span>
              </div>
              <div class="coupon-condition" v-if="c.type === 'FULL_REDUCTION'">{{ $t('coupon.minAmountAvailable', { amount: c.minAmount }) }}</div>
              <div class="coupon-condition" v-else>{{ $t('coupon.noThreshold') }}</div>
            </div>
            <div class="coupon-right">
              <div class="coupon-name">{{ c.name }}</div>
              <div class="coupon-category">
                <el-tag size="small" v-if="c.category">{{ categoryText(c.category) }}{{ $t('coupon.exclusive') }}</el-tag>
                <el-tag size="small" type="info" v-else>{{ $t('coupon.universal') }}</el-tag>
              </div>
              <div class="coupon-time">{{ formatDate(c.startTime) }} ~ {{ formatDate(c.endTime) }}</div>
              <div class="coupon-stock">{{ $t('coupon.center.remaining', { count: c.totalCount - c.claimedCount }) }}</div>
              <el-button type="primary" size="small" @click="claim(c)" :disabled="c.claimedCount >= c.perUserLimit" style="margin-top:8px">
                {{ c.claimedCount >= c.perUserLimit ? $t('coupon.center.claimed') : $t('coupon.center.claimBtn') }}
              </el-button>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>
    <el-empty v-if="coupons.length === 0" :description="$t('coupon.center.empty')" />
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import { coupon } from '../../api/modules'

const { t } = useI18n()
const coupons = ref([])
const pointsInfo = ref(null)

async function load() {
  const r = await coupon.available()
  coupons.value = r.data
  try {
    const p = await coupon.points()
    pointsInfo.value = p.data
  } catch (e) {}
}

function couponStyle(c) {
  if (c.category === 'SCENIC') return 'scenic'
  if (c.category === 'HOTEL') return 'hotel'
  if (c.category === 'FOOD') return 'food'
  return 'general'
}

function categoryText(cat) {
  return ({ SCENIC: t('common.type.scenic'), HOTEL: t('common.type.hotel'), FOOD: t('common.type.food') })[cat] || t('coupon.general')
}

function formatDate(d) {
  if (!d) return ''
  return d.substring(0, 10)
}

async function claim(c) {
  try {
    await coupon.claim(c.id)
    ElMessage.success(t('coupon.center.claimSuccess'))
    load()
  } catch (e) {
    ElMessage.error(e.response?.data?.message || t('coupon.center.claimFailed'))
  }
}

onMounted(load)
</script>

<style scoped>
.coupon-card {
  display: flex;
  min-height: 140px;
}
.coupon-left {
  width: 120px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  border-right: 2px dashed #eee;
  padding: 16px;
}
.coupon-value {
  font-size: 32px;
  font-weight: 700;
  color: #f56c6c;
}
.coupon-value .symbol {
  font-size: 16px;
}
.coupon-condition {
  font-size: 12px;
  color: #999;
  margin-top: 4px;
}
.coupon-right {
  flex: 1;
  padding: 16px;
  display: flex;
  flex-direction: column;
}
.coupon-name {
  font-size: 15px;
  font-weight: 600;
  margin-bottom: 6px;
}
.coupon-category {
  margin-bottom: 4px;
}
.coupon-time {
  font-size: 12px;
  color: #999;
  margin-top: 4px;
}
.coupon-stock {
  font-size: 12px;
  color: #e6a23c;
  margin-top: 2px;
}
.coupon-card.scenic .coupon-left { background: linear-gradient(135deg, #ecf5ff, #d9ecff); }
.coupon-card.hotel .coupon-left { background: linear-gradient(135deg, #fdf6ec, #faecd8); }
.coupon-card.food .coupon-left { background: linear-gradient(135deg, #f0f9eb, #e1f3d8); }
.coupon-card.general .coupon-left { background: linear-gradient(135deg, #fef0f0, #fde2e2); }
</style>
