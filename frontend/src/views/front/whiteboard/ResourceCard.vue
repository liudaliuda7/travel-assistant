<template>
  <div class="resource-card" draggable="true" @dragstart="onDragStart">
    <img v-if="item.cover" :src="item.cover" class="card-img" />
    <div v-else class="card-img card-img-placeholder">{{ item.name?.[0] }}</div>
    <div class="card-info">
      <div class="card-name">{{ item.name }}</div>
      <div class="card-meta">
        <span v-if="item.city">{{ item.city }}</span>
        <span v-if="price" class="card-price">¥{{ price }}</span>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  item: { type: Object, required: true },
  type: { type: String, required: true }
})

const price = computed(() => {
  if (props.type === 'SCENIC') return props.item.ticketPrice
  if (props.type === 'HOTEL') return props.item.price
  if (props.type === 'FOOD') return props.item.price
  return null
})

function onDragStart(e) {
  e.dataTransfer.setData('application/json', JSON.stringify({
    source: 'library',
    itemType: props.type,
    itemId: props.item.id,
    itemName: props.item.name,
    itemCover: props.item.cover || ''
  }))
  e.dataTransfer.effectAllowed = 'copy'
}
</script>

<style scoped>
.resource-card {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 8px;
  border-radius: 6px;
  cursor: grab;
  border: 1px solid #e4e7ed;
  background: #fff;
  transition: box-shadow 0.2s;
}
.resource-card:hover { box-shadow: 0 2px 8px rgba(0,0,0,0.1); }
.resource-card:active { cursor: grabbing; }
.card-img { width: 40px; height: 40px; border-radius: 4px; object-fit: cover; flex-shrink: 0; }
.card-img-placeholder { display: flex; align-items: center; justify-content: center; background: #409eff; color: #fff; font-size: 16px; font-weight: bold; }
.card-info { flex: 1; min-width: 0; }
.card-name { font-size: 13px; font-weight: 500; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.card-meta { font-size: 11px; color: #999; display: flex; gap: 6px; }
.card-price { color: #f56c6c; font-weight: 500; }
</style>
