<template>
  <el-card>
    <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:12px">
      <h3 style="margin:0">{{ $t('admin.user.title') }}</h3>
      <div>
        <el-input v-model="kw" :placeholder="$t('admin.user.searchPlaceholder')" style="width:220px" @keyup.enter="load(1)" />
        <el-button type="primary" @click="load(1)">{{ $t('common.query') }}</el-button>
        <el-button type="success" @click="openCreate">{{ $t('admin.user.addBtn') }}</el-button>
      </div>
    </div>
    <el-table :data="list" stripe border>
      <el-table-column prop="id" label="ID" width="60" />
      <el-table-column prop="username" :label="$t('login.username')" />
      <el-table-column prop="nickname" :label="$t('admin.user.nickname')" />
      <el-table-column prop="phone" :label="$t('common.phone')" />
      <el-table-column prop="email" :label="$t('me.profile.email')" />
      <el-table-column prop="role" :label="$t('admin.user.role')" width="100">
        <template #default="{row}">
          <el-tag :type="row.role === 'ADMIN' ? 'danger' : ''">{{ row.role }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="status" :label="$t('common.status')" width="80">
        <template #default="{row}"><el-tag :type="row.status===1?'success':'info'">{{ row.status===1?$t('common.status.enabled'):$t('common.status.disabled') }}</el-tag></template>
      </el-table-column>
      <el-table-column :label="$t('common.actions')" width="160">
        <template #default="{row}">
          <el-button size="small" @click="edit(row)">{{ $t('common.edit') }}</el-button>
          <el-button size="small" type="danger" @click="remove(row)">{{ $t('common.delete') }}</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-pagination layout="prev, pager, next" :total="total" :page-size="size" :current-page="page" @current-change="load" style="margin-top:16px" />

    <el-dialog v-model="showDlg" :title="form.id ? $t('admin.user.editTitle') : $t('admin.user.addTitle')" width="500px">
      <el-form :model="form" label-width="80px">
        <el-form-item :label="$t('login.username')"><el-input v-model="form.username" :disabled="!!form.id" /></el-form-item>
        <el-form-item :label="$t('admin.user.nickname')"><el-input v-model="form.nickname" /></el-form-item>
        <el-form-item :label="$t('admin.user.password')"><el-input v-model="form.password" :placeholder="form.id ? $t('admin.user.pwdPlaceholder') : $t('admin.user.pwdDefault')" type="password" show-password /></el-form-item>
        <el-form-item :label="$t('admin.user.role')">
          <el-select v-model="form.role">
            <el-option :label="$t('admin.user.roleUser')" value="USER" />
            <el-option :label="$t('admin.user.roleAdmin')" value="ADMIN" />
          </el-select>
        </el-form-item>
        <el-form-item :label="$t('common.phone')"><el-input v-model="form.phone" /></el-form-item>
        <el-form-item :label="$t('me.profile.email')"><el-input v-model="form.email" /></el-form-item>
        <el-form-item :label="$t('common.status')">
          <el-select v-model="form.status">
            <el-option :label="$t('common.status.enabled')" :value="1" />
            <el-option :label="$t('common.status.disabled')" :value="0" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showDlg = false">{{ $t('common.cancel') }}</el-button>
        <el-button type="primary" @click="submit">{{ $t('common.save') }}</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup>
import { reactive, ref, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import { admin } from '../../api/modules'

const { t } = useI18n()
const list = ref([]); const total = ref(0); const page = ref(1); const size = 10
const kw = ref(''); const showDlg = ref(false)
const form = reactive({})
async function load(p = 1) {
  page.value = p
  const r = await admin.user.list({ page: p, size, keyword: kw.value })
  list.value = r.data.records; total.value = r.data.total
}
function openCreate() { Object.assign(form, { id: null, username: '', nickname: '', password: '', role: 'USER', phone: '', email: '', status: 1 }); showDlg.value = true }
function edit(row) { Object.assign(form, { ...row, password: '' }); showDlg.value = true }
async function submit() {
  if (!form.username) return ElMessage.warning(t('admin.user.usernameRequired'))
  await admin.user.save(form)
  ElMessage.success(t('common.saved')); showDlg.value = false; load(page.value)
}
async function remove(row) {
  await ElMessageBox.confirm(t('common.deleteConfirm'), t('common.notice'), { type: 'warning' })
  await admin.user.remove(row.id); ElMessage.success(t('common.deleted')); load(page.value)
}
onMounted(() => load(1))
</script>
