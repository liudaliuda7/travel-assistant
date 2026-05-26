<template>
  <div>
    <div class="banner">
      <div class="banner-title">发现你的下一段旅程 🌏</div>
      <div class="banner-sub">景点 · 酒店 · 路线 · 美食 · 智能AI推荐</div>
      <el-input v-model="kw" placeholder="搜景点、酒店、城市" style="width: 480px; margin-top:24px" size="large" @keyup.enter="search">
        <template #append>
          <el-button @click="search">搜索</el-button>
        </template>
      </el-input>
    </div>
    <div class="page-container">
      <div class="ai-plan-entry" @click="$router.push('/front/ai-plan')">
        <div class="ai-plan-icon">🤖</div>
        <div class="ai-plan-text">
          <div class="ai-plan-title">智能行程规划</div>
          <div class="ai-plan-desc">输入目的地、天数、预算，AI 自动生成每日行程安排</div>
        </div>
        <div class="ai-plan-arrow">→</div>
      </div>

      <div class="section-title">热门景点</div>
      <div class="card-grid">
        <div class="card" v-for="s in data.hotScenics" :key="s.id" @click="$router.push('/front/scenic/'+s.id)">
          <img class="card-cover" :src="s.cover" />
          <div class="card-body">
            <div class="card-title">{{ s.name }}</div>
            <div class="card-meta">{{ s.city }} · {{ s.level }} · 评分 {{ s.rating }}</div>
            <div style="margin-top:6px"><span class="price">¥{{ s.ticketPrice }}</span> 起</div>
          </div>
        </div>
      </div>

      <div class="section-title">人气酒店</div>
      <div class="card-grid">
        <div class="card" v-for="h in data.hotHotels" :key="h.id" @click="$router.push('/front/hotel/'+h.id)">
          <img class="card-cover" :src="h.cover" />
          <div class="card-body">
            <div class="card-title">{{ h.name }}</div>
            <div class="card-meta">{{ h.city }} · {{ h.star }}星 · 评分 {{ h.rating }}</div>
            <div><span class="price">¥{{ h.price }}</span> /晚</div>
          </div>
        </div>
      </div>

      <div class="section-title">推荐路线</div>
      <div class="card-grid">
        <div class="card" v-for="r in data.hotRoutes" :key="r.id" @click="$router.push('/front/route/'+r.id)">
          <img class="card-cover" :src="r.cover" />
          <div class="card-body">
            <div class="card-title">{{ r.title }}</div>
            <div class="card-meta">{{ r.city }} · {{ r.days }}日 · 评分 {{ r.rating }}</div>
            <div><span class="price">¥{{ r.price }}</span> 起</div>
          </div>
        </div>
      </div>

      <div class="section-title">最新分享</div>
      <div class="card-grid">
        <div class="card" v-for="s in data.recentShares" :key="s.id" @click="$router.push('/front/share/'+s.id)">
          <img class="card-cover" :src="s.cover" />
          <div class="card-body">
            <div class="card-title">{{ s.title }}</div>
            <div class="card-meta">{{ s.city }} · 👍 {{ s.likeCount }} · 👁 {{ s.viewCount }}</div>
          </div>
        </div>
      </div>

      <div class="section-title">新闻资讯</div>
      <el-card>
        <div v-for="n in data.recentNews" :key="n.id" style="padding:8px 0;border-bottom:1px dashed #eee;cursor:pointer" @click="$router.push('/front/news/'+n.id)">
          <div style="font-size:15px;font-weight:600">{{ n.title }}</div>
          <div style="color:#999;font-size:12px;margin-top:4px">{{ n.summary }}</div>
        </div>
      </el-card>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { pub } from '../../api/modules'

const router = useRouter()
const data = ref({ hotScenics: [], hotHotels: [], hotRoutes: [], recentShares: [], recentNews: [] })
const kw = ref('')

onMounted(async () => {
  const res = await pub.home()
  data.value = res.data
})

function search() {
  if (!kw.value) return
  router.push({ path: '/front/scenic', query: { keyword: kw.value } })
}
</script>

<style scoped>
.ai-plan-entry {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 20px 24px;
  margin-bottom: 24px;
  background: linear-gradient(135deg, #ecf5ff, #f0f9eb);
  border: 1px solid #b3d8ff;
  border-radius: 12px;
  cursor: pointer;
  transition: all 0.3s;
}
.ai-plan-entry:hover {
  box-shadow: 0 4px 12px rgba(64, 158, 255, 0.2);
  transform: translateY(-2px);
}
.ai-plan-icon {
  font-size: 36px;
}
.ai-plan-text {
  flex: 1;
}
.ai-plan-title {
  font-size: 18px;
  font-weight: 700;
  color: #303133;
}
.ai-plan-desc {
  margin-top: 4px;
  font-size: 14px;
  color: #606266;
}
.ai-plan-arrow {
  font-size: 24px;
  color: #409eff;
  font-weight: 700;
}
</style>
