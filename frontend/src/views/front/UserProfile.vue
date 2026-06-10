<template>
  <div class="page-container">
    <el-card v-if="profile" class="profile-card">
      <div class="profile-header">
        <el-avatar :size="80" :src="profile.avatar || 'https://picsum.photos/seed/avatar/100/100'"/>
        <div class="profile-info">
          <h2>{{ profile.nickname || profile.username }}</h2>
          <div class="stats">
            <span><strong>{{ profile.followingCount }}</strong> {{ $t('userProfile.following') }}</span>
            <span><strong>{{ profile.followerCount }}</strong> {{ $t('userProfile.followers') }}</span>
            <span><strong>{{ profile.noteCount }}</strong> {{ $t('common.type.note') }}</span>
            <span><strong>{{ profile.shareCount }}</strong> {{ $t('common.type.share') }}</span>
          </div>
          <div class="actions" v-if="showFollowBtn">
            <el-button v-if="profile.isFriend" type="success" disabled>{{ $t('me.follows.mutual') }}</el-button>
            <el-button v-else-if="profile.isFollowing" @click="doUnfollow" plain>{{ $t('me.follows.unfollow') }}</el-button>
            <el-button v-else type="primary" @click="doFollow">{{ $t('common.follow') }}</el-button>
          </div>
        </div>
      </div>
    </el-card>

    <el-tabs v-model="activeTab" style="margin-top:20px" v-if="profile">
      <el-tab-pane :label="$t('common.type.note')" name="notes">
        <el-row :gutter="16">
          <el-col :span="8" v-for="n in profile.notes" :key="n.id" style="margin-bottom:16px">
            <el-card shadow="hover" class="note-card" @click="$router.push('/front/note/' + n.id)">
              <el-image :src="n.cover" class="card-cover" fit="cover"/>
              <div class="card-body">
                <h4>{{ n.title }}</h4>
                <el-tag size="small" v-if="n.city">{{ n.city }}</el-tag>
              </div>
            </el-card>
          </el-col>
          <el-col :span="24" v-if="profile.notes && profile.notes.length === 0">
            <el-empty :description="$t('userProfile.noNotes')" />
          </el-col>
        </el-row>
      </el-tab-pane>
      <el-tab-pane :label="$t('common.type.share')" name="shares">
        <el-row :gutter="16">
          <el-col :span="8" v-for="s in profile.shares" :key="s.id" style="margin-bottom:16px">
            <el-card shadow="hover" class="note-card" @click="$router.push('/front/share/' + s.id)">
              <el-image :src="s.cover" class="card-cover" fit="cover"/>
              <div class="card-body">
                <h4>{{ s.title }}</h4>
                <el-tag size="small" v-if="s.city">{{ s.city }}</el-tag>
              </div>
            </el-card>
          </el-col>
          <el-col :span="24" v-if="profile.shares && profile.shares.length === 0">
            <el-empty :description="$t('userProfile.noShares')" />
          </el-col>
        </el-row>
      </el-tab-pane>
    </el-tabs>
    <el-skeleton v-if="!profile" :rows="6" animated />
  </div>
</template>

<script setup>
import { ref, onMounted, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { useUserStore } from '../../store/user'
import { social } from '../../api/modules'
import { ElMessage } from 'element-plus'

const { t } = useI18n()
const route = useRoute()
const router = useRouter()
const store = useUserStore()
const profile = ref(null)
const activeTab = ref('notes')

const showFollowBtn = computed(() => {
  return store.isLogin && profile.value && Number(store.user?.id) !== Number(profile.value.id)
})

onMounted(loadProfile)

async function loadProfile() {
  const res = await social.userProfile(route.params.id)
  profile.value = res.data
  if (store.isLogin && Number(store.user?.id) !== Number(profile.value.id)) {
    try {
      const fres = await social.isFollowing(profile.value.id)
      profile.value.isFollowing = fres.data
    } catch(e) {}
  }
}

async function doFollow() {
  await social.follow(profile.value.id)
  profile.value.isFollowing = true
  profile.value.followerCount++
  profile.value.isFriend = profile.value.isFollower
  ElMessage.success(t('common.followSuccess'))
}

async function doUnfollow() {
  await social.unfollow(profile.value.id)
  profile.value.isFollowing = false
  profile.value.followerCount--
  profile.value.isFriend = false
  ElMessage.success(t('common.unfollowed'))
}
</script>

<style scoped>
.profile-card { margin-bottom: 16px; }
.profile-header { display: flex; align-items: center; gap: 24px; }
.profile-info h2 { margin: 0 0 8px; }
.stats { display: flex; gap: 20px; margin-bottom: 12px; color: #666; }
.stats strong { color: #333; font-size: 18px; }
.note-card { cursor: pointer; }
.note-card:hover { border-color: #409eff; }
.card-cover { width: 100%; height: 140px; border-radius: 4px; }
.card-body { padding: 8px 0; }
.card-body h4 { margin: 4px 0; font-size: 14px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
</style>
