<template>
  <div class="page-container detail-page" v-if="item">
    <el-card>
      <h2 class="detail-title">{{ item.title }}</h2>
      <div style="color:#999;font-size:12px">{{ item.author }} · 👁 {{ item.viewCount }} · {{ item.createTime }}</div>
      <img class="detail-cover" :src="item.cover" style="margin-top:12px" />
      <div style="white-space:pre-wrap;line-height:1.8;margin-top:16px">{{ item.content }}</div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { pub } from '../../api/modules'
const route = useRoute(); const item = ref(null)
onMounted(async () => { item.value = (await pub.newsDetail(route.params.id)).data })
</script>
