<template>
  <div class="page-wrapper">
    <!-- 背景装饰 -->
    <div class="bg-deco">
      <div class="leaf-big"></div>
      <div class="leaf-small"></div>
      <div class="vintage-line"></div>
    </div>

    <div class="app-wrapper">
      <!-- 侧边导航 -->
      <aside class="sidebar">
        <div class="logo-area">
          <div class="logo-icon"><i class="fas fa-shield-alt"></i></div>
          <span class="logo-text">临食购</span>
          <span class="role-badge">管理员</span>
        </div>
        <nav class="nav-menu">
          <router-link to="/admin/dashboard" class="nav-item" :class="{ active: $route.path === '/admin/dashboard' }">
            <i class="fas fa-chart-pie"></i> 仪表盘
          </router-link>
          <router-link to="/admin/users" class="nav-item" :class="{ active: $route.path === '/admin/users' }">
            <i class="fas fa-users"></i> 用户管理
          </router-link>
          <router-link to="/admin/merchants" class="nav-item" :class="{ active: $route.path === '/admin/merchants' }">
            <i class="fas fa-store"></i> 商家管理
          </router-link>
          <router-link to="/admin/customer-services" class="nav-item" :class="{ active: $route.path === '/admin/customer-services' }">
            <i class="fas fa-headset"></i> 客服管理
          </router-link>
          <router-link to="/admin/register-applications" class="nav-item" :class="{ active: $route.path === '/admin/register-applications' }">
            <i class="fas fa-file-signature"></i> 注册申请审核
            <span v-if="pendingApplicationCount > 0" class="nav-badge">{{ pendingApplicationCount > 99 ? '99+' : pendingApplicationCount }}</span>
          </router-link>
          <router-link to="/admin/products" class="nav-item" :class="{ active: $route.path === '/admin/products' }">
            <i class="fas fa-box"></i> 食品管理
          </router-link>
          <router-link to="/admin/orders" class="nav-item" :class="{ active: $route.path === '/admin/orders' }">
            <i class="fas fa-shopping-cart"></i> 订单管理
          </router-link>
          <router-link to="/admin/announcements" class="nav-item" :class="{ active: $route.path === '/admin/announcements' }">
            <i class="fas fa-bullhorn"></i> 公告与轮播图管理
          </router-link>
          <router-link to="/admin/logs" class="nav-item" :class="{ active: $route.path === '/admin/logs' }">
            <i class="fas fa-history"></i> 日志查看
          </router-link>
          <div class="nav-item logout-btn" @click="handleLogout">
            <i class="fas fa-sign-out-alt"></i> 退出登录
          </div>
        </nav>
      </aside>

      <!-- 主内容区 -->
      <main class="main-content">
        <router-view />
      </main>
    </div>
  </div>
</template>

<script setup>
import { useAuthStore } from '@/stores/auth'
import { useRouter, useRoute } from 'vue-router'
import { ref, onMounted, watch } from 'vue'
import request from '@/utils/request'

const authStore = useAuthStore()
const router = useRouter()
const route = useRoute()
const pendingApplicationCount = ref(0)

const handleLogout = () => {
  authStore.logout()
  router.push('/')
}

const fetchPendingApplicationCount = async () => {
  try {
    const res = await request.get('/admin/merchants/pending-count')
    pendingApplicationCount.value = res.data || 0
  } catch (e) {
    console.error('获取待审核数量失败', e)
  }
}

onMounted(() => {
  fetchPendingApplicationCount()
})

// 进入注册申请审核页面时刷新徽章
watch(() => route.path, (newPath) => {
  if (newPath === '/admin/register-applications') {
    fetchPendingApplicationCount()
  }
})
</script>

<style scoped>
.page-wrapper {
  min-height: 100vh;
  font-family: 'Inter', 'Quicksand', sans-serif;
  background: linear-gradient(145deg, #f1f8ec 0%, #fcf9f2 100%);
  position: relative;
  overflow-x: hidden;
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
  opacity: 0.12;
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
  opacity: 0.18;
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
  opacity: 0.18;
  transform: rotate(-8deg);
}

/* 应用布局 */
.app-wrapper {
  position: relative;
  z-index: 5;
  display: flex;
  min-height: 100vh;
  width: 100%;
  padding: 16px 20px 16px 20px;
  gap: 20px;
}

/* 侧边导航 */
.sidebar {
  width: 280px;
  background: rgba(255, 255, 255, 0.5);
  backdrop-filter: blur(16px);
  -webkit-backdrop-filter: blur(16px);
  border-radius: 36px;
  box-shadow: 0 15px 30px -10px rgba(40, 60, 20, 0.1), inset 0 1px 0 rgba(255,255,255,0.8);
  border: 1px solid rgba(170, 190, 140, 0.3);
  padding: 28px 12px;
  display: flex;
  flex-direction: column;
  height: calc(100vh - 32px);
  position: sticky;
  top: 16px;
}

.logo-area {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  padding: 0 12px 24px;
  border-bottom: 1px solid rgba(130, 150, 100, 0.2);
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

.role-badge {
  background: #A67B44;
  padding: 4px 12px;
  border-radius: 40px;
  color: #F9F6F0;
  font-weight: 600;
  font-size: 0.8rem;
}

.nav-menu {
  flex: 1;
  margin-top: 24px;
  display: flex;
  flex-direction: column;
  gap: 6px;
  overflow-y: auto;
}

.nav-item {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 12px 18px;
  border-radius: 20px;
  color: #2C5238;
  font-weight: 550;
  transition: 0.15s;
  text-decoration: none;
  border: 1px solid transparent;
}

.nav-item i {
  width: 24px;
  font-size: 1.2rem;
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

.nav-badge {
  margin-left: auto;
  background: #e74c3c;
  color: #fff;
  font-size: 0.7rem;
  font-weight: 600;
  padding: 2px 6px;
  border-radius: 10px;
  min-width: 18px;
  text-align: center;
  line-height: 1.2;
}

.logout-btn {
  color: #a05040;
  margin-top: 8px;
  border-top: 1px dashed #b7c6a8;
  padding-top: 16px;
}

.logout-btn i {
  color: #a05040;
}

.logout-btn:hover {
  background: rgba(220, 160, 150, 0.3);
  border-color: #d4b4b0;
}

/* 主内容区 */
.main-content {
  flex: 1;
  min-width: 0;
  overflow-y: auto;
}

/* 响应式 */
@media (max-width: 1200px) {
  .app-wrapper {
    flex-direction: column;
    padding: 16px;
  }
  .sidebar {
    width: 100%;
    height: auto;
    position: relative;
    top: 0;
  }
  .nav-menu {
    flex-direction: row;
    flex-wrap: wrap;
  }
}
</style>
