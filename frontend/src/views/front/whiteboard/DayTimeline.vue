<template>
  <div class="day-timeline">
    <div class="day-header">{{ $t('room.whiteboard.dayN', { n: dayIndex + 1 }) }}</div>
    <TimeSlot
      v-for="slot in slots"
      :key="slot"
      :day-index="dayIndex"
      :time-slot="slot"
      :items="getSlotItems(slot)"
      @add-item="$emit('addItem', $event)"
      @move-item="$emit('moveItem', $event)"
      @remove-item="$emit('removeItem', $event)"
    />
  </div>
</template>

<script setup>
import TimeSlot from './TimeSlot.vue'

const props = defineProps({
  dayIndex: { type: Number, required: true },
  items: { type: Array, default: () => [] }
})

defineEmits(['addItem', 'moveItem', 'removeItem'])

const slots = ['MORNING', 'AFTERNOON', 'EVENING']

function getSlotItems(timeSlot) {
  return props.items
    .filter(i => i.timeSlot === timeSlot)
    .sort((a, b) => (a.sortOrder || 0) - (b.sortOrder || 0))
}
</script>

<style scoped>
.day-timeline {
  min-width: 200px;
  border: 1px solid #e4e7ed;
  border-radius: 8px;
  padding: 10px;
  display: flex;
  flex-direction: column;
  gap: 8px;
  background: #fff;
}
.day-header {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
  text-align: center;
  padding-bottom: 6px;
  border-bottom: 1px solid #e4e7ed;
}
</style>
