<template>
  <div>
    <el-card>
      <template #header>
        <div style="display:flex;justify-content:space-between;align-items:center">
          <span style="font-size:16px;font-weight:700">{{ $t('admin.room.title') }}</span>
          <div style="display:flex;gap:10px">
            <el-select v-model="query.status" :placeholder="$t('admin.room.statusFilter')" clearable style="width:120px" @change="loadData">
              <el-option :label="$t('admin.room.active')" value="ACTIVE" />
              <el-option :label="$t('admin.room.closed')" value="CLOSED" />
            </el-select>
            <el-input v-model="query.keyword" :placeholder="$t('admin.room.searchPlaceholder')" clearable style="width:200px" @clear="loadData" @keyup.enter="loadData" />
            <el-button type="primary" @click="loadData">{{ $t('common.search') }}</el-button>
          </div>
        </div>
      </template>

      <el-table :data="list" v-loading="loading" stripe>
        <el-table-column prop="id" label="ID" width="60" />
        <el-table-column prop="roomCode" :label="$t('room.codeLabel')" width="100" />
        <el-table-column prop="roomName" :label="$t('room.nameLabel')" min-width="160" />
        <el-table-column prop="ownerName" :label="$t('room.owner')" width="100" />
        <el-table-column prop="memberCount" :label="$t('room.detail.members')" width="80" align="center" />
        <el-table-column :label="$t('common.status')" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="row.status === 'ACTIVE' ? 'success' : 'info'" size="small">
              {{ row.status === 'ACTIVE' ? $t('admin.room.active') : $t('admin.room.closed') }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column :label="$t('common.time')" width="170">
          <template #default="{ row }">{{ formatTime(row.createTime) }}</template>
        </el-table-column>
        <el-table-column :label="$t('common.actions')" width="120" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="row.status === 'ACTIVE'"
              type="danger"
              size="small"
              @click="handleDissolve(row)"
            >{{ $t('admin.room.dissolveBtn') }}</el-button>
            <span v-else style="color:#999;font-size:12px">{{ $t('admin.room.closed') }}</span>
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
import { useI18n } from 'vue-i18n'
import { admin } from '../../api/modules'
import { ElMessage, ElMessageBox } from 'element-plus'
import dayjs from 'dayjs'

const { t } = useI18n()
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
    t('admin.room.dissolveConfirm', { name: row.roomName }),
    t('common.warning'),
    { type: 'warning' }
  )
  try {
    await admin.room.dissolve(row.id)
    ElMessage.success(t('admin.room.dissolved'))
    loadData()
  } catch (e) {
    ElMessage.error(t('common.operationFailed'))
  }
}

onMounted(loadData)
</script>
