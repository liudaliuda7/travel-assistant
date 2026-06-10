<template>
  <div class="login-bg">
    <div class="login-card">
      <div class="login-title">🌏 {{ $t('login.title') }}</div>
      <div class="login-sub">{{ tab === 'login' ? $t('login.subtitle.login') : $t('login.subtitle.register') }}</div>
      <el-tabs v-model="tab" stretch>
        <el-tab-pane :label="$t('login.tab.login')" name="login">
          <el-form @submit.prevent="doLogin">
            <el-form-item>
              <el-input v-model="loginForm.username" :placeholder="$t('login.username')" size="large" />
            </el-form-item>
            <el-form-item>
              <el-input v-model="loginForm.password" type="password" show-password :placeholder="$t('login.password')" size="large" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" size="large" style="width:100%" :loading="loading" @click="doLogin">{{ $t('login.loginBtn') }}</el-button>
            </el-form-item>
          </el-form>
          <div style="text-align:center;color:#999;font-size:12px">
            {{ $t('login.demoHint') }}
          </div>
          <div style="text-align:center;margin-top:14px;font-size:13px">
            <router-link to="/admin/login" style="color:#409eff">{{ $t('login.goAdmin') }}</router-link>
          </div>
        </el-tab-pane>
        <el-tab-pane :label="$t('login.tab.register')" name="register">
          <el-form @submit.prevent="doRegister">
            <el-form-item>
              <el-input v-model="regForm.username" :placeholder="$t('login.usernamePlaceholder')" size="large" />
            </el-form-item>
            <el-form-item>
              <el-input v-model="regForm.password" type="password" show-password :placeholder="$t('login.passwordPlaceholder')" size="large" />
            </el-form-item>
            <el-form-item>
              <el-input v-model="regForm.nickname" :placeholder="$t('login.nicknamePlaceholder')" size="large" />
            </el-form-item>
            <el-form-item>
              <el-input v-model="regForm.phone" :placeholder="$t('login.phonePlaceholder')" size="large" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" size="large" style="width:100%" :loading="loading" @click="doRegister">{{ $t('login.registerBtn') }}</el-button>
            </el-form-item>
          </el-form>
        </el-tab-pane>
      </el-tabs>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useI18n } from 'vue-i18n'
import { useUserStore } from '../../store/user'
import { auth } from '../../api/modules'

const { t } = useI18n()
const route = useRoute()
const router = useRouter()
const store = useUserStore()
const tab = ref('login')
const loading = ref(false)
const loginForm = reactive({ username: '', password: '' })
const regForm = reactive({ username: '', password: '', nickname: '', phone: '' })

onMounted(() => {
  if (route.query.tab === 'register') tab.value = 'register'
})

async function doLogin() {
  if (!loginForm.username || !loginForm.password) return ElMessage.warning(t('login.usernameAndPwdRequired'))
  loading.value = true
  try {
    await store.login({ ...loginForm, role: 'USER' })
    ElMessage.success(t('login.loginSuccess'))
    const redirect = route.query.redirect || '/front/home'
    router.push(redirect)
  } finally { loading.value = false }
}

async function doRegister() {
  if (!regForm.username || !regForm.password) return ElMessage.warning(t('login.fillRequired'))
  loading.value = true
  try {
    await auth.register(regForm)
    ElMessage.success(t('login.registerSuccess'))
    tab.value = 'login'
    loginForm.username = regForm.username
    loginForm.password = regForm.password
  } finally { loading.value = false }
}
</script>
