<template>
  <el-card>
    <h3>{{ $t('me.password.title') }}</h3>
    <el-form :model="form" label-width="120px" style="max-width:520px">
      <el-form-item :label="$t('me.password.oldPassword')"><el-input v-model="form.oldPassword" type="password" show-password /></el-form-item>
      <el-form-item :label="$t('me.password.newPassword')"><el-input v-model="form.newPassword" type="password" show-password /></el-form-item>
      <el-form-item :label="$t('me.password.confirmPassword')"><el-input v-model="form.confirm" type="password" show-password /></el-form-item>
      <el-form-item><el-button type="primary" @click="save">{{ $t('common.submit') }}</el-button></el-form-item>
    </el-form>
  </el-card>
</template>

<script setup>
import { reactive } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import { auth } from '../../../api/modules'

const { t } = useI18n()
const form = reactive({ oldPassword: '', newPassword: '', confirm: '' })
async function save() {
  if (form.newPassword !== form.confirm) return ElMessage.warning(t('me.password.mismatch'))
  if (form.newPassword.length < 6) return ElMessage.warning(t('me.password.tooShort'))
  await auth.changePassword({ oldPassword: form.oldPassword, newPassword: form.newPassword })
  ElMessage.success(t('me.password.success'))
  form.oldPassword = ''; form.newPassword = ''; form.confirm = ''
}
</script>
