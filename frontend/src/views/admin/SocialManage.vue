<template>
  <div>
    <h3 style="margin-bottom:16px">社交管理</h3>
    <el-row :gutter="16" style="margin-bottom:20px">
      <el-col :span="8">
        <el-card shadow="hover">
          <el-statistic title="总关注关系" :value="stats.totalRelations || 0"/>
        </el-card>
      </el-col>
      <el-col :span="8">
        <el-card shadow="hover">
          <el-statistic title="高粉丝用户" :value="stats.highFollowerUsers || 0"/>
        </el-card>
      </el-col>
      <el-col :span="8">
        <el-card shadow="hover">
          <el-statistic title="异常刷粉嫌疑" :value="stats.suspiciousCount || 0" :value-style="{color: stats.suspiciousCount > 0 ? '#f56c6c' : '#67c23a'}"/>
        </el-card>
      </el-col>
    </el-row>

    <el-tabs v-model="activeTab">
      <el-tab-pane label="关注关系图谱" name="relations">
        <el-table :data="relations" stripe border style="width:100%">
          <el-table-column prop="id" label="ID" width="60"/>
          <el-table-column label="关注者" min-width="140">
            <template #default="{row}">{{ row.followerNickname }} ({{ row.followerUsername }})</template>
          </el-table-column>
          <el-table-column label="被关注者" min-width="140">
            <template #default="{row}">{{ row.followingNickname }} ({{ row.followingUsername }})</template>
          </el-table-column>
          <el-table-column prop="createTime" label="关注时间" width="180"/>
        </el-table>
      </el-tab-pane>
      <el-tab-pane label="异常刷粉检测" name="abnormal">
        <el-alert v-if="abnormalList.length === 0" title="暂无异常用户" type="success" show-icon style="margin-bottom:16px"/>
        <el-table :data="abnormalList" stripe border style="width:100%">
          <el-table-column prop="userId" label="用户ID" width="80"/>
          <el-table-column prop="nickname" label="昵称" width="120"/>
          <el-table-column prop="username" label="用户名" width="120"/>
          <el-table-column prop="followerCount" label="粉丝数" width="90"/>
          <el-table-column prop="followingCount" label="关注数" width="90"/>
          <el-table-column prop="recent24hFollowers" label="24h新增粉丝" width="120"/>
          <el-table-column label="状态" width="100">
            <template #default="{row}">
              <el-tag :type="row.suspicious ? 'danger' : 'success'" size="small">
                {{ row.suspicious ? '疑似刷粉' : '正常' }}
              </el-tag>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { admin } from '../../api/modules'

const activeTab = ref('relations')
const relations = ref([])
const abnormalList = ref([])
const stats = ref({})

onMounted(loadData)

async function loadData() {
  const [r1, r2, r3] = await Promise.all([
    admin.social.relations(),
    admin.social.abnormal(),
    admin.social.stats()
  ])
  relations.value = r1.data || []
  abnormalList.value = r2.data || []
  stats.value = r3.data || {}
}
</script>
