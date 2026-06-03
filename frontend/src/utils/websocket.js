import { Client } from '@stomp/stompjs'
import SockJS from 'sockjs-client/dist/sockjs'

export function createStompClient(token) {
  const baseUrl = window.location.protocol + '//' + window.location.host
  const client = new Client({
    webSocketFactory: () => new SockJS(baseUrl + '/api/ws?token=' + token),
    reconnectDelay: 5000,
    heartbeatIncoming: 10000,
    heartbeatOutgoing: 10000
  })
  return client
}
