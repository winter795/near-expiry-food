<template>
  <div class="login-page">
    <!-- 背景装饰层 -->
    <div class="bg-deco">
      <div class="deco-leaf-large"></div>
      <div class="deco-leaf-small"></div>
      <div class="deco-dots-row">
        <div class="deco-dot"></div>
        <div class="deco-dot dot-lg"></div>
        <div class="deco-dot dot-sm"></div>
      </div>
      <div class="deco-line"></div>
      <div class="deco-circle-soft"></div>
    </div>

    <div class="main-container">
      <!-- 左侧品牌区域 -->
      <div class="brand-panel">
        <div class="logo-area">
          <div class="logo">
            <el-icon :size="28"><Apple /></el-icon>
            <span>临食购</span>
          </div>
          <div class="tagline">
            新鲜不将就 · 惜食新风尚<br>
            品质临期，折扣好价，守护地球每一份美味。
          </div>
        </div>

        <div class="deco-grid">
          <div class="deco-icon"><el-icon :size="22"><Food /></el-icon></div>
          <div class="deco-icon"><el-icon :size="22"><Apple /></el-icon></div>
          <div class="deco-icon"><el-icon :size="22"><MilkTea /></el-icon></div>
          <div class="deco-icon"><el-icon :size="22"><ShoppingBag /></el-icon></div>
          <div class="deco-icon"><el-icon :size="22"><Food /></el-icon></div>
        </div>

        <div class="food-stats">
          <div class="stat-item"><el-icon><Shop /></el-icon> 800+ 诚信商家</div>
          <div class="stat-item"><el-icon><DataLine /></el-icon> 减碳 120吨+</div>
          <div class="stat-item"><el-icon><Clock /></el-icon> 每日上新</div>
        </div>

        <svg class="wave-decoration" viewBox="0 0 200 30" preserveAspectRatio="none">
          <path d="M0,10 Q20,2 40,10 T80,10 T120,10 T160,10 T200,10" stroke="white" fill="none" stroke-width="1.5"/>
          <path d="M0,20 Q25,12 50,20 T100,20 T150,20 T200,20" stroke="white" fill="none" stroke-width="1.2"/>
        </svg>
      </div>

      <!-- 右侧登录表单 -->
      <div class="form-panel">
        <div class="form-view">
          <div class="role-section">
            <div class="role-title"><el-icon><User /></el-icon> 选择您的身份</div>
            <div class="role-selector">
              <div class="role-card" :class="{ active: form.role === 'merchant' }" @click="form.role = 'merchant'">
                <el-icon :size="28"><Shop /></el-icon>
                <span>商家</span>
              </div>
              <div class="role-card" :class="{ active: form.role === 'cs' }" @click="form.role = 'cs'">
                <el-icon :size="28"><Headset /></el-icon>
                <span>客服</span>
              </div>
              <div class="role-card" :class="{ active: form.role === 'admin' }" @click="form.role = 'admin'">
                <el-icon :size="28"><UserFilled /></el-icon>
                <span>系统管理员</span>
              </div>
            </div>
          </div>

          <el-form ref="loginFormRef" :model="form" :rules="loginRules" class="login-form">
            <el-form-item prop="username">
              <div class="input-group">
                <el-icon class="input-icon"><User /></el-icon>
                <el-input v-model="form.username" placeholder="用户名 / 账号" />
              </div>
            </el-form-item>
            <el-form-item prop="password">
              <div class="input-group">
                <el-icon class="input-icon"><Lock /></el-icon>
                <el-input v-model="form.password" type="password" placeholder="密码" show-password @keyup.enter="handleLogin" />
              </div>
            </el-form-item>
          </el-form>

          <div class="form-options">
            <label class="checkbox">
              <el-checkbox v-model="rememberMe">记住密码</el-checkbox>
            </label>
            <span class="forgot-link">忘记密码?</span>
          </div>

          <el-button type="primary" class="btn-primary" :loading="loading" @click="handleLogin">
            <el-icon v-if="!loading"><Promotion /></el-icon>
            登录 · 临食购
          </el-button>

          <div class="register-links">
            <div class="register-label">还没有账号？</div>
            <div class="register-buttons">
              <el-button class="register-btn merchant-btn" @click="$router.push('/register-merchant')">
                <el-icon><Shop /></el-icon>
                商家入驻
              </el-button>
              <el-button class="register-btn cs-btn" @click="$router.push('/register-cs')">
                <el-icon><Headset /></el-icon>
                客服入驻
              </el-button>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '@/stores/auth'
import request from '@/utils/request'
import {
  Apple, Food, MilkTea, ShoppingBag, Shop, DataLine, Clock,
  User, UserFilled, Lock, Promotion, Headset
} from '@element-plus/icons-vue'

const router = useRouter()
const authStore = useAuthStore()
const loginFormRef = ref()
const loading = ref(false)
const rememberMe = ref(false)

const form = reactive({
  username: '',
  password: '',
  role: 'merchant'
})

const loginRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

const handleLogin = async () => {
  const valid = await loginFormRef.value?.validate().catch(() => false)
  if (!valid) return

  loading.value = true
  try {
    const res = await request.post('/auth/login', form)
    authStore.setAuth(res.data)
    ElMessage.success('登录成功')
    // 根据角色跳转到对应页面
    if (form.role === 'merchant') {
      router.push('/merchant/dashboard')
    } else if (form.role === 'cs') {
      router.push('/cs/workbench')
    } else if (form.role === 'admin') {
      router.push('/admin/dashboard')
    } else {
      router.push('/')
    }
  } catch (e) {
    ElMessage.error(e.message || '登录失败')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(145deg, #eef2f5 0%, #e0e8ef 100%);
  padding: 2rem;
  position: relative;
  overflow-x: hidden;
}

/* 背景装饰层 */
.bg-deco {
  position: fixed;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  pointer-events: none;
  z-index: 1;
}

.deco-leaf-large {
  position: absolute;
  width: 300px;
  height: 300px;
  background: radial-gradient(circle at 20% 30%, #b7d7af, #7fae86);
  border-radius: 70% 30% 60% 40% / 40% 60% 30% 70%;
  opacity: 0.2;
  top: -8%;
  left: -5%;
  transform: rotate(20deg);
  filter: blur(4px);
}

.deco-leaf-small {
  position: absolute;
  bottom: 3%;
  right: 4%;
  width: 220px;
  height: 220px;
  background: #e5cfb2;
  border-radius: 40% 60% 30% 70% / 50% 40% 60% 50%;
  opacity: 0.25;
  transform: rotate(115deg);
  filter: blur(5px);
}

.deco-dots-row {
  position: absolute;
  top: 18%;
  right: 10%;
  display: flex;
  align-items: flex-end;
  gap: 14px;
  opacity: 0.45;
}

.deco-dot {
  width: 12px;
  height: 12px;
  background: #c3a074;
  border-radius: 50%;
}

.deco-dot.dot-lg {
  width: 22px;
  height: 22px;
  background: #a1b89a;
}

.deco-dot.dot-sm {
  width: 8px;
  height: 8px;
  background: #dbb081;
}

.deco-line {
  position: absolute;
  bottom: 22%;
  left: 5%;
  width: 200px;
  height: 2px;
  background: #d4b48b;
  opacity: 0.18;
  transform: rotate(-8deg);
}

.deco-circle-soft {
  position: absolute;
  top: 45%;
  left: 88%;
  width: 280px;
  height: 280px;
  background: #efe0cd;
  border-radius: 50%;
  opacity: 0.18;
  filter: blur(50px);
}

/* 主容器 */
.main-container {
  position: relative;
  z-index: 10;
  max-width: 1280px;
  width: 100%;
  min-height: 680px;
  background: rgba(255, 255, 255, 0.92);
  border-radius: 2.5rem;
  box-shadow: 0 30px 50px -12px rgba(0, 0, 0, 0.22), 0 2px 8px rgba(0, 0, 0, 0.05);
  overflow: hidden;
  display: flex;
  flex-wrap: wrap;
}

/* 左侧品牌区域 */
.brand-panel {
  flex: 1.1;
  background: linear-gradient(135deg, #1e3c2c 0%, #2a5e3b 100%);
  padding: 3.5rem;
  color: white;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  position: relative;
  overflow: hidden;
  min-width: 340px;
}

.brand-panel::before {
  content: "";
  position: absolute;
  top: -30%;
  left: -20%;
  width: 180%;
  height: 180%;
  background: radial-gradient(ellipse at 30% 40%, rgba(255,215,130,0.18) 0%, transparent 60%);
  pointer-events: none;
}

.logo-area {
  position: relative;
  z-index: 2;
}

.logo {
  font-size: 2.2rem;
  font-weight: 800;
  letter-spacing: -0.5px;
  display: inline-flex;
  align-items: center;
  gap: 12px;
  background: rgba(255,255,240,0.15);
  backdrop-filter: blur(4px);
  padding: 0.6rem 1.4rem;
  border-radius: 60px;
  color: #fff;
}

.tagline {
  margin-top: 2rem;
  font-size: 1.15rem;
  font-weight: 400;
  line-height: 1.7;
  color: rgba(255,255,255,0.9);
}

/* 浮动装饰 */
.deco-grid {
  display: flex;
  gap: 14px;
  flex-wrap: wrap;
  position: relative;
  z-index: 2;
}

.deco-icon {
  background: rgba(255,248,225,0.18);
  width: 56px;
  height: 56px;
  border-radius: 22px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: rgba(255,248,225,0.85);
  backdrop-filter: blur(4px);
  box-shadow: 0 8px 14px -8px rgba(0,0,0,0.18);
  animation: float 3s infinite alternate ease-in-out;
}

.deco-icon:nth-child(1) { animation-delay: 0s; }
.deco-icon:nth-child(2) { animation-delay: 0.4s; }
.deco-icon:nth-child(3) { animation-delay: 0.8s; }
.deco-icon:nth-child(4) { animation-delay: 1.2s; }
.deco-icon:nth-child(5) { animation-delay: 0.6s; }

@keyframes float {
  0% { transform: translateY(0px); }
  100% { transform: translateY(-10px); }
}

.food-stats {
  display: flex;
  gap: 1rem;
  flex-wrap: wrap;
  position: relative;
  z-index: 2;
}

.stat-item {
  background: rgba(255,255,245,0.2);
  backdrop-filter: blur(4px);
  border-radius: 40px;
  padding: 0.5rem 1rem;
  font-size: 0.85rem;
  display: flex;
  align-items: center;
  gap: 8px;
  font-weight: 500;
  color: #fff;
}

.wave-decoration {
  position: absolute;
  bottom: 18px;
  left: 0;
  opacity: 0.2;
  width: 100%;
}

/* 右侧表单 */
.form-panel {
  flex: 1;
  background: white;
  padding: 3.5rem 3rem;
  display: flex;
  flex-direction: column;
  justify-content: center;
  min-width: 340px;
}

.form-view {
  max-width: 400px;
  margin: 0 auto;
  width: 100%;
}

.role-section {
  margin: 0.5rem 0 1.8rem 0;
}

.role-title {
  font-size: 0.9rem;
  font-weight: 500;
  color: #5b6e5a;
  margin-bottom: 0.9rem;
  display: flex;
  align-items: center;
  gap: 6px;
}

.role-selector {
  display: flex;
  gap: 0.8rem;
  flex-wrap: wrap;
}

.role-card {
  flex: 1;
  background: #f8faf6;
  border-radius: 1.2rem;
  padding: 0.8rem 0.4rem;
  text-align: center;
  cursor: pointer;
  transition: all 0.2s cubic-bezier(0.2, 0.9, 0.4, 1.1);
  border: 1.5px solid transparent;
  box-shadow: 0 1px 2px rgba(0,0,0,0.02);
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  min-width: 90px;
}

.role-card .el-icon {
  font-size: 1.5rem;
  color: #6c8f6a;
}

.role-card span {
  font-size: 0.8rem;
  font-weight: 600;
  color: #3b4e3a;
}

.role-card.active {
  background: #eef5e9;
  border-color: #2a5e3b;
  box-shadow: 0 6px 12px -8px rgba(42,94,59,0.3);
  transform: translateY(-2px);
}

.role-card.active .el-icon {
  color: #2a5e3b;
}

.input-group {
  position: relative;
  width: 100%;
}

.input-icon {
  position: absolute;
  left: 16px;
  top: 50%;
  transform: translateY(-50%);
  color: #a5b9a2;
  font-size: 1rem;
  z-index: 1;
}

.input-group :deep(.el-input__wrapper) {
  padding-left: 2.8rem;
  border-radius: 2rem;
  box-shadow: none;
  border: 1px solid #e0e7de;
  background: #fefef9;
}

.input-group :deep(.el-input__wrapper:hover) {
  border-color: #2a5e3b;
}

.input-group :deep(.el-input__wrapper.is-focus) {
  border-color: #2a5e3b;
  box-shadow: 0 0 0 3px rgba(42,94,59,0.15);
  background: white;
}

.input-group :deep(.el-input__inner) {
  font-family: inherit;
}

:deep(.el-form-item) {
  margin-bottom: 1.2rem;
}

.form-options {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 0.85rem;
  margin: 0.3rem 0 1.5rem;
  color: #5e6e5c;
}

.forgot-link {
  color: #7e9a7b;
  font-weight: 500;
  cursor: pointer;
}

.forgot-link:hover {
  color: #2a5e3b;
}

.btn-primary {
  width: 100%;
  padding: 0.95rem;
  border-radius: 2rem;
  font-weight: 700;
  font-size: 1rem;
  background: #2a5e3b;
  border: none;
  box-shadow: 0 8px 16px -8px rgba(42,94,59,0.35);
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  transition: all 0.2s;
}

.btn-primary:hover {
  background: #1f4a2e;
  transform: scale(0.99);
}

/* 注册入口 */
.register-links {
  margin-top: 1.8rem;
  text-align: center;
}

.register-label {
  font-size: 0.88rem;
  color: #888;
  margin-bottom: 0.8rem;
}

.register-buttons {
  display: flex;
  gap: 12px;
  justify-content: center;
}

.register-btn {
  flex: 1;
  max-width: 160px;
  padding: 0.75rem 1rem;
  border-radius: 2rem;
  font-weight: 600;
  font-size: 0.95rem;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  border: 1.5px solid transparent;
  transition: all 0.2s;
  font-family: inherit;
  cursor: pointer;
}

.merchant-btn {
  background: rgba(42, 94, 59, 0.1);
  color: #2a5e3b;
  border-color: #2a5e3b;
}

.merchant-btn:hover {
  background: #2a5e3b;
  color: #fff;
  transform: translateY(-2px);
  box-shadow: 0 6px 12px -6px rgba(42,94,59,0.3);
}

.cs-btn {
  background: rgba(184, 139, 74, 0.1);
  color: #b2823e;
  border-color: #b2823e;
}

.cs-btn:hover {
  background: #b2823e;
  color: #fff;
  transform: translateY(-2px);
  box-shadow: 0 6px 12px -6px rgba(184,139,74,0.3);
}

/* 响应式 */
@media (max-width: 900px) {
  .main-container {
    flex-direction: column;
    border-radius: 2rem;
    min-height: auto;
  }
  .brand-panel {
    padding: 2.5rem 2rem;
    min-width: unset;
  }
  .tagline {
    max-width: 100%;
  }
  .form-panel {
    padding: 2.5rem 2rem;
    min-width: unset;
  }
  .deco-icon {
    width: 46px;
    height: 46px;
  }
  .deco-icon .el-icon {
    font-size: 1.1rem;
  }
}

@media (max-width: 480px) {
  .login-page {
    padding: 0.5rem;
  }
  .role-card {
    min-width: 70px;
    padding: 0.6rem 0.2rem;
  }
  .role-card .el-icon {
    font-size: 1.2rem;
  }
  .role-card span {
    font-size: 0.7rem;
  }
  .register-buttons {
    flex-direction: column;
    align-items: center;
  }
  .register-btn {
    max-width: 100%;
  }
}
</style>
