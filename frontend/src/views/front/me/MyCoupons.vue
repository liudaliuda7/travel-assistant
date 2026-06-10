<template>
  <el-card>
    <h3>{{ $t('me.coupons.title') }}</h3>
    <el-tabs v-model="activeTab" @tab-click="load">
      <el-tab-pane :label="$t('me.coupons.unused')" name="UNUSED" />
      <el-tab-pane :label="$t('me.coupons.used')" name="USED" />
      <el-tab-pane :label="$t('me.coupons.expired')" name="EXPIRED" />
    </el-tabs>
    <div class="coupon-list">
      <div v-for="uc in list" :key="uc.id" class="my-coupon-item" :class="{ used: uc.status !== 'UNUSED' }">
        <div class="my-coupon-left">
          <div class="my-coupon-value" v-if="uc.couponType === 'FULL_REDUCTION'">
            <span class="sym">¥</span>{{ uc.discountValue }}
          </div>
          <div class="my-coupon-value" v-else>
            {{ (uc.discountValue * 10).toFixed(0) }}<span class="sym">{{ $t('coupon.discount') }}</span>
          </div>
          <div class="my-coupon-min" v-if="uc.couponType === 'FULL_REDUCTION'">{{ $t('coupon.minAmount', { amount: uc.minAmount }) }}</div>
        </div>
        <div class="my-coupon-right">
          <div class="my-coupon-name">{{ uc.couponName }}</div>
          <div class="my-coupon-cat">
            <el-tag size="small" v-if="uc.couponCategory">{{ categoryText(uc.couponCategory) }}{{ $t('coupon.exclusive') }}</el-tag>
            <el-tag size="small" type="info" v-else>{{ $t('coupon.universal') }}</el-tag>
          </div>
          <div class="my-coupon-time">{{ $t('coupon.validUntil') }} {{ formatDate(uc.endTime) }}</div>
          <div v-if="uc.status === 'USED'" class="my-coupon-used-info">{{ $t('coupon.usedOnOrder') }} {{ uc.usedOrderNo }}</div>
        </div>
        <div class="my-coupon-stamp" v-if="uc.status === 'USED'">{{ $t('me.coupons.usedStamp') }}</div>
        <div class="my-coupon-stamp expired" v-if="uc.status === 'EXPIRED'">{{ $t('me.coupons.expiredStamp') }}</div>
      </div>
      <el-empty v-if="list.length === 0" :description="$t('me.coupons.empty')" />
    </div>

    <el-divider />
    <h3>{{ $t('me.coupons.pointsTitle') }}</h3>
    <div style="margin-bottom:12px">
      <span style="color:#666">{{ $t('me.coupons.currentPoints') }}</span>
      <span style="font-size:20px;font-weight:700;color:#e6a23c">{{ totalPoints }}</span>
      <span style="color:#999;margin-left:8px">{{ $t('me.coupons.pointsRate') }}</span>
    </div>
    <el-table :data="pointsList" stripe size="small">
      <el-table-column prop="createTime" :label="$t('common.time')" width="180">
        <template #default="{row}">{{ row.createTime?.substring(0, 19).replace('T', ' ') }}</template>
      </el-table-column>
      <el-table-column prop="type" :label="$t('common.type')" width="80">
        <template #default="{row}">
          <el-tag :type="row.type === 'EARN' ? 'success' : 'danger'" size="small">{{ row.type === 'EARN' ? $t('me.coupons.pointsEarn') : $t('me.coupons.pointsDeduct') }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="points" :label="$t('me.coupons.points')" width="100">
        <template #default="{row}">
          <span :style="{color: row.type === 'EARN' ? '#67c23a' : '#f56c6c'}">{{ row.type === 'EARN' ? '+' : '-' }}{{ row.points }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="description" :label="$t('me.coupons.pointsDescription')" />
      <el-table-column prop="orderNo" :label="$t('me.coupons.relatedOrder')" width="160" />
    </el-table>
    <el-pagination layout="prev, pager, next" :total="pointsTotal" :page-size="10" :current-page="pointsPage" @current-change="loadPoints" style="margin-top:12px" />
  </el-card>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { coupon } from '../../../api/modules'

const { t } = useI18n()
const activeTab = ref('UNUSED')
const list = ref([])
const totalPoints = ref(0)
const pointsList = ref([])
const pointsTotal = ref(0)
const pointsPage = ref(1)

async function load() {
  const r = await coupon.mine({ status: activeTab.value })
  list.value = r.data
}

async function loadPoints(p = 1) {
  pointsPage.value = p
  const r = await coupon.pointsRecords({ page: p, size: 10 })
  pointsList.value = r.data.records
  pointsTotal.value = r.data.total
}

async function loadTotalPoints() {
  const r = await coupon.points()
  totalPoints.value = r.data.points
}

function categoryText(cat) {
  return ({ SCENIC: t('common.type.scenic'), HOTEL: t('common.type.hotel'), FOOD: t('common.type.food') })[cat] || t('coupon.general')
}

function formatDate(d) {
  if (!d) return ''
  return d.substring(0, 10)
}

onMounted(() => {
  load()
  loadPoints()
  loadTotalPoints()
})
</script>

<style scoped>
.coupon-list {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}
.my-coupon-item {
  display: flex;
  position: relative;
  border: 1px solid #ebeef5;
  border-radius: 8px;
  overflow: hidden;
  width: calc(50% - 6px);
  min-height: 100px;
}
.my-coupon-item.used {
  opacity: 0.6;
}
.my-coupon-left {
  width: 100px;
  background: linear-gradient(135deg, #fef0f0, #fde2e2);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 12px;
}
.my-coupon-value {
  font-size: 24px;
  font-weight: 700;
  color: #f56c6c;
}
.my-coupon-value .sym { font-size: 12px; }
.my-coupon-min { font-size: 11px; color: #999; }
.my-coupon-right {
  flex: 1;
  padding: 12px;
}
.my-coupon-name { font-weight: 600; margin-bottom: 4px; }
.my-coupon-cat { margin-bottom: 4px; }
.my-coupon-time { font-size: 12px; color: #999; }
.my-coupon-used-info { font-size: 11px; color: #909399; margin-top: 4px; }
.my-coupon-stamp {
  position: absolute;
  top: 10px;
  right: 10px;
  color: #909399;
  font-size: 12px;
  font-weight: 700;
  border: 1px solid #909399;
  border-radius: 4px;
  padding: 2px 6px;
  transform: rotate(15deg);
}
.my-coupon-stamp.expired { color: #c0c4cc; border-color: #c0c4cc; }
</style>
