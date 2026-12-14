import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const Login = () => import('../views/Login.vue')
const Home = () => import('../views/Home.vue')
const Friends = () => import('../views/Friends.vue')
const Chat = () => import('../views/Chat.vue')
const GameLobby = () => import('../views/GameLobby.vue')
const GameRoom = () => import('../views/GameRoom.vue')
const Profile = () => import('../views/Profile.vue')
const AdminPanel = () => import('../views/AdminPanel.vue')

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/login', component: Login },
    { path: '/', component: Home },
    { path: '/friends', component: Friends },
    { path: '/chat', component: Chat },
    { path: '/games', component: GameLobby },
    { path: '/games/rooms/:id', component: GameRoom },
    { path: '/profile', component: Profile },
    { path: '/admin', component: AdminPanel }
  ]
})

router.beforeEach((to) => {
  const auth = useAuthStore()
  if (to.path !== '/login' && !auth.token) return '/login'
  if (to.path === '/admin' && !['ADMIN', 'SUPER_ADMIN'].includes(auth.user?.role)) return '/'
})

export default router
