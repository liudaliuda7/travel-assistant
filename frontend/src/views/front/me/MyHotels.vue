<template>
  <el-card>
    <h3>酒店预订</h3>
    <el-table :data="list" stripe>
      <el-table-column prop="orderNo" label="订单号" width="180" />
      <el-table-column prop="hotelName" label="酒店" />
      <el-table-column prop="checkIn" label="入住" width="120" />
      <el-table-column prop="checkOut" label="退房" width="120" />
      <el-table-column prop="nights" label="夜数" width="80" />
      <el-table-column prop="totalPrice" label="金额" width="100">
        <template #default="{row}">¥{{ row.totalPrice }}</template>
      </el-table-column>
      <el-table-column prop="status" label="状态" width="110">
        <template #default="{row}">
          <el-tag :type="row.status === 'CANCELLED' ? 'info' : 'success'">{{ statusText(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="120">
        <template #default="{row}">
          <el-button v-if="row.status !== 'CANCELLED'" size="small" type="danger" @click="cancel(row)">退订</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-pagination layout="prev, pager, next" :total="total" :page-size="size" :current-page="page" @current-change="load" style="margin-top:16px" />
  </el-card>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { user } from '../../../api/modules'
const list = ref([]); const total = ref(0); const page = ref(1); const size = 10
async function load(p = 1) {
  page.value = p
  const r = await user.myHotels({ page: p, size })
  list.value = r.data.records
  total.value = r.data.total
}
function statusText(s) { return ({ PAID: '已支付', CANCELLED: '已退订' })[s] || s }
async function cancel(row) {
  await ElMessageBox.confirm('确定要退订该订单？', '提示', { type: 'warning' })
  await user.cancelHotel(row.id)
  ElMessage.success('已退订')
  load(page.value)
}
onMounted(() => load(1))
</script>
