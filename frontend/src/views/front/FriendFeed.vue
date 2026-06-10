<template>
  <div class="page-container">
    <div class="section-title">{{ $t('feed.title') }}</div>
    <el-empty v-if="!loading && feeds.length === 0" :description="$t('feed.empty')">
      <el-button type="primary" @click="$router.push('/front/note')">{{ $t('feed.discoverNotes') }}</el-button>
    </el-empty>
    <div class="feed-timeline" v-else>
      <div v-for="item in feeds" :key="item.feedType + '-' + item.feedId" class="feed-item">
        <div class="feed-header">
          <el-avatar :size="40" :src="item.avatar || 'https://picsum.photos/seed/avatar/100/100'"/>
          <div class="feed-meta">
            <span class="feed-user" @click="goProfile(item.userId)">{{ item.nickname || $t('feed.traveler') }}</span>
            <span class="feed-action">{{ actionText(item) }}</span>
            <span class="feed-time">{{ formatTime(item.createTime) }}</span>
          </div>
        </div>
        <div class="feed-body" @click="goDetail(item)">
          <div class="feed-content">
            <h4 v-if="item.title">{{ item.title }}</h4>
            <p v-if="item.content" class="feed-text">{{ item.content }}</p>
            <el-tag size="small" v-if="item.city">{{ item.city }}</el-tag>
          </div>
          <el-image v-if="item.cover" :src="item.cover" class="feed-cover" fit="cover"/>
        </div>
        <div class="feed-footer">
          <el-button :type="item.liked ? 'primary' : ''" text size="small" @click.stop="toggleLike(item)">
            {{ item.liked ? $t('feed.liked') : $t('common.like') }} {{ item.feedLikeCount || '' }}
          </el-button>
          <el-button text size="small" @click.stop="showComments(item)">
            {{ $t('feed.comment') }}
          </el-button>
        </div>
        <div v-if="item.showComments" class="feed-comments">
          <div v-for="c in item.comments" :key="c.id" class="comment-item">
            <strong>{{ c.nickname }}：</strong>{{ c.content }}
          </div>
          <div class="comment-input">
            <el-input v-model="item.newComment" :placeholder="$t('feed.commentPlaceholder')" size="small" @keyup.enter="postComment(item)">
              <template #append>
                <el-button @click="postComment(item)" size="small">{{ $t('common.send') }}</el-button>
              </template>
            </el-input>
          </div>
        </div>
      </div>
    </div>
    <div v-if="feeds.length > 0" style="text-align:center;margin:20px 0">
      <el-button @click="loadMore" :loading="loading" :disabled="noMore">{{ noMore ? $t('feed.noMore') : $t('feed.loadMore') }}</el-button>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { social } from '../../api/modules'
import { ElMessage } from 'element-plus'

const { t } = useI18n()
const router = useRouter()
const feeds = ref([])
const loading = ref(false)
const page = ref(1)
const noMore = ref(false)

onMounted(() => loadFeed())

async function loadFeed() {
  loading.value = true
  try {
    const res = await social.feed({ page: page.value, size: 20 })
    const data = res.data || []
    if (data.length < 20) noMore.value = true
    feeds.value.push(...data.map(d => ({ ...d, showComments: false, comments: [], newComment: '' })))
  } finally {
    loading.value = false
  }
}

function loadMore() {
  page.value++
  loadFeed()
}

function actionText(item) {
  const map = { NOTE: t('feed.action.note'), SHARE: t('feed.action.share'), ROUTE_PLAN: t('feed.action.plan'), FAVORITE: t('feed.action.favScenic') }
  if (item.feedType === 'FAVORITE') {
    if (item.targetType === 'SCENIC') return t('feed.action.favScenic')
    if (item.targetType === 'HOTEL') return t('feed.action.favHotel')
    return t('feed.action.favRoute')
  }
  return map[item.feedType] || t('feed.action.default')
}

function formatTime(time) {
  if (!time) return ''
  const d = new Date(time)
  const now = new Date()
  const diff = (now - d) / 1000
  if (diff < 60) return t('feed.time.justNow')
  if (diff < 3600) return t('feed.time.minutesAgo', { n: Math.floor(diff / 60) })
  if (diff < 86400) return t('feed.time.hoursAgo', { n: Math.floor(diff / 3600) })
  if (diff < 604800) return t('feed.time.daysAgo', { n: Math.floor(diff / 86400) })
  return d.toLocaleDateString()
}

function goProfile(userId) {
  router.push('/front/user/' + userId)
}

function goDetail(item) {
  if (item.feedType === 'NOTE') router.push('/front/note/' + item.feedId)
  else if (item.feedType === 'SHARE') router.push('/front/share/' + item.feedId)
  else if (item.feedType === 'ROUTE_PLAN') router.push('/front/me/plans')
  else if (item.feedType === 'FAVORITE' && item.targetType === 'SCENIC') router.push('/front/scenic/' + item.targetId)
  else if (item.feedType === 'FAVORITE' && item.targetType === 'HOTEL') router.push('/front/hotel/' + item.targetId)
  else if (item.feedType === 'FAVORITE' && item.targetType === 'ROUTE') router.push('/front/route/' + item.targetId)
}

async function toggleLike(item) {
  if (item.liked) {
    await social.unlikeFeed({ feedType: item.feedType, feedId: item.feedId })
    item.liked = false
    item.feedLikeCount = (item.feedLikeCount || 1) - 1
  } else {
    await social.likeFeed({ feedType: item.feedType, feedId: item.feedId })
    item.liked = true
    item.feedLikeCount = (item.feedLikeCount || 0) + 1
  }
}

async function showComments(item) {
  item.showComments = !item.showComments
  if (item.showComments && item.comments.length === 0) {
    const res = await social.feedComments({ feedType: item.feedType, feedId: item.feedId })
    item.comments = res.data || []
  }
}

async function postComment(item) {
  if (!item.newComment.trim()) return
  const res = await social.postFeedComment({ feedType: item.feedType, feedId: String(item.feedId), content: item.newComment })
  item.comments.unshift(res.data)
  item.newComment = ''
  ElMessage.success(t('feed.commentSuccess'))
}
</script>

<style scoped>
.feed-timeline { max-width: 700px; margin: 0 auto; }
.feed-item { background: #fff; border-radius: 8px; padding: 16px; margin-bottom: 16px; box-shadow: 0 1px 3px rgba(0,0,0,.08); }
.feed-header { display: flex; align-items: center; gap: 12px; margin-bottom: 12px; }
.feed-meta { display: flex; flex-direction: column; }
.feed-user { font-weight: 600; cursor: pointer; color: #409eff; }
.feed-user:hover { text-decoration: underline; }
.feed-action { font-size: 13px; color: #666; }
.feed-time { font-size: 12px; color: #999; }
.feed-body { display: flex; gap: 12px; cursor: pointer; padding: 8px 0; }
.feed-body:hover { background: #f9f9f9; border-radius: 6px; }
.feed-content { flex: 1; }
.feed-content h4 { margin: 0 0 6px; font-size: 15px; }
.feed-text { color: #555; font-size: 14px; margin: 4px 0; line-height: 1.6; }
.feed-cover { width: 120px; height: 90px; border-radius: 6px; flex-shrink: 0; }
.feed-footer { display: flex; gap: 8px; border-top: 1px solid #f0f0f0; padding-top: 8px; }
.feed-comments { margin-top: 10px; padding: 10px; background: #f7f8fa; border-radius: 6px; }
.comment-item { font-size: 13px; padding: 4px 0; color: #333; }
.comment-input { margin-top: 8px; }
</style>
