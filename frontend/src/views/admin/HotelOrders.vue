<template>
  <el-card>
    <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:12px">
      <h3 style="margin:0">{{ $t('admin.hotelOrder.title') }}</h3>
      <div>
        <el-input v-model="kw" :placeholder="$t('admin.hotelOrder.searchPlaceholder')" style="width:200px" @keyup.enter="load(1)" />
        <el-select v-model="status" clearable :placeholder="$t('common.status')" style="width:140px">
          <el-option :label="$t('common.status.pendingPay')" value="PENDING" />
          <el-option :label="$t('common.status.paid')" value="PAID" />
          <el-option :label="$t('common.status.verified')" value="VERIFIED" />
          <el-option :label="$t('common.status.refunding')" value="REFUNDING" />
          <el-option :label="$t('common.status.refunded')" value="REFUNDED" />
          <el-option :label="$t('common.status.cancelled')" value="CANCELLED" />
        </el-select>
        <el-button type="primary" @click="load(1)">{{ $t('common.query') }}</el-button>
      </div>
    </div>
    <el-table :data="list" stripe border>
      <el-table-column prop="orderNo" :label="$t('common.orderNo')" width="160" />
      <el-table-column prop="username" :label="$t('common.user')" width="120" />
      <el-table-column prop="hotelName" :label="$t('common.type.hotel')" />
      <el-table-column prop="checkIn" :label="$t('hotel.checkIn')" width="120" />
      <el-table-column prop="checkOut" :label="$t('hotel.checkOut')" width="120" />
      <el-table-column prop="nights" :label="$t('hotel.nights')" width="70" />
      <el-table-column prop="totalPrice" :label="$t('common.amount')" width="100"><template #default="{row}">¥{{ row.totalPrice }}</template></el-table-column>
      <el-table-column :label="$t('common.status')" width="100">
        <template #default="{row}"><el-tag :type="row.status==='CANCELLED'||row.status==='REFUNDED'?'info':row.status==='PENDING'||row.status==='REFUNDING'?'warning':row.status==='VERIFIED'?'':'success'">{{ statusText(row.status) }}</el-tag></template>
      </el-table-column>
      <el-table-column :label="$t('common.actions')" width="240">
        <template #default="{row}">
          <el-button v-if="row.status==='PAID'" size="small" type="success" @click="verifyOrder(row)">{{ $t('admin.order.verify') }}</el-button>
          <el-button v-if="row.status==='PENDING'||row.status==='PAID'" size="small" @click="setStatus(row, 'CANCELLED')">{{ $t('common.cancel') }}</el-button>
          <el-button size="small" type="danger" @click="remove(row)">{{ $t('common.delete') }}</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-pagination layout="prev, pager, next" :total="total" :page-size="size" :current-page="page" @current-change="load" style="margin-top:16px" />
  </el-card>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import { admin } from '../../api/modules'

const { t } = useI18n()
const list = ref([]); const total = ref(0); const page = ref(1); const size = 10
const kw = ref(''); const status = ref('')
function statusText(s) { return ({ PENDING: t('common.status.pendingPay'), PAID: t('common.status.paid'), CANCELLED: t('common.status.cancelled'), VERIFIED: t('common.status.verified'), REFUNDING: t('common.status.refunding'), REFUNDED: t('common.status.refunded') })[s] || s }
async function load(p = 1) { page.value = p; const r = await admin.hotelOrder.list({ page: p, size, keyword: kw.value, status: status.value }); list.value = r.data.records; total.value = r.data.total }
async function setStatus(row, s) { await admin.hotelOrder.updateStatus(row.id, s); ElMessage.success(t('common.updated')); load(page.value) }
async function verifyOrder(row) { await ElMessageBox.confirm(t('admin.order.verifyConfirm'), t('common.notice'), { type: 'warning' }); await admin.order.verify({ orderNo: row.orderNo, orderType: 'HOTEL' }); ElMessage.success(t('admin.order.verifySuccess')); load(page.value) }
async function remove(row) { await ElMessageBox.confirm(t('common.deleteConfirm'), t('common.notice'), { type: 'warning' }); await admin.hotelOrder.remove(row.id); ElMessage.success(t('common.deleted')); load(page.value) }
onMounted(() => load(1))
</script>
