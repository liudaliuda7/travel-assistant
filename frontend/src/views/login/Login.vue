<template>
  <div class="login-bg">
    <div class="login-card">
      <div class="login-title">🌏 智能旅游助手</div>
      <div class="login-sub">{{ tab === 'login' ? '欢迎回来，请登录您的账号' : '快速注册，开启旅程' }}</div>
      <el-tabs v-model="tab" stretch>
        <el-tab-pane label="登录" name="login">
          <el-form @submit.prevent="doLogin">
            <el-form-item>
              <el-input v-model="loginForm.username" placeholder="用户名" size="large" />
            </el-form-item>
            <el-form-item>
              <el-input v-model="loginForm.password" type="password" show-password placeholder="密码" size="large" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" size="large" style="width:100%" :loading="loading" @click="doLogin">登 录</el-button>
            </el-form-item>
          </el-form>
          <div style="text-align:center;color:#999;font-size:12px">
            演示账号：user / 123456 &nbsp;·&nbsp; alice / 123456
          </div>
          <div style="text-align:center;margin-top:14px;font-size:13px">
            <router-link to="/admin/login" style="color:#409eff">前往后台管理 →</router-link>
          </div>
        </el-tab-pane>
        <el-tab-pane label="注册" name="register">
          <el-form @submit.prevent="doRegister">
            <el-form-item>
              <el-input v-model="regForm.username" placeholder="用户名(4-20位)" size="large" />
            </el-form-item>
            <el-form-item>
              <el-input v-model="regForm.password" type="password" show-password placeholder="密码(≥6位)" size="large" />
            </el-form-item>
            <el-form-item>
              <el-input v-model="regForm.nickname" placeholder="昵称(可选)" size="large" />
            </el-form-item>
            <el-form-item>
              <el-input v-model="regForm.phone" placeholder="手机号(可选)" size="large" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" size="large" style="width:100%" :loading="loading" @click="doRegister">注 册</el-button>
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
import { useUserStore } from '../../store/user'
import { auth } from '../../api/modules'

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
  if (!loginForm.username || !loginForm.password) return ElMessage.warning('请输入用户名和密码')
  loading.value = true
  try {
    await store.login({ ...loginForm, role: 'USER' })
    ElMessage.success('登录成功')
    const redirect = route.query.redirect || '/front/home'
    router.push(redirect)
  } finally { loading.value = false }
}

async function doRegister() {
  if (!regForm.username || !regForm.password) return ElMessage.warning('请填写用户名和密码')
  loading.value = true
  try {
    await auth.register(regForm)
    ElMessage.success('注册成功，请登录')
    tab.value = 'login'
    loginForm.username = regForm.username
    loginForm.password = regForm.password
  } finally { loading.value = false }
}
</script>
