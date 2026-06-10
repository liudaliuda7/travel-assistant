<template>
  <div class="lang-manage">
    <div class="section-title">{{ $t('admin.language.title') }}</div>

    <el-row :gutter="16" style="margin-bottom: 20px">
      <el-col :span="8">
        <el-card shadow="hover">
          <el-statistic :title="$t('admin.language.totalKeys')" :value="stats.total || 0" />
        </el-card>
      </el-col>
      <el-col :span="8">
        <el-card shadow="hover">
          <el-statistic :title="$t('admin.language.zhCount')" :value="stats.zhCount || 0" />
        </el-card>
      </el-col>
      <el-col :span="8">
        <el-card shadow="hover">
          <el-statistic :title="$t('admin.language.enCount')" :value="stats.enCount || 0" />
        </el-card>
      </el-col>
    </el-row>

    <el-card>
      <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:16px">
        <div style="display:flex;gap:12px">
          <el-select v-model="filterLocale" :placeholder="$t('admin.language.allLocales')" clearable style="width:140px" @change="load(1)">
            <el-option label="zh-CN" value="zh-CN" />
            <el-option label="en-US" value="en-US" />
          </el-select>
          <el-input v-model="keyword" :placeholder="$t('admin.language.searchPlaceholder')" style="width:260px" @keyup.enter="load(1)">
            <template #append><el-button @click="load(1)">{{ $t('common.search') }}</el-button></template>
          </el-input>
        </div>
        <el-button type="primary" @click="showAdd = true">{{ $t('admin.language.addKey') }}</el-button>
      </div>

      <el-table :data="list" border stripe>
        <el-table-column prop="locale" label="Locale" width="100" />
        <el-table-column prop="messageKey" :label="$t('admin.language.key')" width="260" />
        <el-table-column :label="$t('admin.language.value')">
          <template #default="{ row }">
            <div v-if="editingId !== row.id">{{ row.messageValue }}</div>
            <el-input v-else v-model="editValue" type="textarea" :autosize="{ minRows: 1, maxRows: 4 }" />
          </template>
        </el-table-column>
        <el-table-column :label="$t('common.actions')" width="180" fixed="right">
          <template #default="{ row }">
            <template v-if="editingId !== row.id">
              <el-button text type="primary" size="small" @click="startEdit(row)">{{ $t('common.edit') }}</el-button>
              <el-button text type="danger" size="small" @click="handleDelete(row)">{{ $t('common.delete') }}</el-button>
            </template>
            <template v-else>
              <el-button text type="success" size="small" @click="saveEdit(row)">{{ $t('common.save') }}</el-button>
              <el-button text size="small" @click="editingId = null">{{ $t('common.cancel') }}</el-button>
            </template>
          </template>
        </el-table-column>
      </el-table>

      <div style="text-align:center;margin-top:16px">
        <el-pagination layout="prev, pager, next" :total="total" :page-size="pageSize" :current-page="page" @current-change="load" />
      </div>
    </el-card>

    <el-dialog v-model="showAdd" :title="$t('admin.language.addKey')" width="500px">
      <el-form label-width="80px">
        <el-form-item label="Locale">
          <el-select v-model="addForm.locale" style="width:100%">
            <el-option label="zh-CN" value="zh-CN" />
            <el-option label="en-US" value="en-US" />
          </el-select>
        </el-form-item>
        <el-form-item :label="$t('admin.language.key')">
          <el-input v-model="addForm.messageKey" placeholder="e.g. common.save" />
        </el-form-item>
        <el-form-item :label="$t('admin.language.value')">
          <el-input v-model="addForm.messageValue" type="textarea" :rows="3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showAdd = false">{{ $t('common.cancel') }}</el-button>
        <el-button type="primary" @click="handleAdd" :loading="saving">{{ $t('common.save') }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { admin } from '../../api/modules'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useI18n } from 'vue-i18n'

const { t } = useI18n()

const list = ref([])
const total = ref(0)
const page = ref(1)
const pageSize = 20
const filterLocale = ref('')
const keyword = ref('')
const stats = ref({})
const showAdd = ref(false)
const saving = ref(false)
const editingId = ref(null)
const editValue = ref('')
const addForm = ref({ locale: 'zh-CN', messageKey: '', messageValue: '' })

async function load(p) {
  page.value = p
  const res = await admin.i18n.list({ page: p, size: pageSize, locale: filterLocale.value, keyword: keyword.value })
  list.value = res.data.records
  total.value = res.data.total
}

async function loadStats() {
  const res = await admin.i18n.stats()
  stats.value = res.data
}

function startEdit(row) {
  editingId.value = row.id
  editValue.value = row.messageValue
}

async function saveEdit(row) {
  await admin.i18n.save({ locale: row.locale, messageKey: row.messageKey, messageValue: editValue.value })
  row.messageValue = editValue.value
  editingId.value = null
  ElMessage.success(t('common.saveSuccess'))
  loadStats()
}

async function handleDelete(row) {
  await ElMessageBox.confirm(t('admin.language.deleteConfirm'), t('common.warning'), { type: 'warning' })
  await admin.i18n.remove(row.id)
  ElMessage.success(t('common.deleteSuccess'))
  load(page.value)
  loadStats()
}

async function handleAdd() {
  if (!addForm.value.messageKey.trim() || !addForm.value.messageValue.trim()) {
    return ElMessage.warning(t('admin.language.fillRequired'))
  }
  saving.value = true
  try {
    await admin.i18n.save(addForm.value)
    ElMessage.success(t('common.saveSuccess'))
    showAdd.value = false
    addForm.value = { locale: 'zh-CN', messageKey: '', messageValue: '' }
    load(page.value)
    loadStats()
  } finally {
    saving.value = false
  }
}

onMounted(() => {
  load(1)
  loadStats()
})
</script>

<style scoped>
.lang-manage { padding: 0; }
.section-title { font-size: 20px; font-weight: 600; margin-bottom: 20px; }
</style>
