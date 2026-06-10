<template>
  <el-card>
    <h3>{{ $t('admin.profile.title') }}</h3>
    <el-tabs>
      <el-tab-pane :label="$t('admin.profile.infoTab')">
        <el-form :model="form" label-width="100px" style="max-width:520px">
          <el-form-item :label="$t('me.profile.username')"><el-input v-model="form.username" disabled /></el-form-item>
          <el-form-item :label="$t('me.profile.nickname')"><el-input v-model="form.nickname" /></el-form-item>
          <el-form-item :label="$t('me.profile.phone')"><el-input v-model="form.phone" /></el-form-item>
          <el-form-item :label="$t('me.profile.email')"><el-input v-model="form.email" /></el-form-item>
          <el-form-item><el-button type="primary" @click="saveProfile">{{ $t('common.save') }}</el-button></el-form-item>
        </el-form>
      </el-tab-pane>
      <el-tab-pane :label="$t('admin.profile.passwordTab')">
        <el-form :model="pwd" label-width="120px" style="max-width:520px">
          <el-form-item :label="$t('me.password.oldPassword')"><el-input v-model="pwd.oldPassword" type="password" show-password /></el-form-item>
          <el-form-item :label="$t('me.password.newPassword')"><el-input v-model="pwd.newPassword" type="password" show-password /></el-form-item>
          <el-form-item :label="$t('me.password.confirmPassword')"><el-input v-model="pwd.confirm" type="password" show-password /></el-form-item>
          <el-form-item><el-button type="primary" @click="savePwd">{{ $t('admin.profile.changePwd') }}</el-button></el-form-item>
        </el-form>
      </el-tab-pane>
    </el-tabs>
  </el-card>
</template>

<script setup>
import { reactive } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import { auth } from '../../api/modules'
import { useUserStore } from '../../store/user'

const { t } = useI18n()
const store = useUserStore()
const form = reactive({ ...(store.user || {}) })
const pwd = reactive({ oldPassword: '', newPassword: '', confirm: '' })
async function saveProfile() {
  const r = await auth.updateProfile(form)
  store.setUser(r.data)
  ElMessage.success(t('common.saved'))
}
async function savePwd() {
  if (pwd.newPassword !== pwd.confirm) return ElMessage.warning(t('me.password.mismatch'))
  if (pwd.newPassword.length < 6) return ElMessage.warning(t('me.password.tooShort'))
  await auth.changePassword({ oldPassword: pwd.oldPassword, newPassword: pwd.newPassword })
  ElMessage.success(t('me.password.success')); pwd.oldPassword = ''; pwd.newPassword = ''; pwd.confirm = ''
}
</script>
