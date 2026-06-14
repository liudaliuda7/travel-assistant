<template>
  <el-card>
    <div style="display:flex;justify-content:space-between;align-items:center">
      <h3 style="margin:0">{{ $t('me.plans.title') }}</h3>
      <el-button type="primary" @click="openCreate">{{ $t('me.plans.createBtn') }}</el-button>
    </div>
    <el-table :data="list" stripe style="margin-top:12px">
      <el-table-column prop="title" :label="$t('common.title')" />
      <el-table-column prop="city" :label="$t('common.city')" width="100" />
      <el-table-column prop="startDate" :label="$t('common.start')" width="110" />
      <el-table-column prop="endDate" :label="$t('common.end')" width="110" />
      <el-table-column prop="budget" :label="$t('common.budget')" width="90">
        <template #default="{row}">¥{{ row.budget || 0 }}</template>
      </el-table-column>
      <el-table-column :label="$t('me.plans.source')" width="90">
        <template #default="{row}">
          <el-tag :type="row.source === 'AI' ? 'success' : 'info'" size="small">{{ row.source === 'AI' ? $t('me.plans.sourceAI') : $t('me.plans.sourceManual') }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="$t('me.plans.audit')" width="90">
        <template #default="{row}">
          <el-tag :type="auditTagType(row.auditStatus)" size="small">{{ auditLabel(row.auditStatus) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="status" :label="$t('common.status')" width="90">
        <template #default="{row}">
          <el-tag>{{ row.status === 'CONFIRMED' ? $t('me.plans.confirmed') : $t('me.plans.draft') }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="$t('common.actions')" width="340">
        <template #default="{row}">
          <el-button size="small" type="success" @click="exportCalendar(row)">{{ $t('route.exportCalendar') }}</el-button>
          <el-button size="small" type="warning" @click="viewOnMap(row)">{{ $t('me.plans.viewMap') }}</el-button>
          <el-button size="small" @click="edit(row)">{{ $t('common.edit') }}</el-button>
          <el-button size="small" type="danger" @click="remove(row)">{{ $t('common.delete') }}</el-button>
          <el-switch v-model="row._reminderEnabled" :active-text="$t('route.reminderSwitch')" style="margin-left:8px" @change="(val) => toggleReminder(row, val)" />
        </template>
      </el-table-column>
    </el-table>
    <el-dialog v-model="showDlg" :title="$t('me.plans.dialogTitle')" width="600px">
      <el-form :model="form" label-width="80px">
        <el-form-item :label="$t('common.title')"><el-input v-model="form.title" /></el-form-item>
        <el-form-item :label="$t('common.city')"><el-input v-model="form.city" /></el-form-item>
        <el-form-item :label="$t('common.startDate')"><el-date-picker v-model="form.startDate" type="date" value-format="YYYY-MM-DD" /></el-form-item>
        <el-form-item :label="$t('common.endDate')"><el-date-picker v-model="form.endDate" type="date" value-format="YYYY-MM-DD" /></el-form-item>
        <el-form-item :label="$t('common.budget')"><el-input-number v-model="form.budget" :min="0" /></el-form-item>
        <el-form-item :label="$t('common.status')">
          <el-select v-model="form.status">
            <el-option :label="$t('me.plans.draft')" value="DRAFT" />
            <el-option :label="$t('me.plans.confirmed')" value="CONFIRMED" />
          </el-select>
        </el-form-item>
        <el-form-item :label="$t('common.detail')"><el-input v-model="form.detail" type="textarea" :rows="6" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showDlg = false">{{ $t('common.cancel') }}</el-button>
        <el-button type="primary" @click="submit">{{ $t('common.save') }}</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup>
import { reactive, ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import { user } from '../../../api/modules'

const { t } = useI18n()
const router = useRouter()
const list = ref([]); const showDlg = ref(false)
const form = reactive({})
async function load() {
  const data = (await user.myPlans()).data
  for (const item of data) {
    try {
      const res = await user.getReminderStatus(item.id)
      item._reminderEnabled = res.data.enabled
    } catch { item._reminderEnabled = false }
  }
  list.value = data
}
function openCreate() {
  Object.assign(form, { id: null, title: '', city: '', startDate: '', endDate: '', budget: 0, detail: '', status: 'DRAFT' })
  showDlg.value = true
}
function edit(row) {
  const data = { ...row }
  data.detail = formatDetail(data.detail)
  Object.assign(form, data)
  showDlg.value = true
}

function formatDetail(detail) {
  if (!detail) return ''
  try {
    const schedule = JSON.parse(detail)
    if (!Array.isArray(schedule)) return detail
    let text = ''
    for (const day of schedule) {
      text += `${t('me.plans.format.day', { n: day.day })}\n`
      if (day.morning) text += `  ${t('me.plans.format.morning')}${day.morning.name}${day.morning.price ? ' (¥' + day.morning.price + ')' : ''}\n`
      if (day.afternoon) text += `  ${t('me.plans.format.afternoon')}${day.afternoon.name}${day.afternoon.price ? ' (¥' + day.afternoon.price + ')' : ''}\n`
      if (day.evening) {
        if (day.evening.foodName) text += `  ${t('me.plans.format.dinner')}${day.evening.foodName}${day.evening.foodPrice ? ' (¥' + day.evening.foodPrice + ')' : ''}\n`
        if (day.evening.hotelName) text += `  ${t('me.plans.format.hotel')}${day.evening.hotelName}${day.evening.hotelPrice ? ' (¥' + day.evening.hotelPrice + t('common.perNight') + ')' : ''}\n`
      }
    }
    return text.trim()
  } catch (e) {
    return detail
  }
}
async function submit() {
  if (!form.title) return ElMessage.warning(t('common.titleRequired'))
  await user.savePlan({ ...form })
  ElMessage.success(t('common.saveSuccess')); showDlg.value = false; load()
}
async function remove(row) {
  await ElMessageBox.confirm(t('common.deleteConfirm'), t('common.notice'), { type: 'warning' })
  await user.deletePlan(row.id); ElMessage.success(t('common.deleteSuccess')); load()
}
function auditLabel(s) {
  return ({ 0: t('common.status.pendingAudit'), 1: t('common.status.approved'), 2: t('common.status.rejected') })[s] || t('common.status.pendingAudit')
}
function auditTagType(s) {
  return ({ 0: 'warning', 1: 'success', 2: 'danger' })[s] || 'warning'
}

function viewOnMap(row) {
  if (!row.city) {
    ElMessage.warning(t('me.plans.noCityInfo'))
    return
  }
  router.push({ path: '/front/route-map', query: { city: row.city } })
}

async function exportCalendar(row) {
  const res = await user.exportCalendar(row.id)
  const blob = new Blob([res.data], { type: 'text/calendar;charset=utf-8' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = `trip-${row.id}.ics`
  a.click()
  URL.revokeObjectURL(url)
  ElMessage.success(t('route.exportSuccess'))
}

async function toggleReminder(row, enabled) {
  if (enabled && !row.startDate) {
    row._reminderEnabled = false
    ElMessage.warning(t('route.needPlanFirst'))
    return
  }
  await user.setReminder(row.id, { enabled })
  ElMessage.success(enabled ? t('route.reminderOn') : t('route.reminderOff'))
}

onMounted(load)
</script>
