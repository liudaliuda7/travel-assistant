<template>
  <div>
    <h2>{{ $t('admin.dashboard.title') }}</h2>
    <el-row :gutter="16">
      <el-col :span="6" v-for="card in cards" :key="card.label">
        <el-card>
          <div style="font-size:13px;color:#999">{{ card.label }}</div>
          <div style="font-size:28px;font-weight:700;color:#409eff;margin-top:6px">{{ stats[card.key] || 0 }}</div>
        </el-card>
      </el-col>
    </el-row>
    <el-card style="margin-top:16px">
      <h3>{{ $t('admin.dashboard.welcome') }}</h3>
      <p>{{ $t('admin.dashboard.currentUser') }}<b>{{ store.user?.username }}</b>（{{ store.user?.role }}）</p>
      <p>{{ $t('admin.dashboard.description') }}</p>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { admin } from '../../api/modules'
import { useUserStore } from '../../store/user'

const { t } = useI18n()
const store = useUserStore()
const stats = ref({})
const cards = [
  { key: 'userCount', label: t('admin.dashboard.users') },
  { key: 'scenicCount', label: t('admin.dashboard.scenics') },
  { key: 'hotelCount', label: t('admin.dashboard.hotels') },
  { key: 'routeCount', label: t('admin.dashboard.routes') },
  { key: 'foodCount', label: t('admin.dashboard.foods') },
  { key: 'ticketOrderCount', label: t('admin.dashboard.ticketOrders') },
  { key: 'hotelOrderCount', label: t('admin.dashboard.hotelOrders') },
  { key: 'shareCount', label: t('admin.dashboard.shares') }
]
onMounted(async () => { stats.value = (await admin.dashboard()).data })
</script>
