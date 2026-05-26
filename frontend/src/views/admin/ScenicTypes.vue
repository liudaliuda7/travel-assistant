<template>
  <el-card>
    <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:12px">
      <h3 style="margin:0">景点类型</h3>
      <div>
        <el-input v-model="kw" placeholder="搜索名称" style="width:200px" @keyup.enter="load" />
        <el-button type="primary" @click="load">查询</el-button>
        <el-button type="success" @click="openCreate">+ 新增类型</el-button>
      </div>
    </div>
    <el-table :data="list" stripe border>
      <el-table-column prop="id" label="ID" width="60" />
      <el-table-column prop="name" label="名称" width="160" />
      <el-table-column prop="description" label="说明" />
      <el-table-column prop="sortOrder" label="排序" width="80" />
      <el-table-column label="操作" width="160">
        <template #default="{row}">
          <el-button size="small" @click="edit(row)">编辑</el-button>
          <el-button size="small" type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-dialog v-model="showDlg" :title="form.id ? '编辑' : '新增'" width="460px">
      <el-form :model="form" label-width="80px">
        <el-form-item label="名称"><el-input v-model="form.name" /></el-form-item>
        <el-form-item label="说明"><el-input v-model="form.description" /></el-form-item>
        <el-form-item label="排序"><el-input-number v-model="form.sortOrder" :min="0" /></el-form-item>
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
import { ElMessage, ElMessageBox } from 'element-plus'
import { admin } from '../../api/modules'
const list = ref([]); const kw = ref(''); const showDlg = ref(false); const form = reactive({})
async function load() { list.value = (await admin.scenicType.list({ keyword: kw.value })).data }
function openCreate() { Object.assign(form, { id: null, name: '', description: '', sortOrder: 0 }); showDlg.value = true }
function edit(row) { Object.assign(form, row); showDlg.value = true }
async function submit() {
  if (!form.name) return ElMessage.warning('名称必填')
  await admin.scenicType.save(form); ElMessage.success('已保存'); showDlg.value = false; load()
}
async function remove(row) {
  await ElMessageBox.confirm('确认删除？', '提示', { type: 'warning' })
  await admin.scenicType.remove(row.id); ElMessage.success('已删除'); load()
}
onMounted(load)
</script>
