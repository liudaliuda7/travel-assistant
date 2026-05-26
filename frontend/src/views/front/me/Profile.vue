<template>
  <el-card>
    <h3>个人资料</h3>
    <el-form :model="form" label-width="100px" style="max-width:520px">
      <el-form-item label="用户名"><el-input v-model="form.username" disabled /></el-form-item>
      <el-form-item label="昵称"><el-input v-model="form.nickname" /></el-form-item>
      <el-form-item label="手机号"><el-input v-model="form.phone" /></el-form-item>
      <el-form-item label="邮箱"><el-input v-model="form.email" /></el-form-item>
      <el-form-item><el-button type="primary" @click="save">保存修改</el-button></el-form-item>
    </el-form>
  </el-card>
</template>

<script setup>
import { reactive } from 'vue'
import { ElMessage } from 'element-plus'
import { auth } from '../../../api/modules'
import { useUserStore } from '../../../store/user'
const store = useUserStore()
const form = reactive({ ...(store.user || {}) })
async function save() {
  const res = await auth.updateProfile(form)
  store.setUser(res.data)
  ElMessage.success('已保存')
}
</script>
