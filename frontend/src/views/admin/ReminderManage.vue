<template>
  <div>
    <el-row :gutter="16" style="margin-bottom:16px">
      <el-col :span="6"><el-statistic :title="$t('reminder.totalReminders')" :value="stats.totalReminders || 0" /></el-col>
      <el-col :span="6"><el-statistic :title="$t('reminder.pendingCount')" :value="stats.pendingCount || 0" /></el-col>
      <el-col :span="6"><el-statistic :title="$t('reminder.sentCount')" :value="stats.sentCount || 0" /></el-col>
      <el-col :span="6"><el-statistic :title="$t('reminder.cancelledCount')" :value="stats.cancelledCount || 0" /></el-col>
    </el-row>

    <el-card>
      <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:12px">
        <h3 style="margin:0">{{ $t('reminder.templateList') }}</h3>
        <el-button type="primary" @click="openAdd">{{ $t('reminder.addTemplate') }}</el-button>
      </div>
      <el-table :data="templates" stripe>
        <el-table-column prop="name" :label="$t('reminder.name')" />
        <el-table-column prop="type" :label="$t('reminder.type')" width="160">
          <template #default="{row}">
            <el-tag :type="row.type === 'DEPARTURE_24H' ? 'warning' : 'success'" size="small">
              {{ row.type === 'DEPARTURE_24H' ? $t('reminder.typeDeparture') : $t('reminder.typeDaily') }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="titleTemplate" :label="$t('reminder.titleTemplate')" />
        <el-table-column prop="advanceMinutes" :label="$t('reminder.advanceMinutes')" width="140" />
        <el-table-column prop="enabled" :label="$t('reminder.enabled')" width="100">
          <template #default="{row}">
            <el-tag :type="row.enabled ? 'success' : 'info'" size="small">{{ row.enabled ? 'ON' : 'OFF' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column :label="$t('common.actions')" width="180">
          <template #default="{row}">
            <el-button size="small" @click="editTpl(row)">{{ $t('common.edit') }}</el-button>
            <el-button size="small" type="danger" @click="removeTpl(row)">{{ $t('common.delete') }}</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="showDlg" :title="form.id ? $t('reminder.editTemplate') : $t('reminder.addTemplate')" width="600px">
      <el-form :model="form" label-width="120px">
        <el-form-item :label="$t('reminder.name')"><el-input v-model="form.name" /></el-form-item>
        <el-form-item :label="$t('reminder.type')">
          <el-select v-model="form.type">
            <el-option label="出发前24小时" value="DEPARTURE_24H" />
            <el-option label="每日行程" value="DAILY_ITINERARY" />
          </el-select>
        </el-form-item>
        <el-form-item :label="$t('reminder.titleTemplate')"><el-input v-model="form.titleTemplate" /></el-form-item>
        <el-form-item :label="$t('reminder.contentTemplate')">
          <el-input v-model="form.contentTemplate" type="textarea" :rows="4" />
        </el-form-item>
        <el-form-item :label="$t('reminder.advanceMinutes')">
          <el-input-number v-model="form.advanceMinutes" :min="0" :step="60" />
        </el-form-item>
        <el-form-item :label="$t('reminder.enabled')">
          <el-switch v-model="form.enabled" :active-value="1" :inactive-value="0" />
        </el-form-item>
        <el-alert :title="$t('reminder.placeholderTip')" type="info" :closable="false" style="margin-top:8px" />
      </el-form>
      <template #footer>
        <el-button @click="showDlg = false">{{ $t('common.cancel') }}</el-button>
        <el-button type="primary" @click="submit">{{ $t('common.save') }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { reactive, ref, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import { admin } from '../../api/modules'

const { t } = useI18n()
const templates = ref([])
const stats = ref({})
const showDlg = ref(false)
const form = reactive({ id: null, name: '', type: 'DEPARTURE_24H', titleTemplate: '', contentTemplate: '', advanceMinutes: 1440, enabled: 1 })

async function load() {
  templates.value = (await admin.reminderTemplate.list()).data
  stats.value = (await admin.reminderTemplate.stats()).data
}

function openAdd() {
  Object.assign(form, { id: null, name: '', type: 'DEPARTURE_24H', titleTemplate: '', contentTemplate: '', advanceMinutes: 1440, enabled: 1 })
  showDlg.value = true
}

function editTpl(row) {
  Object.assign(form, { ...row })
  showDlg.value = true
}

async function submit() {
  if (!form.name || !form.titleTemplate) return ElMessage.warning(t('common.titleRequired'))
  await admin.reminderTemplate.save({ ...form })
  ElMessage.success(t('common.saveSuccess'))
  showDlg.value = false
  load()
}

async function removeTpl(row) {
  await ElMessageBox.confirm(t('common.deleteConfirm'), t('common.notice'), { type: 'warning' })
  await admin.reminderTemplate.remove(row.id)
  ElMessage.success(t('common.deleteSuccess'))
  load()
}

onMounted(load)
</script>
