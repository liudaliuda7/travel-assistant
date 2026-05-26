<template>
  <el-card>
    <h3>修改密码</h3>
    <el-form :model="form" label-width="120px" style="max-width:520px">
      <el-form-item label="原密码"><el-input v-model="form.oldPassword" type="password" show-password /></el-form-item>
      <el-form-item label="新密码"><el-input v-model="form.newPassword" type="password" show-password /></el-form-item>
      <el-form-item label="确认新密码"><el-input v-model="form.confirm" type="password" show-password /></el-form-item>
      <el-form-item><el-button type="primary" @click="save">提交</el-button></el-form-item>
    </el-form>
  </el-card>
</template>

<script setup>
import { reactive } from 'vue'
import { ElMessage } from 'element-plus'
import { auth } from '../../../api/modules'
const form = reactive({ oldPassword: '', newPassword: '', confirm: '' })
async function save() {
  if (form.newPassword !== form.confirm) return ElMessage.warning('两次密码不一致')
  if (form.newPassword.length < 6) return ElMessage.warning('新密码至少6位')
  await auth.changePassword({ oldPassword: form.oldPassword, newPassword: form.newPassword })
  ElMessage.success('密码已修改，下次请使用新密码登录')
  form.oldPassword = ''; form.newPassword = ''; form.confirm = ''
}
</script>
