<template>
  <div class="announcements-page">
    <!-- 背景装饰 -->
    <div class="bg-deco">
      <div class="leaf-big"></div>
      <div class="leaf-small"></div>
    </div>

    <div class="page-content">
      <!-- 顶部栏 -->
      <header class="page-header">
        <div class="page-title">
          <i class="fas fa-bullhorn"></i> 公告与轮播图管理
        </div>
      </header>

      <!-- Tab 切换栏 -->
      <div class="tab-bar">
        <div class="tab-item" :class="{ active: activeTab === 'announce' }" @click="activeTab = 'announce'">
          <i class="fas fa-bullhorn"></i> 系统公告
        </div>
        <div class="tab-item" :class="{ active: activeTab === 'carousel' }" @click="activeTab = 'carousel'">
          <i class="fas fa-images"></i> 轮播图管理
        </div>
      </div>

      <!-- ========= 公告管理 Tab 内容 ========= -->
      <div v-show="activeTab === 'announce'" class="section-card">
        <div class="card-header">
          <h2><i class="fas fa-bullhorn"></i> 系统公告</h2>
          <button class="btn-primary" @click="openAnnounceModal()"><i class="fas fa-plus"></i> 发布公告</button>
        </div>
        <div class="table-wrapper">
          <table>
            <thead>
              <tr>
                <th>标题</th>
                <th>内容</th>
                <th>发布时间</th>
                <th>操作</th>
              </tr>
            </thead>
            <tbody>
              <tr v-if="announcements.length === 0">
                <td colspan="4" class="empty-cell">暂无公告</td>
              </tr>
              <tr v-for="a in announcements" :key="a.id">
                <td>{{ a.title }}</td>
                <td class="content-cell">{{ a.content }}</td>
                <td>{{ a.publishTime || '-' }}</td>
                <td class="action-btns">
                  <span class="action-btn" @click="editAnnounce(a)"><i class="fas fa-edit"></i> 编辑</span>
                  <span class="action-btn danger" @click="deleteAnnounce(a.id)"><i class="fas fa-trash"></i> 删除</span>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>

      <!-- ========= 轮播图管理 Tab 内容 ========= -->
      <div v-show="activeTab === 'carousel'" class="section-card">
        <div class="card-header">
          <h2><i class="fas fa-images"></i> 首页轮播图</h2>
          <button class="btn-primary" @click="openCarouselModal()"><i class="fas fa-plus"></i> 添加轮播图</button>
        </div>
        <div class="table-wrapper">
          <table>
            <thead>
              <tr>
                <th>图片</th>
                <th>跳转链接</th>
                <th>排序</th>
                <th>状态</th>
                <th>操作</th>
              </tr>
            </thead>
            <tbody>
              <tr v-if="banners.length === 0">
                <td colspan="5" class="empty-cell">暂无轮播图</td>
              </tr>
              <tr v-for="b in banners" :key="b.id">
                <td>
                  <div class="carousel-thumb" @click="previewImage(b.imageUrl)">
                    <img v-if="b.imageUrl" :src="b.imageUrl" alt="" />
                    <i v-else class="fas fa-image"></i>
                  </div>
                </td>
                <td style="max-width: 200px; overflow: hidden; text-overflow: ellipsis;">{{ b.linkUrl || '-' }}</td>
                <td>
                  <input class="sort-input" type="number" :value="b.sortOrder" min="1" @change="updateSort(b.id, $event)" />
                </td>
                <td>
                  <span class="status-badge" :class="b.status === 'active' ? 'badge-enabled' : 'badge-disabled'">
                    {{ b.status === 'active' ? '启用' : '禁用' }}
                  </span>
                </td>
                <td class="action-btns">
                  <span class="action-btn" @click="toggleBannerStatus(b)">
                    <i class="fas fa-power-off"></i> {{ b.status === 'active' ? '禁用' : '启用' }}
                  </span>
                  <span class="action-btn" @click="editCarousel(b)"><i class="fas fa-edit"></i></span>
                  <span class="action-btn danger" @click="deleteBanner(b.id)"><i class="fas fa-trash"></i></span>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>
    </div>

    <!-- 发布/编辑公告弹窗 -->
    <div class="modal-overlay" v-if="announceModalVisible" @click.self="closeAnnounceModal">
      <div class="modal">
        <div class="modal-title">{{ editingAnnounce ? '编辑公告' : '发布公告' }}</div>
        <div class="form-group">
          <label class="form-label">标题</label>
          <input class="form-input" v-model="announceForm.title" placeholder="请输入公告标题" />
        </div>
        <div class="form-group">
          <label class="form-label">内容</label>
          <textarea class="form-input" v-model="announceForm.content" rows="4" placeholder="公告详细内容..."></textarea>
        </div>
        <div class="modal-actions">
          <button class="btn-outline-sm" @click="closeAnnounceModal">取消</button>
          <button class="btn-primary" @click="saveAnnounce">发布</button>
        </div>
      </div>
    </div>

    <!-- 添加/编辑轮播图弹窗 -->
    <div class="modal-overlay" v-if="carouselModalVisible" @click.self="closeCarouselModal">
      <div class="modal">
        <div class="modal-header">
          <div class="modal-title">{{ editingCarousel ? '编辑轮播图' : '添加轮播图' }}</div>
          <button v-if="!editingCarousel" class="btn-sample" @click="addSampleBanners">
            <i class="fas fa-magic"></i> 添加示例
          </button>
        </div>
        <div class="form-group">
          <label class="form-label">图片上传</label>
          <div class="upload-area" @click="triggerUpload">
            <template v-if="carouselForm.imageUrl">
              <img :src="carouselForm.imageUrl" class="upload-preview" />
            </template>
            <template v-else>
              <i class="fas fa-cloud-upload-alt fa-2x"></i><br />点击上传图片
            </template>
          </div>
          <input type="file" ref="fileInput" accept="image/*" style="display: none" @change="handleFileUpload" />
        </div>
        <div class="form-group">
          <label class="form-label">跳转链接</label>
          <input class="form-input" v-model="carouselForm.linkUrl" placeholder="例如：/pages/goods?id=123" />
        </div>
        <div class="form-group">
          <label class="form-label">排序</label>
          <input class="form-input" type="number" v-model.number="carouselForm.sortOrder" value="1" min="1" />
        </div>
        <div class="form-group">
          <label class="form-label">状态</label>
          <select class="form-input" v-model="carouselForm.status">
            <option value="active">启用</option>
            <option value="disabled">禁用</option>
          </select>
        </div>
        <div class="modal-actions">
          <button class="btn-outline-sm" @click="closeCarouselModal">取消</button>
          <button class="btn-primary" @click="saveCarousel">保存</button>
        </div>
      </div>
    </div>

    <!-- 图片预览 -->
    <el-image-viewer v-if="previewVisible" :url-list="[previewUrl]" @close="previewVisible = false" />
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'

const activeTab = ref('announce')
const announcements = ref([])
const banners = ref([])
const announceModalVisible = ref(false)
const carouselModalVisible = ref(false)
const editingAnnounce = ref(null)
const editingCarousel = ref(null)
const previewVisible = ref(false)
const previewUrl = ref('')
const fileInput = ref(null)

const announceForm = reactive({
  title: '',
  content: ''
})

const carouselForm = reactive({
  imageUrl: '',
  linkUrl: '',
  sortOrder: 1,
  status: 'active'
})

const loadAnnouncements = async () => {
  try {
    const res = await request.get('/admin/announcements')
    let list = res.data || []
    announcements.value = list
  } catch (e) {
    console.error('加载公告列表失败', e)
  }
}

const loadBanners = async () => {
  try {
    const res = await request.get('/banners/admin', { page: 1, pageSize: 100 })
    console.log('加载轮播图成功:', res)
    banners.value = res.data?.records || []
  } catch (e) {
    console.error('加载轮播图列表失败', e)
    console.error('Error response:', e.response)
    console.error('Error status:', e.response?.status)
    console.error('Error data:', e.response?.data)
    console.error('Error message:', e.message)
    ElMessage.error('加载轮播图失败: ' + (e.response?.data?.message || e.message || '未知错误'))
  }
}

const openAnnounceModal = () => {
  editingAnnounce.value = null
  announceForm.title = ''
  announceForm.content = ''
  announceModalVisible.value = true
}

const closeAnnounceModal = () => {
  announceModalVisible.value = false
  editingAnnounce.value = null
}

const editAnnounce = (a) => {
  editingAnnounce.value = a
  announceForm.title = a.title
  announceForm.content = a.content
  announceModalVisible.value = true
}

const saveAnnounce = async () => {
  if (!announceForm.title) {
    ElMessage.warning('请输入标题')
    return
  }
  try {
    const data = { ...announceForm, receiver: 'all', status: 'published' }
    if (editingAnnounce.value) {
      await request.put(`/admin/announcements/${editingAnnounce.value.id}`, data)
      ElMessage.success('更新成功')
    } else {
      await request.post('/admin/announcements', data)
      ElMessage.success('发布成功')
    }
    closeAnnounceModal()
    loadAnnouncements()
  } catch (e) {
    ElMessage.error('操作失败')
  }
}

const deleteAnnounce = async (id) => {
  await ElMessageBox.confirm('确定删除该公告？', '提示', { type: 'warning' })
  await request.delete(`/admin/announcements/${id}`)
  ElMessage.success('删除成功')
  loadAnnouncements()
}

const openCarouselModal = () => {
  editingCarousel.value = null
  carouselForm.imageUrl = ''
  carouselForm.linkUrl = ''
  carouselForm.sortOrder = banners.value.length + 1
  carouselForm.status = 'active'
  carouselModalVisible.value = true
}

const closeCarouselModal = () => {
  carouselModalVisible.value = false
  editingCarousel.value = null
}

const editCarousel = (b) => {
  editingCarousel.value = b
  carouselForm.imageUrl = b.imageUrl
  carouselForm.linkUrl = b.linkUrl
  carouselForm.sortOrder = b.sortOrder
  carouselForm.status = b.status
  carouselModalVisible.value = true
}

// 示例轮播图数据
const sampleBanners = [
  { imageUrl: 'https://images.unsplash.com/photo-1546069901-ba9599a7e63c?w=800&h=400&fit=crop', linkUrl: '/pages/index', sortOrder: 1, status: 'active' },
  { imageUrl: 'https://images.unsplash.com/photo-1504674900247-0877df9cc836?w=800&h=400&fit=crop', linkUrl: '/pages/sale', sortOrder: 2, status: 'active' },
  { imageUrl: 'https://images.unsplash.com/photo-1556742049-0cfed4f6a45d?w=800&h=400&fit=crop', linkUrl: '/pages/newuser', sortOrder: 3, status: 'active' },
  { imageUrl: 'https://images.unsplash.com/photo-1498837167922-ddd27525d352?w=800&h=400&fit=crop', linkUrl: '/pages/health', sortOrder: 4, status: 'disabled' }
]

const addSampleBanners = async () => {
  try {
    // 批量添加示例轮播图
    for (const sample of sampleBanners) {
      console.log('添加轮播图:', sample)
      await request.post('/banners', sample)
    }
    ElMessage.success('已添加4张示例轮播图')
    closeCarouselModal()
    loadBanners()
  } catch (e) {
    console.error('添加示例轮播图失败:', e)
    ElMessage.error('添加示例失败: ' + (e.message || '未知错误'))
  }
}

const triggerUpload = () => {
  fileInput.value?.click()
}

const handleFileUpload = async (e) => {
  const file = e.target.files[0]
  if (!file) return
  const formData = new FormData()
  formData.append('file', file)
  try {
    const res = await request.post('/banners/upload', formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
    carouselForm.imageUrl = res.data?.url || ''
    ElMessage.success('上传成功')
  } catch (e) {
    ElMessage.error('上传失败')
  }
}

const saveCarousel = async () => {
  try {
    if (editingCarousel.value) {
      await request.put(`/banners/${editingCarousel.value.id}`, carouselForm)
      ElMessage.success('更新成功')
    } else {
      await request.post('/banners', carouselForm)
      ElMessage.success('添加成功')
    }
    closeCarouselModal()
    loadBanners()
  } catch (e) {
    ElMessage.error('操作失败')
  }
}

const deleteBanner = async (id) => {
  await ElMessageBox.confirm('确定删除该轮播图？', '提示', { type: 'warning' })
  await request.delete(`/banners/${id}`)
  ElMessage.success('删除成功')
  loadBanners()
}

const toggleBannerStatus = async (b) => {
  const newStatus = b.status === 'active' ? 'disabled' : 'active'
  await request.put(`/banners/${b.id}`, { ...b, status: newStatus })
  ElMessage.success(newStatus === 'active' ? '已启用' : '已禁用')
  loadBanners()
}

const updateSort = async (id, e) => {
  const sortOrder = parseInt(e.target.value) || 1
  const banner = banners.value.find(b => b.id === id)
  if (banner) {
    await request.put(`/banners/${id}`, { ...banner, sortOrder })
    ElMessage.success('排序已更新')
    loadBanners()
  }
}

const previewImage = (url) => {
  if (url) {
    previewUrl.value = url
    previewVisible.value = true
  }
}

onMounted(() => {
  loadAnnouncements()
  loadBanners()
})
</script>

<style scoped>
.announcements-page {
  position: relative;
  min-height: 100vh;
  padding: 24px 32px;
}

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

.page-content {
  position: relative;
  z-index: 5;
  width: 100%;
}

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
}

.page-title i {
  color: #4F7A4C;
}

/* Tab 切换栏 */
.tab-bar {
  display: flex;
  gap: 8px;
  margin-bottom: 24px;
  background: rgba(255, 255, 245, 0.5);
  backdrop-filter: blur(8px);
  padding: 6px 8px;
  border-radius: 48px;
  border: 1px solid #cdddc0;
  width: fit-content;
}

.tab-item {
  padding: 12px 28px;
  border-radius: 40px;
  font-weight: 600;
  color: #2C5438;
  cursor: pointer;
  border: 1px solid transparent;
  background: transparent;
  transition: 0.2s;
  display: flex;
  align-items: center;
  gap: 8px;
}

.tab-item.active {
  background: #D9B382;
  border-color: #b3894b;
  color: #1F2F1A;
  box-shadow: 0 4px 10px rgba(170, 130, 70, 0.15);
}

/* 卡片通用 */
.section-card {
  background: rgba(255, 255, 255, 0.45);
  backdrop-filter: blur(8px);
  border-radius: 32px;
  padding: 24px 28px;
  border: 1px solid rgba(160, 180, 130, 0.3);
  box-shadow: 0 10px 20px -8px rgba(50, 70, 20, 0.08);
}

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 20px;
}

.card-header h2 {
  font-size: 1.5rem;
  font-weight: 650;
  color: #1F4A2A;
  display: flex;
  align-items: center;
  gap: 10px;
}

.btn-primary {
  background: #D9B382;
  border: 1px solid #b3894b;
  border-radius: 40px;
  padding: 10px 24px;
  font-weight: 600;
  color: #1F3A1F;
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 0.9rem;
}

.btn-outline-sm {
  background: transparent;
  border: 1.5px solid #b1c2a3;
  border-radius: 30px;
  padding: 8px 18px;
  color: #3d6239;
  cursor: pointer;
  font-size: 0.85rem;
  font-weight: 500;
}

/* 筛选 */
.filter-row {
  display: flex;
  gap: 16px;
  margin-bottom: 16px;
}

.filter-select {
  padding: 8px 16px;
  border-radius: 40px;
  border: 1px solid #cdddc0;
  background: rgba(255, 255, 250, 0.7);
  color: #2C5438;
  font-size: 0.9rem;
  outline: none;
  cursor: pointer;
}

/* 表格 */
.table-wrapper {
  overflow-x: auto;
}

table {
  width: 100%;
  border-collapse: collapse;
  table-layout: fixed;
  min-width: 900px;
}

th {
  text-align: left;
  padding: 12px 8px;
  color: #2F5835;
  border-bottom: 2px solid #bed0ae;
  font-weight: 600;
  font-size: 0.85rem;
  white-space: nowrap;
}

td {
  padding: 12px 8px;
  border-bottom: 1px solid #d8e4cc;
  color: #1F3C20;
  vertical-align: middle;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.empty-cell {
  text-align: center;
  padding: 40px;
  color: #6F8E6A;
}

.status-badge {
  display: inline-block;
  padding: 4px 12px;
  border-radius: 30px;
  font-size: 0.75rem;
  font-weight: 500;
}

.badge-published,
.badge-enabled {
  background: #d9e3cf;
  color: #3A6B3A;
}

.badge-draft,
.badge-disabled {
  background: #f3e1c2;
  color: #8a5e2e;
}

.action-btns {
  display: flex;
  gap: 6px;
  flex-wrap: nowrap;
}

.action-btn {
  background: rgba(250, 245, 230, 0.7);
  border: 1px solid #bccdae;
  border-radius: 30px;
  padding: 4px 10px;
  font-size: 0.75rem;
  color: #2A4E2A;
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  gap: 3px;
  white-space: nowrap;
}

.action-btn:hover {
  background: rgba(220, 200, 160, 0.4);
}

.action-btn.danger {
  color: #a05040;
  border-color: #d4b4b0;
}

.action-btn.danger:hover {
  background: rgba(220, 160, 150, 0.3);
}

/* 轮播图缩略图 */
.carousel-thumb {
  width: 60px;
  height: 40px;
  background: #d9e3cf;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #446A44;
  overflow: hidden;
  cursor: pointer;
}

.carousel-thumb img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.sort-input {
  width: 70px;
  padding: 6px 10px;
  border-radius: 20px;
  border: 1.5px solid #b6caa8;
  background: rgba(255, 255, 250, 0.8);
  text-align: center;
  outline: none;
}

/* 弹窗 */
.modal-overlay {
  position: fixed;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background: rgba(0, 0, 0, 0.1);
  backdrop-filter: blur(3px);
  z-index: 100;
  display: flex;
  align-items: center;
  justify-content: center;
}

.modal {
  width: 480px;
  max-width: 90%;
  background: rgba(255, 255, 250, 0.95);
  backdrop-filter: blur(20px);
  border-radius: 40px;
  padding: 28px;
  border: 1px solid #d0dfc0;
}

.modal-title {
  font-size: 1.5rem;
  font-weight: 650;
  color: #1B4721;
  margin-bottom: 20px;
}

.form-group {
  margin-bottom: 20px;
}

.form-label {
  font-weight: 600;
  color: #2E5432;
  display: block;
  margin-bottom: 6px;
}

.form-input {
  width: 100%;
  padding: 12px 18px;
  background: rgba(255, 255, 250, 0.8);
  border: 1.5px solid #b6caa8;
  border-radius: 30px;
  font-size: 1rem;
  outline: none;
  font-family: inherit;
}

textarea.form-input {
  border-radius: 20px;
  resize: vertical;
}

.upload-area {
  border: 2px dashed #a6bb94;
  border-radius: 24px;
  padding: 24px;
  text-align: center;
  background: #f1f5ea;
  color: #4F7350;
  cursor: pointer;
}

.upload-preview {
  max-width: 100%;
  max-height: 150px;
  border-radius: 12px;
}

.modal-actions {
  display: flex;
  gap: 12px;
}

.modal-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 20px;
}

.btn-sample {
  background: #7ba07e;
  border: 1px solid #5a8a5a;
  border-radius: 40px;
  padding: 8px 18px;
  font-weight: 600;
  color: #fff;
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 0.85rem;
  transition: 0.2s;
}

.btn-sample:hover {
  background: #6a906e;
}

/* 统一表格单元格垂直对齐 */
table td {
  vertical-align: middle;
}

/* 确保徽章与文字垂直居中 */
.badge, .status-badge {
  display: inline-block;
  vertical-align: middle;
  line-height: 1.4;
}

/* 按钮组内元素对齐 */
.action-btns {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: nowrap;
}

/* 食品/用户信息单元格内的头像与文字对齐 */
.product-cell, .user-cell, .merchant-cell, .cs-cell {
  display: flex;
  align-items: center;
  gap: 12px;
}
</style>
