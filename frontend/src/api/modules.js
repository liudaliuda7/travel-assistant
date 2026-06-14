import http from './index'

export const auth = {
  login: (data) => http.post('/auth/login', data),
  register: (data) => http.post('/auth/register', data),
  me: () => http.get('/auth/me'),
  logout: () => http.post('/auth/logout'),
  changePassword: (data) => http.post('/auth/password', data),
  updateProfile: (data) => http.post('/auth/profile', data)
}

export const pub = {
  home: () => http.get('/public/home'),
  scenicTypes: () => http.get('/public/scenic/types'),
  scenicList: (params) => http.get('/public/scenic/list', { params }),
  scenicDetail: (id) => http.get('/public/scenic/' + id),
  scenicComments: (id, params) => http.get('/public/scenic/' + id + '/comments', { params }),
  scenicCommentStats: (id) => http.get('/public/scenic/' + id + '/comment-stats'),
  hotelList: (params) => http.get('/public/hotel/list', { params }),
  hotelDetail: (id) => http.get('/public/hotel/' + id),
  routeList: (params) => http.get('/public/route/list', { params }),
  routeDetail: (id) => http.get('/public/route/' + id),
  foodTypes: () => http.get('/public/food/types'),
  foodList: (params) => http.get('/public/food/list', { params }),
  newsList: (params) => http.get('/public/news/list', { params }),
  newsDetail: (id) => http.get('/public/news/' + id),
  shareList: (params) => http.get('/public/share/list', { params }),
  shareDetail: (id) => http.get('/public/share/' + id),
  noteList: (params) => http.get('/public/note/list', { params }),
  noteDetail: (id) => http.get('/public/note/' + id),
  noteComments: (id, params) => http.get('/public/note/' + id + '/comments', { params }),
  search: (params) => http.get('/public/search', { params }),
  searchSuggest: (params) => http.get('/public/search/suggest', { params }),
  searchHot: (params) => http.get('/public/search/hot', { params })
}

export const user = {
  bookTicket: (data) => http.post('/user/ticket/book', data),
  myTickets: (params) => http.get('/user/ticket/list', { params }),
  cancelTicket: (id) => http.post('/user/ticket/cancel/' + id),
  bookHotel: (data) => http.post('/user/hotel/book', data),
  myHotels: (params) => http.get('/user/hotel/list', { params }),
  cancelHotel: (id) => http.post('/user/hotel/cancel/' + id),
  toggleFavorite: (data) => http.post('/user/favorite/toggle', data),
  myFavorites: (params) => http.get('/user/favorite/list', { params }),
  checkFavorite: (params) => http.get('/user/favorite/check', { params }),
  publishShare: (data) => http.post('/user/share/publish', data),
  myShares: () => http.get('/user/share/mine'),
  deleteShare: (id) => http.delete('/user/share/' + id),
  likeShare: (id) => http.post('/user/share/like/' + id),
  savePlan: (data) => http.post('/user/plan/save', data),
  myPlans: () => http.get('/user/plan/list'),
  deletePlan: (id) => http.delete('/user/plan/' + id),
  publishNote: (data) => http.post('/user/note/publish', data),
  myNotes: () => http.get('/user/note/list'),
  deleteNote: (id) => http.delete('/user/note/' + id),
  likeNote: (id) => http.post('/user/note/like/' + id),
  postComment: (data) => http.post('/user/comment/scenic', data),
  updateComment: (id, data) => http.put('/user/comment/scenic/' + id, data),
  deleteComment: (id) => http.delete('/user/comment/scenic/' + id),
  postNoteComment: (data) => http.post('/user/comment/note', data),
  exportCalendar: (planId) => http.get('/user/plan/' + planId + '/calendar', { responseType: 'blob' }),
  setReminder: (planId, data) => http.post('/user/plan/' + planId + '/reminder', data),
  getReminderStatus: (planId) => http.get('/user/plan/' + planId + '/reminder/status')
}

export const payment = {
  create: (data) => http.post('/user/payment/create', data),
  status: (paymentNo) => http.get('/user/payment/status/' + paymentNo),
  refund: (data) => http.post('/user/payment/refund', data),
  records: (params) => http.get('/user/payment/records', { params }),
  cashierInfo: (paymentNo) => http.get('/mock-pay/cashier', { params: { paymentNo } }),
  confirmPay: (data) => http.post('/mock-pay/confirm', data)
}

export const ai = {
  chat: (message) => http.post('/ai/chat', { message }),
  generatePlan: (data) => http.post('/ai/generate-plan', data)
}

export const qa = {
  list: (params) => http.get('/public/qa/list', { params }),
  hot: (params) => http.get('/public/qa/hot', { params }),
  detail: (id) => http.get('/public/qa/' + id),
  postQuestion: (data) => http.post('/user/qa/question', data),
  postAnswer: (data) => http.post('/user/qa/answer', data),
  accept: (answerId, data) => http.post('/user/qa/accept/' + answerId, data),
  myQuestions: (params) => http.get('/user/qa/my-questions', { params }),
  myAnswers: (params) => http.get('/user/qa/my-answers', { params }),
  deleteQuestion: (id) => http.delete('/user/qa/question/' + id),
  deleteAnswer: (id) => http.delete('/user/qa/answer/' + id)
}

export const recommend = {
  list: (params) => http.get('/user/recommend/list', { params }),
  dislike: (data) => http.post('/user/recommend/dislike', data),
  profile: () => http.get('/user/recommend/profile'),
  refresh: (params) => http.post('/user/recommend/refresh', null, { params }),
  hot: (params) => http.get('/public/recommend/hot', { params })
}

export const room = {
  create: (data) => http.post('/user/room/create', data),
  join: (data) => http.post('/user/room/join', data),
  list: () => http.get('/user/room/list'),
  info: (code) => http.get('/user/room/' + code + '/info'),
  members: (code) => http.get('/user/room/' + code + '/members'),
  messages: (code) => http.get('/user/room/' + code + '/messages'),
  leave: (code) => http.post('/user/room/' + code + '/leave'),
  close: (code) => http.post('/user/room/' + code + '/close'),
  kick: (code, userId) => http.post('/user/room/' + code + '/kick/' + userId),
  whiteboard: (code) => http.get('/user/room/' + code + '/whiteboard'),
  whiteboardAdd: (code, data) => http.post('/user/room/' + code + '/whiteboard/add', data),
  whiteboardRemove: (code, id) => http.post('/user/room/' + code + '/whiteboard/remove/' + id),
  whiteboardMove: (code, id, data) => http.post('/user/room/' + code + '/whiteboard/move/' + id, data),
  whiteboardImport: (code, data) => http.post('/user/room/' + code + '/whiteboard/import', data)
}

export const routeOptimize = {
  optimize: (data) => http.post('/route-optimize/optimize', data),
  calculate: (data) => http.post('/route-optimize/calculate', data),
  spots: (city) => http.get('/route-optimize/spots', { params: { city } })
}

export const weather = {
  current: (city) => http.get('/weather/now', { params: { city } }),
  forecast: (city) => http.get('/weather/forecast', { params: { city } }),
  air: (city) => http.get('/weather/air', { params: { city } }),
  full: (city) => http.get('/weather/full', { params: { city } }),
  stats: () => http.get('/weather/stats'),
  clearCache: () => http.post('/weather/cache/clear')
}

export const notification = {
  list: (params) => http.get('/user/notification/list', { params }),
  unreadCount: () => http.get('/user/notification/unread-count'),
  markRead: (id) => http.post('/user/notification/read/' + id),
  markAllRead: () => http.post('/user/notification/read-all'),
  remove: (id) => http.delete('/user/notification/' + id)
}

export const coupon = {
  available: () => http.get('/user/coupon/available'),
  claim: (couponId) => http.post('/user/coupon/claim/' + couponId),
  mine: (params) => http.get('/user/coupon/mine', { params }),
  usable: (params) => http.get('/user/coupon/usable', { params }),
  points: () => http.get('/user/coupon/points'),
  pointsRecords: (params) => http.get('/user/coupon/points/records', { params })
}

export const social = {
  follow: (userId) => http.post('/user/social/follow/' + userId),
  unfollow: (userId) => http.post('/user/social/unfollow/' + userId),
  isFollowing: (userId) => http.get('/user/social/is-following/' + userId),
  following: () => http.get('/user/social/following'),
  followers: () => http.get('/user/social/followers'),
  followCounts: () => http.get('/user/social/following-count'),
  feed: (params) => http.get('/user/social/feed', { params }),
  likeFeed: (data) => http.post('/user/social/feed/like', data),
  unlikeFeed: (data) => http.post('/user/social/feed/unlike', data),
  feedComments: (params) => http.get('/user/social/feed/comments', { params }),
  postFeedComment: (data) => http.post('/user/social/feed/comment', data),
  userProfile: (userId) => http.get('/public/user/profile/' + userId)
}

const adminCrud = (base) => ({
  list: (params) => http.get(`/admin/${base}/list`, { params }),
  save: (data) => http.post(`/admin/${base}/save`, data),
  remove: (id) => http.delete(`/admin/${base}/${id}`)
})

export const admin = {
  dashboard: () => http.get('/admin/dashboard'),
  user: adminCrud('user'),
  scenicType: adminCrud('scenic-type'),
  scenic: adminCrud('scenic'),
  hotel: adminCrud('hotel'),
  route: adminCrud('route'),
  foodType: adminCrud('food-type'),
  food: adminCrud('food'),
  news: adminCrud('news'),
  share: {
    ...adminCrud('share'),
    audit: (id, auditStatus) => http.post('/admin/share/audit/' + id + '?auditStatus=' + auditStatus)
  },
  ticketOrder: {
    list: (params) => http.get('/admin/ticket-order/list', { params }),
    updateStatus: (id, status) => http.post(`/admin/ticket-order/status/${id}?status=${status}`),
    remove: (id) => http.delete(`/admin/ticket-order/${id}`)
  },
  hotelOrder: {
    list: (params) => http.get('/admin/hotel-order/list', { params }),
    updateStatus: (id, status) => http.post(`/admin/hotel-order/status/${id}?status=${status}`),
    remove: (id) => http.delete(`/admin/hotel-order/${id}`)
  },
  plan: {
    list: (params) => http.get('/admin/plan/list', { params }),
    remove: (id) => http.delete(`/admin/plan/${id}`),
    audit: (id, auditStatus) => http.post('/admin/plan/audit/' + id + '?auditStatus=' + auditStatus)
  },
  note: {
    list: (params) => http.get('/admin/note/list', { params }),
    audit: (id, auditStatus) => http.post('/admin/note/audit/' + id + '?auditStatus=' + auditStatus),
    remove: (id) => http.delete(`/admin/note/${id}`)
  },
  comment: {
    list: (params) => http.get('/admin/comment/list', { params }),
    remove: (id) => http.delete(`/admin/comment/${id}`)
  },
  room: {
    list: (params) => http.get('/admin/room/list', { params }),
    dissolve: (id) => http.post(`/admin/room/dissolve/${id}`)
  },
  notification: {
    list: (params) => http.get('/admin/notification/list', { params })
  },
  analytics: {
    scenicHeat: (params) => http.get('/admin/analytics/scenic-heat', { params }),
    userFunnel: (params) => http.get('/admin/analytics/user-funnel', { params }),
    aiPlanStats: (params) => http.get('/admin/analytics/ai-plan-stats', { params }),
    whiteboardActivity: (params) => http.get('/admin/analytics/whiteboard-activity', { params }),
    routeHeatmap: (params) => http.get('/admin/analytics/route-heatmap', { params }),
    recommendStats: (params) => http.get('/admin/analytics/recommend-stats', { params }),
    userProfiles: () => http.get('/admin/analytics/user-profiles')
  },
  coupon: {
    list: (params) => http.get('/admin/coupon/list', { params }),
    save: (data) => http.post('/admin/coupon/save', data),
    remove: (id) => http.delete('/admin/coupon/' + id),
    status: (id, status) => http.post(`/admin/coupon/status/${id}?status=${status}`),
    stats: () => http.get('/admin/coupon/stats')
  },
  points: {
    records: (params) => http.get('/admin/points/records', { params }),
    stats: () => http.get('/admin/points/stats')
  },
  social: {
    relations: () => http.get('/admin/social/relations'),
    abnormal: () => http.get('/admin/social/abnormal'),
    stats: () => http.get('/admin/social/user-stats')
  },
  i18n: {
    list: (params) => http.get('/admin/i18n/list', { params }),
    save: (data) => http.post('/admin/i18n/save', data),
    batchSave: (data) => http.post('/admin/i18n/batch-save', data),
    remove: (id) => http.delete('/admin/i18n/delete/' + id),
    stats: () => http.get('/admin/i18n/stats'),
    export: (locale) => http.get('/admin/i18n/export/' + locale)
  },
  search: {
    logs: (params) => http.get('/admin/search/logs', { params }),
    hotRanking: (params) => http.get('/admin/search/hot-ranking', { params }),
    stats: () => http.get('/admin/search/stats'),
    reindex: () => http.post('/admin/search/reindex')
  },
  payment: {
    list: (params) => http.get('/admin/payment/list', { params }),
    stats: () => http.get('/admin/payment/stats'),
    refundList: (params) => http.get('/admin/refund/list', { params }),
    processRefund: (id, data) => http.post(`/admin/refund/process/${id}`, null, { params: data }),
    exportExcel: (params) => http.get('/admin/payment/export', { params, responseType: 'blob' })
  },
  order: {
    verify: (data) => http.post('/admin/order/verify', data)
  },
  qa: {
    list: (params) => http.get('/admin/qa/list', { params }),
    audit: (id, status) => http.post(`/admin/qa/audit/${id}?status=${status}`),
    remove: (id) => http.delete('/admin/qa/' + id),
    removeAnswer: (id) => http.delete('/admin/qa/answer/' + id),
    hot: (params) => http.get('/admin/qa/hot', { params }),
    getAiSwitch: () => http.get('/admin/qa/ai-switch'),
    setAiSwitch: (enabled) => http.post('/admin/qa/ai-switch', { enabled })
  },
  reminderTemplate: {
    list: () => http.get('/admin/reminder-template/list'),
    save: (data) => http.post('/admin/reminder-template/save', data),
    remove: (id) => http.delete('/admin/reminder-template/' + id),
    stats: () => http.get('/admin/reminder/stats')
  }
}
