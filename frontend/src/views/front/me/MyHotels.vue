<template>
  <el-card>
    <h3>{{ $t('me.hotels.title') }}</h3>
    <el-table :data="list" stripe>
      <el-table-column prop="orderNo" :label="$t('common.orderNo')" width="180" />
      <el-table-column prop="hotelName" :label="$t('common.type.hotel')" />
      <el-table-column prop="checkIn" :label="$t('hotel.checkIn')" width="120" />
      <el-table-column prop="checkOut" :label="$t('hotel.checkOut')" width="120" />
      <el-table-column prop="nights" :label="$t('hotel.nights')" width="80" />
      <el-table-column prop="totalPrice" :label="$t('common.amount')" width="100">
        <template #default="{row}">¥{{ row.totalPrice }}</template>
      </el-table-column>
      <el-table-column prop="status" :label="$t('common.status')" width="110">
        <template #default="{row}">
          <el-tag :type="row.status === 'CANCELLED' ? 'info' : 'success'">{{ statusText(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="$t('common.actions')" width="120">
        <template #default="{row}">
          <el-button v-if="row.status !== 'CANCELLED'" size="small" type="danger" @click="cancel(row)">{{ $t('me.hotels.cancel') }}</el-button>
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
import { user } from '../../../api/modules'

const { t } = useI18n()
const list = ref([]); const total = ref(0); const page = ref(1); const size = 10
async function load(p = 1) {
  page.value = p
  const r = await user.myHotels({ page: p, size })
  list.value = r.data.records
  total.value = r.data.total
}
function statusText(s) { return ({ PAID: t('common.status.paid'), CANCELLED: t('common.status.cancelled') })[s] || s }
async function cancel(row) {
  await ElMessageBox.confirm(t('me.hotels.cancelConfirm'), t('common.notice'), { type: 'warning' })
  await user.cancelHotel(row.id)
  ElMessage.success(t('me.hotels.cancelSuccess'))
  load(page.value)
}
onMounted(() => load(1))
</script>
