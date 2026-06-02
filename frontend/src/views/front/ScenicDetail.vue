<template>
  <div class="page-container" v-if="item">
    <el-card>
      <img class="detail-cover" :src="item.cover" />
      <h2 style="margin:16px 0 8px">{{ item.name }}</h2>
      <div class="tag-row">
        <el-tag>{{ item.typeName || '景点' }}</el-tag>
        <el-tag type="success">{{ item.level }}</el-tag>
        <el-tag type="info">⭐ {{ item.rating }}</el-tag>
      </div>
      <div style="color:#666"><b>地址：</b>{{ item.address }}</div>
      <div style="color:#666"><b>开放时间：</b>{{ item.openTime }}</div>
      <div style="color:#666;margin:8px 0"><b>简介：</b>{{ item.description }}</div>
      <div style="margin-top:12px"><span class="price" style="font-size:22px">¥{{ item.ticketPrice }}</span> /人</div>

      <el-divider />
      <h3>预订门票</h3>
      <el-form :model="form" inline>
        <el-form-item label="日期">
          <el-date-picker v-model="form.visitDate" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" />
        </el-form-item>
        <el-form-item label="人数">
          <el-input-number v-model="form.num" :min="1" :max="10" />
        </el-form-item>
        <el-form-item label="联系人">
          <el-input v-model="form.contactName" placeholder="姓名" />
        </el-form-item>
        <el-form-item label="电话">
          <el-input v-model="form.contactPhone" placeholder="手机号" />
        </el-form-item>
        <el-button type="primary" @click="book" :loading="booking">立即预订</el-button>
        <el-button :icon="favorited ? 'StarFilled' : 'Star'" :type="favorited ? 'warning' : ''" @click="toggleFav">
          {{ favorited ? '已收藏' : '收藏' }}
        </el-button>
      </el-form>
    </el-card>

    <!-- Comment Section -->
    <el-card style="margin-top:16px">
      <h3>景点评论 <span style="font-size:14px;color:#999">({{ commentTotal }}条 · 均分 {{ avgRating }})</span></h3>
      <div class="comment-form" style="margin-bottom:20px;padding:16px;background:#f9f9f9;border-radius:8px">
        <div style="margin-bottom:8px">
          <span style="margin-right:8px">我的评分：</span>
          <el-rate v-model="commentForm.rating" :colors="['#99A9BF','#F7BA2A','#FF9900']" />
        </div>
        <el-input v-model="commentForm.content" type="textarea" :rows="3" placeholder="分享您对这个景点的感受..." maxlength="500" show-word-limit />
        <div style="margin-top:8px;text-align:right">
          <el-button type="primary" @click="submitComment" :loading="submitting">提交评论</el-button>
        </div>
      </div>
      <div v-if="comments.length === 0" style="text-align:center;padding:40px 20px">
        <el-icon :size="48" style="color:#c0c4cc;margin-bottom:12px"><ChatDotSquare /></el-icon>
        <div style="color:#999;margin-bottom:12px">暂无评论，快来发表第一条评论吧！</div>
        <el-button type="primary" size="small" @click="scrollToForm">写评论</el-button>
      </div>
      <div v-for="c in comments" :key="c.id" style="padding:12px 0;border-bottom:1px solid #f0f0f0">
        <div style="display:flex;align-items:center;margin-bottom:6px">
          <el-avatar :size="32" :src="c.avatar" style="margin-right:8px">{{ (c.nickname || c.username || '').charAt(0) }}</el-avatar>
          <span style="font-weight:500">{{ c.nickname || c.username }}</span>
          <el-rate v-model="c.rating" disabled :size="'small'" style="margin-left:12px" />
          <span style="margin-left:auto;font-size:12px;color:#999">{{ c.createTime?.replace('T', ' ').substring(0, 16) }}</span>
        </div>
        <div style="padding-left:40px;color:#333">{{ c.content }}</div>
      </div>
      <div style="text-align:center;margin-top:16px" v-if="commentTotal > commentQuery.size">
        <el-pagination layout="prev, pager, next" :total="commentTotal" :page-size="commentQuery.size" :current-page="commentQuery.page" @current-change="loadComments" />
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ChatDotSquare } from '@element-plus/icons-vue'
import { pub, user } from '../../api/modules'
import { useUserStore } from '../../store/user'

const route = useRoute()
const router = useRouter()
const store = useUserStore()
const item = ref(null)
const favorited = ref(false)
const booking = ref(false)
const form = reactive({ visitDate: '', num: 1, contactName: '', contactPhone: '' })

const comments = ref([])
const commentTotal = ref(0)
const commentQuery = reactive({ page: 1, size: 10 })
const commentForm = reactive({ rating: 5, content: '' })
const submitting = ref(false)
const avgRating = ref(0)

onMounted(async () => {
  const id = route.params.id
  item.value = (await pub.scenicDetail(id)).data
  if (store.isLogin) {
    favorited.value = (await user.checkFavorite({ targetType: 'SCENIC', targetId: id })).data
    form.contactName = store.user.nickname || store.user.username
    form.contactPhone = store.user.phone || ''
  }
  loadComments(1)
  refreshRating()
})

async function loadComments(page) {
  commentQuery.page = page
  const res = await pub.scenicComments(route.params.id, commentQuery)
  comments.value = res.data.records
  commentTotal.value = res.data.total
}

async function ensureLogin() {
  if (!store.isLogin) {
    await ElMessageBox.confirm('请先登录后再操作', '提示', { type: 'info' })
    router.push('/login?redirect=' + route.fullPath)
    return false
  }
  return true
}

async function toggleFav() {
  if (!(await ensureLogin())) return
  const res = await user.toggleFavorite({ targetType: 'SCENIC', targetId: item.value.id })
  favorited.value = res.data.favorited
  ElMessage.success(favorited.value ? '已收藏' : '已取消收藏')
}

async function book() {
  if (!(await ensureLogin())) return
  if (!form.visitDate) return ElMessage.warning('请选择日期')
  booking.value = true
  try {
    await user.bookTicket({ scenicId: item.value.id, ...form })
    ElMessage.success('预订成功！可在「个人中心-门票预订」查看')
  } finally { booking.value = false }
}

async function submitComment() {
  if (!(await ensureLogin())) return
  if (!commentForm.content.trim()) return ElMessage.warning('请输入评论内容')
  if (!commentForm.rating) return ElMessage.warning('请选择评分')
  submitting.value = true
  try {
    await user.postComment({ scenicId: item.value.id, rating: commentForm.rating, content: commentForm.content })
    ElMessage.success('评论提交成功')
    commentForm.content = ''
    commentForm.rating = 5
    loadComments(1)
    refreshRating()
  } finally { submitting.value = false }
}

async function refreshRating() {
  const stats = (await pub.scenicCommentStats(route.params.id)).data
  avgRating.value = stats.avgRating || 0
  if (stats.avgRating) item.value.rating = stats.avgRating
}

function scrollToForm() {
  document.querySelector('.comment-form')?.scrollIntoView({ behavior: 'smooth' })
}
</script>
