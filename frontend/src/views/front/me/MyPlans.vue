<template>
  <el-card>
    <div style="display:flex;justify-content:space-between;align-items:center">
      <h3 style="margin:0">我的路线规划</h3>
      <el-button type="primary" @click="openCreate">+ 新建规划</el-button>
    </div>
    <el-table :data="list" stripe style="margin-top:12px">
      <el-table-column prop="title" label="标题" />
      <el-table-column prop="city" label="城市" width="100" />
      <el-table-column prop="startDate" label="开始" width="110" />
      <el-table-column prop="endDate" label="结束" width="110" />
      <el-table-column prop="budget" label="预算" width="90">
        <template #default="{row}">¥{{ row.budget || 0 }}</template>
      </el-table-column>
      <el-table-column label="来源" width="90">
        <template #default="{row}">
          <el-tag :type="row.source === 'AI' ? 'success' : 'info'" size="small">{{ row.source === 'AI' ? 'AI生成' : '手动' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="审核" width="90">
        <template #default="{row}">
          <el-tag :type="auditTagType(row.auditStatus)" size="small">{{ auditLabel(row.auditStatus) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="status" label="状态" width="90">
        <template #default="{row}">
          <el-tag>{{ row.status === 'CONFIRMED' ? '已确认' : '草稿' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="220">
        <template #default="{row}">
          <el-button size="small" type="warning" @click="viewOnMap(row)">地图路线</el-button>
          <el-button size="small" @click="edit(row)">编辑</el-button>
          <el-button size="small" type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-dialog v-model="showDlg" title="路线规划" width="600px">
      <el-form :model="form" label-width="80px">
        <el-form-item label="标题"><el-input v-model="form.title" /></el-form-item>
        <el-form-item label="城市"><el-input v-model="form.city" /></el-form-item>
        <el-form-item label="开始日期"><el-date-picker v-model="form.startDate" type="date" value-format="YYYY-MM-DD" /></el-form-item>
        <el-form-item label="结束日期"><el-date-picker v-model="form.endDate" type="date" value-format="YYYY-MM-DD" /></el-form-item>
        <el-form-item label="预算"><el-input-number v-model="form.budget" :min="0" /></el-form-item>
        <el-form-item label="状态">
          <el-select v-model="form.status">
            <el-option label="草稿" value="DRAFT" />
            <el-option label="已确认" value="CONFIRMED" />
          </el-select>
        </el-form-item>
        <el-form-item label="详情"><el-input v-model="form.detail" type="textarea" :rows="6" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showDlg = false">取消</el-button>
        <el-button type="primary" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup>
import { reactive, ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { user } from '../../../api/modules'

const router = useRouter()
const list = ref([]); const showDlg = ref(false)
const form = reactive({})
async function load() { list.value = (await user.myPlans()).data }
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
      text += `第${day.day}天：\n`
      if (day.morning) text += `  上午：${day.morning.name}${day.morning.price ? '（¥' + day.morning.price + '）' : ''}\n`
      if (day.afternoon) text += `  下午：${day.afternoon.name}${day.afternoon.price ? '（¥' + day.afternoon.price + '）' : ''}\n`
      if (day.evening) {
        if (day.evening.foodName) text += `  晚餐：${day.evening.foodName}${day.evening.foodPrice ? '（¥' + day.evening.foodPrice + '）' : ''}\n`
        if (day.evening.hotelName) text += `  住宿：${day.evening.hotelName}${day.evening.hotelPrice ? '（¥' + day.evening.hotelPrice + '/晚）' : ''}\n`
      }
    }
    return text.trim()
  } catch (e) {
    return detail
  }
}
async function submit() {
  if (!form.title) return ElMessage.warning('请填写标题')
  await user.savePlan({ ...form })
  ElMessage.success('已保存'); showDlg.value = false; load()
}
async function remove(row) {
  await ElMessageBox.confirm('确定删除？', '提示', { type: 'warning' })
  await user.deletePlan(row.id); ElMessage.success('已删除'); load()
}
function auditLabel(s) {
  return ({ 0: '待审核', 1: '已通过', 2: '已拒绝' })[s] || '待审核'
}
function auditTagType(s) {
  return ({ 0: 'warning', 1: 'success', 2: 'danger' })[s] || 'warning'
}

function viewOnMap(row) {
  if (!row.city) {
    ElMessage.warning('该规划没有城市信息')
    return
  }
  router.push({ path: '/front/route-map', query: { city: row.city } })
}

onMounted(load)
</script>
