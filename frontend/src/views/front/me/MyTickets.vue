<template>
  <el-card>
    <h3>{{ $t('me.tickets.title') }}</h3>
    <el-table :data="list" stripe>
      <el-table-column prop="orderNo" :label="$t('common.orderNo')" width="180" />
      <el-table-column prop="scenicName" :label="$t('common.type.scenic')" />
      <el-table-column prop="visitDate" :label="$t('common.date')" width="120" />
      <el-table-column prop="num" :label="$t('me.tickets.personCount')" width="80" />
      <el-table-column prop="totalPrice" :label="$t('common.amount')" width="100">
        <template #default="{row}">¥{{ row.totalPrice }}</template>
      </el-table-column>
      <el-table-column prop="status" :label="$t('common.status')" width="110">
        <template #default="{row}">
          <el-tag :type="statusType(row.status)">{{ statusText(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="$t('common.actions')" width="200">
        <template #default="{row}">
          <el-button v-if="row.status === 'PENDING'" size="small" type="primary" @click="goPay(row)">{{ $t('payment.payNow') }}</el-button>
          <el-button v-if="row.status === 'PENDING'" size="small" type="danger" @click="cancel(row)">{{ $t('common.cancel') }}</el-button>
          <el-button v-if="row.status === 'PAID'" size="small" type="warning" @click="refund(row)">{{ $t('payment.refund') }}</el-button>
          <span v-if="row.status === 'REFUNDING'" style="color:#909399;font-size:12px">{{ $t('common.status.refunding') }}</span>
        </template>
      </el-table-column>
    </el-table>
    <el-pagination layout="prev, pager, next" :total="total" :page-size="size" :current-page="page" @current-change="load" style="margin-top:16px" />

    <!-- Refund dialog -->
    <el-dialog v-model="refundDialog" :title="$t('payment.refund')" width="400px">
      <el-input v-model="refundReason" type="textarea" :rows="3" :placeholder="$t('payment.refundReasonPlaceholder')" />
      <template #footer>
        <el-button @click="refundDialog=false">{{ $t('common.cancel') }}</el-button>
        <el-button type="primary" :loading="refundLoading" @click="submitRefund">{{ $t('common.submit') }}</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { user, payment } from '../../../api/modules'

const { t } = useI18n()
const router = useRouter()
const list = ref([]); const total = ref(0); const page = ref(1); const size = 10

const refundDialog = ref(false); const refundReason = ref(''); const refundLoading = ref(false); const refundRow = ref(null)

async function load(p = 1) {
  page.value = p
  const r = await user.myTickets({ page: p, size })
  list.value = r.data.records
  total.value = r.data.total
}

function statusType(s) {
  return { PENDING: 'warning', PAID: 'success', USED: '', VERIFIED: '', CANCELLED: 'info', REFUNDING: 'warning', REFUNDED: 'info' }[s] || ''
}

function statusText(s) {
  return {
    PENDING: t('common.status.pendingPay'),
    PAID: t('common.status.paid'),
    CANCELLED: t('common.status.cancelled'),
    USED: t('common.status.used'),
    VERIFIED: t('common.status.verified'),
    REFUNDING: t('common.status.refunding'),
    REFUNDED: t('common.status.refunded')
  }[s] || s
}

function goPay(row) {
  if (row.paymentNo) {
    router.push('/front/payment/' + row.paymentNo)
  } else {
    payment.create({ orderNo: row.orderNo, orderType: 'TICKET', payMethod: 'ALIPAY' }).then(res => {
      router.push('/front/payment/' + res.data.paymentNo)
    })
  }
}

async function cancel(row) {
  await ElMessageBox.confirm(t('me.tickets.cancelConfirm'), t('common.notice'), { type: 'warning' })
  await user.cancelTicket(row.id)
  ElMessage.success(t('me.tickets.cancelSuccess'))
  load(page.value)
}

function refund(row) {
  refundRow.value = row
  refundReason.value = ''
  refundDialog.value = true
}

async function submitRefund() {
  refundLoading.value = true
  try {
    await payment.refund({ orderNo: refundRow.value.orderNo, orderType: 'TICKET', reason: refundReason.value })
    ElMessage.success(t('payment.refundSubmitted'))
    refundDialog.value = false
    load(page.value)
  } catch (e) {
    ElMessage.error(e.response?.data?.message || 'Error')
  } finally {
    refundLoading.value = false
  }
}

onMounted(() => load(1))
</script>
