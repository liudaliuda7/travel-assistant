import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '../store/user'
import { useLanguageStore } from '../store/language'

const frontChildren = [
  { path: 'home', component: () => import('../views/front/Home.vue') },
  { path: 'scenic', component: () => import('../views/front/Scenic.vue') },
  { path: 'scenic/:id', component: () => import('../views/front/ScenicDetail.vue') },
  { path: 'hotel', component: () => import('../views/front/Hotel.vue') },
  { path: 'hotel/:id', component: () => import('../views/front/HotelDetail.vue') },
  { path: 'route', component: () => import('../views/front/Route.vue') },
  { path: 'route/:id', component: () => import('../views/front/RouteDetail.vue') },
  { path: 'share', component: () => import('../views/front/Share.vue') },
  { path: 'share/:id', component: () => import('../views/front/ShareDetail.vue') },
  { path: 'note', component: () => import('../views/front/Note.vue') },
  { path: 'note/:id', component: () => import('../views/front/NoteDetail.vue') },
  { path: 'food', component: () => import('../views/front/Food.vue') },
  { path: 'search', component: () => import('../views/front/SearchResult.vue') },
  { path: 'news', component: () => import('../views/front/News.vue') },
  { path: 'news/:id', component: () => import('../views/front/NewsDetail.vue') },
  { path: 'ai', component: () => import('../views/front/AiChat.vue') },
  { path: 'ai-plan', component: () => import('../views/front/AiPlan.vue') },
  { path: 'qa', component: () => import('../views/front/Qa.vue') },
  { path: 'qa/:id', component: () => import('../views/front/QaDetail.vue') },
  { path: 'route-map', component: () => import('../views/front/RouteMap.vue') },
  { path: 'coupon-center', component: () => import('../views/front/CouponCenter.vue'), meta: { requireAuth: true } },
  { path: 'feed', component: () => import('../views/front/FriendFeed.vue'), meta: { requireAuth: true } },
  { path: 'user/:id', component: () => import('../views/front/UserProfile.vue') },
  { path: 'room', component: () => import('../views/front/Room.vue'), meta: { requireAuth: true } },
  { path: 'room/:code', component: () => import('../views/front/RoomDetail.vue'), meta: { requireAuth: true } },
  { path: 'payment/:paymentNo', component: () => import('../views/front/Payment.vue'), meta: { requireAuth: true } },
  {
    path: 'me', component: () => import('../views/front/Me.vue'), meta: { requireAuth: true },
    children: [
      { path: '', redirect: 'profile' },
      { path: 'profile', component: () => import('../views/front/me/Profile.vue') },
      { path: 'password', component: () => import('../views/front/me/Password.vue') },
      { path: 'tickets', component: () => import('../views/front/me/MyTickets.vue') },
      { path: 'hotels', component: () => import('../views/front/me/MyHotels.vue') },
      { path: 'shares', component: () => import('../views/front/me/MyShares.vue') },
      { path: 'notes', component: () => import('../views/front/me/MyNotes.vue') },
      { path: 'plans', component: () => import('../views/front/me/MyPlans.vue') },
      { path: 'favorites', component: () => import('../views/front/me/MyFavorites.vue') },
      { path: 'follows', component: () => import('../views/front/me/MyFollows.vue') },
      { path: 'coupons', component: () => import('../views/front/me/MyCoupons.vue') },
      { path: 'notifications', component: () => import('../views/front/me/MyNotifications.vue') },
      { path: 'qa', component: () => import('../views/front/me/MyQa.vue') }
    ]
  }
]

const adminChildren = [
  { path: '', redirect: 'dashboard' },
  { path: 'dashboard', component: () => import('../views/admin/Dashboard.vue') },
  { path: 'data-board', component: () => import('../views/admin/DataBoard.vue') },
  { path: 'users', component: () => import('../views/admin/Users.vue') },
  { path: 'scenic-types', component: () => import('../views/admin/ScenicTypes.vue') },
  { path: 'scenics', component: () => import('../views/admin/Scenics.vue') },
  { path: 'hotels', component: () => import('../views/admin/Hotels.vue') },
  { path: 'routes', component: () => import('../views/admin/Routes.vue') },
  { path: 'food-types', component: () => import('../views/admin/FoodTypes.vue') },
  { path: 'foods', component: () => import('../views/admin/Foods.vue') },
  { path: 'news', component: () => import('../views/admin/News.vue') },
  { path: 'shares', component: () => import('../views/admin/Shares.vue') },
  { path: 'notes', component: () => import('../views/admin/Notes.vue') },
  { path: 'comments', component: () => import('../views/admin/Comments.vue') },
  { path: 'ticket-orders', component: () => import('../views/admin/TicketOrders.vue') },
  { path: 'hotel-orders', component: () => import('../views/admin/HotelOrders.vue') },
  { path: 'plans', component: () => import('../views/admin/Plans.vue') },
  { path: 'rooms', component: () => import('../views/admin/Rooms.vue') },
  { path: 'notifications', component: () => import('../views/admin/Notifications.vue') },
  { path: 'recommend', component: () => import('../views/admin/RecommendManage.vue') },
  { path: 'coupon-manage', component: () => import('../views/admin/CouponManage.vue') },
  { path: 'weather-config', component: () => import('../views/admin/WeatherConfig.vue') },
  { path: 'social-manage', component: () => import('../views/admin/SocialManage.vue') },
  { path: 'language', component: () => import('../views/admin/LanguageManage.vue') },
  { path: 'search-analytics', component: () => import('../views/admin/SearchAnalytics.vue') },
  { path: 'payment-transactions', component: () => import('../views/admin/PaymentTransactions.vue') },
  { path: 'qa-manage', component: () => import('../views/admin/QaManage.vue') },
  { path: 'reminder-manage', component: () => import('../views/admin/ReminderManage.vue') },
  { path: 'profile', component: () => import('../views/admin/AdminProfile.vue') }
]

const routes = [
  { path: '/', redirect: '/front/home' },
  { path: '/login', component: () => import('../views/login/Login.vue') },
  { path: '/admin/login', component: () => import('../views/login/AdminLogin.vue') },
  {
    path: '/front',
    component: () => import('../layouts/FrontLayout.vue'),
    children: frontChildren
  },
  {
    path: '/admin',
    component: () => import('../layouts/AdminLayout.vue'),
    meta: { requireAuth: true, requireAdmin: true },
    children: adminChildren
  },
  // Language-prefixed routes: /en/front/home, /zh/front/home
  { path: '/:lang(en|zh)/login', component: () => import('../views/login/Login.vue') },
  { path: '/:lang(en|zh)/admin/login', component: () => import('../views/login/AdminLogin.vue') },
  {
    path: '/:lang(en|zh)/front',
    component: () => import('../layouts/FrontLayout.vue'),
    children: frontChildren
  },
  {
    path: '/:lang(en|zh)/admin',
    component: () => import('../layouts/AdminLayout.vue'),
    meta: { requireAuth: true, requireAdmin: true },
    children: adminChildren
  },
  { path: '/:pathMatch(.*)*', redirect: '/front/home' }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to, from, next) => {
  // Handle language from URL prefix
  const lang = to.params.lang
  if (lang) {
    const langStore = useLanguageStore()
    const locale = lang === 'en' ? 'en-US' : 'zh-CN'
    if (langStore.locale !== locale) {
      langStore.setLocale(locale)
    }
  }

  // Auth guards
  const store = useUserStore()
  if (to.meta?.requireAuth && !store.isLogin) {
    if (to.path.includes('/admin')) return next('/admin/login')
    return next('/login?redirect=' + encodeURIComponent(to.fullPath))
  }
  if (to.meta?.requireAdmin && !store.isAdmin) {
    return next('/admin/login')
  }
  next()
})

export default router
