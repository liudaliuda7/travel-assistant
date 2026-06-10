<template>
  <el-card>
    <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:12px">
      <h3 style="margin:0">{{ $t('admin.scenicType.title') }}</h3>
      <div>
        <el-input v-model="kw" :placeholder="$t('admin.scenicType.searchPlaceholder')" style="width:200px" @keyup.enter="load" />
        <el-button type="primary" @click="load">{{ $t('common.query') }}</el-button>
        <el-button type="success" @click="openCreate">{{ $t('admin.scenicType.addBtn') }}</el-button>
      </div>
    </div>
    <el-table :data="list" stripe border>
      <el-table-column prop="id" label="ID" width="60" />
      <el-table-column prop="name" :label="$t('common.name')" width="160" />
      <el-table-column prop="description" :label="$t('common.description')" />
      <el-table-column prop="sortOrder" :label="$t('common.sortOrder')" width="80" />
      <el-table-column :label="$t('common.actions')" width="160">
        <template #default="{row}">
          <el-button size="small" @click="edit(row)">{{ $t('common.edit') }}</el-button>
          <el-button size="small" type="danger" @click="remove(row)">{{ $t('common.delete') }}</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-dialog v-model="showDlg" :title="form.id ? $t('common.edit') : $t('common.add')" width="460px">
      <el-form :model="form" label-width="80px">
        <el-form-item :label="$t('common.name')"><el-input v-model="form.name" /></el-form-item>
        <el-form-item :label="$t('common.description')"><el-input v-model="form.description" /></el-form-item>
        <el-form-item :label="$t('common.sortOrder')"><el-input-number v-model="form.sortOrder" :min="0" /></el-form-item>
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
const list = ref([]); const kw = ref(''); const showDlg = ref(false); const form = reactive({})
async function load() { list.value = (await admin.scenicType.list({ keyword: kw.value })).data }
function openCreate() { Object.assign(form, { id: null, name: '', description: '', sortOrder: 0 }); showDlg.value = true }
function edit(row) { Object.assign(form, row); showDlg.value = true }
async function submit() {
  if (!form.name) return ElMessage.warning(t('common.nameRequired'))
  await admin.scenicType.save(form); ElMessage.success(t('common.saved')); showDlg.value = false; load()
}
async function remove(row) {
  await ElMessageBox.confirm(t('common.deleteConfirm'), t('common.notice'), { type: 'warning' })
  await admin.scenicType.remove(row.id); ElMessage.success(t('common.deleted')); load()
}
onMounted(load)
</script>
