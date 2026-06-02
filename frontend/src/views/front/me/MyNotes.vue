<template>
  <el-card>
    <div style="display:flex;justify-content:space-between;align-items:center">
      <h3 style="margin:0">我的游记</h3>
      <el-button type="primary" @click="showDlg = true">+ 发布游记</el-button>
    </div>
    <el-table :data="list" stripe style="margin-top:12px">
      <el-table-column prop="title" label="标题" />
      <el-table-column prop="city" label="城市" width="120" />
      <el-table-column label="状态" width="110">
        <template #default="{row}">
          <el-tag v-if="row.auditStatus === 1" type="success">已通过</el-tag>
          <el-tag v-else-if="row.auditStatus === 2" type="danger">已拒绝</el-tag>
          <el-tag v-else type="warning">审核中</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="likeCount" label="赞" width="80" />
      <el-table-column prop="viewCount" label="浏览" width="80" />
      <el-table-column label="操作" width="120">
        <template #default="{row}">
          <el-button size="small" type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-dialog v-model="showDlg" title="发布游记" width="600px">
      <el-form :model="form" label-width="80px">
        <el-form-item label="标题"><el-input v-model="form.title" /></el-form-item>
        <el-form-item label="城市"><el-input v-model="form.city" /></el-form-item>
        <el-form-item label="封面"><el-input v-model="form.cover" placeholder="图片URL，留空使用随机封面" /></el-form-item>
        <el-form-item label="正文"><el-input v-model="form.content" type="textarea" :rows="8" maxlength="5000" show-word-limit /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showDlg = false">取消</el-button>
        <el-button type="primary" @click="submit">发布</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup>
import { reactive, ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { user } from '../../../api/modules'
const list = ref([]); const showDlg = ref(false)
const form = reactive({ title: '', city: '', cover: '', content: '' })
async function load() { list.value = (await user.myNotes()).data }
async function submit() {
  if (!form.title) return ElMessage.warning('请填写标题')
  await user.publishNote(form)
  ElMessage.success('已提交，等待审核')
  showDlg.value = false
  Object.assign(form, { title: '', city: '', cover: '', content: '' })
  load()
}
async function remove(row) {
  await ElMessageBox.confirm('确定删除这篇游记？', '提示', { type: 'warning' })
  await user.deleteNote(row.id)
  ElMessage.success('已删除'); load()
}
onMounted(load)
</script>
