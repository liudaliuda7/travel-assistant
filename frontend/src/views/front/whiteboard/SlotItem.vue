<template>
  <div class="slot-item" draggable="true" @dragstart="onDragStart">
    <img v-if="item.itemCover" :src="item.itemCover" class="item-img" />
    <div v-else class="item-img item-img-placeholder">
      <span>{{ typeLabel[0] }}</span>
    </div>
    <div class="item-info">
      <div class="item-name">{{ item.itemName }}</div>
      <el-tag size="small" :type="tagType">{{ typeLabel }}</el-tag>
    </div>
    <el-button class="item-remove" text type="danger" size="small" @click.stop="$emit('remove', item)">×</el-button>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'

const { t } = useI18n()

const props = defineProps({
  item: { type: Object, required: true }
})

defineEmits(['remove'])

const typeLabel = computed(() => {
  const map = { SCENIC: t('common.type.scenic'), HOTEL: t('common.type.hotel'), FOOD: t('common.type.food') }
  return map[props.item.itemType] || ''
})

const tagType = computed(() => {
  const map = { SCENIC: 'success', HOTEL: 'warning', FOOD: 'danger' }
  return map[props.item.itemType] || ''
})

function onDragStart(e) {
  e.dataTransfer.setData('application/json', JSON.stringify({
    source: 'slot',
    whiteboardItemId: props.item.id,
    version: props.item.version,
    itemType: props.item.itemType,
    itemId: props.item.itemId,
    itemName: props.item.itemName,
    itemCover: props.item.itemCover
  }))
  e.dataTransfer.effectAllowed = 'move'
}
</script>

<style scoped>
.slot-item {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 4px 6px;
  background: #fff;
  border: 1px solid #e4e7ed;
  border-radius: 4px;
  cursor: grab;
  transition: box-shadow 0.2s;
}
.slot-item:hover { box-shadow: 0 1px 4px rgba(0,0,0,0.1); }
.slot-item:active { cursor: grabbing; }
.item-img { width: 28px; height: 28px; border-radius: 3px; object-fit: cover; flex-shrink: 0; }
.item-img-placeholder { display: flex; align-items: center; justify-content: center; background: #e6f7ff; color: #409eff; font-size: 12px; font-weight: bold; }
.item-info { flex: 1; min-width: 0; display: flex; align-items: center; gap: 4px; }
.item-name { font-size: 12px; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.item-remove { font-size: 16px; padding: 2px; min-height: auto; }
</style>
