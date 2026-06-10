<template>
  <el-card>
    <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:12px">
      <h3 style="margin:0">{{ $t('admin.route.title') }}</h3>
      <div>
        <el-input v-model="kw" :placeholder="$t('admin.route.searchPlaceholder')" style="width:200px" @keyup.enter="load(1)" />
        <el-button type="primary" @click="load(1)">{{ $t('common.query') }}</el-button>
        <el-button type="success" @click="openCreate">{{ $t('admin.route.addBtn') }}</el-button>
      </div>
    </div>
    <el-table :data="list" stripe border>
      <el-table-column prop="id" label="ID" width="60" />
      <el-table-column :label="$t('common.cover')" width="100"><template #default="{row}"><img :src="row.cover" style="width:80px;height:50px;object-fit:cover" /></template></el-table-column>
      <el-table-column prop="title" :label="$t('common.title')" />
      <el-table-column prop="city" :label="$t('common.city')" width="100" />
      <el-table-column prop="days" :label="$t('common.days')" width="80" />
      <el-table-column prop="price" :label="$t('common.price')" width="100"><template #default="{row}">¥{{ row.price }}</template></el-table-column>
      <el-table-column prop="rating" :label="$t('common.rating')" width="80" />
      <el-table-column :label="$t('common.actions')" width="160">
        <template #default="{row}">
          <el-button size="small" @click="edit(row)">{{ $t('common.edit') }}</el-button>
          <el-button size="small" type="danger" @click="remove(row)">{{ $t('common.delete') }}</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-pagination layout="prev, pager, next" :total="total" :page-size="size" :current-page="page" @current-change="load" style="margin-top:16px" />
    <el-dialog v-model="showDlg" :title="form.id ? $t('common.edit') : $t('common.add')" width="600px">
      <el-form :model="form" label-width="80px">
        <el-form-item :label="$t('common.title')"><el-input v-model="form.title" /></el-form-item>
        <el-form-item :label="$t('common.city')"><el-input v-model="form.city" /></el-form-item>
        <el-form-item :label="$t('common.days')"><el-input-number v-model="form.days" :min="1" /></el-form-item>
        <el-form-item :label="$t('common.price')"><el-input-number v-model="form.price" :min="0" /></el-form-item>
        <el-form-item :label="$t('common.cover')"><el-input v-model="form.cover" /></el-form-item>
        <el-form-item :label="$t('common.rating')"><el-input-number v-model="form.rating" :min="0" :max="5" :precision="1" :step="0.1" /></el-form-item>
        <el-form-item :label="$t('common.description')"><el-input v-model="form.description" type="textarea" :rows="3" /></el-form-item>
        <el-form-item :label="$t('common.detail')"><el-input v-model="form.detail" type="textarea" :rows="4" /></el-form-item>
        <el-form-item :label="$t('common.status')"><el-select v-model="form.status"><el-option :label="$t('common.status.online')" :value="1" /><el-option :label="$t('common.status.offline')" :value="0" /></el-select></el-form-item>
      </el-form>
      <template #footer><el-button @click="showDlg=false">{{ $t('common.cancel') }}</el-button><el-button type="primary" @click="submit">{{ $t('common.save') }}</el-button></template>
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
const kw = ref(''); const showDlg = ref(false); const form = reactive({})
async function load(p = 1) { page.value = p; const r = await admin.route.list({ page: p, size, keyword: kw.value }); list.value = r.data.records; total.value = r.data.total }
function openCreate() { Object.assign(form, { id: null, title: '', city: '', days: 3, price: 1000, cover: 'https://picsum.photos/seed/r/600/400', rating: 4.5, description: '', detail: '', status: 1 }); showDlg.value = true }
function edit(row) { Object.assign(form, row); showDlg.value = true }
async function submit() { if (!form.title) return ElMessage.warning(t('common.titleRequired')); await admin.route.save(form); ElMessage.success(t('common.saved')); showDlg.value = false; load(page.value) }
async function remove(row) { await ElMessageBox.confirm(t('common.deleteConfirm'), t('common.notice'), { type: 'warning' }); await admin.route.remove(row.id); ElMessage.success(t('common.deleted')); load(page.value) }
onMounted(() => load(1))
</script>
