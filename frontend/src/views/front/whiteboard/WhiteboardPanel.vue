<template>
  <div class="whiteboard-panel">
    <div class="whiteboard-toolbar">
      <span class="toolbar-label">{{ $t('room.whiteboard.daysLabel') }}</span>
      <el-input-number v-model="days" :min="1" :max="14" size="small" />
      <el-button size="small" @click="loadWhiteboard" :loading="loading">{{ $t('common.refresh') }}</el-button>
      <div style="flex:1"></div>
      <el-dropdown @command="handleExport" trigger="click">
        <el-button size="small" type="success">
          {{ $t('common.export') }} <el-icon style="margin-left:4px"><Download /></el-icon>
        </el-button>
        <template #dropdown>
          <el-dropdown-menu>
            <el-dropdown-item command="png">{{ $t('room.whiteboard.exportPng') }}</el-dropdown-item>
            <el-dropdown-item command="pdf">{{ $t('room.whiteboard.exportPdf') }}</el-dropdown-item>
          </el-dropdown-menu>
        </template>
      </el-dropdown>
    </div>
    <div class="whiteboard-body">
      <div class="whiteboard-left">
        <ResourceLibrary />
      </div>
      <div class="whiteboard-right" ref="whiteboardContentRef">
        <div class="timeline-scroll">
          <DayTimeline
            v-for="d in days"
            :key="d - 1"
            :day-index="d - 1"
            :items="getDayItems(d - 1)"
            @add-item="handleAdd"
            @move-item="handleMove"
            @remove-item="handleRemove"
          />
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { room } from '../../../api/modules'
import { ElMessage } from 'element-plus'
import { Download } from '@element-plus/icons-vue'
import html2canvas from 'html2canvas'
import { jsPDF } from 'jspdf'
import ResourceLibrary from './ResourceLibrary.vue'
import DayTimeline from './DayTimeline.vue'

const { t } = useI18n()

const props = defineProps({
  code: { type: String, required: true }
})

const emit = defineEmits(['wsMessage'])

const days = ref(1)
const items = ref([])
const loading = ref(false)
const whiteboardContentRef = ref(null)

async function loadWhiteboard() {
  loading.value = true
  try {
    const res = await room.whiteboard(props.code)
    items.value = res.data || []
    if (items.value.length > 0) {
      const maxDay = items.value.reduce((max, i) => Math.max(max, i.dayIndex), 0)
      days.value = maxDay + 1
    }
  } catch (e) {
    // ignore
  } finally {
    loading.value = false
  }
}

function getDayItems(dayIndex) {
  return items.value.filter(i => i.dayIndex === dayIndex)
}

async function handleAdd(data) {
  try {
    const res = await room.whiteboardAdd(props.code, data)
    items.value.push(res.data)
  } catch (e) {
    ElMessage.error(t('room.whiteboard.addFailed'))
  }
}

async function handleMove(data) {
  const { whiteboardItemId, version, dayIndex, timeSlot, sortOrder } = data
  const idx = items.value.findIndex(i => i.id === whiteboardItemId)
  if (idx === -1) return

  const oldItem = { ...items.value[idx] }
  items.value[idx] = { ...items.value[idx], dayIndex, timeSlot, sortOrder }

  try {
    const res = await room.whiteboardMove(props.code, whiteboardItemId, { dayIndex, timeSlot, sortOrder, version })
    items.value[idx] = res.data
  } catch (e) {
    if (e.response && e.response.data && e.response.data.code === 409) {
      ElMessage.warning(t('room.whiteboard.conflict'))
      items.value[idx] = oldItem
      await loadWhiteboard()
    } else {
      items.value[idx] = oldItem
      ElMessage.error(t('room.whiteboard.moveFailed'))
    }
  }
}

async function handleRemove(item) {
  const idx = items.value.findIndex(i => i.id === item.id)
  if (idx === -1) return

  items.value.splice(idx, 1)
  try {
    await room.whiteboardRemove(props.code, item.id)
  } catch (e) {
    items.value.splice(idx, 0, item)
    ElMessage.error(t('room.whiteboard.removeFailed'))
  }
}

function applyRemoteUpdate(message) {
  const { action } = message
  if (action === 'ADD') {
    const exists = items.value.find(i => i.id === message.item.id)
    if (!exists) items.value.push(message.item)
  } else if (action === 'REMOVE') {
    const idx = items.value.findIndex(i => i.id === message.item.id)
    if (idx !== -1) items.value.splice(idx, 1)
  } else if (action === 'MOVE') {
    const idx = items.value.findIndex(i => i.id === message.item.id)
    if (idx !== -1) {
      items.value[idx] = message.item
    }
  } else if (action === 'IMPORT') {
    const imported = message.items || []
    for (const it of imported) {
      const exists = items.value.find(i => i.id === it.id)
      if (!exists) items.value.push(it)
    }
    const targetDays = message.days || 0
    const maxDay = items.value.reduce((max, i) => Math.max(max, i.dayIndex), 0)
    days.value = Math.max(maxDay + 1, targetDays, days.value)
  }
}

async function handleExport(format) {
  if (!whiteboardContentRef.value) return
  ElMessage.info(format === 'png' ? t('room.whiteboard.generatingPng') : t('room.whiteboard.generatingPdf'))
  try {
    const canvas = await html2canvas(whiteboardContentRef.value, {
      useCORS: true,
      allowTaint: true,
      scale: 2,
      backgroundColor: '#ffffff'
    })
    if (format === 'png') {
      const link = document.createElement('a')
      link.download = t('room.whiteboard.fileNamePng')
      link.href = canvas.toDataURL('image/png')
      link.click()
      ElMessage.success(t('room.whiteboard.exportPngSuccess'))
    } else {
      const imgData = canvas.toDataURL('image/png')
      const imgWidth = canvas.width
      const imgHeight = canvas.height
      const orientation = imgWidth > imgHeight ? 'l' : 'p'
      const pdf = new jsPDF(orientation, 'px', [imgWidth, imgHeight])
      pdf.addImage(imgData, 'PNG', 0, 0, imgWidth, imgHeight)
      pdf.save(t('room.whiteboard.fileNamePdf'))
      ElMessage.success(t('room.whiteboard.exportPdfSuccess'))
    }
  } catch (e) {
    ElMessage.error(t('room.whiteboard.exportFailed'))
  }
}

defineExpose({ loadWhiteboard, applyRemoteUpdate })

onMounted(() => {
  loadWhiteboard()
})
</script>

<style scoped>
.whiteboard-panel { display: flex; flex-direction: column; height: 100%; }
.whiteboard-toolbar { display: flex; align-items: center; gap: 10px; padding: 10px 12px; border-bottom: 1px solid #e4e7ed; }
.toolbar-label { font-size: 13px; color: #606266; }
.whiteboard-body { flex: 1; display: flex; overflow: hidden; }
.whiteboard-left { width: 260px; border-right: 1px solid #e4e7ed; overflow-y: auto; display: flex; flex-direction: column; }
.whiteboard-right { flex: 1; overflow: hidden; padding: 12px; }
.timeline-scroll { display: flex; gap: 12px; overflow-x: auto; height: 100%; padding-bottom: 8px; }
</style>
