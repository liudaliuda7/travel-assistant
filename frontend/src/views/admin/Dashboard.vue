<template>
  <div>
    <h2>系统概览</h2>
    <el-row :gutter="16">
      <el-col :span="6" v-for="card in cards" :key="card.label">
        <el-card>
          <div style="font-size:13px;color:#999">{{ card.label }}</div>
          <div style="font-size:28px;font-weight:700;color:#409eff;margin-top:6px">{{ stats[card.key] || 0 }}</div>
        </el-card>
      </el-col>
    </el-row>
    <el-card style="margin-top:16px">
      <h3>欢迎使用智能旅游助手后台</h3>
      <p>当前账号：<b>{{ store.user?.username }}</b>（{{ store.user?.role }}）</p>
      <p>左侧菜单提供完整的内容管理与订单管理能力。</p>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { admin } from '../../api/modules'
import { useUserStore } from '../../store/user'
const store = useUserStore()
const stats = ref({})
const cards = [
  { key: 'userCount', label: '用户' },
  { key: 'scenicCount', label: '景点' },
  { key: 'hotelCount', label: '酒店' },
  { key: 'routeCount', label: '路线' },
  { key: 'foodCount', label: '美食' },
  { key: 'ticketOrderCount', label: '门票订单' },
  { key: 'hotelOrderCount', label: '酒店订单' },
  { key: 'shareCount', label: '旅游分享' }
]
onMounted(async () => { stats.value = (await admin.dashboard()).data })
</script>
