<template>
  <div class="time-slot" :class="{ 'drag-over': isDragOver }" @dragenter.prevent="onDragEnter" @dragover.prevent="onDragOver" @dragleave="onDragLeave" @drop="onDrop">
    <div class="slot-header">{{ slotLabel }}</div>
    <div class="slot-items">
      <SlotItem v-for="item in items" :key="item.id" :item="item" @remove="$emit('removeItem', $event)" />
      <div v-if="items.length === 0" class="slot-empty">{{ $t('room.whiteboard.dragToAdd') }}</div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import { useI18n } from 'vue-i18n'
import SlotItem from './SlotItem.vue'

const { t } = useI18n()

const props = defineProps({
  dayIndex: { type: Number, required: true },
  timeSlot: { type: String, required: true },
  items: { type: Array, default: () => [] }
})

const emit = defineEmits(['addItem', 'moveItem', 'removeItem'])

const isDragOver = ref(false)
let dragCounter = 0

const slotLabel = computed(() => {
  const map = { MORNING: t('common.morning'), AFTERNOON: t('common.afternoon'), EVENING: t('common.evening') }
  return map[props.timeSlot] || props.timeSlot
})

function onDragEnter(e) {
  dragCounter++
  isDragOver.value = true
}

function onDragOver(e) {
  e.dataTransfer.dropEffect = 'copy'
}

function onDragLeave() {
  dragCounter--
  if (dragCounter <= 0) {
    dragCounter = 0
    isDragOver.value = false
  }
}

function onDrop(e) {
  e.preventDefault()
  dragCounter = 0
  isDragOver.value = false
  try {
    const data = JSON.parse(e.dataTransfer.getData('application/json'))
    if (data.source === 'library') {
      emit('addItem', {
        dayIndex: props.dayIndex,
        timeSlot: props.timeSlot,
        itemType: data.itemType,
        itemId: data.itemId,
        itemName: data.itemName,
        itemCover: data.itemCover,
        sortOrder: props.items.length
      })
    } else if (data.source === 'slot') {
      emit('moveItem', {
        whiteboardItemId: data.whiteboardItemId,
        version: data.version,
        dayIndex: props.dayIndex,
        timeSlot: props.timeSlot,
        sortOrder: props.items.length
      })
    }
  } catch (err) {
    // ignore invalid drag data
  }
}
</script>

<style scoped>
.time-slot {
  min-height: 60px;
  border: 1px dashed #dcdfe6;
  border-radius: 6px;
  padding: 6px;
  transition: all 0.2s;
  background: #fafafa;
}
.time-slot.drag-over {
  border-color: #409eff;
  background: #ecf5ff;
}
.slot-header { font-size: 12px; color: #666; font-weight: 500; margin-bottom: 4px; }
.slot-items { display: flex; flex-direction: column; gap: 4px; }
.slot-empty { font-size: 12px; color: #c0c4cc; text-align: center; padding: 8px 0; }
</style>
