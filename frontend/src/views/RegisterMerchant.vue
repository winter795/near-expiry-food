<template>
  <div class="register-page">
    <!-- 背景装饰 -->
    <div class="bg-deco">
      <div class="deco-leaf-large"></div>
      <div class="deco-leaf-small"></div>
      <div class="vintage-dots">
        <div class="v-dot"></div>
        <div class="v-dot"></div>
        <div class="v-dot"></div>
      </div>
      <div class="minimal-line"></div>
      <div class="circle-soft"></div>
    </div>

    <!-- 主卡片 -->
    <div class="register-card">
      <!-- 头部 -->
      <div class="card-header">
        <button class="back-btn" @click="$router.push('/')">
          <i class="fas fa-arrow-left"></i>
          返回
        </button>
        <div class="header-title">
          <h1>
            <i class="fas fa-store-alt" style="color: #b2823e; font-size: 2rem;"></i>
            临食购 · 入驻申请
          </h1>
          <div class="subhead">成为临期生态伙伴，减少浪费 · 共享价值</div>
        </div>
      </div>

      <!-- 表单区域 -->
      <div class="form-scroll">
        <el-form ref="formRef" :model="form" :rules="rules" class="form-area">
          <!-- 账号基础 -->
          <div class="form-section">
            <div class="section-title">
              <i class="fas fa-user-circle" style="color: #a87e47; background: #f5ecdb; padding: 6px; border-radius: 14px;"></i>
              账号基础
            </div>
            <div class="input-grid">
              <div class="input-item">
                <div class="input-label">账号 <span class="required-star">*</span></div>
                <div class="field-wrapper">
                  <i class="fas fa-at field-icon"></i>
                  <el-input v-model="form.username" placeholder="数字+英文组合" maxlength="20" />
                </div>
              </div>
              <div class="input-item">
                <div class="input-label">手机号 <span class="required-star">*</span></div>
                <el-form-item prop="phone" style="margin-bottom: 0; width: 100%;">
                  <div class="field-wrapper">
                    <i class="fas fa-mobile-alt field-icon"></i>
                    <el-input v-model="form.phone" placeholder="用于登录与联系" maxlength="11" />
                  </div>
                </el-form-item>
              </div>
              <div class="input-item">
                <div class="input-label">登录密码 <span class="required-star">*</span></div>
                <div class="field-wrapper">
                  <i class="fas fa-lock field-icon"></i>
                  <el-input v-model="form.password" type="password" placeholder="至少4位" show-password />
                </div>
              </div>
              <div class="input-item">
                <div class="input-label">确认密码 <span class="required-star">*</span></div>
                <div class="field-wrapper">
                  <i class="fas fa-check field-icon"></i>
                  <el-input v-model="form.confirmPassword" type="password" placeholder="再次输入" show-password />
                </div>
              </div>
              <div class="input-item">
                <div class="input-label">邮箱</div>
                <div class="field-wrapper">
                  <i class="fas fa-envelope field-icon"></i>
                  <el-input v-model="form.email" placeholder="接收订单通知" />
                </div>
              </div>
            </div>
          </div>

          <!-- 店铺信息 -->
          <div class="form-section">
            <div class="section-title">
              <i class="fas fa-shop" style="color: #a87e47; background: #f5ecdb; padding: 6px; border-radius: 14px;"></i>
              店铺信息
            </div>
            <div class="input-grid">
              <div class="input-item full-width">
                <div class="input-label">店铺名称 <span class="required-star">*</span></div>
                <div class="field-wrapper">
                  <i class="fas fa-tag field-icon"></i>
                  <el-input v-model="form.shopName" placeholder="例如：新鲜食集 · 临期优选" />
                </div>
              </div>
              <div class="input-item full-width">
                <div class="input-label">店铺地址 <span class="required-star">*</span></div>
                <div class="field-wrapper">
                  <i class="fas fa-map-pin field-icon"></i>
                  <el-input v-model="form.address" placeholder="省/市/区 + 详细地址" />
                </div>
              </div>
            </div>
          </div>

          <!-- 资质文件 -->
          <div class="form-section">
            <div class="section-title">
              <i class="fas fa-file-certificate" style="color: #a87e47; background: #f5ecdb; padding: 6px; border-radius: 14px;"></i>
              资质文件
            </div>
            <div class="input-grid">
              <div class="input-item full-width">
                <div class="input-label">营业执照</div>
                <div class="upload-area">
                  <el-upload action="#" :show-file-list="false" :before-upload="(f) => handleLicenseUpload(f)" @change="(f) => form.licenseFile = f.raw">
                    <span class="upload-btn">
                      <i class="fas fa-cloud-upload-alt"></i> 上传图片/PDF
                    </span>
                  </el-upload>
                  <span class="upload-hint">支持jpg, png, pdf，最大5M</span>
                </div>
                <div v-if="form.licenseImageUrl" class="upload-preview">
                  <el-image :src="form.licenseImageUrl" fit="cover" class="preview-image" :preview-src-list="[form.licenseImageUrl]" preview-title="营业执照大图" />
                  <span class="preview-success"><i class="fas fa-check-circle"></i> 上传成功</span>
                  <span class="preview-delete" @click="form.licenseImageUrl = ''"><i class="fas fa-times-circle"></i> 删除</span>
                </div>
              </div>
              <div class="input-item">
                <div class="input-label">商家联系人</div>
                <div class="field-wrapper">
                  <i class="fas fa-user field-icon"></i>
                  <el-input v-model="form.contactName" placeholder="请输入联系人姓名" />
                </div>
              </div>
            </div>
          </div>

          <!-- 补充说明 -->
          <div class="form-section">
            <div class="section-title">
              <i class="fas fa-clipboard-list" style="color: #a87e47; background: #f5ecdb; padding: 6px; border-radius: 14px;"></i>
              补充说明
            </div>
            <div class="input-item full-width">
              <div class="input-label">主要货源 / 品牌介绍</div>
              <div class="field-wrapper" style="align-items: flex-start; padding-top: 0.5rem;">
                <i class="fas fa-pen field-icon" style="margin-top: 4px;"></i>
                <el-input v-model="form.description" type="textarea" :rows="3" placeholder="简单描述临期食品来源或品牌背景..." style="border: none; background: transparent;" />
              </div>
            </div>
          </div>

          <div class="checkbox-agree">
            <el-checkbox v-model="agreed"></el-checkbox>
            <span>我已阅读并同意 <a href="#" @click.prevent style="color: #8a6e42;">《临食购商家服务协议》</a> 及 <a href="#" @click.prevent style="color: #8a6e42;">《食品安全承诺》</a></span>
          </div>

          <div class="action-buttons">
            <button type="button" class="btn btn-outline" @click="resetForm">
              <i class="fas fa-undo-alt"></i> 重置
            </button>
            <button type="button" class="btn btn-primary" :disabled="loading" @click="submitForm">
              <i class="fas fa-paper-plane" v-if="!loading"></i>
              <span v-if="loading">提交中...</span>
              <span v-else>提交入驻申请</span>
            </button>
          </div>
          <div class="note-admin">
            <i class="fas fa-shield-alt"></i> 资料仅用于资质审核，平台严格保密
          </div>
        </el-form>
      </div>
    </div>

    <!-- 暖意点缀 -->
    <div class="warm-icon">
      <i class="fas fa-cookie" style="font-size: 2.5rem; opacity: 0.25; color: #b3814b;"></i>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'

const router = useRouter()
const formRef = ref()
const loading = ref(false)
const agreed = ref(true)

const form = reactive({
  username: '',
  phone: '',
  password: '',
  confirmPassword: '',
  email: '',
  shopName: '',
  address: '',
  description: '',
  licenseFile: null,
  licenseImageUrl: '',
  contactName: ''
})

const validateConfirm = (_rule, value, callback) => {
  if (value !== form.password) {
    callback(new Error('两次输入的密码不一致'))
  } else {
    callback()
  }
}

const validatePhone = (_rule, value, callback) => {
  if (!value) {
    callback(new Error('请输入手机号'))
  } else if (!/^1[3-9]\d{9}$/.test(value)) {
    callback(new Error('手机号格式不正确'))
  } else {
    callback()
  }
}

const validateUsername = (_rule, value, callback) => {
  if (!value) {
    callback(new Error('请输入账号'))
  } else if (!/^[a-zA-Z0-9]+$/.test(value)) {
    callback(new Error('账号只能包含数字和英文'))
  } else if (value.length < 4 || value.length > 20) {
    callback(new Error('账号长度4-20位'))
  } else {
    callback()
  }
}

const handleLicenseUpload = async (file) => {
  try {
    const fd = new FormData()
    fd.append('file', file)
    const res = await request.post('/upload', fd, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
    form.licenseImageUrl = res.data?.url || ''
    ElMessage.success('营业执照上传成功')
  } catch (e) {
    ElMessage.error('上传失败')
  }
  return false
}

const rules = {
  username: [{ required: true, validator: validateUsername, trigger: 'blur' }],
  phone: [{ required: true, validator: validatePhone, trigger: 'blur' }],
  password: [
    { required: true, message: '请设置密码', trigger: 'blur' },
    { min: 4, message: '密码至少4位', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请确认密码', trigger: 'blur' },
    { validator: validateConfirm, trigger: 'blur' }
  ],
  shopName: [{ required: true, message: '请输入店铺名称', trigger: 'blur' }],
  address: [{ required: true, message: '请输入店铺地址', trigger: 'blur' }]
}

const submitForm = async () => {
  console.log('formRef value:', formRef.value)
  console.log('form phone:', form.phone)
  try {
    const valid = await formRef.value?.validate()
    console.log('validation result:', valid)
    if (!valid) return
  } catch (e) {
    console.log('validation error:', e)
    return
  }
  if (!agreed.value) {
    ElMessage.warning('请先阅读并同意相关协议')
    return
  }

  loading.value = true
  try {
    await request.post('/auth/register-apply', {
      role: 'merchant',
      username: form.username,
      phone: form.phone,
      password: form.password,
      email: form.email,
      shopName: form.shopName,
      address: form.address,
      description: form.description,
      licenseImage: form.licenseImageUrl,
      contactName: form.contactName
    })
    ElMessage.success('商家入驻申请已提交，我们会在1-3个工作日内审核资质')
    router.push('/')
  } catch (e) {
    ElMessage.error(e.message || '提交失败')
  } finally {
    loading.value = false
  }
}

const resetForm = () => {
  formRef.value?.resetFields()
  Object.keys(form).forEach(k => {
    if (k !== 'licenseFile') {
      form[k] = ''
    }
  })
}
</script>

<style scoped>
.register-page {
  min-height: 100vh;
  font-family: 'Inter', 'Quicksand', sans-serif;
  background: linear-gradient(145deg, #f3f9f0 0%, #e2f0da 40%, #faf3e6 100%);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 1.8rem;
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

.deco-leaf-large {
  position: absolute;
  width: 260px;
  height: 260px;
  background: radial-gradient(circle at 20% 30%, #b7d7af, #7fae86);
  border-radius: 70% 30% 60% 40% / 40% 60% 30% 70%;
  opacity: 0.25;
  top: -5%;
  left: -3%;
  transform: rotate(20deg);
  filter: blur(3px);
}

.deco-leaf-small {
  position: absolute;
  bottom: 2%;
  right: 5%;
  width: 180px;
  height: 180px;
  background: #e5cfb2;
  border-radius: 40% 60% 30% 70% / 50% 40% 60% 50%;
  opacity: 0.3;
  transform: rotate(115deg);
  filter: blur(5px);
}

.vintage-dots {
  position: absolute;
  top: 15%;
  right: 8%;
  display: flex;
  gap: 16px;
  opacity: 0.4;
}

.v-dot {
  width: 12px;
  height: 12px;
  background: #c3a074;
  border-radius: 50%;
}

.v-dot:nth-child(2) { width: 20px; height: 20px; background: #a1b89a; }
.v-dot:nth-child(3) { width: 8px; height: 8px; background: #dbb081; }

.minimal-line {
  position: absolute;
  bottom: 18%;
  left: 6%;
  width: 200px;
  height: 2px;
  background: #d4b48b;
  opacity: 0.2;
  transform: rotate(-8deg);
}

.circle-soft {
  position: absolute;
  top: 40%;
  left: 85%;
  width: 300px;
  height: 300px;
  background: #efe0cd;
  border-radius: 50%;
  opacity: 0.2;
  filter: blur(50px);
}

/* 主卡片 */
.register-card {
  position: relative;
  z-index: 10;
  max-width: 1000px;
  width: 100%;
  background: rgba(255, 255, 255, 0.65);
  backdrop-filter: blur(18px);
  -webkit-backdrop-filter: blur(18px);
  border-radius: 52px;
  box-shadow: 0 30px 50px -15px rgba(50, 70, 30, 0.15), 0 0 0 1px rgba(200, 210, 170, 0.2) inset;
  border: 1px solid rgba(200, 215, 170, 0.5);
  padding: 2.8rem 3rem;
}

/* 头部 */
.card-header {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 2rem;
}

.back-btn {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 10px 20px;
  background: rgba(42, 94, 59, 0.1);
  color: #2a5e3b;
  border: 1.5px solid #2a5e3b;
  border-radius: 50px;
  font-size: 0.95rem;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.2s;
  font-family: inherit;
  white-space: nowrap;
}

.back-btn:hover {
  background: #2a5e3b;
  color: #fff;
  box-shadow: 0 6px 12px -6px rgba(42,94,59,0.3);
}

.header-title { flex: 1; }

.header-title h1 {
  font-family: 'Quicksand', sans-serif;
  font-weight: 700;
  font-size: 2.4rem;
  letter-spacing: -0.5px;
  color: #1f412a;
  display: flex;
  align-items: center;
  gap: 8px;
}

.subhead {
  color: #4e6e43;
  font-weight: 400;
  margin-top: 4px;
  font-size: 1rem;
}

/* 表单区域 */
.form-scroll {
  max-height: 520px;
  overflow-y: auto;
  padding-right: 8px;
}

.form-scroll::-webkit-scrollbar { width: 6px; }
.form-scroll::-webkit-scrollbar-track { background: #e2e9da; border-radius: 10px; }
.form-scroll::-webkit-scrollbar-thumb { background: #bbad8c; border-radius: 10px; }

.form-area { display: block; }

.form-section {
  margin-bottom: 2rem;
  background: rgba(255, 255, 255, 0.25);
  border-radius: 32px;
  padding: 1.6rem 1.8rem;
  backdrop-filter: blur(4px);
  border: 1px solid rgba(170, 190, 150, 0.2);
}

.section-title {
  display: flex;
  align-items: center;
  gap: 10px;
  font-weight: 650;
  color: #1e4729;
  font-size: 1.2rem;
  margin-bottom: 1.5rem;
}

.input-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 1.2rem 1.8rem;
}

.input-item { display: flex; flex-direction: column; gap: 6px; }
.input-item.full-width { grid-column: span 2; }

.input-label {
  font-size: 0.9rem;
  font-weight: 600;
  color: #385f37;
  margin-left: 6px;
}

.required-star {
  color: #d93025;
  font-weight: 700;
  margin-left: 2px;
}

.field-wrapper {
  display: flex;
  align-items: center;
  background: rgba(255, 255, 255, 0.7);
  backdrop-filter: blur(4px);
  border: 1.5px solid #ccddc2;
  border-radius: 24px;
  padding: 0.6rem 1.2rem;
  transition: all 0.2s;
}

.field-icon {
  color: #8aa881;
  width: 24px;
  font-size: 1rem;
  flex-shrink: 0;
}

.field-wrapper :deep(.el-input__wrapper) {
  background: transparent;
  box-shadow: none;
  border: none;
  padding: 0;
}

.field-wrapper :deep(.el-input__inner) {
  font-family: 'Inter', sans-serif;
  color: #1c331f;
}

.field-wrapper :deep(.el-select__wrapper) {
  background: transparent;
  box-shadow: none;
  border: none;
}

.field-wrapper:focus-within {
  border-color: #b89b6a;
  background: #fffff2;
  box-shadow: 0 6px 12px -6px rgba(100, 120, 60, 0.15);
}

.upload-area {
  display: flex;
  align-items: center;
  gap: 16px;
  flex-wrap: wrap;
}

.upload-btn {
  background: rgba(210, 200, 170, 0.4);
  border: 1.5px dashed #8fa883;
  padding: 8px 18px;
  border-radius: 40px;
  font-size: 0.9rem;
  color: #385d30;
  cursor: pointer;
  transition: 0.2s;
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.upload-btn:hover { background: #ddd0b6; border-color: #a58356; }

.upload-hint {
  font-size: 0.8rem;
  color: #6b7e60;
}

.upload-preview {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-top: 10px;
  padding: 8px 12px;
  background: rgba(230, 245, 220, 0.5);
  border-radius: 12px;
}

.preview-image {
  width: 80px;
  height: 60px;
  border-radius: 8px;
  border: 1px solid #d0dcc5;
  cursor: pointer;
}

.preview-success {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 0.85rem;
  color: #67c23a;
  font-weight: 500;
}

.preview-success i {
  font-size: 1rem;
}

.preview-delete {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 0.8rem;
  color: #f56c6c;
  cursor: pointer;
  margin-left: auto;
}

.preview-delete:hover {
  color: #e64040;
}

.checkbox-agree {
  display: flex;
  align-items: center;
  gap: 12px;
  margin: 1.5rem 0 1rem;
  font-size: 0.85rem;
  color: #385f37;
}

.action-buttons {
  display: flex;
  gap: 16px;
  justify-content: flex-end;
}

.btn {
  padding: 0.9rem 2.2rem;
  border-radius: 48px;
  font-weight: 650;
  font-size: 1rem;
  border: none;
  cursor: pointer;
  transition: 0.15s;
  background: transparent;
  display: inline-flex;
  align-items: center;
  gap: 8px;
  font-family: inherit;
}

.btn-primary {
  background: #dbb48b;
  color: #1d3a1d;
  box-shadow: 0 12px 20px -10px #b68b5e;
  border: 1px solid #ecd6bb;
  backdrop-filter: blur(5px);
}

.btn-primary:hover {
  background: #e7c29e;
  transform: scale(1.01);
  box-shadow: 0 16px 24px -10px #b3894b;
}

.btn-outline {
  border: 1.5px solid #b1c2a3;
  color: #3d6239;
  background: rgba(250, 245, 230, 0.5);
}

.btn-outline:hover { background: #e6ddc8; }

.note-admin {
  margin-top: 12px;
  color: #796544;
  font-size: 0.9rem;
  padding: 6px 12px;
  background: #f2eadb;
  border-radius: 30px;
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.warm-icon {
  position: fixed;
  bottom: 20px;
  right: 30px;
  z-index: 20;
  transform: rotate(-8deg);
}

/* 响应式 */
@media (max-width: 768px) {
  .register-card {
    padding: 2rem 1.5rem;
    border-radius: 2rem;
  }
  .input-grid { grid-template-columns: 1fr; }
  .input-item.full-width { grid-column: span 1; }
  .header-title h1 { font-size: 1.6rem; }
  .form-section { padding: 1.2rem 1.2rem; border-radius: 20px; }
  .action-buttons { flex-direction: column; }
  .btn { width: 100%; justify-content: center; }
}
</style>
