import { defineStore } from 'pinia'
import { notification } from '../api/modules'
import { createStompClient } from '../utils/websocket'
import { ElNotification } from 'element-plus'

export const useNotificationStore = defineStore('notification', {
  state: () => ({
    unreadCount: 0,
    stompClient: null
  }),
  actions: {
    async fetchUnreadCount() {
      try {
        const res = await notification.unreadCount()
        this.unreadCount = res.data.count
      } catch (e) {
        // ignore
      }
    },
    connectWebSocket(token, userId) {
      if (this.stompClient) return
      this.stompClient = createStompClient(token)
      this.stompClient.onConnect = () => {
        this.stompClient.subscribe('/topic/user/' + userId + '/notifications', (message) => {
          this.unreadCount++
          const data = JSON.parse(message.body)
          ElNotification({
            title: data.title,
            message: data.content,
            type: 'info',
            duration: 4000
          })
        })
      }
      this.stompClient.activate()
    },
    disconnectWebSocket() {
      if (this.stompClient) {
        this.stompClient.deactivate()
        this.stompClient = null
      }
    },
    decrementUnread() {
      if (this.unreadCount > 0) this.unreadCount--
    },
    clearUnread() {
      this.unreadCount = 0
    }
  }
})
