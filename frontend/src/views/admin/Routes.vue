<template>
  <el-card>
    <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:12px">
      <h3 style="margin:0">旅游路线管理</h3>
      <div>
        <el-select v-model="sourceFilter" placeholder="来源" style="width:110px;margin-right:8px" clearable @change="load(1)">
          <el-option label="全部" value="" />
          <el-option label="AI生成" value="AI" />
          <el-option label="手动创建" value="MANUAL" />
        </el-select>
        <el-input v-model="kw" placeholder="路线标题" style="width:200px" @keyup.enter="load(1)" />
        <el-button type="primary" @click="load(1)">查询</el-button>
        <el-button type="success" @click="openCreate">+ 新增路线</el-button>
      </div>
    </div>
    <el-table :data="list" stripe border>
      <el-table-column prop="id" label="ID" width="60" />
      <el-table-column label="封面" width="100"><template #default="{row}"><img :src="row.cover" style="width:80px;height:50px;object-fit:cover" /></template></el-table-column>
      <el-table-column prop="title" label="标题" />
      <el-table-column prop="city" label="城市" width="90" />
      <el-table-column prop="days" label="天数" width="60" />
      <el-table-column prop="price" label="价格" width="90"><template #default="{row}">¥{{ row.price }}</template></el-table-column>
      <el-table-column prop="rating" label="评分" width="60" />
      <el-table-column label="来源" width="90">
        <template #default="{row}">
          <el-tag :type="row.source === 'AI' ? 'warning' : 'info'" size="small">{{ row.source === 'AI' ? 'AI生成' : '手动' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="AI生成" width="80">
        <template #default="{row}">
          <el-tag v-if="row.aiGenerated === 1" type="danger" size="small">是</el-tag>
          <span v-else style="color:#999">否</span>
        </template>
      </el-table-column>
      <el-table-column label="审核状态" width="90">
        <template #default="{row}">
          <el-tag v-if="row.auditStatus === 1" type="success" size="small">已通过</el-tag>
          <el-tag v-else-if="row.auditStatus === 2" type="danger" size="small">已拒绝</el-tag>
          <el-tag v-else type="info" size="small">待审核</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="240">
        <template #default="{row}">
          <el-button size="small" type="success" @click="audit(row, 1)" :disabled="row.auditStatus === 1">通过</el-button>
          <el-button size="small" type="warning" @click="audit(row, 2)" :disabled="row.auditStatus === 2">拒绝</el-button>
          <el-button size="small" @click="edit(row)">编辑</el-button>
          <el-button size="small" type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-pagination layout="prev, pager, next" :total="total" :page-size="size" :current-page="page" @current-change="load" style="margin-top:16px" />
    <el-dialog v-model="showDlg" :title="form.id ? '编辑' : '新增'" width="600px">
      <el-form :model="form" label-width="80px">
        <el-form-item label="标题"><el-input v-model="form.title" /></el-form-item>
        <el-form-item label="城市"><el-input v-model="form.city" /></el-form-item>
        <el-form-item label="天数"><el-input-number v-model="form.days" :min="1" /></el-form-item>
        <el-form-item label="价格"><el-input-number v-model="form.price" :min="0" /></el-form-item>
        <el-form-item label="封面"><el-input v-model="form.cover" /></el-form-item>
        <el-form-item label="评分"><el-input-number v-model="form.rating" :min="0" :max="5" :precision="1" :step="0.1" /></el-form-item>
        <el-form-item label="简介"><el-input v-model="form.description" type="textarea" :rows="3" /></el-form-item>
        <el-form-item label="行程"><el-input v-model="form.detail" type="textarea" :rows="4" /></el-form-item>
        <el-form-item label="状态"><el-select v-model="form.status"><el-option label="上架" :value="1" /><el-option label="下架" :value="0" /></el-select></el-form-item>
      </el-form>
      <template #footer><el-button @click="showDlg=false">取消</el-button><el-button type="primary" @click="submit">保存</el-button></template>
    </el-dialog>
  </el-card>
</template>

<script setup>
import { reactive, ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { admin } from '../../api/modules'
const list = ref([]); const total = ref(0); const page = ref(1); const size = 10
const kw = ref(''); const showDlg = ref(false); const form = reactive({})
const sourceFilter = ref('')

async function load(p = 1) {
  page.value = p
  const params = { page: p, size, keyword: kw.value }
  if (sourceFilter.value) params.source = sourceFilter.value
  const r = await admin.route.list(params)
  list.value = r.data.records
  total.value = r.data.total
}

function openCreate() { Object.assign(form, { id: null, title: '', city: '', days: 3, price: 1000, cover: 'https://picsum.photos/seed/r/600/400', rating: 4.5, description: '', detail: '', status: 1 }); showDlg.value = true }
function edit(row) { Object.assign(form, row); showDlg.value = true }
async function submit() { if (!form.title) return ElMessage.warning('标题必填'); await admin.route.save(form); ElMessage.success('已保存'); showDlg.value = false; load(page.value) }

async function audit(row, status) {
  await admin.route.audit(row.id, status)
  ElMessage.success(status === 1 ? '审核通过' : '已拒绝')
  load(page.value)
}

async function remove(row) { await ElMessageBox.confirm('确认删除？', '提示', { type: 'warning' }); await admin.route.remove(row.id); ElMessage.success('已删除'); load(page.value) }
onMounted(() => load(1))
</script>
