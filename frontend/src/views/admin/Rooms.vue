<template>
  <div>
    <el-card>
      <template #header>
        <div style="display:flex;justify-content:space-between;align-items:center">
          <span style="font-size:16px;font-weight:700">房间管理</span>
          <div style="display:flex;gap:10px">
            <el-select v-model="query.status" placeholder="状态筛选" clearable style="width:120px" @change="loadData">
              <el-option label="活跃" value="ACTIVE" />
              <el-option label="已关闭" value="CLOSED" />
            </el-select>
            <el-input v-model="query.keyword" placeholder="搜索房间名/房间码" clearable style="width:200px" @clear="loadData" @keyup.enter="loadData" />
            <el-button type="primary" @click="loadData">搜索</el-button>
          </div>
        </div>
      </template>

      <el-table :data="list" v-loading="loading" stripe>
        <el-table-column prop="id" label="ID" width="60" />
        <el-table-column prop="roomCode" label="房间码" width="100" />
        <el-table-column prop="roomName" label="房间名称" min-width="160" />
        <el-table-column prop="ownerName" label="房主" width="100" />
        <el-table-column prop="memberCount" label="成员数" width="80" align="center" />
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="row.status === 'ACTIVE' ? 'success' : 'info'" size="small">
              {{ row.status === 'ACTIVE' ? '活跃' : '已关闭' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="创建时间" width="170">
          <template #default="{ row }">{{ formatTime(row.createTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="row.status === 'ACTIVE'"
              type="danger"
              size="small"
              @click="handleDissolve(row)"
            >强制解散</el-button>
            <span v-else style="color:#999;font-size:12px">已关闭</span>
          </template>
        </el-table-column>
      </el-table>

      <div style="margin-top:16px;display:flex;justify-content:flex-end">
        <el-pagination
          v-model:current-page="query.page"
          v-model:page-size="query.size"
          :total="total"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next"
          @size-change="loadData"
          @current-change="loadData"
        />
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { admin } from '../../api/modules'
import { ElMessage, ElMessageBox } from 'element-plus'
import dayjs from 'dayjs'

const loading = ref(false)
const list = ref([])
const total = ref(0)
const query = reactive({ page: 1, size: 10, keyword: '', status: '' })

function formatTime(t) {
  if (!t) return ''
  return dayjs(t).format('YYYY-MM-DD HH:mm')
}

async function loadData() {
  loading.value = true
  try {
    const res = await admin.room.list(query)
    list.value = res.data.records || []
    total.value = res.data.total || 0
  } catch (e) {
    // handled by interceptor
  } finally {
    loading.value = false
  }
}

async function handleDissolve(row) {
  await ElMessageBox.confirm(
    `确定强制解散房间「${row.roomName}」(${row.roomCode})吗？所有成员将被通知。`,
    '警告',
    { type: 'warning' }
  )
  try {
    await admin.room.dissolve(row.id)
    ElMessage.success('房间已解散')
    loadData()
  } catch (e) {
    ElMessage.error('操作失败')
  }
}

onMounted(loadData)
</script>
