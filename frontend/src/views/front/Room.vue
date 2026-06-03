<template>
  <div class="room-page">
    <div class="page-header">
      <h2>行程规划房间</h2>
      <div>
        <el-button type="primary" @click="showCreate = true">创建房间</el-button>
        <el-button @click="showJoin = true">加入房间</el-button>
      </div>
    </div>

    <div v-if="rooms.length === 0" class="empty-tip">
      <el-empty description="暂无房间，快来创建或加入一个吧">
        <div class="empty-actions">
          <el-button type="primary" @click="showCreate = true">创建房间</el-button>
          <el-button @click="showJoin = true">通过房间码加入</el-button>
        </div>
      </el-empty>
    </div>

    <div class="room-list">
      <el-card v-for="r in rooms" :key="r.id" class="room-card" shadow="hover" @click="$router.push('/front/room/' + r.roomCode)">
        <div class="room-card-header">
          <span class="room-name">{{ r.roomName }}</span>
          <el-tag size="small" :type="r.ownerId === user.id ? 'warning' : ''">
            {{ r.ownerId === user.id ? '我创建的' : '已加入' }}
          </el-tag>
        </div>
        <div class="room-card-info">
          <span>房间码：<strong>{{ r.roomCode }}</strong></span>
          <span>成员：{{ r.memberCount }}人</span>
          <span>房主：{{ r.ownerName }}</span>
        </div>
      </el-card>
    </div>

    <el-dialog v-model="showCreate" title="创建房间" width="400px">
      <el-form @submit.prevent="handleCreate">
        <el-form-item label="房间名称">
          <el-input v-model="createForm.roomName" placeholder="请输入房间名称" maxlength="30" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showCreate = false">取消</el-button>
        <el-button type="primary" @click="handleCreate" :loading="creating">创建</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="showCreateResult" title="创建成功" width="400px">
      <div style="text-align:center">
        <p>房间创建成功！房间码为：</p>
        <p style="font-size:32px;font-weight:bold;letter-spacing:4px;color:#409eff">{{ createdCode }}</p>
        <p style="color:#999;font-size:12px">分享房间码给好友即可加入</p>
      </div>
      <template #footer>
        <el-button @click="copyCode">复制房间码</el-button>
        <el-button type="primary" @click="$router.push('/front/room/' + createdCode)">进入房间</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="showJoin" title="加入房间" width="400px">
      <el-form @submit.prevent="handleJoin">
        <el-form-item label="房间码">
          <el-input v-model="joinCode" placeholder="请输入6位房间码" maxlength="6" style="text-transform:uppercase" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showJoin = false">取消</el-button>
        <el-button type="primary" @click="handleJoin" :loading="joining">加入</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '../../store/user'
import { room } from '../../api/modules'
import { ElMessage } from 'element-plus'

const router = useRouter()
const store = useUserStore()
const user = store.user

const rooms = ref([])
const showCreate = ref(false)
const showCreateResult = ref(false)
const showJoin = ref(false)
const createForm = ref({ roomName: '' })
const createdCode = ref('')
const joinCode = ref('')
const creating = ref(false)
const joining = ref(false)

async function loadRooms() {
  const res = await room.list()
  rooms.value = res
}

async function handleCreate() {
  if (!createForm.value.roomName.trim()) {
    return ElMessage.warning('请输入房间名称')
  }
  creating.value = true
  try {
    const res = await room.create(createForm.value)
    createdCode.value = res.roomCode
    showCreate.value = false
    showCreateResult.value = true
    createForm.value.roomName = ''
    loadRooms()
  } catch (e) {
    ElMessage.error(e.message || '创建失败')
  } finally {
    creating.value = false
  }
}

async function handleJoin() {
  if (!joinCode.value.trim()) {
    return ElMessage.warning('请输入房间码')
  }
  joining.value = true
  try {
    const res = await room.join({ roomCode: joinCode.value.trim().toUpperCase() })
    ElMessage.success('加入成功')
    showJoin.value = false
    const roomCode = res.roomCode || joinCode.value.trim().toUpperCase()
    joinCode.value = ''
    router.push('/front/room/' + roomCode)
  } catch (e) {
    ElMessage.error(e.message || '加入失败')
  } finally {
    joining.value = false
  }
}

function copyCode() {
  navigator.clipboard.writeText(createdCode.value)
  ElMessage.success('已复制房间码')
}

onMounted(loadRooms)
</script>

<style scoped>
.room-page { max-width: 900px; margin: 30px auto; padding: 0 20px; }
.page-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 24px; }
.page-header h2 { margin: 0; }
.room-list { display: grid; grid-template-columns: repeat(auto-fill, minmax(280px, 1fr)); gap: 16px; }
.room-card { cursor: pointer; transition: transform 0.2s; }
.room-card:hover { transform: translateY(-2px); }
.room-card-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 10px; }
.room-name { font-size: 16px; font-weight: 600; }
.room-card-info { display: flex; flex-direction: column; gap: 4px; font-size: 13px; color: #666; }
.room-card-info strong { color: #409eff; }
.empty-tip { margin-top: 60px; }
.empty-actions { display: flex; gap: 12px; margin-top: 12px; }
</style>
