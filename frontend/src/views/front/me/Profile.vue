<template>
  <el-card>
    <h3>{{ $t('me.profile') }}</h3>
    <el-form :model="form" label-width="100px" style="max-width:520px">
      <el-form-item :label="$t('me.profile.username')"><el-input v-model="form.username" disabled /></el-form-item>
      <el-form-item :label="$t('me.profile.nickname')"><el-input v-model="form.nickname" /></el-form-item>
      <el-form-item :label="$t('me.profile.phone')"><el-input v-model="form.phone" /></el-form-item>
      <el-form-item :label="$t('me.profile.email')"><el-input v-model="form.email" /></el-form-item>
      <el-form-item><el-button type="primary" @click="save">{{ $t('me.profile.saveBtn') }}</el-button></el-form-item>
    </el-form>
  </el-card>
</template>

<script setup>
import { reactive } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import { auth } from '../../../api/modules'
import { useUserStore } from '../../../store/user'

const { t } = useI18n()
const store = useUserStore()
const form = reactive({ ...(store.user || {}) })
async function save() {
  const res = await auth.updateProfile(form)
  store.setUser(res.data)
  ElMessage.success(t('common.saveSuccess'))
}
</script>
