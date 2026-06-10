<template>
  <div class="login-bg" style="background:linear-gradient(135deg,#23304b 0%,#3b4d77 100%)">
    <div class="login-card">
      <div class="login-title">🛠 {{ $t('login.admin.title') }}</div>
      <div class="login-sub">{{ $t('login.admin.subtitle') }}</div>
      <el-form @submit.prevent="doLogin">
        <el-form-item>
          <el-input v-model="form.username" :placeholder="$t('login.admin.usernamePlaceholder')" size="large" />
        </el-form-item>
        <el-form-item>
          <el-input v-model="form.password" type="password" show-password :placeholder="$t('login.admin.passwordPlaceholder')" size="large" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" size="large" style="width:100%" :loading="loading" @click="doLogin">{{ $t('login.admin.loginBtn') }}</el-button>
        </el-form-item>
      </el-form>
      <div style="text-align:center;color:#999;font-size:12px">{{ $t('login.admin.defaultHint') }}</div>
      <div style="text-align:center;margin-top:14px;font-size:13px">
        <router-link to="/login" style="color:#409eff">{{ $t('login.admin.goUserLogin') }}</router-link>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import { useUserStore } from '../../store/user'

const { t } = useI18n()
const router = useRouter()
const store = useUserStore()
const loading = ref(false)
const form = reactive({ username: '', password: '' })
async function doLogin() {
  if (!form.username || !form.password) return ElMessage.warning(t('login.admin.fieldRequired'))
  loading.value = true
  try {
    await store.login({ ...form, role: 'ADMIN' })
    ElMessage.success(t('login.admin.loginSuccess'))
    router.push('/admin/dashboard')
  } finally { loading.value = false }
}
</script>
