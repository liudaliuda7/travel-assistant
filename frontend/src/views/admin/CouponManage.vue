<template>
  <div>
    <el-tabs v-model="activeTab">
      <el-tab-pane label="优惠券管理" name="coupons">
        <el-row :gutter="16" style="margin-bottom:16px">
          <el-col :span="6"><el-statistic title="优惠券总数" :value="stats.totalCoupons" /></el-col>
          <el-col :span="6"><el-statistic title="已领取" :value="stats.totalClaimed" /></el-col>
          <el-col :span="6"><el-statistic title="已使用" :value="stats.totalUsed" /></el-col>
          <el-col :span="6"><el-statistic title="活动中" :value="stats.activeCoupons" /></el-col>
        </el-row>
        <div style="margin-bottom:12px;display:flex;gap:12px">
          <el-input v-model="keyword" placeholder="搜索优惠券名称" style="width:200px" clearable @clear="loadCoupons" @keyup.enter="loadCoupons" />
          <el-select v-model="typeFilter" placeholder="类型筛选" clearable style="width:140px" @change="loadCoupons">
            <el-option label="满减券" value="FULL_REDUCTION" />
            <el-option label="折扣券" value="DISCOUNT" />
          </el-select>
          <el-button type="primary" @click="openForm(null)">新建优惠券</el-button>
        </div>
        <el-table :data="couponList" stripe>
          <el-table-column prop="name" label="名称" min-width="150" />
          <el-table-column prop="type" label="类型" width="90">
            <template #default="{row}">{{ row.type === 'FULL_REDUCTION' ? '满减' : '折扣' }}</template>
          </el-table-column>
          <el-table-column prop="category" label="适用" width="80">
            <template #default="{row}">{{ categoryText(row.category) }}</template>
          </el-table-column>
          <el-table-column label="优惠" width="100">
            <template #default="{row}">
              <span v-if="row.type === 'FULL_REDUCTION'">减¥{{ row.discountValue }}</span>
              <span v-else>{{ (row.discountValue * 10).toFixed(0) }}折</span>
            </template>
          </el-table-column>
          <el-table-column prop="minAmount" label="门槛" width="80">
            <template #default="{row}">{{ row.minAmount > 0 ? '满' + row.minAmount : '无' }}</template>
          </el-table-column>
          <el-table-column label="领取/总量" width="100">
            <template #default="{row}">{{ row.claimedCount }}/{{ row.totalCount }}</template>
          </el-table-column>
          <el-table-column prop="usedCount" label="已核销" width="70" />
          <el-table-column prop="perUserLimit" label="限领" width="60" />
          <el-table-column label="有效期" width="200">
            <template #default="{row}">{{ fmtDate(row.startTime) }} ~ {{ fmtDate(row.endTime) }}</template>
          </el-table-column>
          <el-table-column prop="status" label="状态" width="70">
            <template #default="{row}">
              <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">{{ row.status === 1 ? '启用' : '停用' }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="200">
            <template #default="{row}">
              <el-button size="small" @click="openForm(row)">编辑</el-button>
              <el-button size="small" :type="row.status === 1 ? 'warning' : 'success'" @click="toggleStatus(row)">{{ row.status === 1 ? '停用' : '启用' }}</el-button>
              <el-button size="small" type="danger" @click="remove(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
        <el-pagination layout="prev, pager, next" :total="couponTotal" :page-size="10" :current-page="couponPage" @current-change="loadCoupons" style="margin-top:12px" />
      </el-tab-pane>

      <el-tab-pane label="积分流水" name="points">
        <el-row :gutter="16" style="margin-bottom:16px">
          <el-col :span="8"><el-statistic title="累计发放积分" :value="pointsStats.totalEarned" /></el-col>
          <el-col :span="8"><el-statistic title="累计消耗积分" :value="pointsStats.totalDeducted" /></el-col>
          <el-col :span="8"><el-statistic title="总记录数" :value="pointsStats.totalRecords" /></el-col>
        </el-row>
        <div style="margin-bottom:12px;display:flex;gap:12px">
          <el-select v-model="pointsType" placeholder="类型" clearable style="width:120px" @change="loadPointsRecords">
            <el-option label="获得" value="EARN" />
            <el-option label="使用" value="DEDUCT" />
          </el-select>
        </div>
        <el-table :data="pointsRecords" stripe>
          <el-table-column prop="id" label="ID" width="60" />
          <el-table-column prop="userId" label="用户ID" width="80" />
          <el-table-column prop="type" label="类型" width="80">
            <template #default="{row}">
              <el-tag :type="row.type === 'EARN' ? 'success' : 'danger'" size="small">{{ row.type === 'EARN' ? '获得' : '消耗' }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="points" label="积分" width="100">
            <template #default="{row}">
              <span :style="{color: row.type === 'EARN' ? '#67c23a' : '#f56c6c'}">{{ row.type === 'EARN' ? '+' : '-' }}{{ row.points }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="description" label="说明" min-width="160" />
          <el-table-column prop="orderNo" label="关联订单" width="160" />
          <el-table-column prop="createTime" label="时间" width="180">
            <template #default="{row}">{{ row.createTime?.substring(0, 19).replace('T', ' ') }}</template>
          </el-table-column>
        </el-table>
        <el-pagination layout="prev, pager, next" :total="pointsTotal" :page-size="10" :current-page="pointsPage" @current-change="loadPointsRecords" style="margin-top:12px" />
      </el-tab-pane>
    </el-tabs>

    <el-dialog v-model="formVisible" :title="formData.id ? '编辑优惠券' : '新建优惠券'" width="560px">
      <el-form :model="formData" label-width="100px">
        <el-form-item label="名称"><el-input v-model="formData.name" /></el-form-item>
        <el-form-item label="类型">
          <el-radio-group v-model="formData.type">
            <el-radio value="FULL_REDUCTION">满减券</el-radio>
            <el-radio value="DISCOUNT">折扣券</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="适用品类">
          <el-select v-model="formData.category" clearable placeholder="不选则全场通用">
            <el-option label="景点" value="SCENIC" />
            <el-option label="酒店" value="HOTEL" />
            <el-option label="美食" value="FOOD" />
          </el-select>
        </el-form-item>
        <el-form-item label="优惠值">
          <el-input-number v-model="formData.discountValue" :min="0" :step="formData.type === 'DISCOUNT' ? 0.05 : 5" :precision="2" />
          <span style="margin-left:8px;color:#999">{{ formData.type === 'DISCOUNT' ? '(如0.8表示8折)' : '(减免金额)' }}</span>
        </el-form-item>
        <el-form-item label="使用门槛" v-if="formData.type === 'FULL_REDUCTION'">
          <el-input-number v-model="formData.minAmount" :min="0" :step="10" />
          <span style="margin-left:8px;color:#999">满多少可用(0为无门槛)</span>
        </el-form-item>
        <el-form-item label="发放总量"><el-input-number v-model="formData.totalCount" :min="1" /></el-form-item>
        <el-form-item label="每人限领"><el-input-number v-model="formData.perUserLimit" :min="1" :max="10" /></el-form-item>
        <el-form-item label="有效期">
          <el-date-picker v-model="formData.dateRange" type="datetimerange" start-placeholder="开始" end-placeholder="结束" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="formVisible = false">取消</el-button>
        <el-button type="primary" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { admin } from '../../api/modules'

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
  return ({ SCENIC: '景点', HOTEL: '酒店', FOOD: '美食' })[cat] || '全场'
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
  ElMessage.success('保存成功')
  formVisible.value = false
  loadCoupons(couponPage.value)
  loadStats()
}

async function toggleStatus(row) {
  const newStatus = row.status === 1 ? 0 : 1
  await admin.coupon.status(row.id, newStatus)
  ElMessage.success('操作成功')
  loadCoupons(couponPage.value)
  loadStats()
}

async function remove(row) {
  await ElMessageBox.confirm('确定删除该优惠券？', '提示', { type: 'warning' })
  await admin.coupon.remove(row.id)
  ElMessage.success('已删除')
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
