<template>
  <div class="page-container" v-if="item">
    <el-card>
      <img class="detail-cover" :src="item.cover" @error="e => e.target.src='https://placehold.co/600x400?text=游记'" />
      <h2 style="margin:16px 0 8px">{{ item.title }}</h2>
      <div class="card-meta">
        {{ item.city }} ·
        <span class="author-link" @click="goProfile">{{ item.nickname || item.username }}</span>
        · 👍 {{ item.likeCount }} · 👁 {{ item.viewCount }}
        <el-button v-if="showFollow" size="small" :type="isFollowing ? 'info' : 'primary'" style="margin-left:12px" @click="toggleFollow">
          {{ isFollowing ? $t('common.followed') : '+ ' + $t('common.follow') }}
        </el-button>
      </div>
      <el-divider />
      <div style="white-space:pre-wrap;line-height:1.8">{{ item.content }}</div>
      <el-divider />
      <el-button type="danger" plain @click="like">👍 {{ $t('common.like') }} ({{ item.likeCount }})</el-button>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import { useUserStore } from '../../store/user'
import { pub, user, social } from '../../api/modules'

const { t } = useI18n()
const route = useRoute()
const router = useRouter()
const store = useUserStore()
const item = ref(null)
const isFollowing = ref(false)

const showFollow = computed(() => store.isLogin && item.value && item.value.userId && item.value.userId !== store.user?.id)

onMounted(async () => {
  item.value = (await pub.noteDetail(route.params.id)).data
  if (showFollow.value) {
    try {
      const res = await social.isFollowing(item.value.userId)
      isFollowing.value = res.data
    } catch(e) {}
  }
})

async function like() {
  await user.likeNote(item.value.id)
  item.value.likeCount = (item.value.likeCount || 0) + 1
  ElMessage.success(t('common.thankLike'))
}

async function toggleFollow() {
  if (isFollowing.value) {
    await social.unfollow(item.value.userId)
    isFollowing.value = false
    ElMessage.success(t('common.unfollowed'))
  } else {
    await social.follow(item.value.userId)
    isFollowing.value = true
    ElMessage.success(t('common.followSuccess'))
  }
}

function goProfile() {
  if (item.value?.userId) router.push('/front/user/' + item.value.userId)
}
</script>

<style scoped>
.author-link { cursor: pointer; color: #409eff; }
.author-link:hover { text-decoration: underline; }
</style>
