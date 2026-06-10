<template>
  <div>
    <div class="section-title">{{ $t('me.follows.title') }}</div>
    <el-tabs v-model="activeTab">
      <el-tab-pane :label="$t('me.follows.followingTab')" name="following">
        <el-row :gutter="12">
          <el-col :span="24" v-if="followingList.length === 0">
            <el-empty :description="$t('me.follows.emptyFollowing')" />
          </el-col>
          <el-col :span="12" v-for="item in followingList" :key="item.userId" style="margin-bottom:12px">
            <el-card shadow="hover" class="user-card" @click="goProfile(item.userId)">
              <div class="user-info">
                <el-avatar :size="48" :src="item.avatar || 'https://picsum.photos/seed/avatar/100/100'"/>
                <div class="info-text">
                  <div class="nick">{{ item.nickname || item.username }}</div>
                  <el-tag v-if="item.mutual" size="small" type="success">{{ $t('me.follows.mutual') }}</el-tag>
                  <el-tag v-else size="small" type="info">{{ $t('me.follows.following') }}</el-tag>
                </div>
                <el-button size="small" type="danger" plain @click.stop="doUnfollow(item)">{{ $t('me.follows.unfollow') }}</el-button>
              </div>
            </el-card>
          </el-col>
        </el-row>
      </el-tab-pane>
      <el-tab-pane :label="$t('me.follows.followersTab')" name="followers">
        <el-row :gutter="12">
          <el-col :span="24" v-if="followerList.length === 0">
            <el-empty :description="$t('me.follows.emptyFollowers')" />
          </el-col>
          <el-col :span="12" v-for="item in followerList" :key="item.userId" style="margin-bottom:12px">
            <el-card shadow="hover" class="user-card" @click="goProfile(item.userId)">
              <div class="user-info">
                <el-avatar :size="48" :src="item.avatar || 'https://picsum.photos/seed/avatar/100/100'"/>
                <div class="info-text">
                  <div class="nick">{{ item.nickname || item.username }}</div>
                  <el-tag v-if="item.mutual" size="small" type="success">{{ $t('me.follows.mutual') }}</el-tag>
                  <el-tag v-else size="small" type="warning">{{ $t('me.follows.follower') }}</el-tag>
                </div>
                <el-button v-if="!item.mutual" size="small" type="primary" @click.stop="doFollow(item)">{{ $t('me.follows.followBack') }}</el-button>
              </div>
            </el-card>
          </el-col>
        </el-row>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { social } from '../../../api/modules'
import { ElMessage } from 'element-plus'

const { t } = useI18n()
const router = useRouter()
const activeTab = ref('following')
const followingList = ref([])
const followerList = ref([])

onMounted(loadData)

async function loadData() {
  const [res1, res2] = await Promise.all([social.following(), social.followers()])
  followingList.value = res1.data || []
  followerList.value = res2.data || []
}

function goProfile(userId) {
  router.push('/front/user/' + userId)
}

async function doUnfollow(item) {
  await social.unfollow(item.userId)
  ElMessage.success(t('common.unfollowed'))
  followingList.value = followingList.value.filter(f => f.userId !== item.userId)
}

async function doFollow(item) {
  await social.follow(item.userId)
  ElMessage.success(t('common.followSuccess'))
  item.mutual = true
}
</script>

<style scoped>
.user-card { cursor: pointer; }
.user-card:hover { border-color: #409eff; }
.user-info { display: flex; align-items: center; gap: 12px; }
.info-text { flex: 1; }
.nick { font-weight: 600; font-size: 15px; margin-bottom: 4px; }
</style>
