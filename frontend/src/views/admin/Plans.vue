<template>
  <el-card>
    <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:12px">
      <h3 style="margin:0">路线规划管理</h3>
      <div>
        <el-input v-model="kw" placeholder="标题" style="width:200px" @keyup.enter="load(1)" />
        <el-button type="primary" @click="load(1)">查询</el-button>
      </div>
    </div>
    <el-table :data="list" stripe border>
      <el-table-column prop="id" label="ID" width="60" />
      <el-table-column prop="username" label="用户" width="120" />
      <el-table-column prop="title" label="标题" />
      <el-table-column prop="city" label="城市" width="120" />
      <el-table-column prop="startDate" label="开始" width="120" />
      <el-table-column prop="endDate" label="结束" width="120" />
      <el-table-column prop="budget" label="预算" width="100"><template #default="{row}">¥{{ row.budget }}</template></el-table-column>
      <el-table-column prop="status" label="状态" width="100" />
      <el-table-column label="操作" width="120">
        <template #default="{row}">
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
const kw = ref('')
async function load(p = 1) { page.value = p; const r = await admin.plan.list({ page: p, size, keyword: kw.value }); list.value = r.data.records; total.value = r.data.total }
async function remove(row) { await ElMessageBox.confirm('确认删除？', '提示', { type: 'warning' }); await admin.plan.remove(row.id); ElMessage.success('已删除'); load(page.value) }
onMounted(() => load(1))
</script>
