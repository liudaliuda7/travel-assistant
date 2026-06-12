<template>
  <div>
    <!-- Stats cards -->
    <el-row :gutter="16" style="margin-bottom:20px">
      <el-col :span="6"><el-card shadow="hover"><el-statistic :title="$t('admin.payment.totalRevenue')" :value="stats.totalRevenue || 0" prefix="¥" /></el-card></el-col>
      <el-col :span="6"><el-card shadow="hover"><el-statistic :title="$t('admin.payment.totalRefund')" :value="stats.totalRefund || 0" prefix="¥" /></el-card></el-col>
      <el-col :span="6"><el-card shadow="hover"><el-statistic :title="$t('admin.payment.totalCount')" :value="stats.totalCount || 0" /></el-card></el-col>
      <el-col :span="6"><el-card shadow="hover"><el-statistic :title="$t('admin.payment.pendingRefund')" :value="stats.pendingRefunds || 0" /></el-card></el-col>
    </el-row>

    <!-- Tabs -->
    <el-card>
      <el-tabs v-model="activeTab">
        <el-tab-pane :label="$t('admin.payment.title')" name="payments">
          <div style="display:flex;gap:12px;margin-bottom:12px;flex-wrap:wrap;align-items:center">
            <el-input v-model="payKw" :placeholder="$t('admin.payment.searchPlaceholder')" style="width:200px" @keyup.enter="loadPayments(1)" />
            <el-select v-model="payStatus" clearable :placeholder="$t('common.status')" style="width:130px">
              <el-option label="PENDING" value="PENDING" />
              <el-option label="SUCCESS" value="SUCCESS" />
              <el-option label="FAILED" value="FAILED" />
              <el-option label="REFUNDED" value="REFUNDED" />
            </el-select>
            <el-select v-model="payMethod" clearable :placeholder="$t('payment.method')" style="width:130px">
              <el-option :label="$t('payment.alipay')" value="ALIPAY" />
              <el-option :label="$t('payment.wechat')" value="WECHAT" />
            </el-select>
            <el-date-picker v-model="exportDateRange" type="daterange" :start-placeholder="$t('admin.payment.startDate')" :end-placeholder="$t('admin.payment.endDate')" value-format="YYYY-MM-DD" style="width:260px" />
            <el-button type="primary" @click="loadPayments(1)">{{ $t('common.query') }}</el-button>
            <el-button type="success" @click="exportExcel" :loading="exporting">{{ $t('admin.payment.export') }}</el-button>
          </div>
          <el-table :data="payList" stripe border>
            <el-table-column prop="paymentNo" :label="$t('admin.payment.paymentNo')" width="180" />
            <el-table-column prop="orderNo" :label="$t('common.orderNo')" width="160" />
            <el-table-column prop="orderType" :label="$t('common.type')" width="80">
              <template #default="{row}">{{ row.orderType === 'TICKET' ? $t('common.type.scenic') : $t('common.type.hotel') }}</template>
            </el-table-column>
            <el-table-column prop="username" :label="$t('common.user')" width="100" />
            <el-table-column prop="amount" :label="$t('common.amount')" width="100"><template #default="{row}">¥{{ row.amount }}</template></el-table-column>
            <el-table-column prop="payMethod" :label="$t('payment.method')" width="100">
              <template #default="{row}"><el-tag :type="row.payMethod==='ALIPAY'?'primary':'success'" size="small">{{ row.payMethod === 'ALIPAY' ? $t('payment.alipay') : $t('payment.wechat') }}</el-tag></template>
            </el-table-column>
            <el-table-column :label="$t('common.status')" width="100">
              <template #default="{row}"><el-tag :type="payStatusType(row.status)" size="small">{{ row.status }}</el-tag></template>
            </el-table-column>
            <el-table-column prop="tradeNo" :label="$t('admin.payment.tradeNo')" width="180" />
            <el-table-column prop="createTime" :label="$t('common.time')" width="160" />
          </el-table>
          <el-pagination layout="prev, pager, next" :total="payTotal" :page-size="10" :current-page="payPage" @current-change="loadPayments" style="margin-top:16px" />
        </el-tab-pane>

        <el-tab-pane :label="$t('admin.payment.refundList')" name="refunds">
          <div style="display:flex;gap:12px;margin-bottom:12px">
            <el-input v-model="refKw" :placeholder="$t('admin.payment.searchPlaceholder')" style="width:200px" @keyup.enter="loadRefunds(1)" />
            <el-select v-model="refStatus" clearable :placeholder="$t('common.status')" style="width:130px">
              <el-option label="PENDING" value="PENDING" />
              <el-option label="SUCCESS" value="SUCCESS" />
              <el-option label="REJECTED" value="REJECTED" />
            </el-select>
            <el-button type="primary" @click="loadRefunds(1)">{{ $t('common.query') }}</el-button>
          </div>
          <el-table :data="refList" stripe border>
            <el-table-column prop="refundNo" label="退款单号" width="180" />
            <el-table-column prop="orderNo" :label="$t('common.orderNo')" width="160" />
            <el-table-column prop="username" :label="$t('common.user')" width="100" />
            <el-table-column prop="amount" :label="$t('common.amount')" width="100"><template #default="{row}">¥{{ row.amount }}</template></el-table-column>
            <el-table-column prop="reason" :label="$t('payment.refundReason')" />
            <el-table-column :label="$t('common.status')" width="100">
              <template #default="{row}"><el-tag :type="refStatusType(row.status)" size="small">{{ row.status }}</el-tag></template>
            </el-table-column>
            <el-table-column prop="createTime" :label="$t('common.time')" width="160" />
            <el-table-column :label="$t('common.actions')" width="200" v-if="true">
              <template #default="{row}">
                <template v-if="row.status === 'PENDING'">
                  <el-button size="small" type="success" @click="handleRefund(row, true)">{{ $t('admin.payment.approve') }}</el-button>
                  <el-button size="small" type="danger" @click="handleRefund(row, false)">{{ $t('admin.payment.reject') }}</el-button>
                </template>
                <span v-else>{{ row.adminRemark || '-' }}</span>
              </template>
            </el-table-column>
          </el-table>
          <el-pagination layout="prev, pager, next" :total="refTotal" :page-size="10" :current-page="refPage" @current-change="loadRefunds" style="margin-top:16px" />
        </el-tab-pane>
      </el-tabs>
    </el-card>

    <!-- Refund dialog -->
    <el-dialog v-model="refundDialog" :title="refundApprove ? $t('admin.payment.approve') : $t('admin.payment.reject')" width="400px">
      <el-input v-model="refundRemark" type="textarea" :rows="3" :placeholder="$t('admin.payment.remarkPlaceholder')" />
      <template #footer>
        <el-button @click="refundDialog=false">{{ $t('common.cancel') }}</el-button>
        <el-button type="primary" :loading="refundLoading" @click="submitRefund">{{ $t('common.save') }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import { admin } from '../../api/modules'

const { t } = useI18n()

const activeTab = ref('payments')
const stats = ref({})

const payList = ref([]); const payTotal = ref(0); const payPage = ref(1)
const payKw = ref(''); const payStatus = ref(''); const payMethod = ref('')
const exportDateRange = ref(null); const exporting = ref(false)

const refList = ref([]); const refTotal = ref(0); const refPage = ref(1)
const refKw = ref(''); const refStatus = ref('')

const refundDialog = ref(false); const refundApprove = ref(true)
const refundRemark = ref(''); const refundLoading = ref(false); const refundRow = ref(null)

function payStatusType(s) {
  return { SUCCESS: 'success', FAILED: 'danger', PENDING: 'warning', REFUNDED: 'info' }[s] || ''
}
function refStatusType(s) {
  return { SUCCESS: 'success', REJECTED: 'danger', PENDING: 'warning' }[s] || ''
}

async function loadStats() {
  const r = await admin.payment.stats()
  stats.value = r.data
}

async function loadPayments(p = 1) {
  payPage.value = p
  const r = await admin.payment.list({ page: p, size: 10, keyword: payKw.value, status: payStatus.value, payMethod: payMethod.value })
  payList.value = r.data.records
  payTotal.value = r.data.total
}

async function loadRefunds(p = 1) {
  refPage.value = p
  const r = await admin.payment.refundList({ page: p, size: 10, keyword: refKw.value, status: refStatus.value })
  refList.value = r.data.records
  refTotal.value = r.data.total
}

function handleRefund(row, approved) {
  refundRow.value = row
  refundApprove.value = approved
  refundRemark.value = ''
  refundDialog.value = true
}

async function submitRefund() {
  refundLoading.value = true
  try {
    await admin.payment.processRefund(refundRow.value.id, { approved: refundApprove.value, remark: refundRemark.value })
    ElMessage.success(t('common.saved'))
    refundDialog.value = false
    loadRefunds(refPage.value)
    loadStats()
  } catch (e) {
    ElMessage.error(e.response?.data?.message || 'Error')
  } finally {
    refundLoading.value = false
  }
}

async function exportExcel() {
  exporting.value = true
  try {
    const params = {}
    if (exportDateRange.value && exportDateRange.value.length === 2) {
      params.startDate = exportDateRange.value[0]
      params.endDate = exportDateRange.value[1]
    }
    if (payStatus.value) params.status = payStatus.value
    if (payMethod.value) params.payMethod = payMethod.value
    const res = await admin.payment.exportExcel(params)
    const blob = new Blob([res.data], { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' })
    const url = window.URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = `payment_records_${new Date().toISOString().slice(0, 10)}.xlsx`
    a.click()
    window.URL.revokeObjectURL(url)
    ElMessage.success(t('admin.payment.exportSuccess'))
  } catch (e) {
    ElMessage.error(t('admin.payment.exportFailed'))
  } finally {
    exporting.value = false
  }
}

onMounted(() => { loadStats(); loadPayments(); loadRefunds() })
</script>
