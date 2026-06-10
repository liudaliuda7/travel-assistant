<template>
  <el-card>
    <div style="display:flex;justify-content:space-between;align-items:center">
      <h3 style="margin:0">{{ $t('me.notes.title') }}</h3>
      <el-button type="primary" @click="showDlg = true">{{ $t('me.notes.publishBtn') }}</el-button>
    </div>
    <el-table :data="list" stripe style="margin-top:12px">
      <el-table-column prop="title" :label="$t('common.title')" />
      <el-table-column prop="city" :label="$t('common.city')" width="120" />
      <el-table-column :label="$t('common.status')" width="110">
        <template #default="{row}">
          <el-tag v-if="row.auditStatus === 1" type="success">{{ $t('common.status.approved') }}</el-tag>
          <el-tag v-else-if="row.auditStatus === 2" type="danger">{{ $t('common.status.rejected') }}</el-tag>
          <el-tag v-else type="warning">{{ $t('common.status.pending') }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="likeCount" :label="$t('common.likes')" width="80" />
      <el-table-column prop="viewCount" :label="$t('common.views')" width="80" />
      <el-table-column :label="$t('common.actions')" width="120">
        <template #default="{row}">
          <el-button size="small" type="danger" @click="remove(row)">{{ $t('common.delete') }}</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-dialog v-model="showDlg" :title="$t('me.notes.dialogTitle')" width="600px">
      <el-form :model="form" label-width="80px">
        <el-form-item :label="$t('common.title')"><el-input v-model="form.title" /></el-form-item>
        <el-form-item :label="$t('common.city')"><el-input v-model="form.city" /></el-form-item>
        <el-form-item :label="$t('common.cover')"><el-input v-model="form.cover" :placeholder="$t('me.notes.coverPlaceholder')" /></el-form-item>
        <el-form-item :label="$t('common.content')"><el-input v-model="form.content" type="textarea" :rows="8" maxlength="5000" show-word-limit /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showDlg = false">{{ $t('common.cancel') }}</el-button>
        <el-button type="primary" @click="submit">{{ $t('common.publish') }}</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup>
import { reactive, ref, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import { user } from '../../../api/modules'

const { t } = useI18n()
const list = ref([]); const showDlg = ref(false)
const form = reactive({ title: '', city: '', cover: '', content: '' })
async function load() { list.value = (await user.myNotes()).data }
async function submit() {
  if (!form.title) return ElMessage.warning(t('common.titleRequired'))
  await user.publishNote(form)
  ElMessage.success(t('me.notes.submitSuccess'))
  showDlg.value = false
  Object.assign(form, { title: '', city: '', cover: '', content: '' })
  load()
}
async function remove(row) {
  await ElMessageBox.confirm(t('me.notes.deleteConfirm'), t('common.notice'), { type: 'warning' })
  await user.deleteNote(row.id)
  ElMessage.success(t('common.deleteSuccess')); load()
}
onMounted(load)
</script>
