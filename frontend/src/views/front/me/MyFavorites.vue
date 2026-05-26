<template>
  <el-card>
    <h3>我的收藏</h3>
    <el-tabs v-model="tab" @tab-change="load">
      <el-tab-pane label="全部" name="" />
      <el-tab-pane label="景点" name="SCENIC" />
      <el-tab-pane label="酒店" name="HOTEL" />
      <el-tab-pane label="路线" name="ROUTE" />
    </el-tabs>
    <div class="card-grid">
      <div class="card" v-for="f in list" :key="f.id" @click="open(f)">
        <img class="card-cover" :src="f.targetCover" />
        <div class="card-body">
          <div class="card-title">{{ f.targetName }}</div>
          <div class="card-meta">{{ typeText(f.targetType) }}</div>
          <el-button size="small" type="danger" plain style="margin-top:6px" @click.stop="remove(f)">取消收藏</el-button>
        </div>
      </div>
    </div>
    <el-empty v-if="!list.length" description="暂无收藏" />
  </el-card>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { user } from '../../../api/modules'
const router = useRouter()
const tab = ref(''); const list = ref([])
async function load() {
  const r = await user.myFavorites({ targetType: tab.value || undefined })
  list.value = r.data
}
function typeText(t) { return ({ SCENIC: '景点', HOTEL: '酒店', ROUTE: '路线' })[t] || t }
function open(f) {
  if (f.targetType === 'SCENIC') router.push('/front/scenic/' + f.targetId)
  else if (f.targetType === 'HOTEL') router.push('/front/hotel/' + f.targetId)
  else if (f.targetType === 'ROUTE') router.push('/front/route/' + f.targetId)
}
async function remove(f) {
  await user.toggleFavorite({ targetType: f.targetType, targetId: f.targetId })
  ElMessage.success('已取消'); load()
}
onMounted(load)
</script>
