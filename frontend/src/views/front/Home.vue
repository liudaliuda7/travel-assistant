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

      <!-- 智能行程规划入口 -->
      <div class="section-title">智能行程规划</div>
      <el-card class="ai-plan-card">
        <div class="ai-plan-entry">
          <div class="ai-plan-left">
            <div class="ai-plan-icon">🤖</div>
            <div>
              <div style="font-size:18px;font-weight:700;color:#333">AI 一键生成旅行路线</div>
              <div style="color:#666;margin-top:6px">输入目的地、天数、预算，AI 根据真实数据为你智能规划每日行程</div>
            </div>
          </div>
          <div class="ai-plan-form">
            <el-input v-model="planForm.city" placeholder="目的地城市" style="width:130px" />
            <el-input-number v-model="planForm.days" :min="1" :max="15" placeholder="天数" style="width:120px" controls-position="right" />
            <el-input-number v-model="planForm.budget" :min="100" :step="500" placeholder="预算" style="width:150px" controls-position="right" />
            <el-button type="primary" size="large" @click="goPlan">开始规划</el-button>
          </div>
        </div>
      </el-card>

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

      <div class="section-title">精选游记</div>
      <div class="card-grid">
        <div class="card" v-for="n in data.hotNotes" :key="n.id" @click="$router.push('/front/note/'+n.id)">
          <img class="card-cover" :src="n.cover" @error="e => e.target.src='https://placehold.co/600x400?text=游记'" />
          <div class="card-body">
            <div class="card-title">{{ n.title }}</div>
            <div class="card-meta">{{ n.city }} · 👍 {{ n.likeCount }} · 👁 {{ n.viewCount }}</div>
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
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { pub } from '../../api/modules'

const router = useRouter()
const data = ref({ hotScenics: [], hotHotels: [], hotRoutes: [], recentShares: [], hotNotes: [], recentNews: [] })
const kw = ref('')
const planForm = reactive({ city: '', days: 3, budget: 3000 })

onMounted(async () => {
  const res = await pub.home()
  data.value = res.data
})

function search() {
  if (!kw.value) return
  router.push({ path: '/front/scenic', query: { keyword: kw.value } })
}

function goPlan() {
  if (!planForm.city) return
  router.push({ path: '/front/ai-plan', query: { city: planForm.city, days: planForm.days, budget: planForm.budget } })
}
</script>

<style scoped>
.ai-plan-card { margin-bottom: 24px; }
.ai-plan-entry { display: flex; align-items: center; justify-content: space-between; flex-wrap: wrap; gap: 16px; }
.ai-plan-left { display: flex; align-items: center; gap: 16px; }
.ai-plan-icon { font-size: 42px; }
.ai-plan-form { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; }
</style>
