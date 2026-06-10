<template>
  <el-card>
    <h3>{{ $t('me.favorites.title') }}</h3>
    <el-tabs v-model="tab" @tab-change="load">
      <el-tab-pane :label="$t('common.all')" name="" />
      <el-tab-pane :label="$t('common.type.scenic')" name="SCENIC" />
      <el-tab-pane :label="$t('common.type.hotel')" name="HOTEL" />
      <el-tab-pane :label="$t('common.type.route')" name="ROUTE" />
    </el-tabs>
    <div class="card-grid">
      <div class="card" v-for="f in list" :key="f.id" @click="open(f)">
        <img class="card-cover" :src="f.targetCover" />
        <div class="card-body">
          <div class="card-title">{{ f.targetName }}</div>
          <div class="card-meta">{{ typeText(f.targetType) }}</div>
          <el-button size="small" type="danger" plain style="margin-top:6px" @click.stop="remove(f)">{{ $t('me.favorites.remove') }}</el-button>
        </div>
      </div>
    </div>
    <el-empty v-if="!list.length" :description="$t('me.favorites.empty')" />
  </el-card>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import { user } from '../../../api/modules'

const { t } = useI18n()
const router = useRouter()
const tab = ref(''); const list = ref([])
async function load() {
  const r = await user.myFavorites({ targetType: tab.value || undefined })
  list.value = r.data
}
function typeText(tp) { return ({ SCENIC: t('common.type.scenic'), HOTEL: t('common.type.hotel'), ROUTE: t('common.type.route') })[tp] || tp }
function open(f) {
  if (f.targetType === 'SCENIC') router.push('/front/scenic/' + f.targetId)
  else if (f.targetType === 'HOTEL') router.push('/front/hotel/' + f.targetId)
  else if (f.targetType === 'ROUTE') router.push('/front/route/' + f.targetId)
}
async function remove(f) {
  await user.toggleFavorite({ targetType: f.targetType, targetId: f.targetId })
  ElMessage.success(t('me.favorites.removed')); load()
}
onMounted(load)
</script>
