<template>
  <div class="cs-layout">
    <!-- 背景装饰 -->
    <div class="bg-deco">
      <div class="leaf-big"></div>
      <div class="leaf-small"></div>
      <div class="vintage-line"></div>
      <div class="dot-group">
        <div class="dot"></div>
        <div class="dot"></div>
        <div class="dot"></div>
      </div>
    </div>

    <div class="app-wrapper">
      <!-- 侧边栏 -->
      <aside class="sidebar">
        <div class="logo-area">
          <div class="logo-icon">
            <i class="fas fa-headset"></i>
          </div>
          <span class="logo-text">临食购</span>
          <span class="role-badge">客服中心</span>
        </div>

        <nav class="nav-menu">
          <router-link
            v-for="item in navItems"
            :key="item.path"
            :to="item.path"
            class="nav-item"
            :class="{ active: isActive(item.path) }"
          >
            <i :class="item.icon"></i>
            <span>{{ item.name }}</span>
            <span v-if="item.path === '/cs/chats' && unreadChats > 0" class="nav-badge">{{ unreadChats > 99 ? '99+' : unreadChats }}</span>
          </router-link>
        </nav>
      </aside>

      <!-- 主内容区 -->
      <main class="main-content">
        <!-- 顶部栏 -->
        <header class="top-bar">
          <div class="page-title">
            <i :class="currentNav?.icon" style="margin-right: 12px; color: #4F7A4C;"></i>
            {{ currentNav?.name || '工作台' }}
          </div>
          <div class="top-actions">
            <el-badge :value="unreadMessages" :hidden="unreadMessages === 0" :max="99" class="msg-badge" @click="goToMessages">
              <i class="far fa-bell"></i>
            </el-badge>
            <el-dropdown @command="handleCommand" trigger="click">
              <div class="user-profile">
                <div class="avatar">
                  <img v-if="authStore.userInfo?.avatar" :src="authStore.userInfo.avatar" alt="avatar" class="avatar-img" />
                  <i v-else class="fas fa-user"></i>
                </div>
                <span style="font-weight:600;">
                  {{ authStore.userInfo?.nickname || authStore.userInfo?.username || '客服' }}
                  <i class="fas fa-chevron-down" style="margin-left: 6px; opacity:0.6;"></i>
                </span>
              </div>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="profile">
                    <i class="fas fa-user-circle"></i> 个人中心
                  </el-dropdown-item>
                  <el-dropdown-item command="logout" divided>
                    <i class="fas fa-sign-out"></i> 退出登录
                  </el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </div>
        </header>

        <!-- 页面内容 -->
        <div class="content-area">
          <router-view />
        </div>
      </main>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted, watch } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'

const router = useRouter()
const route = useRoute()
const authStore = useAuthStore()

const unreadMessages = ref(0)
const unreadChats = ref(0)

const navItems = [
  { path: '/cs/workbench', name: '工作台', icon: 'fas fa-chart-pie' },
  { path: '/cs/chats', name: '会话管理', icon: 'fas fa-comments' },
  { path: '/cs/products', name: '食品查阅', icon: 'fas fa-box-open' },
  { path: '/cs/messages', name: '消息通知', icon: 'fas fa-bell' },
  { path: '/cs/profile', name: '个人中心', icon: 'fas fa-user-circle' }
]

const isActive = (path) => {
  return route.path === path || route.path.startsWith(path + '/')
}

const currentNav = computed(() => {
  return navItems.find(item => isActive(item.path))
})

const loadUnreadMessages = async () => {
  try {
    const res = await request.get('/messages/unread-count-by-category')
    unreadMessages.value = res.data?.total || 0
  } catch (e) {
    // ignore
  }
}

const loadUnreadChats = async () => {
  try {
    const res = await request.get('/chat/sessions', { status: 'active,waiting' })
    const sessions = res.data || []
    // 统计所有会话的未读数（csUnreadCount 是顾客发给客服的未读消息数）
    const totalUnread = sessions.reduce((sum, session) => sum + (session.csUnreadCount || 0), 0)
    unreadChats.value = totalUnread
  } catch (e) {
    // ignore
  }
}

const handleCommand = (command) => {
  if (command === 'logout') {
    authStore.logout()
    router.push('/')
  } else if (command === 'profile') {
    router.push('/cs/profile')
  }
}

const goToMessages = () => {
  router.push('/cs/messages')
}

const chatInterval = ref(null)

onMounted(() => {
  loadUnreadMessages()
  loadUnreadChats()
  chatInterval.value = setInterval(loadUnreadChats, 10000)
})

onUnmounted(() => {
  if (chatInterval.value) {
    clearInterval(chatInterval.value)
    chatInterval.value = null
  }
})

watch(() => route.path, () => {
  loadUnreadMessages()
  loadUnreadChats()
})
</script>

<style>
/* 全局样式 */
@import url('https://fonts.googleapis.com/css2?family=Inter:opsz,wght@14..32,300..700&family=Quicksand:wght@400..700&display=swap');
@import url('https://cdnjs.cloudflare.com/ajax/libs/font-awesome/6.0.0-beta3/css/all.min.css');

* {
  margin: 0;
  padding: 0;
  box-sizing: border-box;
}

html, body {
  font-family: 'Inter', 'Quicksand', sans-serif;
  overflow-x: hidden;
  overflow-y: auto;
  height: 100%;
}

#app {
  height: 100%;
  overflow-x: hidden;
}
</style>

<style scoped>
.cs-layout {
  min-height: 100vh;
  height: 100vh;
  background: linear-gradient(145deg, #f1f8ec 0%, #fcf9f2 100%);
  position: relative;
  overflow: hidden;
}

/* 背景装饰 */
.bg-deco {
  position: fixed;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  pointer-events: none;
  z-index: 0;
}

.leaf-big {
  position: absolute;
  top: -5%;
  right: -2%;
  width: 350px;
  height: 350px;
  background: radial-gradient(circle at 30% 30%, #bdd6af, #7ba07e);
  border-radius: 70% 30% 60% 40% / 40% 60% 30% 70%;
  opacity: 0.15;
  filter: blur(8px);
}

.leaf-small {
  position: absolute;
  bottom: 3%;
  left: 2%;
  width: 220px;
  height: 220px;
  background: #e6cfb3;
  border-radius: 40% 60% 30% 70% / 50% 40% 60% 50%;
  opacity: 0.2;
  filter: blur(6px);
  transform: rotate(25deg);
}

.vintage-line {
  position: absolute;
  top: 20%;
  left: 5%;
  width: 180px;
  height: 2px;
  background: #cfb595;
  opacity: 0.2;
  transform: rotate(-8deg);
}

.dot-group {
  position: absolute;
  bottom: 15%;
  right: 8%;
  display: flex;
  gap: 14px;
  opacity: 0.3;
}

.dot {
  width: 10px;
  height: 10px;
  background: #b38b5e;
  border-radius: 50%;
}

.dot:nth-child(2) {
  width: 18px;
  height: 18px;
  background: #95ab88;
}

/* 应用主布局 */
.app-wrapper {
  position: relative;
  z-index: 5;
  display: flex;
  height: 100vh;
  max-width: 1800px;
  margin: 0 auto;
  padding: 16px 20px 16px 0;
  gap: 20px;
  overflow: hidden;
}

/* 侧边导航 */
.sidebar {
  width: 240px;
  flex-shrink: 0;
  background: rgba(255, 255, 255, 0.5);
  backdrop-filter: blur(16px);
  -webkit-backdrop-filter: blur(16px);
  border-radius: 24px;
  box-shadow: 0 15px 30px -10px rgba(40, 60, 20, 0.1),
    inset 0 1px 0 rgba(255, 255, 255, 0.8);
  border: 1px solid rgba(170, 190, 140, 0.3);
  padding: 20px 14px;
  display: flex;
  flex-direction: column;
  height: calc(100vh - 32px);
  position: sticky;
  top: 16px;
  margin-left: 20px;
  overflow: hidden;
}

.logo-area {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  padding: 0 6px 16px;
  border-bottom: 1px solid rgba(130, 150, 100, 0.2);
  flex-wrap: nowrap;
  overflow: hidden;
}

.logo-icon {
  font-size: 1.8rem;
  color: #3F6E4C;
  background: rgba(245, 235, 200, 0.5);
  width: 40px;
  height: 40px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 12px;
  border: 1px solid #b1c6a4;
  flex-shrink: 0;
}

.logo-text {
  font-family: 'Quicksand', sans-serif;
  font-weight: 700;
  font-size: 1.2rem;
  color: #1F4A2A;
  white-space: nowrap;
  flex-shrink: 0;
}

.role-badge {
  background: #D9B382;
  padding: 3px 10px;
  border-radius: 40px;
  color: #1E3A1E;
  font-weight: 600;
  font-size: 0.7rem;
  box-shadow: 0 4px 8px rgba(180, 130, 70, 0.1);
  white-space: nowrap;
  flex-shrink: 0;
}

.nav-menu {
  flex: 1;
  margin-top: 16px;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.nav-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px 14px;
  border-radius: 16px;
  color: #2C5238;
  font-weight: 550;
  font-size: 0.95rem;
  transition: all 0.15s;
  text-decoration: none;
  border: 1px solid transparent;
  white-space: nowrap;
  overflow: hidden;
}

.nav-item i {
  width: 20px;
  font-size: 1.1rem;
  color: #6F8F6A;
  flex-shrink: 0;
}

.nav-item span {
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.nav-badge {
  margin-left: auto;
  background: #D9985E;
  color: #fff;
  font-size: 0.7rem;
  font-weight: 600;
  padding: 2px 6px;
  border-radius: 10px;
  min-width: 18px;
  text-align: center;
}

.nav-item:hover {
  background: rgba(235, 220, 180, 0.4);
  border-color: #cfbc9a;
}

.nav-item.active {
  background: #e6dcc8;
  border-color: #c6af87;
  color: #1F3A1F;
  box-shadow: 0 6px 12px -6px rgba(100, 80, 30, 0.1);
}

.nav-item.active i {
  color: #A67B44;
}

/* 主内容区 */
.main-content {
  flex: 1;
  min-width: 0;
  max-width: calc(100vw - 340px);
  height: 100vh;
  overflow: hidden;
}

.top-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: rgba(255, 255, 255, 0.45);
  backdrop-filter: blur(10px);
  padding: 12px 24px;
  border-radius: 48px;
  margin-bottom: 16px;
  border: 1px solid rgba(170, 190, 140, 0.3);
  box-shadow: 0 8px 16px -8px rgba(30, 50, 20, 0.06);
  flex-shrink: 0;
}

.page-title {
  font-size: 1.8rem;
  font-weight: 650;
  color: #1C4023;
  letter-spacing: -0.5px;
}

.top-actions {
  display: flex;
  align-items: center;
  gap: 20px;
}

.msg-badge {
  position: relative;
  color: #527A4E;
  font-size: 1.5rem;
  cursor: pointer;
}

.msg-badge :deep(.el-badge__content) {
  background: #D9985E;
  border: none;
}

.msg-badge:hover {
  opacity: 0.8;
}

.user-profile {
  display: flex;
  align-items: center;
  gap: 10px;
  cursor: pointer;
}

.avatar {
  width: 42px;
  height: 42px;
  background: #b6cfaa;
  border-radius: 30px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #1F4727;
  border: 2px solid #ecdbba;
  font-weight: bold;
  overflow: hidden;
}

.avatar-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.content-area {
  flex: 1;
  min-height: 0;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

/* 响应式 */
@media (max-width: 1100px) {
  .sidebar {
    width: 200px;
  }

  .nav-item {
    padding: 10px 12px;
    font-size: 0.9rem;
  }

  .nav-item i {
    font-size: 1rem;
  }
}
</style>
