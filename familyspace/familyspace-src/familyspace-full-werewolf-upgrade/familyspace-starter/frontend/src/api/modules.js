import http from './http'

export const authApi = {
  requestEmailCode: data => http.post('/auth/email/code', data),
  register: data => http.post('/auth/account/register', data),
  login: data => http.post('/auth/account/login', data),
  adminLogin: data => http.post('/auth/admin/login', data)
}

export const userApi = {
  me: () => http.get('/users/me'),
  search: publicId => http.get('/users/search', { params: { publicId } }),
  updateProfile: data => http.put('/users/me/profile', data)
}

export const fileApi = {
  upload: (file, onProgress) => {
    const form = new FormData()
    form.append('file', file)
    return http.post('/files/upload', form, {
      headers: { 'Content-Type': 'multipart/form-data' },
      onUploadProgress: onProgress ? (e) => {
        if (e.total) onProgress(Math.round((e.loaded / e.total) * 100))
      } : undefined
    })
  }
}

export const postApi = {
  feed: () => http.get('/posts/friends'),
  create: data => http.post('/posts', data),
  like: id => http.post(`/posts/${id}/like`),
  comment: (id, data) => http.post(`/posts/${id}/comments`, data),
  delete: id => http.post(`/posts/${id}/delete`)
}

export const friendApi = {
  request: data => http.post('/friends/request', data),
  pending: () => http.get('/friends/requests'),
  accept: requestId => http.post('/friends/accept', { requestId }),
  reject: requestId => http.post('/friends/reject', { requestId }),
  list: () => http.get('/friends'),
  remove: friendUserId => http.delete(`/friends/${friendUserId}`),
  block: friendUserId => http.post(`/friends/${friendUserId}/block`),
  unblock: friendUserId => http.post(`/friends/${friendUserId}/unblock`)
}

export const groupApi = {
  create: data => http.post('/groups', data),
  list: () => http.get('/groups'),
  detail: groupId => http.get(`/groups/${groupId}`),
  update: (groupId, data) => http.put(`/groups/${groupId}`, data),
  members: groupId => http.get(`/groups/${groupId}/members`),
  addMember: (groupId, userId) => http.post(`/groups/${groupId}/members`, { userId }),
  addMemberByPublicId: (groupId, publicId) => http.post(`/groups/${groupId}/members/by-public-id`, { publicId }),
  removeMember: (groupId, userId) => http.delete(`/groups/${groupId}/members/${userId}`),
  leave: groupId => http.post(`/groups/${groupId}/leave`),
  dismiss: groupId => http.delete(`/groups/${groupId}`),
  messages: groupId => http.get(`/groups/${groupId}/messages`),
  sendMessage: (groupId, data) => http.post(`/groups/${groupId}/messages`, data)
}

export const gameApi = {
  rooms: () => http.get('/games/rooms'),
  publicRooms: () => http.get('/games/rooms/public'),
  myRooms: () => http.get('/games/rooms/my'),
  myRoomCount: () => http.get('/games/rooms/my-count'),
  room: id => http.get(`/games/rooms/${id}`),
  roomByCode: code => http.get(`/games/rooms/code/${code}`),
  createRoom: data => http.post('/games/rooms', data),
  join: id => http.post(`/games/rooms/${id}/join`),
  joinByCode: code => http.post(`/games/rooms/code/${code}/join`),
  start: (id, data) => http.post(`/games/rooms/${id}/start`, data),
  addBots: (id, data) => http.post(`/games/rooms/${id}/bots/add`, data),
  removeBots: (id, data) => http.post(`/games/rooms/${id}/bots/remove`, data),
  updateBotLevel: (id, data) => http.put(`/games/rooms/${id}/bot-level`, data),
  deleteRoom: id => http.delete(`/games/rooms/${id}`),
  action: (id, data) => http.post(`/games/rooms/${id}/action`, data),
  actions: id => http.get(`/games/rooms/${id}/actions`),
  finishRoom: id => http.post(`/games/rooms/${id}/finish`),
  undoRequest: (id, data) => http.post(`/games/rooms/${id}/undo-request`, data),
  undoRespond: (id, data) => http.post(`/games/rooms/${id}/undo-respond`, data),
  gomokuState: id => http.get(`/games/rooms/${id}/gomoku/state`),
  gomokuMove: (id, data) => http.post(`/games/rooms/${id}/gomoku/move`, data),
  gomokuHint: id => http.get(`/games/rooms/${id}/gomoku/hint`),
  gomokuReset: id => http.post(`/games/rooms/${id}/gomoku/reset`),
  gomokuEnd: id => http.post(`/games/rooms/${id}/gomoku/end`),
  mahjongState: id => http.get(`/games/rooms/${id}/mahjong/state`),
  mahjongReset: id => http.post(`/games/rooms/${id}/mahjong/reset`),
  mahjongDraw: id => http.post(`/games/rooms/${id}/mahjong/draw`),
  mahjongDiscard: (id, data) => http.post(`/games/rooms/${id}/mahjong/discard`, data),
  mahjongEnd: id => http.post(`/games/rooms/${id}/mahjong/end`),
  // 狼人杀专属接口
  werewolfInit: id => http.post(`/games/rooms/${id}/werewolf/init`),
  werewolfState: id => http.get(`/games/rooms/${id}/werewolf/state`),
  werewolfWolfKill: (id, targetId) => http.post(`/games/rooms/${id}/werewolf/wolf-kill`, { targetId }),
  werewolfGuardProtect: (id, targetId) => http.post(`/games/rooms/${id}/werewolf/guard-protect`, { targetId }),
  werewolfSeerCheck: (id, targetId) => http.post(`/games/rooms/${id}/werewolf/seer-check`, { targetId }),
  werewolfWitchAction: (id, data) => http.post(`/games/rooms/${id}/werewolf/witch-action`, data),
  werewolfSheriffVote: (id, candidateId) => http.post(`/games/rooms/${id}/werewolf/sheriff-vote`, { candidateId }),
  werewolfVote: (id, targetId) => http.post(`/games/rooms/${id}/werewolf/vote`, { targetId }),
  werewolfSelfExplode: id => http.post(`/games/rooms/${id}/werewolf/self-explode`),
  werewolfHunterShoot: (id, targetId) => http.post(`/games/rooms/${id}/werewolf/hunter-shoot`, { targetId }),
  werewolfHunterSkip: id => http.post(`/games/rooms/${id}/werewolf/hunter-skip`),
  werewolfSpeech: id => http.post(`/games/rooms/${id}/werewolf/speech`),
  werewolfLastWords: id => http.post(`/games/rooms/${id}/werewolf/last-words`),
  werewolfMyRole: id => http.get(`/games/rooms/${id}/werewolf/my-role`),
  werewolfWolfTeammates: id => http.get(`/games/rooms/${id}/werewolf/wolf-teammates`)
}


export const adminApi = {
  users: () => http.get('/admin/users'),
  assignAdmin: data => http.post('/admin/admins', data),
  revokeAdmin: publicId => http.delete(`/admin/admins/${publicId}`),
  ban: data => http.post('/admin/users/ban', data),
  unban: publicId => http.post(`/admin/users/${publicId}/unban`),
  mute: data => http.post('/admin/users/mute', data),
  appeals: () => http.get('/admin/appeals'),
  submitAppeal: data => http.post('/admin/appeals', data),
  handleAppeal: (id, data) => http.post(`/admin/appeals/${id}/handle`, data),
  changePassword: data => http.post('/admin/password', data),
  aiChat: data => http.post('/admin/ai/chat', data),
  roomStats: () => http.get('/admin/rooms'),
  cleanupRooms: mode => http.delete('/admin/rooms/cleanup', { data: { mode } }),
  adminDeleteRoom: roomId => http.delete(`/admin/rooms/${roomId}`)
}

export const aiApi = {
  usage: () => http.get('/ai/usage'),
  chat: data => http.post('/ai/chat', data),
  gameHint: data => http.post('/ai/game/hint', data),
  replay: data => http.post('/ai/game/replay', data),
  groupSummary: data => http.post('/ai/group/summary', data),
  werewolfJudge: data => http.post('/ai/werewolf/judge', data)
}
