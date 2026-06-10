<template>
  <div>
    <el-tabs v-model="activeTab">
      <el-tab-pane :label="$t('admin.coupon.title')" name="coupons">
        <el-row :gutter="16" style="margin-bottom:16px">
          <el-col :span="6"><el-statistic :title="$t('admin.coupon.total')" :value="stats.totalCoupons" /></el-col>
          <el-col :span="6"><el-statistic :title="$t('admin.coupon.claimed')" :value="stats.totalClaimed" /></el-col>
          <el-col :span="6"><el-statistic :title="$t('admin.coupon.used')" :value="stats.totalUsed" /></el-col>
          <el-col :span="6"><el-statistic :title="$t('admin.coupon.active')" :value="stats.activeCoupons" /></el-col>
        </el-row>
        <div style="margin-bottom:12px;display:flex;gap:12px">
          <el-input v-model="keyword" :placeholder="$t('admin.coupon.searchPlaceholder')" style="width:200px" clearable @clear="loadCoupons" @keyup.enter="loadCoupons" />
          <el-select v-model="typeFilter" :placeholder="$t('admin.coupon.typeFilter')" clearable style="width:140px" @change="loadCoupons">
            <el-option :label="$t('admin.coupon.typeReduction')" value="FULL_REDUCTION" />
            <el-option :label="$t('admin.coupon.typeDiscount')" value="DISCOUNT" />
          </el-select>
          <el-button type="primary" @click="openForm(null)">{{ $t('admin.coupon.addBtn') }}</el-button>
        </div>
        <el-table :data="couponList" stripe>
          <el-table-column prop="name" :label="$t('common.name')" min-width="150" />
          <el-table-column prop="type" :label="$t('common.type')" width="90">
            <template #default="{row}">{{ row.type === 'FULL_REDUCTION' ? $t('admin.coupon.reduction') : $t('admin.coupon.discount') }}</template>
          </el-table-column>
          <el-table-column prop="category" :label="$t('admin.coupon.categoryLabel')" width="80">
            <template #default="{row}">{{ categoryText(row.category) }}</template>
          </el-table-column>
          <el-table-column :label="$t('admin.coupon.discountValueLabel')" width="100">
            <template #default="{row}">
              <span v-if="row.type === 'FULL_REDUCTION'">{{ $t('admin.coupon.reductionVal', { amount: row.discountValue }) }}</span>
              <span v-else>{{ $t('admin.coupon.discountVal', { value: (row.discountValue * 10).toFixed(0) }) }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="minAmount" :label="$t('admin.coupon.thresholdLabel')" width="80">
            <template #default="{row}">{{ row.minAmount > 0 ? $t('admin.coupon.threshold', { amount: row.minAmount }) : $t('common.none') }}</template>
          </el-table-column>
          <el-table-column :label="$t('admin.coupon.claimedOverTotal')" width="100">
            <template #default="{row}">{{ row.claimedCount }}/{{ row.totalCount }}</template>
          </el-table-column>
          <el-table-column prop="usedCount" :label="$t('admin.coupon.usedCount')" width="70" />
          <el-table-column prop="perUserLimit" :label="$t('admin.coupon.perUserLimitLabel')" width="60" />
          <el-table-column :label="$t('admin.coupon.validPeriod')" width="200">
            <template #default="{row}">{{ fmtDate(row.startTime) }} ~ {{ fmtDate(row.endTime) }}</template>
          </el-table-column>
          <el-table-column prop="status" :label="$t('common.status')" width="70">
            <template #default="{row}">
              <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">{{ row.status === 1 ? $t('common.status.enabled') : $t('common.status.disabled') }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column :label="$t('common.actions')" width="200">
            <template #default="{row}">
              <el-button size="small" @click="openForm(row)">{{ $t('common.edit') }}</el-button>
              <el-button size="small" :type="row.status === 1 ? 'warning' : 'success'" @click="toggleStatus(row)">{{ row.status === 1 ? $t('common.status.disabled') : $t('common.status.enabled') }}</el-button>
              <el-button size="small" type="danger" @click="remove(row)">{{ $t('common.delete') }}</el-button>
            </template>
          </el-table-column>
        </el-table>
        <el-pagination layout="prev, pager, next" :total="couponTotal" :page-size="10" :current-page="couponPage" @current-change="loadCoupons" style="margin-top:12px" />
      </el-tab-pane>

      <el-tab-pane :label="$t('admin.coupon.pointsTab')" name="points">
        <el-row :gutter="16" style="margin-bottom:16px">
          <el-col :span="8"><el-statistic :title="$t('admin.coupon.totalEarned')" :value="pointsStats.totalEarned" /></el-col>
          <el-col :span="8"><el-statistic :title="$t('admin.coupon.totalDeducted')" :value="pointsStats.totalDeducted" /></el-col>
          <el-col :span="8"><el-statistic :title="$t('admin.coupon.totalRecords')" :value="pointsStats.totalRecords" /></el-col>
        </el-row>
        <div style="margin-bottom:12px;display:flex;gap:12px">
          <el-select v-model="pointsType" :placeholder="$t('common.type')" clearable style="width:120px" @change="loadPointsRecords">
            <el-option :label="$t('admin.coupon.pointsEarn')" value="EARN" />
            <el-option :label="$t('admin.coupon.pointsDeduct')" value="DEDUCT" />
          </el-select>
        </div>
        <el-table :data="pointsRecords" stripe>
          <el-table-column prop="id" label="ID" width="60" />
          <el-table-column prop="userId" :label="$t('common.user') + 'ID'" width="80" />
          <el-table-column prop="type" :label="$t('common.type')" width="80">
            <template #default="{row}">
              <el-tag :type="row.type === 'EARN' ? 'success' : 'danger'" size="small">{{ row.type === 'EARN' ? $t('admin.coupon.earned') : $t('admin.coupon.deducted') }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="points" :label="$t('me.coupons.points')" width="100">
            <template #default="{row}">
              <span :style="{color: row.type === 'EARN' ? '#67c23a' : '#f56c6c'}">{{ row.type === 'EARN' ? '+' : '-' }}{{ row.points }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="description" :label="$t('common.description')" min-width="160" />
          <el-table-column prop="orderNo" :label="$t('me.coupons.relatedOrder')" width="160" />
          <el-table-column prop="createTime" :label="$t('common.time')" width="180">
            <template #default="{row}">{{ row.createTime?.substring(0, 19).replace('T', ' ') }}</template>
          </el-table-column>
        </el-table>
        <el-pagination layout="prev, pager, next" :total="pointsTotal" :page-size="10" :current-page="pointsPage" @current-change="loadPointsRecords" style="margin-top:12px" />
      </el-tab-pane>
    </el-tabs>

    <el-dialog v-model="formVisible" :title="formData.id ? $t('admin.coupon.editTitle') : $t('admin.coupon.addTitle')" width="560px">
      <el-form :model="formData" label-width="100px">
        <el-form-item :label="$t('common.name')"><el-input v-model="formData.name" /></el-form-item>
        <el-form-item :label="$t('common.type')">
          <el-radio-group v-model="formData.type">
            <el-radio value="FULL_REDUCTION">{{ $t('admin.coupon.typeReduction') }}</el-radio>
            <el-radio value="DISCOUNT">{{ $t('admin.coupon.typeDiscount') }}</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item :label="$t('admin.coupon.categoryLabel')">
          <el-select v-model="formData.category" clearable :placeholder="$t('admin.coupon.categoryPlaceholder')">
            <el-option :label="$t('common.type.scenic')" value="SCENIC" />
            <el-option :label="$t('common.type.hotel')" value="HOTEL" />
            <el-option :label="$t('common.type.food')" value="FOOD" />
          </el-select>
        </el-form-item>
        <el-form-item :label="$t('admin.coupon.discountValueLabel')">
          <el-input-number v-model="formData.discountValue" :min="0" :step="formData.type === 'DISCOUNT' ? 0.05 : 5" :precision="2" />
          <span style="margin-left:8px;color:#999">{{ formData.type === 'DISCOUNT' ? $t('admin.coupon.discountHint') : $t('admin.coupon.reductionHint') }}</span>
        </el-form-item>
        <el-form-item :label="$t('admin.coupon.thresholdLabel')" v-if="formData.type === 'FULL_REDUCTION'">
          <el-input-number v-model="formData.minAmount" :min="0" :step="10" />
          <span style="margin-left:8px;color:#999">{{ $t('admin.coupon.thresholdHint') }}</span>
        </el-form-item>
        <el-form-item :label="$t('admin.coupon.totalCountLabel')"><el-input-number v-model="formData.totalCount" :min="1" /></el-form-item>
        <el-form-item :label="$t('admin.coupon.perUserLimitLabel')"><el-input-number v-model="formData.perUserLimit" :min="1" :max="10" /></el-form-item>
        <el-form-item :label="$t('admin.coupon.validPeriod')">
          <el-date-picker v-model="formData.dateRange" type="datetimerange" :start-placeholder="$t('common.start')" :end-placeholder="$t('common.end')" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="formVisible = false">{{ $t('common.cancel') }}</el-button>
        <el-button type="primary" @click="save">{{ $t('common.save') }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import { admin } from '../../api/modules'

const { t } = useI18n()
const activeTab = ref('coupons')
const keyword = ref('')
const typeFilter = ref('')
const couponList = ref([])
const couponTotal = ref(0)
const couponPage = ref(1)
const stats = ref({ totalCoupons: 0, totalClaimed: 0, totalUsed: 0, activeCoupons: 0 })

const formVisible = ref(false)
const formData = ref({})

const pointsType = ref('')
const pointsRecords = ref([])
const pointsTotal = ref(0)
const pointsPage = ref(1)
const pointsStats = ref({ totalEarned: 0, totalDeducted: 0, totalRecords: 0 })

function categoryText(cat) {
  return ({ SCENIC: t('common.type.scenic'), HOTEL: t('common.type.hotel'), FOOD: t('common.type.food') })[cat] || t('coupon.universal')
}

function fmtDate(d) {
  if (!d) return ''
  return d.substring(0, 10)
}

async function loadCoupons(p = 1) {
  couponPage.value = typeof p === 'number' ? p : 1
  const r = await admin.coupon.list({ page: couponPage.value, size: 10, keyword: keyword.value, type: typeFilter.value })
  couponList.value = r.data.records
  couponTotal.value = r.data.total
}

async function loadStats() {
  const r = await admin.coupon.stats()
  stats.value = r.data
}

async function loadPointsRecords(p = 1) {
  pointsPage.value = typeof p === 'number' ? p : 1
  const r = await admin.points.records({ page: pointsPage.value, size: 10, type: pointsType.value })
  pointsRecords.value = r.data.records
  pointsTotal.value = r.data.total
}

async function loadPointsStats() {
  const r = await admin.points.stats()
  pointsStats.value = r.data
}

function openForm(row) {
  if (row) {
    formData.value = { ...row, dateRange: [row.startTime, row.endTime] }
  } else {
    formData.value = { type: 'FULL_REDUCTION', totalCount: 100, perUserLimit: 1, minAmount: 0, discountValue: 10, dateRange: [] }
  }
  formVisible.value = true
}

async function save() {
  const data = { ...formData.value }
  if (data.dateRange && data.dateRange.length === 2) {
    data.startTime = data.dateRange[0]
    data.endTime = data.dateRange[1]
  }
  delete data.dateRange
  await admin.coupon.save(data)
  ElMessage.success(t('common.saveSuccess'))
  formVisible.value = false
  loadCoupons(couponPage.value)
  loadStats()
}

async function toggleStatus(row) {
  const newStatus = row.status === 1 ? 0 : 1
  await admin.coupon.status(row.id, newStatus)
  ElMessage.success(t('common.operationSuccess'))
  loadCoupons(couponPage.value)
  loadStats()
}

async function remove(row) {
  await ElMessageBox.confirm(t('admin.coupon.deleteConfirm'), t('common.notice'), { type: 'warning' })
  await admin.coupon.remove(row.id)
  ElMessage.success(t('common.deleted'))
  loadCoupons(couponPage.value)
  loadStats()
}

onMounted(() => {
  loadCoupons()
  loadStats()
  loadPointsRecords()
  loadPointsStats()
})
</script>
