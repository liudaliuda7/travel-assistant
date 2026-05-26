<template>
  <el-card>
    <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:12px">
      <h3 style="margin:0">景点信息管理</h3>
      <div>
        <el-input v-model="kw" placeholder="景点名" style="width:180px" @keyup.enter="load(1)" />
        <el-select v-model="typeId" clearable placeholder="类型" style="width:140px">
          <el-option v-for="t in types" :key="t.id" :label="t.name" :value="t.id" />
        </el-select>
        <el-button type="primary" @click="load(1)">查询</el-button>
        <el-button type="success" @click="openCreate">+ 新增景点</el-button>
      </div>
    </div>
    <el-table :data="list" stripe border>
      <el-table-column prop="id" label="ID" width="60" />
      <el-table-column label="封面" width="100">
        <template #default="{row}"><img :src="row.cover" style="width:80px;height:50px;object-fit:cover" /></template>
      </el-table-column>
      <el-table-column prop="name" label="名称" />
      <el-table-column prop="typeName" label="类型" width="100" />
      <el-table-column prop="city" label="城市" width="100" />
      <el-table-column prop="level" label="等级" width="80" />
      <el-table-column prop="ticketPrice" label="价格" width="100"><template #default="{row}">¥{{ row.ticketPrice }}</template></el-table-column>
      <el-table-column prop="rating" label="评分" width="80" />
      <el-table-column label="操作" width="160">
        <template #default="{row}">
          <el-button size="small" @click="edit(row)">编辑</el-button>
          <el-button size="small" type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-pagination layout="prev, pager, next" :total="total" :page-size="size" :current-page="page" @current-change="load" style="margin-top:16px" />

    <el-dialog v-model="showDlg" :title="form.id ? '编辑景点' : '新增景点'" width="640px">
      <el-form :model="form" label-width="80px">
        <el-form-item label="名称"><el-input v-model="form.name" /></el-form-item>
        <el-form-item label="类型">
          <el-select v-model="form.typeId">
            <el-option v-for="t in types" :key="t.id" :label="t.name" :value="t.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="城市"><el-input v-model="form.city" /></el-form-item>
        <el-form-item label="地址"><el-input v-model="form.address" /></el-form-item>
        <el-form-item label="封面URL"><el-input v-model="form.cover" /></el-form-item>
        <el-form-item label="等级"><el-input v-model="form.level" placeholder="如 5A" /></el-form-item>
        <el-form-item label="开放时间"><el-input v-model="form.openTime" /></el-form-item>
        <el-form-item label="门票价格"><el-input-number v-model="form.ticketPrice" :min="0" /></el-form-item>
        <el-form-item label="评分"><el-input-number v-model="form.rating" :min="0" :max="5" :precision="1" :step="0.1" /></el-form-item>
        <el-form-item label="简介"><el-input v-model="form.description" type="textarea" :rows="3" /></el-form-item>
        <el-form-item label="状态">
          <el-select v-model="form.status">
            <el-option label="上架" :value="1" /><el-option label="下架" :value="0" />
          </el-select>
        </el-form-item>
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
const list = ref([]); const total = ref(0); const page = ref(1); const size = 10
const kw = ref(''); const typeId = ref(null); const types = ref([])
const showDlg = ref(false); const form = reactive({})
async function load(p = 1) {
  page.value = p
  const r = await admin.scenic.list({ page: p, size, keyword: kw.value, typeId: typeId.value })
  list.value = r.data.records; total.value = r.data.total
}
function openCreate() { Object.assign(form, { id: null, name: '', typeId: null, city: '', address: '', cover: 'https://picsum.photos/seed/new/600/400', level: '4A', openTime: '08:00-18:00', ticketPrice: 0, rating: 4.5, description: '', status: 1 }); showDlg.value = true }
function edit(row) { Object.assign(form, row); showDlg.value = true }
async function submit() {
  if (!form.name) return ElMessage.warning('名称必填')
  await admin.scenic.save(form); ElMessage.success('已保存'); showDlg.value = false; load(page.value)
}
async function remove(row) {
  await ElMessageBox.confirm('确认删除？', '提示', { type: 'warning' })
  await admin.scenic.remove(row.id); ElMessage.success('已删除'); load(page.value)
}
onMounted(async () => { types.value = (await admin.scenicType.list({})).data; load(1) })
</script>
