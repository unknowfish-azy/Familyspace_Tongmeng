import { ref, watch, onBeforeUnmount } from 'vue'
import { Client } from '@stomp/stompjs'
import SockJS from 'sockjs-client'

/**
 * FamilySpace 实时游戏 WebSocket 连接 composable
 * 使用 STOMP over SockJS，自动重连，提供响应式游戏状态
 */
export function useGameWebSocket(roomId) {
  const isConnected = ref(false)
  const gameState = ref(null)
  const lastAction = ref(null)
  const currentPhase = ref(null)
  const chatMessages = ref([])
  const privateData = ref(null)
  const connectionError = ref(null)

  let client = null
  let reconnectAttempts = 0
  const MAX_RECONNECT_DELAY = 30000

  function getReconnectDelay() {
    const delay = Math.min(1000 * Math.pow(2, reconnectAttempts), MAX_RECONNECT_DELAY)
    reconnectAttempts++
    return delay
  }

  function connect() {
    if (!roomId) {
      console.warn('[GameWS] roomId is required for WebSocket connection')
      return
    }

    const sockjs = new SockJS('/ws')
    client = new Client({
      webSocketFactory: () => sockjs,
      debug: false,
      reconnectDelay: 5000,
      heartbeatIncoming: 15000,
      heartbeatOutgoing: 15000,

      onConnect: () => {
        isConnected.value = true
        connectionError.value = null
        reconnectAttempts = 0
        console.log('[GameWS] Connected to room', roomId)

        // 订阅游戏状态更新
        client.subscribe(`/topic/game/${roomId}/state`, (msg) => {
          try { gameState.value = JSON.parse(msg.body) } catch (e) {
            console.warn('[GameWS] Failed to parse state:', e)
          }
        })

        // 订阅玩家操作
        client.subscribe(`/topic/game/${roomId}/action`, (msg) => {
          try { lastAction.value = JSON.parse(msg.body) } catch (e) {
            console.warn('[GameWS] Failed to parse action:', e)
          }
        })

        // 订阅阶段变更
        client.subscribe(`/topic/game/${roomId}/phase`, (msg) => {
          try { currentPhase.value = JSON.parse(msg.body) } catch (e) {
            console.warn('[GameWS] Failed to parse phase:', e)
          }
        })

        // 订阅聊天消息
        client.subscribe(`/topic/game/${roomId}/chat`, (msg) => {
          try {
            const chatMsg = JSON.parse(msg.body)
            chatMessages.value = [...chatMessages.value, chatMsg].slice(-100)
          } catch (e) {
            console.warn('[GameWS] Failed to parse chat:', e)
          }
        })

        // 订阅私有数据（身份信息、查验结果等）
        client.subscribe(`/user/queue/game/${roomId}/private`, (msg) => {
          try { privateData.value = JSON.parse(msg.body) } catch (e) {
            console.warn('[GameWS] Failed to parse private data:', e)
          }
        })

        // 发送连接确认
        client.publish({ destination: `/app/game.${roomId}.ping`, body: '{}' })
      },

      onDisconnect: () => {
        isConnected.value = false
        console.log('[GameWS] Disconnected from room', roomId)
      },

      onStompError: (frame) => {
        console.error('[GameWS] STOMP error:', frame.headers?.['message'])
        connectionError.value = frame.headers?.['message'] || 'WebSocket 连接错误'
      },

      onWebSocketError: (event) => {
        console.warn('[GameWS] WebSocket error, will retry...')
        connectionError.value = '正在重连...'
      }
    })

    client.activate()
  }

  function disconnect() {
    if (client) {
      client.deactivate()
      isConnected.value = false
    }
  }

  /** 发送聊天消息 */
  function sendChat(message) {
    if (client && isConnected.value) {
      client.publish({
        destination: `/app/game.${roomId}.chat`,
        body: JSON.stringify(message)
      })
    }
  }

  /** 清空聊天记录 */
  function clearChat() {
    chatMessages.value = []
  }

  // 自动连接
  connect()

  // 组件卸载时断开连接
  onBeforeUnmount(() => {
    disconnect()
  })

  return {
    isConnected,
    gameState,
    lastAction,
    currentPhase,
    chatMessages,
    privateData,
    connectionError,
    sendChat,
    clearChat,
    disconnect,
    connect
  }
}
