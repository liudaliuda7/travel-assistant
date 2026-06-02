<template>
  <el-card>
    <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:12px">
      <h3 style="margin:0">评论管理</h3>
      <div>
        <el-select v-model="scenicId" clearable placeholder="按景点筛选" style="width:200px" filterable>
          <el-option v-for="s in scenics" :key="s.id" :label="s.name" :value="s.id" />
        </el-select>
        <el-input v-model="kw" placeholder="评论内容" style="width:180px;margin-left:8px" @keyup.enter="load(1)" />
        <el-button type="primary" style="margin-left:8px" @click="load(1)">查询</el-button>
      </div>
    </div>
    <el-table :data="list" stripe border>
      <el-table-column prop="id" label="ID" width="60" />
      <el-table-column prop="scenicName" label="景点" width="160" />
      <el-table-column label="用户" width="120">
        <template #default="{row}">{{ row.nickname || row.username }}</template>
      </el-table-column>
      <el-table-column label="评分" width="80">
        <template #default="{row}">{{ row.rating }} ⭐</template>
      </el-table-column>
      <el-table-column prop="content" label="评论内容" show-overflow-tooltip />
      <el-table-column label="时间" width="160">
        <template #default="{row}">{{ row.createTime?.replace('T', ' ').substring(0, 16) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="100">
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
const kw = ref(''); const scenicId = ref(null); const scenics = ref([])

async function load(p = 1) {
  page.value = p
  const r = await admin.comment.list({ page: p, size, scenicId: scenicId.value, keyword: kw.value })
  list.value = r.data.records
  total.value = r.data.total
}

async function remove(row) {
  await ElMessageBox.confirm('确认删除该评论？', '提示', { type: 'warning' })
  await admin.comment.remove(row.id)
  ElMessage.success('已删除')
  load(page.value)
}

onMounted(async () => {
  const r = await admin.scenic.list({ page: 1, size: 999 })
  scenics.value = r.data.records
  load(1)
})
</script>
