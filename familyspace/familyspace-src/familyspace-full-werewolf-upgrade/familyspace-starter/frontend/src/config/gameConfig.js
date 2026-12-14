export const GAME_CONFIGS = {
  GOMOKU: {
    code: 'GOMOKU',
    label: '五子棋',
    defaultRoomName: '云朵五子棋房间',
    defaultMaxPlayers: 2,
    routeName: '五子棋对局页面'
  },
  CHINESE_CHESS: {
    code: 'CHINESE_CHESS',
    label: '中国象棋',
    defaultRoomName: '云朵象棋房间',
    defaultMaxPlayers: 2,
    routeName: '中国象棋对局页面'
  },
  DOUDIZHU: {
    code: 'DOUDIZHU',
    label: '斗地主',
    defaultRoomName: '云朵斗地主房间',
    defaultMaxPlayers: 3,
    routeName: '斗地主对局页面'
  },
  MAHJONG: {
    code: 'MAHJONG',
    label: '大众麻将',
    defaultRoomName: '云朵麻将房间',
    defaultMaxPlayers: 4,
    routeName: '大众麻将对局页面'
  },
  WEREWOLF: {
    code: 'WEREWOLF',
    label: '狼人杀',
    defaultRoomName: '云朵狼人杀房间',
    defaultMaxPlayers: 8,
    routeName: '狼人杀对局页面'
  }
}

export const GAME_OPTIONS = Object.values(GAME_CONFIGS)
export const DEFAULT_GAME_CODE = 'GOMOKU'

export function normalizeGameCode(code) {
  const upper = String(code || DEFAULT_GAME_CODE).trim().toUpperCase()
  return GAME_CONFIGS[upper] ? upper : DEFAULT_GAME_CODE
}

export function gameName(code) {
  return GAME_CONFIGS[normalizeGameCode(code)]?.label || String(code || '')
}

export function defaultRoomName(code) {
  return GAME_CONFIGS[normalizeGameCode(code)]?.defaultRoomName || 'FamilySpace 游戏房间'
}

export function defaultMaxPlayers(code) {
  return GAME_CONFIGS[normalizeGameCode(code)]?.defaultMaxPlayers || 2
}

const DEFAULT_ROOM_NAME_SET = new Set(Object.values(GAME_CONFIGS).map(item => item.defaultRoomName))

export function looksLikeSystemDefaultRoomName(name) {
  return DEFAULT_ROOM_NAME_SET.has(String(name || '').trim())
}

export function displayRoomName(room) {
  const code = normalizeGameCode(room?.gameCode)
  const rawName = String(room?.roomName || '').trim()
  const fallback = defaultRoomName(code)

  // 兼容旧数据：以前所有房间都可能被写成“云朵五子棋房间”。
  // 如果房间名刚好是任意游戏的系统默认名，并且和真实 gameCode 不匹配，显示真实游戏默认名。
  if (!rawName || (looksLikeSystemDefaultRoomName(rawName) && rawName !== fallback)) {
    return fallback
  }
  return rawName
}
