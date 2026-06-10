<template>
  <div class="room-detail">
    <template v-if="roomInfo.roomCode">
    <div class="room-top-bar">
      <div class="room-title">
        <h3>{{ roomInfo.roomName }}</h3>
        <el-tag size="small">{{ roomInfo.roomCode }}</el-tag>
        <el-button text size="small" @click="copyCode">{{ $t('common.copy') }}</el-button>
      </div>
      <div>
        <el-button v-if="isOwner" type="danger" size="small" @click="handleClose">{{ $t('room.detail.close') }}</el-button>
        <el-button v-else size="small" @click="handleLeave">{{ $t('room.detail.leave') }}</el-button>
        <el-button size="small" @click="$router.push('/front/room')">{{ $t('room.detail.backToList') }}</el-button>
      </div>
    </div>

    <el-tabs v-model="activeTab" class="room-tabs">
      <el-tab-pane :label="$t('room.detail.chatTab')" name="chat">
        <div class="room-body">
          <div class="chat-area">
            <div class="chat-messages" ref="messagesRef">
              <div v-for="(msg, i) in messages" :key="i" class="chat-msg" :class="{ 'msg-self': msg.senderId === user.id, 'msg-system': msg.type !== 'CHAT' }">
                <template v-if="msg.type !== 'CHAT'">
                  <div class="system-msg">{{ msg.content }}</div>
                </template>
                <template v-else>
                  <div class="msg-sender" v-if="msg.senderId !== user.id">{{ msg.senderName }}</div>
                  <div class="msg-bubble">
                    <span>{{ msg.content }}</span>
                    <span class="msg-time">{{ formatTime(msg.timestamp) }}</span>
                  </div>
                </template>
              </div>
            </div>
            <div class="chat-input">
              <el-input v-model="inputMsg" :placeholder="$t('room.detail.inputPlaceholder')" @keyup.enter="sendMessage" :disabled="!connected" />
              <el-button type="primary" @click="sendMessage" :disabled="!connected || !inputMsg.trim()">{{ $t('common.send') }}</el-button>
            </div>
          </div>

          <div class="member-panel">
            <h4>{{ $t('room.detail.members') }} ({{ members.length }})</h4>
            <div class="member-list">
              <div v-for="m in members" :key="m.id" class="member-item">
                <el-avatar :size="32" :src="m.avatar || undefined">{{ (m.nickname || '?')[0] }}</el-avatar>
                <div class="member-info">
                  <span class="member-name">{{ m.nickname }}</span>
                  <el-tag v-if="m.role === 'OWNER'" size="small" type="warning">{{ $t('room.detail.ownerTag') }}</el-tag>
                </div>
                <el-button v-if="isOwner && m.userId !== user.id" text type="danger" size="small" @click="handleKick(m.userId)">{{ $t('common.remove') }}</el-button>
              </div>
            </div>
          </div>
        </div>
      </el-tab-pane>
      <el-tab-pane :label="$t('room.detail.whiteboardTab')" name="whiteboard">
        <div class="whiteboard-container" ref="whiteboardContainerRef" @mousemove="handleMouseMove" @mouseleave="handleMouseLeave">
          <WhiteboardPanel ref="whiteboardRef" :code="code" />
          <!-- Remote cursors -->
          <div
            v-for="cursor in remoteCursors"
            :key="cursor.userId"
            class="remote-cursor"
            :style="{ left: cursor.x + 'px', top: cursor.y + 'px' }"
          >
            <svg width="16" height="20" viewBox="0 0 16 20" fill="none">
              <path d="M0 0L16 12H6L3 20L0 0Z" :fill="cursor.color" />
            </svg>
            <span class="cursor-label" :style="{ background: cursor.color }">{{ cursor.nickname }}</span>
          </div>
        </div>
      </el-tab-pane>
    </el-tabs>
    </template>

    <div v-if="!connected" class="connection-status">
      <el-tag type="info">{{ $t('room.detail.connecting') }}</el-tag>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, nextTick, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '../../store/user'
import { room } from '../../api/modules'
import { createStompClient } from '../../utils/websocket'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useI18n } from 'vue-i18n'
import dayjs from 'dayjs'
import WhiteboardPanel from './whiteboard/WhiteboardPanel.vue'

const route = useRoute()
const router = useRouter()
const store = useUserStore()
const user = store.user
const code = route.params.code

const { t } = useI18n()

const roomInfo = ref({})
const members = ref([])
const messages = ref([])
const inputMsg = ref('')
const connected = ref(false)
const messagesRef = ref(null)
const activeTab = ref(route.query.tab === 'whiteboard' ? 'whiteboard' : 'chat')
const whiteboardRef = ref(null)
const whiteboardContainerRef = ref(null)
const remoteCursors = ref([])

const cursorColors = ['#f56c6c', '#e6a23c', '#67c23a', '#409eff', '#909399', '#8e44ad', '#1abc9c', '#e74c3c']
let cursorColorMap = {}
let cursorThrottleTimer = null

let stompClient = null
let isFirstConnect = true

const isOwner = computed(() => roomInfo.value.ownerId === user.id)

function formatTime(timestamp) {
  if (!timestamp) return ''
  const d = dayjs(timestamp)
  const today = dayjs()
  if (d.isSame(today, 'day')) return d.format('HH:mm')
  return d.format('MM-DD HH:mm')
}

async function loadRoomInfo() {
  try {
    const res = await room.info(code)
    roomInfo.value = res.data.room
    members.value = res.data.members
  } catch (e) {
    ElMessage.error(t('room.detail.notFound'))
    router.push('/front/room')
  }
}

async function loadRecentMessages() {
  try {
    const res = await room.messages(code)
    const list = res.data || []
    if (list.length > 0) {
      messages.value = list
      scrollToBottom()
    }
  } catch (e) {
    // ignore
  }
}

function connectWebSocket() {
  stompClient = createStompClient(store.token)

  stompClient.onConnect = () => {
    connected.value = true
    if (!isFirstConnect) {
      loadRecentMessages()
    }
    isFirstConnect = false

    stompClient.subscribe('/topic/room/' + code + '/messages', (message) => {
      const msg = JSON.parse(message.body)

      if (msg.type === 'ROOM_CLOSED') {
        ElMessage.warning(t('room.detail.closedMsg'))
        router.push('/front/room')
        return
      }

      if (msg.type === 'KICK' && msg.targetUserId === user.id) {
        ElMessage.warning(t('room.detail.kickedMsg'))
        router.push('/front/room')
        return
      }

      messages.value.push(msg)
      scrollToBottom()
      if (msg.type === 'JOIN' || msg.type === 'LEAVE' || msg.type === 'KICK') {
        loadRoomInfo()
      }
    })

    stompClient.subscribe('/topic/room/' + code + '/whiteboard', (message) => {
      const update = JSON.parse(message.body)
      if (update.operatorId === user.id) return
      if (whiteboardRef.value) {
        whiteboardRef.value.applyRemoteUpdate(update)
      }
    })

    stompClient.subscribe('/topic/room/' + code + '/cursor', (message) => {
      const data = JSON.parse(message.body)
      if (data.userId === user.id) return
      const idx = remoteCursors.value.findIndex(c => c.userId === data.userId)
      const cursorData = {
        userId: data.userId,
        nickname: data.nickname,
        x: data.x,
        y: data.y,
        color: getCursorColor(data.userId)
      }
      if (idx !== -1) {
        remoteCursors.value[idx] = cursorData
      } else {
        remoteCursors.value.push(cursorData)
      }
      if (data.x < 0 && data.y < 0) {
        remoteCursors.value = remoteCursors.value.filter(c => c.userId !== data.userId)
      }
    })
  }

  stompClient.onDisconnect = () => {
    connected.value = false
  }

  stompClient.onStompError = () => {
    connected.value = false
  }

  stompClient.activate()
}

function sendMessage() {
  if (!inputMsg.value.trim() || !connected.value) return
  stompClient.publish({
    destination: '/app/room/' + code + '/chat',
    body: JSON.stringify({ content: inputMsg.value.trim() })
  })
  inputMsg.value = ''
}

function scrollToBottom() {
  nextTick(() => {
    if (messagesRef.value) {
      messagesRef.value.scrollTop = messagesRef.value.scrollHeight
    }
  })
}

function copyCode() {
  navigator.clipboard.writeText(code)
  ElMessage.success(t('room.codeCopied'))
}

async function handleLeave() {
  await ElMessageBox.confirm(t('room.detail.leaveConfirm'), t('common.notice'))
  await room.leave(code)
  router.push('/front/room')
}

async function handleClose() {
  await ElMessageBox.confirm(t('room.detail.closeConfirm'), t('common.warning'), { type: 'warning' })
  await room.close(code)
  ElMessage.success(t('room.detail.closed'))
  router.push('/front/room')
}

async function handleKick(userId) {
  await ElMessageBox.confirm(t('room.detail.kickConfirm'), t('common.notice'))
  await room.kick(code, userId)
}

function getCursorColor(userId) {
  if (!cursorColorMap[userId]) {
    const idx = Object.keys(cursorColorMap).length % cursorColors.length
    cursorColorMap[userId] = cursorColors[idx]
  }
  return cursorColorMap[userId]
}

function handleMouseMove(e) {
  if (activeTab.value !== 'whiteboard' || !connected.value) return
  if (cursorThrottleTimer) return
  cursorThrottleTimer = setTimeout(() => { cursorThrottleTimer = null }, 50)
  const rect = whiteboardContainerRef.value.getBoundingClientRect()
  const x = e.clientX - rect.left
  const y = e.clientY - rect.top
  stompClient.publish({
    destination: '/app/room/' + code + '/cursor',
    body: JSON.stringify({ x, y })
  })
}

function handleMouseLeave() {
  if (!connected.value) return
  stompClient.publish({
    destination: '/app/room/' + code + '/cursor',
    body: JSON.stringify({ x: -100, y: -100 })
  })
}

onMounted(() => {
  loadRoomInfo()
  loadRecentMessages()
  connectWebSocket()
})

onUnmounted(() => {
  if (stompClient) {
    stompClient.deactivate()
  }
})
</script>

<style scoped>
.room-detail { max-width: 1200px; margin: 20px auto; padding: 0 20px; }
.room-top-bar { display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px; padding: 12px 16px; background: #f5f7fa; border-radius: 8px; }
.room-title { display: flex; align-items: center; gap: 10px; }
.room-title h3 { margin: 0; }
.room-tabs { margin-top: 0; }
.room-body { display: flex; gap: 16px; height: calc(100vh - 320px); min-height: 400px; }
.chat-area { flex: 1; display: flex; flex-direction: column; border: 1px solid #e4e7ed; border-radius: 8px; overflow: hidden; }
.chat-messages { flex: 1; overflow-y: auto; padding: 16px; display: flex; flex-direction: column; gap: 10px; }
.chat-input { display: flex; gap: 8px; padding: 12px; border-top: 1px solid #e4e7ed; }
.chat-input .el-input { flex: 1; }
.chat-msg { max-width: 70%; }
.msg-self { align-self: flex-end; }
.msg-self .msg-bubble { background: #409eff; color: #fff; }
.msg-self .msg-bubble .msg-time { color: rgba(255,255,255,0.7); }
.msg-sender { font-size: 12px; color: #999; margin-bottom: 2px; }
.msg-bubble { padding: 8px 12px; border-radius: 8px; background: #f0f2f5; word-break: break-word; display: inline-block; }
.msg-time { display: inline-block; font-size: 11px; color: #aaa; margin-left: 8px; vertical-align: bottom; }
.msg-system { align-self: center; }
.system-msg { font-size: 12px; color: #999; text-align: center; padding: 4px 12px; background: #fafafa; border-radius: 12px; }
.member-panel { width: 240px; border: 1px solid #e4e7ed; border-radius: 8px; padding: 16px; overflow-y: auto; }
.member-panel h4 { margin: 0 0 12px; }
.member-list { display: flex; flex-direction: column; gap: 10px; }
.member-item { display: flex; align-items: center; gap: 8px; }
.member-info { flex: 1; display: flex; align-items: center; gap: 4px; }
.member-name { font-size: 14px; }
.whiteboard-container { height: calc(100vh - 320px); min-height: 400px; border: 1px solid #e4e7ed; border-radius: 8px; overflow: hidden; position: relative; }
.remote-cursor { position: absolute; pointer-events: none; z-index: 999; transition: left 0.1s linear, top 0.1s linear; }
.cursor-label { display: inline-block; margin-left: 4px; margin-top: -2px; padding: 1px 6px; border-radius: 3px; font-size: 11px; color: #fff; white-space: nowrap; vertical-align: top; }
.connection-status { position: fixed; bottom: 20px; right: 20px; }
</style>
