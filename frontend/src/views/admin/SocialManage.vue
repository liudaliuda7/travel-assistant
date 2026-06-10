<template>
  <div>
    <h3 style="margin-bottom:16px">{{ $t('admin.social.title') }}</h3>
    <el-row :gutter="16" style="margin-bottom:20px">
      <el-col :span="8">
        <el-card shadow="hover">
          <el-statistic :title="$t('admin.social.totalRelations')" :value="stats.totalRelations || 0"/>
        </el-card>
      </el-col>
      <el-col :span="8">
        <el-card shadow="hover">
          <el-statistic :title="$t('admin.social.highFollowers')" :value="stats.highFollowerUsers || 0"/>
        </el-card>
      </el-col>
      <el-col :span="8">
        <el-card shadow="hover">
          <el-statistic :title="$t('admin.social.suspicious')" :value="stats.suspiciousCount || 0" :value-style="{color: stats.suspiciousCount > 0 ? '#f56c6c' : '#67c23a'}"/>
        </el-card>
      </el-col>
    </el-row>

    <el-tabs v-model="activeTab">
      <el-tab-pane :label="$t('admin.social.relationsTab')" name="relations">
        <el-table :data="relations" stripe border style="width:100%">
          <el-table-column prop="id" label="ID" width="60"/>
          <el-table-column :label="$t('admin.social.follower')" min-width="140">
            <template #default="{row}">{{ row.followerNickname }} ({{ row.followerUsername }})</template>
          </el-table-column>
          <el-table-column :label="$t('admin.social.following')" min-width="140">
            <template #default="{row}">{{ row.followingNickname }} ({{ row.followingUsername }})</template>
          </el-table-column>
          <el-table-column prop="createTime" :label="$t('admin.social.followTime')" width="180"/>
        </el-table>
      </el-tab-pane>
      <el-tab-pane :label="$t('admin.social.abnormalTab')" name="abnormal">
        <el-alert v-if="abnormalList.length === 0" :title="$t('admin.social.noAbnormal')" type="success" show-icon style="margin-bottom:16px"/>
        <el-table :data="abnormalList" stripe border style="width:100%">
          <el-table-column prop="userId" :label="$t('common.user') + 'ID'" width="80"/>
          <el-table-column prop="nickname" :label="$t('me.profile.nickname')" width="120"/>
          <el-table-column prop="username" :label="$t('me.profile.username')" width="120"/>
          <el-table-column prop="followerCount" :label="$t('admin.social.followerCount')" width="90"/>
          <el-table-column prop="followingCount" :label="$t('admin.social.followingCount')" width="90"/>
          <el-table-column prop="recent24hFollowers" :label="$t('admin.social.recent24hFollowers')" width="120"/>
          <el-table-column :label="$t('common.status')" width="100">
            <template #default="{row}">
              <el-tag :type="row.suspicious ? 'danger' : 'success'" size="small">
                {{ row.suspicious ? $t('admin.social.suspiciousTag') : $t('admin.social.normalTag') }}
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
