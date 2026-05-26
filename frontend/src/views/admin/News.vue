<template>
  <el-card>
    <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:12px">
      <h3 style="margin:0">新闻资讯管理</h3>
      <div>
        <el-input v-model="kw" placeholder="标题" style="width:200px" @keyup.enter="load(1)" />
        <el-button type="primary" @click="load(1)">查询</el-button>
        <el-button type="success" @click="openCreate">+ 新增资讯</el-button>
      </div>
    </div>
    <el-table :data="list" stripe border>
      <el-table-column prop="id" label="ID" width="60" />
      <el-table-column label="封面" width="100"><template #default="{row}"><img :src="row.cover" style="width:80px;height:50px;object-fit:cover" /></template></el-table-column>
      <el-table-column prop="title" label="标题" />
      <el-table-column prop="author" label="作者" width="100" />
      <el-table-column prop="viewCount" label="浏览" width="80" />
      <el-table-column label="操作" width="160">
        <template #default="{row}">
          <el-button size="small" @click="edit(row)">编辑</el-button>
          <el-button size="small" type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-pagination layout="prev, pager, next" :total="total" :page-size="size" :current-page="page" @current-change="load" style="margin-top:16px" />
    <el-dialog v-model="showDlg" :title="form.id ? '编辑' : '新增'" width="640px">
      <el-form :model="form" label-width="80px">
        <el-form-item label="标题"><el-input v-model="form.title" /></el-form-item>
        <el-form-item label="封面"><el-input v-model="form.cover" /></el-form-item>
        <el-form-item label="作者"><el-input v-model="form.author" /></el-form-item>
        <el-form-item label="摘要"><el-input v-model="form.summary" type="textarea" :rows="2" /></el-form-item>
        <el-form-item label="正文"><el-input v-model="form.content" type="textarea" :rows="6" /></el-form-item>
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
async function load(p = 1) { page.value = p; const r = await admin.news.list({ page: p, size, keyword: kw.value }); list.value = r.data.records; total.value = r.data.total }
function openCreate() { Object.assign(form, { id: null, title: '', cover: 'https://picsum.photos/seed/n/600/400', author: '管理员', summary: '', content: '' }); showDlg.value = true }
function edit(row) { Object.assign(form, row); showDlg.value = true }
async function submit() { if (!form.title) return ElMessage.warning('标题必填'); await admin.news.save(form); ElMessage.success('已保存'); showDlg.value = false; load(page.value) }
async function remove(row) { await ElMessageBox.confirm('确认删除？', '提示', { type: 'warning' }); await admin.news.remove(row.id); ElMessage.success('已删除'); load(page.value) }
onMounted(() => load(1))
</script>
