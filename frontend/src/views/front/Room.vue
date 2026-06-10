<template>
  <div class="room-page">
    <div class="page-header">
      <h2>{{ $t('room.title') }}</h2>
      <div>
        <el-button type="primary" @click="showCreate = true">{{ $t('room.create') }}</el-button>
        <el-button @click="showJoin = true">{{ $t('room.join') }}</el-button>
      </div>
    </div>

    <div v-if="rooms.length === 0" class="empty-tip">
      <el-empty :description="$t('room.empty')">
        <div class="empty-actions">
          <el-button type="primary" @click="showCreate = true">{{ $t('room.create') }}</el-button>
          <el-button @click="showJoin = true">{{ $t('room.joinByCode') }}</el-button>
        </div>
      </el-empty>
    </div>

    <div class="room-list">
      <el-card v-for="r in rooms" :key="r.id" class="room-card" shadow="hover" @click="$router.push('/front/room/' + r.roomCode)">
        <div class="room-card-header">
          <span class="room-name">{{ r.roomName }}</span>
          <el-tag size="small" :type="r.ownerId === user.id ? 'warning' : ''">
            {{ r.ownerId === user.id ? $t('room.ownerTag') : $t('room.joinedTag') }}
          </el-tag>
        </div>
        <div class="room-card-info">
          <span>{{ $t('room.roomCode') }}<strong>{{ r.roomCode }}</strong></span>
          <span>{{ $t('room.memberCount', { count: r.memberCount }) }}</span>
          <span>{{ $t('room.owner') }}{{ r.ownerName }}</span>
        </div>
      </el-card>
    </div>

    <el-dialog v-model="showCreate" :title="$t('room.create')" width="400px">
      <el-form @submit.prevent="handleCreate">
        <el-form-item :label="$t('room.nameLabel')">
          <el-input v-model="createForm.roomName" :placeholder="$t('room.namePlaceholder')" maxlength="30" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showCreate = false">{{ $t('common.cancel') }}</el-button>
        <el-button type="primary" @click="handleCreate" :loading="creating">{{ $t('common.create') }}</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="showCreateResult" :title="$t('room.createSuccess')" width="400px">
      <div style="text-align:center">
        <p>{{ $t('room.createResult.message') }}</p>
        <p style="font-size:32px;font-weight:bold;letter-spacing:4px;color:#409eff">{{ createdCode }}</p>
        <p style="color:#999;font-size:12px">{{ $t('room.createResult.hint') }}</p>
      </div>
      <template #footer>
        <el-button @click="copyCode">{{ $t('room.copyCode') }}</el-button>
        <el-button type="primary" @click="$router.push('/front/room/' + createdCode)">{{ $t('room.enterRoom') }}</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="showJoin" :title="$t('room.join')" width="400px">
      <el-form @submit.prevent="handleJoin">
        <el-form-item :label="$t('room.codeLabel')">
          <el-input v-model="joinCode" :placeholder="$t('room.codePlaceholder')" maxlength="6" style="text-transform:uppercase" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showJoin = false">{{ $t('common.cancel') }}</el-button>
        <el-button type="primary" @click="handleJoin" :loading="joining">{{ $t('common.join') }}</el-button>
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
import { useI18n } from 'vue-i18n'

const { t } = useI18n()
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
  rooms.value = res.data || []
}

async function handleCreate() {
  if (!createForm.value.roomName.trim()) {
    return ElMessage.warning(t('room.nameRequired'))
  }
  creating.value = true
  try {
    const res = await room.create(createForm.value)
    createdCode.value = res.data.roomCode
    showCreate.value = false
    showCreateResult.value = true
    createForm.value.roomName = ''
    loadRooms()
  } catch (e) {
    ElMessage.error(e.message || t('room.createFailed'))
  } finally {
    creating.value = false
  }
}

async function handleJoin() {
  if (!joinCode.value.trim()) {
    return ElMessage.warning(t('room.codeRequired'))
  }
  joining.value = true
  try {
    const roomCode = joinCode.value.trim().toUpperCase()
    await room.join({ roomCode })
    ElMessage.success(t('room.joinSuccess'))
    showJoin.value = false
    joinCode.value = ''
    router.push('/front/room/' + roomCode)
  } catch (e) {
    ElMessage.error(e.message || t('room.joinFailed'))
  } finally {
    joining.value = false
  }
}

function copyCode() {
  navigator.clipboard.writeText(createdCode.value)
  ElMessage.success(t('room.codeCopied'))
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
