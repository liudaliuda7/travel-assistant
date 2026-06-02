<template>
  <div class="page-container" v-if="item">
    <el-card>
      <img class="detail-cover" :src="item.cover" @error="e => e.target.src='https://placehold.co/600x400?text=游记'" />
      <h2 style="margin:16px 0 8px">{{ item.title }}</h2>
      <div class="card-meta">{{ item.city }} · {{ item.nickname || item.username }} · 👍 {{ item.likeCount }} · 👁 {{ item.viewCount }}</div>
      <el-divider />
      <div style="white-space:pre-wrap;line-height:1.8">{{ item.content }}</div>
      <el-divider />
      <el-button type="danger" plain @click="like">👍 点赞 ({{ item.likeCount }})</el-button>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { pub, user } from '../../api/modules'
const route = useRoute(); const item = ref(null)
onMounted(async () => { item.value = (await pub.noteDetail(route.params.id)).data })
async function like() {
  await user.likeNote(item.value.id)
  item.value.likeCount = (item.value.likeCount || 0) + 1
  ElMessage.success('感谢点赞')
}
</script>
