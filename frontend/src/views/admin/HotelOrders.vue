<template>
  <el-card>
    <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:12px">
      <h3 style="margin:0">酒店预订管理</h3>
      <div>
        <el-input v-model="kw" placeholder="订单号/酒店" style="width:200px" @keyup.enter="load(1)" />
        <el-select v-model="status" clearable placeholder="状态" style="width:140px">
          <el-option label="已支付" value="PAID" />
          <el-option label="已退订" value="CANCELLED" />
        </el-select>
        <el-button type="primary" @click="load(1)">查询</el-button>
      </div>
    </div>
    <el-table :data="list" stripe border>
      <el-table-column prop="orderNo" label="订单号" width="160" />
      <el-table-column prop="username" label="用户" width="120" />
      <el-table-column prop="hotelName" label="酒店" />
      <el-table-column prop="checkIn" label="入住" width="120" />
      <el-table-column prop="checkOut" label="退房" width="120" />
      <el-table-column prop="nights" label="夜数" width="70" />
      <el-table-column prop="totalPrice" label="金额" width="100"><template #default="{row}">¥{{ row.totalPrice }}</template></el-table-column>
      <el-table-column label="状态" width="100">
        <template #default="{row}"><el-tag :type="row.status==='CANCELLED'?'info':'success'">{{ row.status==='CANCELLED'?'已退订':'已支付' }}</el-tag></template>
      </el-table-column>
      <el-table-column label="操作" width="200">
        <template #default="{row}">
          <el-button v-if="row.status!=='CANCELLED'" size="small" @click="setStatus(row, 'CANCELLED')">取消</el-button>
          <el-button size="small" type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-pagination layout="prev, pager, next" :total="total" :page-size="size" :current-page="page" @current-change="load" style="margin-top:16px" />
  </el-card>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { admin } from '../../api/modules'
const list = ref([]); const total = ref(0); const page = ref(1); const size = 10
const kw = ref(''); const status = ref('')
async function load(p = 1) { page.value = p; const r = await admin.hotelOrder.list({ page: p, size, keyword: kw.value, status: status.value }); list.value = r.data.records; total.value = r.data.total }
async function setStatus(row, s) { await admin.hotelOrder.updateStatus(row.id, s); ElMessage.success('已更新'); load(page.value) }
async function remove(row) { await ElMessageBox.confirm('确认删除？', '提示', { type: 'warning' }); await admin.hotelOrder.remove(row.id); ElMessage.success('已删除'); load(page.value) }
onMounted(() => load(1))
</script>
