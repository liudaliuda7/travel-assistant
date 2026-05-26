<template>
  <el-card>
    <h3>个人中心</h3>
    <el-tabs>
      <el-tab-pane label="个人资料">
        <el-form :model="form" label-width="100px" style="max-width:520px">
          <el-form-item label="用户名"><el-input v-model="form.username" disabled /></el-form-item>
          <el-form-item label="昵称"><el-input v-model="form.nickname" /></el-form-item>
          <el-form-item label="手机"><el-input v-model="form.phone" /></el-form-item>
          <el-form-item label="邮箱"><el-input v-model="form.email" /></el-form-item>
          <el-form-item><el-button type="primary" @click="saveProfile">保存修改</el-button></el-form-item>
        </el-form>
      </el-tab-pane>
      <el-tab-pane label="修改密码">
        <el-form :model="pwd" label-width="120px" style="max-width:520px">
          <el-form-item label="原密码"><el-input v-model="pwd.oldPassword" type="password" show-password /></el-form-item>
          <el-form-item label="新密码"><el-input v-model="pwd.newPassword" type="password" show-password /></el-form-item>
          <el-form-item label="确认密码"><el-input v-model="pwd.confirm" type="password" show-password /></el-form-item>
          <el-form-item><el-button type="primary" @click="savePwd">修改密码</el-button></el-form-item>
        </el-form>
      </el-tab-pane>
    </el-tabs>
  </el-card>
</template>

<script setup>
import { reactive } from 'vue'
import { ElMessage } from 'element-plus'
import { auth } from '../../api/modules'
import { useUserStore } from '../../store/user'
const store = useUserStore()
const form = reactive({ ...(store.user || {}) })
const pwd = reactive({ oldPassword: '', newPassword: '', confirm: '' })
async function saveProfile() {
  const r = await auth.updateProfile(form)
  store.setUser(r.data)
  ElMessage.success('已保存')
}
async function savePwd() {
  if (pwd.newPassword !== pwd.confirm) return ElMessage.warning('两次密码不一致')
  if (pwd.newPassword.length < 6) return ElMessage.warning('新密码至少6位')
  await auth.changePassword({ oldPassword: pwd.oldPassword, newPassword: pwd.newPassword })
  ElMessage.success('密码已修改'); pwd.oldPassword = ''; pwd.newPassword = ''; pwd.confirm = ''
}
</script>
