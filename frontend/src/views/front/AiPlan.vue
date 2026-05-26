<template>
  <div class="page-container">
    <div class="section-title">智能行程规划</div>
    <el-card>
      <el-form :model="form" label-width="80px" style="max-width:500px">
        <el-form-item label="目的地">
          <el-input v-model="form.city" placeholder="请输入目的地城市，如：北京、杭州、三亚" />
        </el-form-item>
        <el-form-item label="旅行天数">
          <el-input-number v-model="form.days" :min="1" :max="10" />
        </el-form-item>
        <el-form-item label="预算(元)">
          <el-input-number v-model="form.budget" :min="0" :step="500" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="generate" :loading="loading">生成智能行程</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <div v-if="result" style="margin-top:24px">
      <el-card>
        <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:16px">
          <div>
            <span style="font-size:18px;font-weight:700">{{ result.city }} {{ result.days }}日行程推荐</span>
            <el-tag style="margin-left:12px" type="info">预估花费 ¥{{ result.totalCost }}</el-tag>
            <el-tag v-if="result.budget > 0" style="margin-left:8px" :type="result.totalCost <= result.budget ? 'success' : 'warning'">
              预算 ¥{{ result.budget }} {{ result.totalCost <= result.budget ? '✓ 未超预算' : '⚠ 超出预算' }}
            </el-tag>
          </div>
          <el-button type="success" @click="savePlan" :loading="saving">一键保存为我的路线</el-button>
        </div>

        <div v-for="day in result.itinerary" :key="day.day" class="day-block">
          <div class="day-title">第 {{ day.day }} 天</div>
          <div class="day-content">
            <div v-if="day.morning" class="time-block">
              <div class="time-label">🌅 上午 · 景点</div>
              <div class="item-card" @click="$router.push('/front/scenic/' + day.morning.id)">
                <img :src="day.morning.cover" class="item-cover" />
                <div class="item-info">
                  <div class="item-name">{{ day.morning.name }}</div>
                  <div class="item-meta">
                    <span v-if="day.morning.level">{{ day.morning.level }}</span>
                    <span v-if="day.morning.rating">评分 {{ day.morning.rating }}</span>
                    <span class="item-price">¥{{ day.morning.ticketPrice || 0 }}</span>
                  </div>
                </div>
              </div>
            </div>
            <div v-if="day.afternoon" class="time-block">
              <div class="time-label">🍜 下午 · 美食</div>
              <div class="item-card">
                <img :src="day.afternoon.cover" class="item-cover" />
                <div class="item-info">
                  <div class="item-name">{{ day.afternoon.name }}</div>
                  <div class="item-meta">
                    <span class="item-price">¥{{ day.afternoon.price || 0 }}</span>
                  </div>
                </div>
              </div>
            </div>
            <div v-if="day.evening" class="time-block">
              <div class="time-label">🏨 晚上 · 酒店</div>
              <div class="item-card" @click="$router.push('/front/hotel/' + day.evening.id)">
                <img :src="day.evening.cover" class="item-cover" />
                <div class="item-info">
                  <div class="item-name">{{ day.evening.name }}</div>
                  <div class="item-meta">
                    <span>{{ day.evening.star }}星</span>
                    <span>评分 {{ day.evening.rating }}</span>
                    <span class="item-price">¥{{ day.evening.price || 0 }}/晚</span>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>
      </el-card>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { ai } from '../../api/modules'
import { useUserStore } from '../../store/user'
import { useRouter } from 'vue-router'

const router = useRouter()
const userStore = useUserStore()
const form = reactive({ city: '', days: 3, budget: 3000 })
const result = ref(null)
const loading = ref(false)
const saving = ref(false)

async function generate() {
  if (!form.city) return ElMessage.warning('请输入目的地城市')
  loading.value = true
  result.value = null
  try {
    const res = await ai.generatePlan(form)
    if (res.data.error) {
      ElMessage.warning(res.data.error)
    } else {
      result.value = res.data
    }
  } catch (e) {
    ElMessage.error('生成失败，请稍后重试')
  } finally {
    loading.value = false
  }
}

async function savePlan() {
  if (!userStore.isLogin) {
    ElMessage.warning('请先登录')
    router.push('/login?redirect=/front/ai-plan')
    return
  }
  saving.value = true
  try {
    const detail = JSON.stringify(result.value.itinerary)
    await ai.savePlan({
      title: result.value.city + result.value.days + '日智能行程',
      city: result.value.city,
      days: result.value.days,
      budget: result.value.budget,
      detail
    })
    ElMessage.success('已保存到「我的路线规划」')
  } catch (e) {
    ElMessage.error('保存失败')
  } finally {
    saving.value = false
  }
}
</script>

<style scoped>
.day-block {
  margin-bottom: 24px;
  border: 1px solid #ebeef5;
  border-radius: 8px;
  overflow: hidden;
}
.day-title {
  background: linear-gradient(135deg, #409eff, #53a8ff);
  color: #fff;
  padding: 10px 16px;
  font-size: 16px;
  font-weight: 600;
}
.day-content {
  padding: 16px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.time-block {
  border-left: 3px solid #409eff;
  padding-left: 12px;
}
.time-label {
  font-size: 14px;
  font-weight: 600;
  color: #606266;
  margin-bottom: 8px;
}
.item-card {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 8px;
  border-radius: 6px;
  background: #f5f7fa;
  cursor: pointer;
  transition: background 0.2s;
}
.item-card:hover {
  background: #ecf5ff;
}
.item-cover {
  width: 80px;
  height: 56px;
  border-radius: 4px;
  object-fit: cover;
}
.item-info {
  flex: 1;
}
.item-name {
  font-size: 15px;
  font-weight: 600;
  color: #303133;
}
.item-meta {
  margin-top: 4px;
  color: #909399;
  font-size: 13px;
  display: flex;
  gap: 12px;
}
.item-price {
  color: #f56c6c;
  font-weight: 600;
}
</style>
