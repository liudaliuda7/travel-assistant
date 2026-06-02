<template>
  <el-card>
    <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:12px">
      <h3 style="margin:0">游记管理</h3>
      <div>
        <el-input v-model="kw" placeholder="标题" style="width:180px" @keyup.enter="load(1)" />
        <el-select v-model="auditStatus" clearable placeholder="审核状态" style="width:140px">
          <el-option label="已通过" :value="1" />
          <el-option label="待审核" :value="0" />
          <el-option label="已拒绝" :value="2" />
        </el-select>
        <el-button type="primary" @click="load(1)">查询</el-button>
      </div>
    </div>
    <el-table :data="list" stripe border>
      <el-table-column prop="id" label="ID" width="60" />
      <el-table-column prop="title" label="标题" />
      <el-table-column prop="city" label="城市" width="100" />
      <el-table-column label="发布人" width="120">
        <template #default="{row}">{{ row.nickname || row.username }}</template>
      </el-table-column>
      <el-table-column prop="likeCount" label="赞" width="70" />
      <el-table-column prop="viewCount" label="浏览" width="80" />
      <el-table-column label="审核" width="100">
        <template #default="{row}">
          <el-tag v-if="row.auditStatus===1" type="success">通过</el-tag>
          <el-tag v-else-if="row.auditStatus===2" type="danger">拒绝</el-tag>
          <el-tag v-else type="warning">待审</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="260">
        <template #default="{row}">
          <el-button v-if="row.auditStatus !== 1" size="small" type="success" @click="audit(row, 1)">通过</el-button>
          <el-button v-if="row.auditStatus !== 2" size="small" type="warning" @click="audit(row, 2)">拒绝</el-button>
          <el-button v-if="row.auditStatus === 1" size="small" @click="audit(row, 0)">下架</el-button>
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
const kw = ref(''); const auditStatus = ref(null)
async function load(p = 1) { page.value = p; const r = await admin.note.list({ page: p, size, keyword: kw.value, auditStatus: auditStatus.value }); list.value = r.data.records; total.value = r.data.total }
async function audit(row, st) { await admin.note.audit(row.id, st); ElMessage.success('已操作'); load(page.value) }
async function remove(row) { await ElMessageBox.confirm('确认删除？', '提示', { type: 'warning' }); await admin.note.remove(row.id); ElMessage.success('已删除'); load(page.value) }
onMounted(() => load(1))
</script>
