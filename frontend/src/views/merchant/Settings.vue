<template>
  <div class="settings-page">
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
          <i class="fas fa-store-alt"></i>
          店铺设置
        </div>
      </div>

      <!-- 1. 店铺信息卡片 -->
      <div class="settings-card">
        <div class="card-header">
          <i class="fas fa-info-circle"></i> 店铺基本信息
        </div>
        <div class="form-grid">
          <!-- Logo上传 -->
          <div class="form-item full-width logo-upload-area">
            <div class="logo-preview" @click="triggerLogoUpload">
              <img v-if="settings.shopLogo" :src="settings.shopLogo" alt="店铺Logo" />
              <i v-else class="fas fa-store"></i>
            </div>
            <div>
              <div class="upload-btn" @click="triggerLogoUpload">
                <i class="fas fa-cloud-upload-alt"></i> 更换Logo
              </div>
              <div class="upload-hint">建议尺寸 200x200，支持PNG/JPG</div>
              <input
                ref="logoInput"
                type="file"
                accept="image/png,image/jpeg"
                style="display: none"
                @change="handleLogoChange"
              />
            </div>
          </div>

          <div class="form-item">
            <label class="form-label">
              <i class="fas fa-store"></i> 店铺名称
            </label>
            <input
              v-model="settings.shopName"
              class="form-input"
              type="text"
              placeholder="请输入店铺名称"
            />
          </div>

          <div class="form-item">
            <label class="form-label">
              <i class="fas fa-phone"></i> 联系电话
            </label>
            <input
              v-model="settings.phone"
              class="form-input"
              type="tel"
              placeholder="请输入联系电话"
            />
          </div>

          <div class="form-item">
            <label class="form-label">
              <i class="fas fa-envelope"></i> 电子邮箱
            </label>
            <input
              v-model="settings.email"
              class="form-input"
              type="email"
              placeholder="请输入邮箱"
            />
          </div>

          <div class="form-item">
            <label class="form-label">
              <i class="fas fa-clock"></i> 营业时间
            </label>
            <input
              v-model="settings.businessHours"
              class="form-input"
              type="text"
              placeholder="如：09:00-22:00"
            />
          </div>

          <div class="form-item full-width">
            <label class="form-label">
              <i class="fas fa-map-marker-alt"></i> 店铺地址
            </label>
            <input
              v-model="settings.address"
              class="form-input"
              type="text"
              placeholder="请输入店铺地址"
            />
          </div>

          <div class="form-item full-width">
            <label class="form-label">
              <i class="fas fa-file-alt"></i> 店铺简介
            </label>
            <textarea
              v-model="settings.description"
              class="form-input"
              rows="2"
              placeholder="描述您的店铺特色..."
            ></textarea>
          </div>
        </div>
      </div>

      <!-- 2. 退货收货信息 -->
      <div class="settings-card">
        <div class="card-header">
          <i class="fas fa-rotate-left"></i> 退货收货信息
          <span class="header-hint">用于买家退货</span>
        </div>

        <div class="address-card" v-if="!showAddressForm">
          <div class="address-header">
            <span class="address-tag">
              <i class="fas fa-check-circle"></i> 默认退货地址
            </span>
            <span class="edit-btn" @click="editAddress">
              <i class="fas fa-edit"></i> 编辑
            </span>
          </div>
          <div class="address-detail">
            <div>
              <i class="fas fa-user"></i>
              {{ settings.returnName || '-' }} {{ settings.returnPhone || '' }}
            </div>
            <div>
              <i class="fas fa-location-dot"></i>
              {{ settings.returnAddress || '请填写退货地址' }}
            </div>
          </div>
        </div>

        <div class="address-form" v-else>
          <div class="form-grid">
            <div class="form-item">
              <label class="form-label"><i class="fas fa-user"></i> 收货人</label>
              <input
                v-model="returnForm.name"
                class="form-input"
                type="text"
                placeholder="请输入收货人姓名"
              />
            </div>
            <div class="form-item">
              <label class="form-label"><i class="fas fa-phone"></i> 联系电话</label>
              <input
                v-model="returnForm.phone"
                class="form-input"
                type="tel"
                placeholder="请输入联系电话"
              />
            </div>
            <div class="form-item full-width">
              <label class="form-label"><i class="fas fa-location-dot"></i> 退货地址</label>
              <input
                v-model="returnForm.address"
                class="form-input"
                type="text"
                placeholder="请输入详细退货地址"
              />
            </div>
          </div>
          <div class="address-form-actions">
            <button class="btn-outline" @click="cancelAddressEdit">取消</button>
            <button class="btn-primary-sm" @click="saveAddress">保存地址</button>
          </div>
        </div>

        <button class="upload-btn" @click="addNewAddress" v-if="!showAddressForm">
          <i class="fas fa-plus"></i> 新增退货地址
        </button>
      </div>

      <!-- 保存按钮区 -->
      <div class="save-bar">
        <button class="btn-outline" @click="resetForm">重置</button>
        <button class="btn-primary" @click="handleSave">
          <i class="fas fa-save"></i> 保存所有设置
        </button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'

const logoInput = ref(null)
const shippingEnabled = ref(true)
const showAddressForm = ref(false)

const settings = reactive({
  shopName: '',
  shopLogo: '',
  phone: '',
  email: '',
  address: '',
  businessHours: '',
  description: '',
  returnName: '',
  returnPhone: '',
  returnAddress: ''
})

const returnForm = reactive({
  name: '',
  phone: '',
  address: ''
})

const originalSettings = ref({})

const loadSettings = async () => {
  try {
    const res = await request.get('/merchant/settings')
    const data = res.data || {}

    settings.shopName = data.shopName || ''
    settings.shopLogo = data.shopLogo || ''
    settings.phone = data.phone || ''
    settings.email = data.email || ''
    settings.address = data.address || ''
    settings.businessHours = data.businessHours || ''
    settings.description = data.description || ''
    settings.returnName = data.returnName || ''
    settings.returnPhone = data.returnPhone || ''
    settings.returnAddress = data.returnAddress || ''

    // 保存原始数据用于重置
    originalSettings.value = JSON.parse(JSON.stringify(settings))
  } catch (e) {
    console.error('Failed to load settings:', e)
  }
}

const handleSave = async () => {
  try {
    const params = {
      shopName: settings.shopName,
      shopLogo: settings.shopLogo,
      phone: settings.phone,
      email: settings.email,
      address: settings.address,
      businessHours: settings.businessHours,
      description: settings.description,
      returnName: settings.returnName,
      returnPhone: settings.returnPhone,
      returnAddress: settings.returnAddress
    }

    await request.put('/merchant/settings', params)
    ElMessage.success('店铺设置已保存')
    originalSettings.value = JSON.parse(JSON.stringify(settings))
  } catch (e) {
    ElMessage.error('保存失败')
  }
}

const resetForm = () => {
  Object.assign(settings, JSON.parse(JSON.stringify(originalSettings.value)))
  ElMessage.info('已重置')
}

const triggerLogoUpload = () => {
  logoInput.value?.click()
}

const handleLogoChange = async (e) => {
  const file = e.target.files[0]
  if (!file) return

  try {
    // 先本地预览
    const reader = new FileReader()
    reader.onload = (event) => {
      settings.shopLogo = event.target.result
    }
    reader.readAsDataURL(file)

    // 上传到服务器
    const formData = new FormData()
    formData.append('file', file)
    const res = await request.post('/merchant/settings/logo', formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
    if (res.data) {
      settings.shopLogo = res.data
    }
  } catch (err) {
    console.error('Logo upload failed:', err)
    ElMessage.error('Logo上传失败')
  }
}

const editAddress = () => {
  returnForm.name = settings.returnName
  returnForm.phone = settings.returnPhone
  returnForm.address = settings.returnAddress
  showAddressForm.value = true
}

const addNewAddress = () => {
  returnForm.name = ''
  returnForm.phone = ''
  returnForm.address = ''
  showAddressForm.value = true
}

const cancelAddressEdit = () => {
  showAddressForm.value = false
}

const saveAddress = () => {
  settings.returnName = returnForm.name
  settings.returnPhone = returnForm.phone
  settings.returnAddress = returnForm.address
  showAddressForm.value = false
  ElMessage.success('退货地址已保存')
}

const addShippingRule = () => {
  ElMessage.info('运费规则编辑功能开发中')
}

onMounted(() => {
  loadSettings()
})
</script>

<style scoped>
.settings-page {
  padding: 0;
  position: relative;
  max-height: calc(100vh - 120px);
  overflow-y: auto;
  padding-bottom: 40px;
}

/* 背景装饰 */
.bg-deco {
  position: fixed; top: 0; left: 0; width: 100%; height: 100%;
  pointer-events: none; z-index: 0;
}
.leaf-big {
  position: absolute; top: -5%; right: -2%; width: 350px; height: 350px;
  background: radial-gradient(circle at 30% 30%, #bdd6af, #7ba07e);
  border-radius: 70% 30% 60% 40% / 40% 60% 30% 70%; opacity: 0.15; filter: blur(8px);
}
.leaf-small {
  position: absolute; bottom: 3%; left: 2%; width: 220px; height: 220px;
  background: #e6cfb3; border-radius: 40% 60% 30% 70% / 50% 40% 60% 50%;
  opacity: 0.2; filter: blur(6px); transform: rotate(25deg);
}
.vintage-line {
  position: absolute; top: 20%; left: 5%; width: 180px; height: 2px; background: #cfb595; opacity: 0.2;
  transform: rotate(-8deg);
}
.dot-group { position: absolute; bottom: 15%; right: 8%; display: flex; gap: 14px; opacity: 0.3; }
.dot { width: 10px; height: 10px; background: #b38b5e; border-radius: 50%; }
.dot:nth-child(2) { width: 18px; height: 18px; background: #95ab88; }

/* 页面内容 */
.page-content {
  position: relative; z-index: 5;
  max-width: 1000px; margin: 0 auto; padding: 0 4px;
}

.page-header {
  display: flex; align-items: center; justify-content: space-between;
  margin-bottom: 28px;
}
.page-title {
  font-size: 1.8rem; font-weight: 650; color: #1C4023;
  display: flex; align-items: center; gap: 12px;
}
.page-title i { color: #4F7A4C; }

/* 设置卡片 */
.settings-card {
  background: rgba(255, 255, 255, 0.45); backdrop-filter: blur(8px);
  border-radius: 32px; padding: 28px;
  border: 1px solid rgba(160, 180, 130, 0.3);
  box-shadow: 0 10px 20px -8px rgba(50, 70, 20, 0.08);
  margin-bottom: 28px;
}
.card-header {
  display: flex; align-items: center; gap: 12px; margin-bottom: 24px;
  font-size: 1.4rem; font-weight: 650; color: #1F4A2A;
  border-bottom: 1px dashed #b7c6a4; padding-bottom: 16px;
}
.card-header i { color: #7F9A70; font-size: 1.5rem; }
.header-hint {
  margin-left: auto; font-size: 0.9rem; font-weight: 400; color: #6F8F6A;
}

/* 表单布局 */
.form-grid {
  display: grid; grid-template-columns: repeat(2, 1fr); gap: 20px 30px;
}
.form-item { display: flex; flex-direction: column; gap: 8px; }
.form-item.full-width { grid-column: span 2; }
.form-label {
  font-weight: 600; color: #2E5432;
  display: flex; align-items: center; gap: 6px;
}
.form-input {
  width: 100%; padding: 14px 18px;
  background: rgba(255, 255, 250, 0.8);
  border: 1.5px solid #b6caa8; border-radius: 30px;
  font-size: 1rem; outline: none; transition: 0.2s;
  color: #1F3A2C;
}
.form-input:focus { border-color: #D9B382; background: #fffdf5; }
.form-input::placeholder { color: #a0b898; }
textarea.form-input { border-radius: 24px; resize: vertical; min-height: 80px; }

/* Logo上传 */
.logo-upload-area {
  display: flex; align-items: center; gap: 24px;
  justify-content: center;
}
.logo-preview {
  width: 100px; height: 100px; background: #d9e3cf; border-radius: 24px;
  display: flex; align-items: center; justify-content: center;
  font-size: 2.5rem; color: #4F7A4C;
  border: 2px dashed #a6bb94; cursor: pointer; overflow: hidden;
  transition: 0.2s;
}
.logo-preview:hover { border-color: #D9B382; }
.logo-preview img { width: 100%; height: 100%; object-fit: cover; }
.upload-btn {
  background: rgba(235, 220, 180, 0.5); border: 1px solid #bccdae;
  padding: 10px 22px; border-radius: 40px; color: #2C5438;
  cursor: pointer; transition: 0.2s; font-weight: 500;
  display: inline-flex; align-items: center; gap: 8px;
}
.upload-btn:hover { background: #e0d4bc; }
.upload-hint {
  font-size: 0.8rem; color: #6F8E6A; margin-top: 8px;
}

/* 运费设置 */
.shipping-toggle { margin-bottom: 20px; }
.switch-label {
  display: flex; align-items: center; gap: 12px; cursor: pointer;
}
.switch {
  position: relative; display: inline-block; width: 52px; height: 28px;
}
.switch input { opacity: 0; width: 0; height: 0; }
.slider {
  position: absolute; cursor: pointer; top: 0; left: 0; right: 0; bottom: 0;
  background-color: #c0d2b2; transition: .2s; border-radius: 34px;
}
.slider:before {
  position: absolute; content: ""; height: 22px; width: 22px;
  left: 3px; bottom: 3px; background-color: white; transition: .2s; border-radius: 50%;
}
input:checked + .slider { background-color: #5F8B4C; }
input:checked + .slider:before { transform: translateX(24px); }

.shipping-rules { margin-top: 16px; }
.rule-item {
  display: flex; align-items: center; gap: 16px; padding: 14px 0;
  border-bottom: 1px solid #d4e0c4;
}
.rule-item:last-child { border-bottom: none; }
.rule-region {
  width: 120px; font-weight: 500; color: #2E5432;
  display: flex; align-items: center; gap: 6px;
}
.rule-detail {
  flex: 1; display: flex; gap: 10px; align-items: center;
}
.rule-input-small {
  width: 80px; padding: 10px 14px; border-radius: 30px;
  border: 1.5px solid #b6caa8; background: rgba(255,255,250,0.8);
  text-align: center; outline: none;
}
.rule-input-small:focus { border-color: #D9B382; }
.rule-sep { margin-left: 12px; }
.rule-hint { color: #6F8E6A; font-size: 0.85rem; }
.remote-areas { flex-direction: column; align-items: flex-start; gap: 10px; }
.remote-areas .rule-region { width: auto; }
.remote-areas-input { width: 100%; }
.rule-input {
  width: 100%; padding: 10px 14px; border-radius: 30px;
  border: 1.5px solid #b6caa8; background: rgba(255,255,250,0.8);
  outline: none; font-size: 0.9rem;
}
.rule-input:focus { border-color: #D9B382; }
.add-rule-btn {
  margin-top: 20px; background: none; border: 1.5px dashed #a6bb94;
  padding: 12px 20px; border-radius: 40px; color: #4F7350;
  cursor: pointer; width: 100%; text-align: center; font-weight: 500;
  transition: 0.2s;
}
.add-rule-btn:hover { background: rgba(200, 220, 180, 0.2); }

/* 地址卡片 */
.address-card {
  background: rgba(250, 245, 230, 0.5); border-radius: 24px;
  padding: 20px; border: 1px solid #cdddc0; margin-bottom: 20px;
}
.address-header { display: flex; justify-content: space-between; margin-bottom: 12px; }
.address-tag {
  background: #D9B382; padding: 4px 14px; border-radius: 30px;
  color: #1F3A1F; font-size: 0.85rem; display: inline-flex; align-items: center; gap: 6px;
}
.edit-btn {
  color: #5F8B4C; cursor: pointer; font-size: 0.9rem;
  display: inline-flex; align-items: center; gap: 6px;
}
.edit-btn:hover { color: #3d6239; }
.address-detail { color: #1F3A2C; line-height: 1.8; }
.address-detail i { width: 20px; color: #6F8E6A; }

.address-form-actions {
  display: flex; justify-content: flex-end; gap: 12px; margin-top: 16px;
}

/* 保存按钮 */
.save-bar {
  display: flex; justify-content: flex-end; margin-top: 20px; gap: 12px;
}
.btn-primary {
  background: #5F8B4C; border: none; padding: 16px 40px; border-radius: 48px;
  font-weight: 600; color: white; cursor: pointer;
  border: 1px solid #a2bf91; box-shadow: 0 8px 16px -6px #60834e;
  font-size: 1.1rem; display: inline-flex; align-items: center; gap: 8px;
  transition: 0.2s;
}
.btn-primary:hover { background: #4f7a3e; }
.btn-outline {
  background: transparent; border: 1.5px solid #b1c2a3; border-radius: 48px;
  padding: 16px 28px; color: #3d6239; font-weight: 500; cursor: pointer;
  transition: 0.2s;
}
.btn-outline:hover { background: rgba(200, 220, 180, 0.2); }
.btn-primary-sm {
  background: #5F8B4C; border: none; padding: 12px 24px; border-radius: 40px;
  font-weight: 600; color: white; cursor: pointer; font-size: 0.95rem;
  transition: 0.2s;
}
.btn-primary-sm:hover { background: #4f7a3e; }

@media (max-width: 768px) {
  .form-grid { grid-template-columns: 1fr; }
  .form-item.full-width { grid-column: span 1; }
  .logo-upload-area { flex-direction: column; align-items: flex-start; }
  .rule-item { flex-direction: column; align-items: flex-start; gap: 10px; }
  .rule-region { width: auto; }
}
</style>
