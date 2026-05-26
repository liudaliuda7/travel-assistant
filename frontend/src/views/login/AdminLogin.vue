<template>
  <div class="login-bg" style="background:linear-gradient(135deg,#23304b 0%,#3b4d77 100%)">
    <div class="login-card">
      <div class="login-title">🛠 后台管理</div>
      <div class="login-sub">仅限管理员账号登录</div>
      <el-form @submit.prevent="doLogin">
        <el-form-item>
          <el-input v-model="form.username" placeholder="管理员用户名" size="large" />
        </el-form-item>
        <el-form-item>
          <el-input v-model="form.password" type="password" show-password placeholder="密码" size="large" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" size="large" style="width:100%" :loading="loading" @click="doLogin">登 录</el-button>
        </el-form-item>
      </el-form>
      <div style="text-align:center;color:#999;font-size:12px">默认管理员：admin / 123456</div>
      <div style="text-align:center;margin-top:14px;font-size:13px">
        <router-link to="/login" style="color:#409eff">前往用户登录 →</router-link>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '../../store/user'
const router = useRouter()
const store = useUserStore()
const loading = ref(false)
const form = reactive({ username: '', password: '' })
async function doLogin() {
  if (!form.username || !form.password) return ElMessage.warning('请输入用户名和密码')
  loading.value = true
  try {
    await store.login({ ...form, role: 'ADMIN' })
    ElMessage.success('登录成功')
    router.push('/admin/dashboard')
  } finally { loading.value = false }
}
</script>
