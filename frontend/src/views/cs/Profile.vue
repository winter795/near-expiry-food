<template>
  <div class="profile-page">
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

    <div class="page-content">
      <!-- 页面标题 -->
      <div class="page-header">
        <div class="page-title">
          <i class="fas fa-user-circle"></i>
          个人中心
          <span class="cs-id-badge">客服ID: {{ profile.employeeNo || '未分配' }}</span>
        </div>
      </div>

      <!-- 两列布局 -->
      <div class="profile-grid">
        <!-- 左列 -->
        <div class="left-column">
          <!-- 基本信息 -->
          <div class="profile-card">
            <div class="card-header">
              <i class="fas fa-id-card"></i> 基本信息
            </div>

            <!-- 头像 -->
            <div class="avatar-section">
              <div class="avatar-preview">
                <img v-if="profile.avatar" :src="profile.avatar" alt="头像" class="avatar-img" />
                <i v-else class="fas fa-user-headset"></i>
              </div>
              <div class="avatar-actions">
                <input
                  ref="avatarInputRef"
                  type="file"
                  accept="image/*"
                  style="display: none;"
                  @change="handleAvatarChange"
                />
                <button class="btn-outline-sm" @click="triggerAvatarUpload">
                  <i class="fas fa-camera"></i> 更换
                </button>
              </div>
            </div>

            <!-- 表单 -->
            <div class="form-group">
              <label class="form-label"><i class="fas fa-user"></i> 昵称</label>
              <input class="form-input" v-model="profile.nickname" type="text" placeholder="对外显示名称">
            </div>
            <div class="form-group">
              <label class="form-label"><i class="fas fa-mobile-alt"></i> 手机号</label>
              <input class="form-input" v-model="profile.phone" type="tel">
            </div>
            <div class="form-group">
              <label class="form-label"><i class="fas fa-envelope"></i> 邮箱</label>
              <input class="form-input" v-model="profile.email" type="email">
            </div>
            <div class="form-group">
              <label class="form-label"><i class="fas fa-id-badge"></i> 工号</label>
              <input class="form-input" :value="profile.employeeNo || '由商家分配'" readonly style="background: rgba(235,225,200,0.3);">
              <div class="hint-text">工号由商家在员工管理中分配</div>
            </div>
          </div>

          <!-- 账号安全 -->
          <div class="profile-card">
            <div class="card-header">
              <i class="fas fa-lock"></i> 账号安全
            </div>
            <div class="form-group">
              <label class="form-label">当前密码</label>
              <input class="form-input" v-model="passwordForm.oldPassword" type="password" placeholder="输入当前密码">
            </div>
            <div class="form-group">
              <label class="form-label">新密码</label>
              <input class="form-input" v-model="passwordForm.newPassword" type="password" placeholder="至少8位">
            </div>
            <div class="form-group">
              <label class="form-label">确认新密码</label>
              <input class="form-input" v-model="passwordForm.confirmPassword" type="password" placeholder="再次输入">
            </div>
            <button class="btn-outline-sm" @click="handlePasswordChange" style="width: 100%;">
              <i class="fas fa-key"></i> 更新密码
            </button>
          </div>
        </div>

        <!-- 右列 -->
        <div class="right-column">
          <!-- 服务商家 -->
          <div class="profile-card">
            <div class="card-header">
              <i class="fas fa-store-alt"></i> 服务商家
            </div>
            <div class="merchant-card" v-if="profile.merchantName">
              <div class="merchant-header">
                <div class="merchant-icon">
                  <i class="fas fa-store"></i>
                </div>
                <div class="merchant-info">
                  <h4>{{ profile.merchantName }}</h4>
                  <p>商家ID: {{ profile.merchantId }} · {{ profile.merchantCategory || '食品类目' }}</p>
                </div>
              </div>
              <div class="merchant-detail">
                <div class="detail-item" v-if="profile.merchantAddress">
                  <i class="fas fa-map-pin"></i> {{ profile.merchantAddress }}
                </div>
                <div class="detail-item" v-if="profile.merchantContact">
                  <i class="fas fa-phone"></i> {{ profile.merchantContact }}
                </div>
                <div class="detail-item" v-if="profile.joinedAt">
                  <i class="fas fa-calendar"></i> 合作起始: {{ profile.joinedAt }}
                </div>
              </div>
              <div style="margin-top: 12px;">
                <span class="skill-tag" style="background: #D9B382; color: #1F3A1F;">
                  <i class="fas fa-check-circle"></i> 主要服务商家
                </span>
              </div>
            </div>
            <div v-else class="empty-merchant">
              <i class="fas fa-store-slash"></i>
              <p>暂未绑定商家</p>
            </div>
          </div>

          <!-- 技能标签 & 简介 -->
          <div class="profile-card">
            <div class="card-header">
              <i class="fas fa-tags"></i> 技能标签 & 简介
            </div>
            <div class="form-group">
              <label class="form-label">个人简介</label>
              <textarea class="form-input" v-model="profile.bio" rows="2" placeholder="介绍你的服务特点..."></textarea>
            </div>
            <label class="form-label">擅长领域</label>
            <div class="skill-tags">
              <span class="skill-tag" v-for="tag in profile.skills" :key="tag">
                {{ tag }}
              </span>
              <span class="add-tag-btn" @click="showAddSkillDialog = true">
                <i class="fas fa-plus"></i> 添加
              </span>
            </div>
            <div style="margin-top: 20px;">
              <label class="form-label"><i class="fas fa-chart-line"></i> 服务统计 (本月)</label>
              <div class="stats-row">
                <div class="stat-item">
                  <span class="stat-label">会话数</span>
                  <strong>{{ profile.monthlySessions || 0 }}</strong>
                </div>
                <div class="stat-item">
                  <span class="stat-label">满意度</span>
                  <strong>{{ profile.satisfaction || 0 }}%</strong>
                </div>
                <div class="stat-item">
                  <span class="stat-label">平均响应</span>
                  <strong>{{ profile.avgResponseTime || '0' }}s</strong>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- 保存按钮 -->
      <div class="save-section">
        <button class="btn-outline" @click="loadProfile">取消</button>
        <button class="btn-primary" @click="handleSave">
          <i class="fas fa-save"></i> 保存所有修改
        </button>
      </div>
    </div>

    <!-- 添加技能标签弹窗 -->
    <div class="dialog-overlay" v-if="showAddSkillDialog" @click.self="showAddSkillDialog = false">
      <div class="dialog">
        <div class="dialog-header">
          <span>添加技能标签</span>
          <span class="close-btn" @click="showAddSkillDialog = false">&times;</span>
        </div>
        <div class="dialog-body">
          <input class="form-input" v-model="newSkill" placeholder="输入新技能标签" @keyup.enter="addSkill">
        </div>
        <div class="dialog-footer">
          <button class="btn-outline" @click="showAddSkillDialog = false">取消</button>
          <button class="btn-primary" @click="addSkill">添加</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'
import { useAuthStore } from '@/stores/auth'

const authStore = useAuthStore()

const profile = reactive({
  username: '',
  nickname: '',
  phone: '',
  email: '',
  employeeNo: '',
  merchantId: '',
  merchantName: '',
  merchantCategory: '',
  merchantAddress: '',
  merchantContact: '',
  joinedAt: '',
  bio: '',
  skills: ['订单咨询', '售后处理'],
  monthlySessions: 0,
  satisfaction: 0,
  avgResponseTime: '0',
  avatar: ''
})

const passwordForm = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
})

const showAddSkillDialog = ref(false)
const newSkill = ref('')

const loadProfile = async () => {
  try {
    const res = await request.get('/user/info')
    const data = res.data || {}
    profile.username = data.username || ''
    profile.nickname = data.nickname || ''
    profile.phone = data.phone || ''
    profile.email = data.email || ''
    profile.employeeNo = data.csNumber || ''
    profile.merchantId = data.merchantId || ''
    profile.merchantName = data.merchantName || ''
    profile.merchantCategory = data.merchantCategory || ''
    profile.merchantAddress = data.merchantAddress || ''
    profile.merchantContact = data.merchantContact || ''
    profile.joinedAt = data.joinedAt ? data.joinedAt.substring(0, 7) : ''
    profile.bio = data.bio || ''
    let skills = data.skills
    if (typeof skills === 'string') {
      try {
        skills = JSON.parse(skills)
      } catch (e) {
        skills = []
      }
    }
    profile.skills = Array.isArray(skills) ? skills : ['订单咨询', '售后处理']
    profile.monthlySessions = data.monthlySessions || 0
    profile.satisfaction = data.satisfaction || 0
    profile.avgResponseTime = data.avgResponseTime || '0'
    profile.avatar = data.avatar || ''
  } catch (e) {
    console.error(e)
  }
}

const handleSave = async () => {
  try {
    await request.put('/user/info', {
      nickname: profile.nickname,
      phone: profile.phone,
      email: profile.email,
      bio: profile.bio,
      skills: JSON.stringify(profile.skills)
    })
    ElMessage.success('个人资料已保存')

    // 同步更新 authStore 中的用户信息
    if (authStore.userInfo) {
      authStore.$patch({
        userInfo: { ...authStore.userInfo, nickname: profile.nickname }
      })
      localStorage.setItem('userInfo', JSON.stringify(authStore.userInfo))
    }

    // 刷新当前页面以更新顶部栏显示
    window.location.reload()
  } catch (e) {
    ElMessage.error('保存失败')
  }
}

const handlePasswordChange = async () => {
  if (!passwordForm.oldPassword) {
    ElMessage.warning('请输入当前密码')
    return
  }
  if (!passwordForm.newPassword) {
    ElMessage.warning('请输入新密码')
    return
  }
  if (passwordForm.newPassword.length < 8) {
    ElMessage.warning('密码至少8位')
    return
  }
  if (passwordForm.newPassword !== passwordForm.confirmPassword) {
    ElMessage.error('两次输入的密码不一致')
    return
  }
  try {
    await request.put('/user/password', {
      oldPassword: passwordForm.oldPassword,
      newPassword: passwordForm.newPassword
    })
    ElMessage.success('密码已更新')
    passwordForm.oldPassword = ''
    passwordForm.newPassword = ''
    passwordForm.confirmPassword = ''
  } catch (e) {
    ElMessage.error('密码修改失败')
  }
}

const addSkill = () => {
  if (newSkill.value.trim() && !profile.skills.includes(newSkill.value.trim())) {
    profile.skills.push(newSkill.value.trim())
    newSkill.value = ''
    showAddSkillDialog.value = false
  }
}

const avatarInputRef = ref(null)

const triggerAvatarUpload = () => {
  avatarInputRef.value?.click()
}

const handleAvatarChange = async (event) => {
  const file = event.target.files?.[0]
  if (!file) return

  // 验证文件类型
  if (!file.type.startsWith('image/')) {
    ElMessage.error('请选择图片文件')
    return
  }

  // 验证文件大小 (2MB)
  if (file.size > 2 * 1024 * 1024) {
    ElMessage.error('图片大小不能超过2MB')
    return
  }

  try {
    const formData = new FormData()
    formData.append('file', file)

    const res = await request.post('/user/avatar', formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })

    if (res.code === 200 || res.code === 0) {
      // 更新本地显示的头像
      profile.avatar = res.data?.url || res.data
      ElMessage.success('头像上传成功')

      // 如果全局authStore需要同步，也更新一下
      if (authStore.userInfo) {
        authStore.userInfo.avatar = profile.avatar
      }
    } else {
      ElMessage.error(res.message || '上传失败')
    }
  } catch (e) {
    console.error('头像上传失败:', e)
    ElMessage.error('头像上传失败')
  }

  // 清空input，允许重复选择同一文件
  event.target.value = ''
}

onMounted(() => {
  loadProfile()
})
</script>

<style scoped>
.profile-page {
  padding: 24px;
  height: calc(100vh - 120px);
  overflow-y: auto;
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

.page-content {
  position: relative;
  z-index: 5;
  max-width: 1100px;
  margin: 0 auto;
}

/* 页面标题 */
.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 28px;
}
.page-title {
  font-size: 2rem;
  font-weight: 650;
  color: #1C4023;
  letter-spacing: -0.5px;
  display: flex;
  align-items: center;
  gap: 12px;
  white-space: nowrap;
}
.page-title i {
  color: #4F7A4C;
}
.cs-id-badge {
  font-size: 0.9rem;
  background: #e6dcc8;
  padding: 4px 16px;
  border-radius: 30px;
  margin-left: 12px;
  color: #5a4a30;
  font-weight: 400;
  white-space: nowrap;
}

/* 两列布局 */
.profile-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 24px;
}

.left-column,
.right-column {
  display: flex;
  flex-direction: column;
  gap: 24px;
}

/* 通用卡片 */
.profile-card {
  background: rgba(255, 255, 255, 0.5);
  backdrop-filter: blur(8px);
  border-radius: 32px;
  padding: 24px 28px;
  border: 1px solid rgba(160, 180, 130, 0.3);
  box-shadow: 0 10px 20px -8px rgba(50, 70, 20, 0.08);
}
.card-header {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 22px;
  font-size: 1.2rem;
  font-weight: 650;
  color: #1F4A2A;
  border-bottom: 1px dashed #b7c6a4;
  padding-bottom: 14px;
  white-space: nowrap;
}
.card-header i {
  color: #7F9A70;
  font-size: 1.4rem;
}

/* 头像区域 */
.avatar-section {
  display: flex;
  align-items: center;
  gap: 24px;
  margin-bottom: 24px;
}
.avatar-preview {
  width: 90px;
  height: 90px;
  background: #c4d6b8;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 2.5rem;
  color: #2B542B;
  border: 3px solid #e6dcc8;
  box-shadow: 0 8px 16px rgba(80, 100, 40, 0.08);
  overflow: hidden;
}
.avatar-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.avatar-actions {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.btn-outline-sm {
  background: transparent;
  border: 1.5px solid #b1c2a3;
  border-radius: 30px;
  padding: 6px 16px;
  color: #3d6239;
  font-weight: 500;
  cursor: pointer;
  font-size: 0.9rem;
  font-family: inherit;
  transition: all 0.2s;
}
.btn-outline-sm:hover {
  background: rgba(200, 210, 190, 0.3);
}

/* 表单 */
.form-group {
  margin-bottom: 18px;
}
.form-label {
  font-weight: 600;
  color: #2E5432;
  margin-bottom: 6px;
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 0.9rem;
  white-space: nowrap;
}
.form-input {
  width: 100%;
  padding: 12px 18px;
  background: rgba(255, 255, 250, 0.8);
  border: 1.5px solid #b6caa8;
  border-radius: 30px;
  font-size: 0.95rem;
  outline: none;
  transition: 0.2s;
  font-family: inherit;
  color: #1F3A2C;
}
.form-input:focus {
  border-color: #D9B382;
  background: #fffdf5;
}
textarea.form-input {
  border-radius: 20px;
  resize: none;
}

/* 客服状态开关 */
.status-switch {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: rgba(235, 225, 200, 0.3);
  border-radius: 40px;
  padding: 10px 18px;
}
.switch-label {
  display: flex;
  align-items: center;
  gap: 10px;
  white-space: nowrap;
}
.switch {
  position: relative;
  display: inline-block;
  width: 52px;
  height: 28px;
  flex-shrink: 0;
}
.switch input {
  opacity: 0;
  width: 0;
  height: 0;
}
.slider {
  position: absolute;
  cursor: pointer;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background-color: #c0d2b2;
  transition: 0.2s;
  border-radius: 34px;
}
.slider:before {
  position: absolute;
  content: "";
  height: 22px;
  width: 22px;
  left: 3px;
  bottom: 3px;
  background-color: white;
  transition: 0.2s;
  border-radius: 50%;
}
input:checked + .slider {
  background-color: #5F8B4C;
}
input:checked + .slider:before {
  transform: translateX(24px);
}

/* 服务商家卡片 */
.merchant-card {
  background: rgba(250, 245, 230, 0.6);
  border-radius: 24px;
  padding: 18px;
  border: 1px solid #cdddc0;
  margin-top: 12px;
}
.merchant-header {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 12px;
}
.merchant-icon {
  width: 48px;
  height: 48px;
  background: #d9e3cf;
  border-radius: 16px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #3F6E4C;
  flex-shrink: 0;
}
.merchant-info h4 {
  font-weight: 700;
  color: #1F4A2A;
  white-space: nowrap;
}
.merchant-info p {
  font-size: 0.8rem;
  color: #4F7350;
}
.merchant-detail {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
  margin-top: 12px;
}
.detail-item {
  display: flex;
  align-items: center;
  gap: 6px;
  color: #2E5432;
  font-size: 0.9rem;
  white-space: nowrap;
}

.empty-merchant {
  text-align: center;
  padding: 30px;
  color: #7F9A70;
}
.empty-merchant i {
  font-size: 2.5rem;
  margin-bottom: 8px;
  opacity: 0.5;
}

/* 技能标签 */
.skill-tags {
  display: flex;
  flex-wrap: nowrap;
  gap: 10px;
  margin-top: 8px;
  overflow-x: auto;
  padding-bottom: 4px;
}
.skill-tag {
  background: #e0dcc8;
  padding: 6px 16px;
  border-radius: 30px;
  font-size: 0.8rem;
  color: #1F3A1F;
  display: flex;
  align-items: center;
  gap: 6px;
  white-space: nowrap;
  flex-shrink: 0;
}
.add-tag-btn {
  border: 1.5px dashed #a6bb94;
  background: transparent;
  padding: 6px 16px;
  border-radius: 30px;
  cursor: pointer;
  color: #4F7350;
  white-space: nowrap;
  flex-shrink: 0;
  font-family: inherit;
  font-size: 0.8rem;
}

/* 统计 */
.stats-row {
  display: flex;
  gap: 20px;
}
.stat-item {
  display: flex;
  flex-direction: column;
  gap: 2px;
}
.stat-label {
  color: #4F7350;
  font-size: 0.85rem;
}
.stat-item strong {
  color: #1F4025;
  font-size: 1.1rem;
}

/* 保存按钮区 */
.save-section {
  grid-column: span 2;
  display: flex;
  justify-content: flex-end;
  gap: 16px;
  margin-top: 12px;
}
.btn-primary {
  background: #5F8B4C;
  border: none;
  padding: 14px 36px;
  border-radius: 48px;
  font-weight: 600;
  color: white;
  cursor: pointer;
  border: 1px solid #a2bf91;
  box-shadow: 0 8px 16px -6px #60834e;
  font-family: inherit;
  font-size: 0.95rem;
  display: flex;
  align-items: center;
  gap: 8px;
  white-space: nowrap;
  transition: all 0.2s;
}
.btn-primary:hover {
  background: #4a7a3c;
}
.btn-outline {
  background: transparent;
  border: 1.5px solid #b1c2a3;
  border-radius: 48px;
  padding: 14px 28px;
  color: #3d6239;
  font-weight: 500;
  cursor: pointer;
  font-family: inherit;
  font-size: 0.95rem;
  white-space: nowrap;
  transition: all 0.2s;
}
.btn-outline:hover {
  background: rgba(200, 210, 190, 0.3);
}

.hint-text {
  font-size: 0.75rem;
  color: #6F8E6A;
  margin-top: 4px;
}

/* 弹窗 */
.dialog-overlay {
  position: fixed;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background: rgba(0, 0, 0, 0.15);
  backdrop-filter: blur(3px);
  z-index: 1000;
  display: flex;
  align-items: center;
  justify-content: center;
}
.dialog {
  background: rgba(255, 255, 250, 0.98);
  backdrop-filter: blur(20px);
  border-radius: 28px;
  padding: 28px;
  width: 400px;
  max-width: 90%;
  border: 1px solid rgba(160, 180, 130, 0.3);
  box-shadow: 0 20px 40px -10px rgba(30, 50, 10, 0.15);
}
.dialog-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
  font-size: 1.2rem;
  font-weight: 650;
  color: #1F4A2A;
}
.close-btn {
  font-size: 1.8rem;
  cursor: pointer;
  color: #5F7E55;
  transition: opacity 0.2s;
}
.close-btn:hover {
  opacity: 0.7;
}
.dialog-body {
  margin-bottom: 20px;
}
.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}

@media (max-width: 900px) {
  .profile-grid {
    grid-template-columns: 1fr;
  }
  .save-section {
    grid-column: span 1;
  }
}
</style>
