<template>
  <div class="merchant-layout">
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
            <i class="fas fa-apple-alt"></i>
          </div>
          <span class="logo-text">临食购</span>
          <span class="shop-badge">商家中心</span>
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
            <el-badge v-if="item.badge === 'pendingCsCount' && pendingCsCount > 0" :value="pendingCsCount" :max="99" style="margin-left: auto;" />
            <el-badge v-if="item.badge === 'unreadMessages' && unreadMessages > 0" :value="unreadMessages" :max="99" style="margin-left: auto;" />
            <el-badge v-if="item.badge === 'pendingReturns' && pendingReturns > 0" :value="pendingReturns" :max="99" style="margin-left: auto;" />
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
                  <i class="fas fa-store"></i>
                </div>
                <span style="font-weight:600;">
                  {{ shopName || authStore.userInfo?.username || '商家' }}
                  <i class="fas fa-chevron-down" style="margin-left: 6px; opacity:0.6;"></i>
                </span>
              </div>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="settings">
                    <i class="fas fa-gear"></i> 店铺设置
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
          <router-view @badge-cleared="handleBadgeCleared" />
        </div>
      </main>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'

const router = useRouter()
const route = useRoute()
const authStore = useAuthStore()

const unreadMessages = ref(0)
const pendingCsCount = ref(0)
const pendingReturns = ref(0)
const shopName = ref('')

const loadShopName = async () => {
  try {
    const res = await request.get('/merchant/settings')
    shopName.value = res.data?.shopName || authStore.userInfo?.username || '商家'
  } catch (e) {
    shopName.value = authStore.userInfo?.username || '商家'
  }
}

const navItems = [
  { path: '/merchant/dashboard', name: '数据看板', icon: 'fas fa-chart-pie' },
  { path: '/merchant/products', name: '食品管理', icon: 'fas fa-box' },
  { path: '/merchant/orders', name: '订单管理', icon: 'fas fa-shopping-cart' },
  { path: '/merchant/returns', name: '售后处理', icon: 'fas fa-rotate-left', badge: 'pendingReturns' },

  { path: '/merchant/employees', name: '员工管理', icon: 'fas fa-users', badge: 'pendingCsCount' },
  { path: '/merchant/inventory', name: '库存管理', icon: 'fas fa-warehouse' },
  { path: '/merchant/messages', name: '消息通知', icon: 'fas fa-bell', badge: 'unreadMessages' },
  { path: '/merchant/settings', name: '店铺设置', icon: 'fas fa-gear' }
]

const isActive = (path) => {
  return route.path === path || route.path.startsWith(path + '/')
}

const currentNav = computed(() => {
  return navItems.find(item => isActive(item.path))
})

const loadUnreadMessages = async () => {
  try {
    const res = await request.get('/merchant/messages/unread-count')
    unreadMessages.value = res.data || 0
  } catch (e) {
    // ignore
  }
}

const loadPendingCsCount = async () => {
  // 如果已查看过待审核列表，不再显示徽章
  if (localStorage.getItem('merchant_cs_viewed') === 'true') {
    return
  }
  try {
    const res = await request.get('/merchant/cs-applications', { params: { status: 'pending' } })
    pendingCsCount.value = res.data?.records?.length || 0
  } catch (e) {
    // ignore
  }
}

const loadPendingReturns = async () => {
  try {
    const returnsRes = await request.get('/merchant/returns', { params: { page: 1, pageSize: 100 } })
    const allReturns = returnsRes.data?.records || []
    const pendingRefunds = allReturns.filter(r => r.return?.status === 'pending').length
    const total = pendingRefunds

    const lastViewed = parseInt(localStorage.getItem('merchant_returns_last_viewed') || '0', 10)
    if (lastViewed > 0) {
      const recentReturns = allReturns.filter(r => r.return?.status === 'pending' && new Date(r.return.createdAt).getTime() > lastViewed).length
      pendingReturns.value = recentReturns
    } else {
      pendingReturns.value = total
    }
  } catch (e) {
    // ignore
  }
}

const handleCommand = (command) => {
  if (command === 'logout') {
    authStore.logout()
    router.push('/')
  } else if (command === 'settings') {
    router.push('/merchant/settings')
  }
}

const goToMessages = () => {
  router.push('/merchant/messages')
}

const handleBadgeCleared = (type) => {
  if (type === 'messages') {
    unreadMessages.value = 0
  } else if (type === 'returns') {
    pendingReturns.value = 0
    localStorage.setItem('merchant_returns_last_viewed', Date.now().toString())
  } else {
    pendingCsCount.value = 0
    localStorage.setItem('merchant_cs_viewed', 'true')
  }
}

onMounted(() => {
  loadUnreadMessages()
  loadPendingCsCount()
  loadPendingReturns()
  loadShopName()
})

// 每次进入页面时刷新未读消息数
watch(() => route.path, (newPath) => {
  loadUnreadMessages()
  loadPendingCsCount()
  loadPendingReturns()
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

body {
  font-family: 'Inter', 'Quicksand', sans-serif;
}
</style>

<style scoped>
.merchant-layout {
  min-height: 100vh;
  background: linear-gradient(145deg, #f1f8ec 0%, #fcf9f2 100%);
  position: relative;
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
  opacity: 0.2;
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
  opacity: 0.25;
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
  opacity: 0.25;
  transform: rotate(-8deg);
}

.dot-group {
  position: absolute;
  bottom: 15%;
  right: 8%;
  display: flex;
  gap: 14px;
  opacity: 0.4;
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
  min-height: 100vh;
  max-width: 1800px;
  margin: 0 auto;
  padding: 16px 20px 0 36px;
  gap: 24px;
}

/* 侧边导航 */
.sidebar {
  width: 220px;
  background: rgba(255, 255, 255, 0.5);
  backdrop-filter: blur(16px);
  -webkit-backdrop-filter: blur(16px);
  border-radius: 36px;
  box-shadow: 0 15px 30px -10px rgba(40, 60, 20, 0.1),
    inset 0 1px 0 rgba(255, 255, 255, 0.8);
  border: 1px solid rgba(170, 190, 140, 0.3);
  padding: 28px 16px;
  display: flex;
  flex-direction: column;
  height: calc(100vh - 32px);
  position: sticky;
  top: 16px;
  flex-shrink: 0;
}

.logo-area {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  padding: 0 12px 24px;
  border-bottom: 1px solid rgba(130, 150, 100, 0.2);
  white-space: nowrap;
}

.logo-icon {
  font-size: 2.5rem;
  color: #3F6E4C;
  background: rgba(245, 235, 200, 0.5);
  width: 52px;
  height: 52px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 18px;
  border: 1px solid #b1c6a4;
}

.logo-text {
  font-family: 'Quicksand', sans-serif;
  font-weight: 700;
  font-size: 1.8rem;
  color: #1F4A2A;
}

.shop-badge {
  background: #D9B382;
  padding: 4px 12px;
  border-radius: 40px;
  color: #1E3A1E;
  font-weight: 600;
  font-size: 0.8rem;
  box-shadow: 0 4px 8px rgba(180, 130, 70, 0.1);
}

.nav-menu {
  flex: 1;
  margin-top: 24px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.nav-item {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 14px 20px;
  border-radius: 20px;
  color: #2C5238;
  font-weight: 550;
  transition: all 0.15s;
  text-decoration: none;
  border: 1px solid transparent;
}

.nav-item i {
  width: 26px;
  font-size: 1.35rem;
  color: #6F8F6A;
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
  overflow-y: auto;
  overflow-x: hidden;
}

.top-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: rgba(255, 255, 255, 0.45);
  backdrop-filter: blur(10px);
  padding: 14px 28px;
  border-radius: 48px;
  margin-bottom: 24px;
  border: 1px solid rgba(170, 190, 140, 0.3);
  box-shadow: 0 8px 16px -8px rgba(30, 50, 20, 0.06);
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

.msg-badge :deep(.el-badge__content) {
  background: #D9985E;
  border: none;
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
}

.content-area {
  min-height: calc(100vh - 120px);
  overflow-y: auto;
}

/* 响应式 */
@media (max-width: 1200px) {
  .sidebar {
    width: 180px;
  }

  .nav-item {
    padding: 12px 14px;
    font-size: 0.9rem;
  }

  .nav-item i {
    font-size: 1.1rem;
  }
}
</style>
