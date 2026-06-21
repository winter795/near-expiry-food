<template>
  <div class="employees-page">
    <!-- 背景装饰 -->
    <div class="bg-deco">
      <div class="leaf-big"></div>
      <div class="leaf-small"></div>
    </div>

    <div class="page-content">
      <!-- 页面头部 -->
      <div class="page-header">
        <div class="page-title">
          <i class="fas fa-users-cog"></i> 员工管理
        </div>
        <div class="store-name">
          <i class="fas fa-store"></i> 商家管理
        </div>
      </div>

      <!-- Tab 切换 -->
      <div class="tab-bar">
        <div class="tab-item" :class="{ active: activeTab === 'employees' }" @click="switchTab('employees')">
          <i class="fas fa-user-tie"></i> 员工列表
        </div>
        <div class="tab-item" :class="{ active: activeTab === 'applications' }" @click="switchTab('applications')">
          <i class="fas fa-clipboard-list"></i> 入驻审核
          <span v-if="pendingCount > 0" class="pending-badge">{{ pendingCount > 99 ? '99+' : pendingCount }}</span>
        </div>
      </div>

      <!-- ========= 员工列表 Panel ========= -->
      <div v-show="activeTab === 'employees'" class="tab-panel">
        <div class="filter-bar">
          <div class="filter-tabs" id="staffStatusFilter">
            <span class="filter-tab" :class="{ active: staffStatus === '' }" @click="staffStatus = ''; loadEmployees()">全部</span>
            <span class="filter-tab" :class="{ active: staffStatus === '1' }" @click="staffStatus = '1'; loadEmployees()">在职</span>
            <span class="filter-tab" :class="{ active: staffStatus === '0' }" @click="staffStatus = '0'; loadEmployees()">离职</span>
          </div>
          <div style="flex:1;"></div>
          <div class="search-box">
            <i class="fas fa-search" style="color:#7A9A70;"></i>
            <input v-model="searchKeyword" type="text" placeholder="姓名/工号" @keyup.enter="loadEmployees" />
            <button @click="loadEmployees">搜索</button>
          </div>
        </div>

        <div class="table-wrapper">
          <table>
            <thead>
              <tr>
                <th>工号</th>
                <th>姓名</th>
                <th>角色</th>
                <th>联系电话</th>
                <th>入职日期</th>
                <th>状态</th>
                <th>操作</th>
              </tr>
            </thead>
            <tbody>
              <tr v-if="employees.length === 0">
                <td colspan="7" class="empty-cell">暂无员工记录</td>
              </tr>
              <tr v-for="emp in employees" :key="emp.id">
                <td>{{ emp.csNumber || ('S' + String(emp.id).padStart(4, '0')) }}</td>
                <td>
                  <div class="user-cell">
                    <div class="avatar"><i class="fas fa-user"></i></div>
                    <span>{{ emp.nickname || emp.realName || emp.username }}</span>
                  </div>
                </td>
                <td>客服专员</td>
                <td>{{ emp.phone || '-' }}</td>
                <td>{{ emp.createdAt ? emp.createdAt.split('T')[0] : '-' }}</td>
                <td>
                  <span class="badge" :class="emp.status === 1 ? 'badge-active' : 'badge-inactive'">
                    {{ emp.status === 1 ? '在职' : '离职' }}
                  </span>
                </td>
                <td class="action-group">
                  <span class="btn-action btn-primary" @click="openEmployeeDetailDrawer(emp)"><i class="fas fa-eye"></i> 详情</span>
                  <span class="btn-action" @click="openEditDialog(emp)"><i class="fas fa-edit"></i> 编辑</span>
                  <span class="btn-action" :class="emp.status === 1 ? 'btn-danger' : 'btn-enable'" @click="handleToggleStatus(emp)">
                    {{ emp.status === 1 ? '禁用' : '启用' }}
                  </span>
                </td>
              </tr>
            </tbody>
          </table>
        </div>

        <div class="pagination" v-if="totalPages > 1">
          <div class="page-item" :class="{ disabled: page <= 1 }" @click="changePage(-1)">
            <i class="fas fa-chevron-left"></i>
          </div>
          <template v-for="p in totalPages" :key="p">
            <div v-if="p <= 3 || p > totalPages - 2 || Math.abs(p - page) <= 1" class="page-item" :class="{ active: page === p }" @click="goToPage(p)">{{ p }}</div>
            <span v-else-if="(p === 4 && page > 5) || (p === totalPages - 1 && page < totalPages - 4)" class="page-ellipsis">...</span>
          </template>
          <div class="page-item" :class="{ disabled: page >= totalPages }" @click="changePage(1)">
            <i class="fas fa-chevron-right"></i>
          </div>
        </div>
      </div>

      <!-- ========= 入驻审核 Panel ========= -->
      <div v-show="activeTab === 'applications'" class="tab-panel">
        <div class="filter-bar">
          <div class="filter-tabs" id="auditStatusFilter">
            <span class="filter-tab" :class="{ active: appStatus === '' }" @click="appStatus = ''; loadApplications()">全部</span>
            <span class="filter-tab" :class="{ active: appStatus === 'pending' }" @click="appStatus = 'pending'; loadApplications()">待审核</span>
            <span class="filter-tab" :class="{ active: appStatus === 'approved' }" @click="appStatus = 'approved'; loadApplications()">已通过</span>
            <span class="filter-tab" :class="{ active: appStatus === 'rejected' }" @click="appStatus = 'rejected'; loadApplications()">已拒绝</span>
          </div>
          <div style="flex:1;"></div>
          <div class="search-box">
            <i class="fas fa-search" style="color:#7A9A70;"></i>
            <input v-model="appKeyword" type="text" placeholder="申请人/工号" @keyup.enter="loadApplications" />
            <button @click="loadApplications">搜索</button>
          </div>
        </div>

        <div class="table-wrapper">
          <table>
            <thead>
              <tr>
                <th>申请ID</th>
                <th>姓名</th>
                <th>申请角色</th>
                <th>联系电话</th>
                <th>申请时间</th>
                <th>管理员审核</th>
                <th>商家审核</th>
                <th>操作</th>
              </tr>
            </thead>
            <tbody>
              <tr v-if="applications.length === 0">
                <td colspan="8" class="empty-cell">暂无申请记录</td>
              </tr>
              <tr v-for="app in applications" :key="app.id">
                <td>#{{ app.id }}</td>
                <td>
                  <div class="user-cell">
                    <div class="avatar"><i class="fas fa-user"></i></div>
                    <span>{{ app.realName || app.username }}</span>
                  </div>
                </td>
                <td>客服专员</td>
                <td>{{ app.phone || '-' }}</td>
                <td>{{ app.createdAt ? app.createdAt.split('T')[0] : '-' }}</td>
                <td>
                  <span class="badge" :class="getAdminStatusClass(app.approvalStatus)">
                    {{ getAdminStatusText(app.approvalStatus) }}
                  </span>
                </td>
                <td>
                  <span class="badge" :class="getMerchantStatusClass(app.merchantApproved)">
                    {{ getMerchantStatusText(app.merchantApproved) }}
                  </span>
                </td>
                <td class="action-group">
                  <span class="btn-action btn-primary" @click="openAuditDetail(app)"><i class="fas fa-eye"></i> 详情</span>
                  <template v-if="app.merchantApproved === 'pending'">
                    <span class="btn-action" style="color:#67c23a;" @click="approveApplication(app, 'approved')"><i class="fas fa-check"></i> 通过</span>
                    <span class="btn-action btn-danger" @click="approveApplication(app, 'rejected')"><i class="fas fa-times"></i> 拒绝</span>
                  </template>
                </td>
              </tr>
            </tbody>
          </table>
        </div>

        <div class="pagination" v-if="appTotalPages > 1">
          <div class="page-item" :class="{ disabled: appPage <= 1 }" @click="changeAppPage(-1)">
            <i class="fas fa-chevron-left"></i>
          </div>
          <template v-for="p in appTotalPages" :key="p">
            <div v-if="p <= 3 || p > appTotalPages - 2 || Math.abs(p - appPage) <= 1" class="page-item" :class="{ active: appPage === p }" @click="goToAppPage(p)">{{ p }}</div>
            <span v-else-if="(p === 4 && appPage > 5) || (p === appTotalPages - 1 && appPage < appTotalPages - 4)" class="page-ellipsis">...</span>
          </template>
          <div class="page-item" :class="{ disabled: appPage >= appTotalPages }" @click="changeAppPage(1)">
            <i class="fas fa-chevron-right"></i>
          </div>
        </div>
      </div>
    </div>

    <!-- 员工详情抽屉 -->
    <div class="drawer-overlay" v-if="employeeDetailVisible" @click.self="closeEmployeeDetail">
      <div class="drawer">
        <div class="drawer-header">
          <span class="drawer-title"><i class="fas fa-user-circle"></i> 员工详情</span>
          <span class="close-btn" @click="closeEmployeeDetail">&times;</span>
        </div>
        <div v-if="currentEmployee" class="drawer-content">
          <div class="detail-section">
            <div class="section-title"><i class="fas fa-id-card"></i> 基本信息</div>
            <div class="detail-row">
              <span class="detail-label">工号</span>
              <span class="detail-value">{{ currentEmployee.csNumber || ('S' + String(currentEmployee.id).padStart(4, '0')) }}</span>
            </div>
            <div class="detail-row">
              <span class="detail-label">用户名</span>
              <span class="detail-value">{{ currentEmployee.username || '-' }}</span>
            </div>
            <div class="detail-row">
              <span class="detail-label">昵称</span>
              <span class="detail-value">{{ currentEmployee.nickname || currentEmployee.realName || '-' }}</span>
            </div>
            <div class="detail-row">
              <span class="detail-label">工号</span>
              <span class="detail-value">{{ currentEmployee.phone || '-' }}</span>
            </div>
            <div class="detail-row">
              <span class="detail-label">邮箱</span>
              <span class="detail-value">{{ currentEmployee.email || '-' }}</span>
            </div>
            <div class="detail-row">
              <span class="detail-label">角色</span>
              <span class="detail-value">客服专员</span>
            </div>
          </div>

          <div class="detail-section">
            <div class="section-title"><i class="fas fa-toggle-on"></i> 状态信息</div>
            <div class="detail-row">
              <span class="detail-label">状态</span>
              <span class="detail-value">
                <span class="badge" :class="currentEmployee.status === 1 ? 'badge-active' : 'badge-inactive'">
                  {{ currentEmployee.status === 1 ? '在职' : '离职' }}
                </span>
              </span>
            </div>
            <div class="detail-row">
              <span class="detail-label">入职日期</span>
              <span class="detail-value">{{ currentEmployee.createdAt ? currentEmployee.createdAt.split('T')[0] : '-' }}</span>
            </div>
          </div>

          <div class="detail-section">
            <div class="section-title"><i class="fas fa-user"></i> 个人资料</div>
            <div class="detail-row">
              <span class="detail-label">简介</span>
              <span class="detail-value">{{ currentEmployee.bio || '未填写' }}</span>
            </div>
            <div class="detail-row">
              <span class="detail-label">技能标签</span>
              <span class="detail-value">
                <span v-if="currentEmployee.skills && parseSkills(currentEmployee.skills).length > 0">
                  <span class="skill-tag" v-for="skill in parseSkills(currentEmployee.skills)" :key="skill">{{ skill }}</span>
                </span>
                <span v-else>未填写</span>
              </span>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 审核详情抽屉 -->
    <div class="drawer-overlay" v-if="detailDrawerVisible" @click.self="closeDetailDrawer">
      <div class="drawer">
        <div class="drawer-header">
          <span class="drawer-title"><i class="fas fa-user-check"></i> 申请详情</span>
          <span class="close-btn" @click="closeDetailDrawer">&times;</span>
        </div>
        <div v-if="currentApp" class="drawer-content">
          <div class="detail-section">
            <div class="section-title"><i class="fas fa-id-card"></i> 基本信息</div>
            <div class="detail-row">
              <span class="detail-label">姓名</span>
              <span class="detail-value">{{ currentApp.realName || '-' }}</span>
            </div>
            <div class="detail-row">
              <span class="detail-label">用户名</span>
              <span class="detail-value">{{ currentApp.username || '-' }}</span>
            </div>
            <div class="detail-row">
              <span class="detail-label">工号</span>
              <span class="detail-value">{{ currentApp.phone || '-' }}</span>
            </div>
            <div class="detail-row">
              <span class="detail-label">邮箱</span>
              <span class="detail-value">{{ currentApp.email || '-' }}</span>
            </div>
            <div class="detail-row">
              <span class="detail-label">申请时间</span>
              <span class="detail-value">{{ currentApp.createdAt ? currentApp.createdAt.replace('T', ' ') : '-' }}</span>
            </div>
          </div>

          <div class="detail-section">
            <div class="section-title"><i class="fas fa-clipboard"></i> 审核状态</div>
            <div class="detail-row">
              <span class="detail-label">管理员审核</span>
              <span class="detail-value">
                <span class="badge" :class="getAdminStatusClass(currentApp.approvalStatus)">
                  {{ getAdminStatusText(currentApp.approvalStatus) }}
                </span>
              </span>
            </div>
            <div class="detail-row">
              <span class="detail-label">商家审核</span>
              <span class="detail-value">
                <span class="badge" :class="getMerchantStatusClass(currentApp.merchantApproved)">
                  {{ getMerchantStatusText(currentApp.merchantApproved) }}
                </span>
              </span>
            </div>
          </div>

          <div class="detail-section">
            <div class="section-title"><i class="fas fa-file-alt"></i> 补充资料</div>
            <div class="detail-row">
              <span class="detail-label">工作经验</span>
              <span class="detail-value">{{ currentApp.experience || '未填写' }}</span>
            </div>
            <div class="detail-row">
              <span class="detail-label">身份证号</span>
              <span class="detail-value">{{ currentApp.idCard || '未提供' }}</span>
            </div>
            <!-- 证件照片 -->
            <div class="detail-row" style="flex-direction: column; align-items: flex-start; gap: 8px;">
              <span class="detail-label">证件照片</span>
              <div class="photo-gallery" v-if="currentApp.photo">
                <img :src="currentApp.photo" alt="证件照" class="photo-thumb" @click="previewImage(currentApp.photo)" />
              </div>
              <span v-else class="detail-value" style="color: #888;">未上传</span>
            </div>
          </div>

          <!-- 个人简介与技能标签 -->
          <div class="detail-section" v-if="currentApp.bio || currentApp.skills">
            <div class="section-title"><i class="fas fa-user"></i> 个人资料</div>
            <div class="detail-row" v-if="currentApp.bio">
              <span class="detail-label">简介</span>
              <span class="detail-value">{{ currentApp.bio || '未填写' }}</span>
            </div>
            <div class="detail-row" v-if="currentApp.skills">
              <span class="detail-label">技能标签</span>
              <span class="detail-value">
                <span class="skill-tag" v-for="skill in parseSkills(currentApp.skills)" :key="skill">{{ skill }}</span>
              </span>
            </div>
          </div>

          <!-- 工号分配（仅对已通过审核的客服显示） -->
          <div class="detail-section" v-if="currentApp.merchantApproved === 'approved'">
            <div class="section-title"><i class="fas fa-id-badge"></i> 工号分配</div>
            <div class="detail-row">
              <span class="detail-label">当前工号</span>
              <span class="detail-value">
                <span v-if="currentApp.csNumber" class="cs-number-display">{{ currentApp.csNumber }}</span>
                <span v-else style="color: #888;">未分配</span>
              </span>
            </div>
            <div class="detail-row" style="flex-direction: column; align-items: flex-start; gap: 8px;">
              <span class="detail-label">分配工号</span>
              <div class="cs-number-input">
                <input v-model="newCsNumber" type="text" placeholder="请输入工号，如 CS001" />
                <button class="btn-assign" @click="assignCsNumber" :disabled="assigning">
                  <i class="fas fa-check"></i> 确定
                </button>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 添加/编辑对话框 -->
    <div class="modal-overlay" v-if="dialogVisible" @click.self="dialogVisible = false">
      <div class="modal">
        <div class="modal-title">{{ isEditing ? '编辑员工' : '添加员工' }}</div>
        <div class="form-group">
          <label>用户名</label>
          <input v-model="form.username" type="text" placeholder="请输入用户名" :disabled="isEditing" />
        </div>
        <div class="form-group" v-if="!isEditing">
          <label>密码</label>
          <input v-model="form.password" type="password" placeholder="请输入密码" />
        </div>
        <div class="form-group">
          <label>昵称</label>
          <input v-model="form.nickname" type="text" placeholder="请输入昵称" />
        </div>
        <div class="form-group">
          <label>工号</label>
          <input v-model="form.csNumber" type="text" placeholder="请输入工号" />
        </div>
        <div class="modal-actions">
          <button class="btn-modal secondary" @click="dialogVisible = false">取消</button>
          <button class="btn-modal" @click="handleSubmit" :disabled="submitting">
            {{ isEditing ? '保存' : '添加' }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'

const emit = defineEmits(['badge-cleared'])

const activeTab = ref('employees')
const loading = ref(false)
const employees = ref([])
const applications = ref([])
const searchKeyword = ref('')
const appKeyword = ref('')
const dialogVisible = ref(false)
const isEditing = ref(false)
const submitting = ref(false)
const editingId = ref(null)
const pendingCount = ref(0)
const appStatus = ref('')
const staffStatus = ref('')
const detailDrawerVisible = ref(false)
const currentApp = ref(null)
const newCsNumber = ref('')
const assigning = ref(false)
const employeeDetailVisible = ref(false)
const currentEmployee = ref(null)

const page = ref(1)
const pageSize = ref(10)
const total = ref(0)

const appPage = ref(1)
const appPageSize = ref(10)
const appTotal = ref(0)

const totalPages = computed(() => Math.ceil(total.value / pageSize.value) || 1)
const appTotalPages = computed(() => Math.ceil(appTotal.value / appPageSize.value) || 1)

const form = reactive({
  username: '',
  password: '',
  nickname: '',
  csNumber: '',
  email: '',
  status: 1
})

const switchTab = (tab) => {
  activeTab.value = tab
  if (tab === 'employees') {
    loadEmployees()
  } else {
    // 点击入驻审核标签，清除待审核徽章
    emit('badge-cleared')
    localStorage.setItem('merchant_cs_viewed', 'true')
    loadApplications()
    loadPendingCount()
  }
}

const loadEmployees = async () => {
  loading.value = true
  try {
    const params = {
      page: page.value,
      pageSize: pageSize.value
    }
    if (searchKeyword.value) params.keyword = searchKeyword.value
    if (staffStatus.value) params.status = staffStatus.value
    const res = await request.get('/merchant/employees', { params })
    employees.value = res.data?.records || []
    total.value = res.data?.total || 0
  } catch (e) {
    console.error('加载员工列表失败', e)
  } finally {
    loading.value = false
  }
}

const loadApplications = async () => {
  loading.value = true
  try {
    const params = {
      page: appPage.value,
      pageSize: appPageSize.value
    }
    if (appStatus.value) params.status = appStatus.value
    if (appKeyword.value) params.keyword = appKeyword.value
    const res = await request.get('/merchant/cs-applications', { params })
    applications.value = res.data?.records || []
    appTotal.value = res.data?.total || 0
  } catch (e) {
    console.error('加载申请列表失败', e)
  } finally {
    loading.value = false
  }
}

const loadPendingCount = async () => {
  try {
    const res = await request.get('/merchant/cs-applications', {
      params: { page: 1, pageSize: 1, status: 'pending' }
    })
    pendingCount.value = res.data?.total || 0
  } catch (e) {
    // ignore
  }
}

const changePage = (delta) => {
  const newPage = page.value + delta
  if (newPage >= 1 && newPage <= totalPages.value) {
    page.value = newPage
    loadEmployees()
  }
}

const goToPage = (p) => {
  if (p !== page.value) {
    page.value = p
    loadEmployees()
  }
}

const changeAppPage = (delta) => {
  const newPage = appPage.value + delta
  if (newPage >= 1 && newPage <= appTotalPages.value) {
    appPage.value = newPage
    loadApplications()
  }
}

const goToAppPage = (p) => {
  if (p !== appPage.value) {
    appPage.value = p
    loadApplications()
  }
}

const openEditDialog = (row) => {
  isEditing.value = true
  editingId.value = row.id
  form.username = row.username || ''
  form.password = ''
  form.nickname = row.nickname || row.realName || ''
  form.csNumber = row.csNumber || row.phone || ''
  form.email = row.email || ''
  form.status = row.status
  dialogVisible.value = true
}

const handleSubmit = async () => {
  if (!form.username && !isEditing.value) {
    ElMessage.error('请输入用户名')
    return
  }
  if (!isEditing.value && !form.password) {
    ElMessage.error('请输入密码')
    return
  }

  submitting.value = true
  try {
    if (isEditing.value) {
      const params = {
        nickname: form.nickname,
        csNumber: form.csNumber,
        status: form.status
      }
      if (form.password) {
        params.password = form.password
      }
      await request.put(`/merchant/employees/${editingId.value}`, params)
      ElMessage.success('更新成功')
    } else {
      await request.post('/merchant/employees', {
        username: form.username,
        password: form.password,
        nickname: form.nickname,
        csNumber: form.csNumber,
        email: form.email
      })
      ElMessage.success('添加成功')
    }
    dialogVisible.value = false
    loadEmployees()
  } catch (e) {
    ElMessage.error('操作失败')
  } finally {
    submitting.value = false
  }
}

const handleToggleStatus = async (emp) => {
  const action = emp.status === 1 ? '禁用' : '启用'
  const newStatus = emp.status === 1 ? 0 : 1
  try {
    await ElMessageBox.confirm(`确定要${action}该员工吗？`, '操作确认', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: action === '禁用' ? 'warning' : 'success'
    })
    await request.put(`/merchant/employees/${emp.id}/status`, { status: newStatus })
    ElMessage.success(`已${action}`)
    loadEmployees()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error('操作失败')
  }
}

const openAuditDetail = (app) => {
  currentApp.value = app
  newCsNumber.value = app.csNumber || ''
  detailDrawerVisible.value = true
}

const closeDetailDrawer = () => {
  detailDrawerVisible.value = false
  currentApp.value = null
  newCsNumber.value = ''
}

const openEmployeeDetailDrawer = (emp) => {
  currentEmployee.value = emp
  employeeDetailVisible.value = true
}

const closeEmployeeDetail = () => {
  employeeDetailVisible.value = false
  currentEmployee.value = null
}

const assignCsNumber = async () => {
  if (!currentApp.value || !newCsNumber.value.trim()) {
    ElMessage.error('请输入工号')
    return
  }
  assigning.value = true
  try {
    await request.put(`/merchant/cs/${currentApp.value.userId}/cs-number`, {
      csNumber: newCsNumber.value.trim()
    })
    ElMessage.success('工号分配成功')
    currentApp.value.csNumber = newCsNumber.value.trim()
    loadApplications()
  } catch (e) {
    ElMessage.error('分配失败')
  } finally {
    assigning.value = false
  }
}

const previewImage = (url) => {
  window.open(url, '_blank')
}

const approveApplication = async (app, approved) => {
  const action = approved === 'approved' ? '通过' : '拒绝'
  try {
    await ElMessageBox.confirm(`确定要${action}客服 "${app.realName}" 的入驻申请吗？`, '审核确认', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: approved === 'approved' ? 'success' : 'warning'
    })
    await request.put(`/merchant/cs-applications/${app.id}/approve`, { approved })
    ElMessage.success(`已${action}`)
    loadApplications()
    loadPendingCount()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error('审核失败')
  }
}

const getAdminStatusClass = (status) => {
  if (status === 'approved') return 'badge-approved'
  if (status === 'rejected') return 'badge-rejected'
  return 'badge-pending'
}

const getAdminStatusText = (status) => {
  if (status === 'approved') return '已通过'
  if (status === 'rejected') return '已拒绝'
  return '待审核'
}

const getMerchantStatusClass = (status) => {
  if (status === 'approved') return 'badge-approved'
  if (status === 'rejected') return 'badge-rejected'
  return 'badge-pending'
}

const getMerchantStatusText = (status) => {
  if (status === 'approved') return '已通过'
  if (status === 'rejected') return '已拒绝'
  return '待审核'
}

const parseSkills = (skills) => {
  if (!skills) return []
  try {
    return JSON.parse(skills)
  } catch {
    return []
  }
}

onMounted(() => {
  loadEmployees()
  loadPendingCount()
})
</script>

<style scoped>
.employees-page {
  position: relative;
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
  max-width: 1400px;
  margin: 0 auto;
  max-height: calc(100vh - 32px);
  overflow-y: auto;
}

.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 24px;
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

.store-name {
  color: #4F7350;
  font-weight: 500;
}

/* Tab 栏 */
.tab-bar {
  display: flex;
  gap: 8px;
  margin-bottom: 24px;
  background: rgba(255,255,245,0.5);
  backdrop-filter: blur(8px);
  padding: 6px 8px;
  border-radius: 48px;
  border: 1px solid #cdddc0;
  width: fit-content;
}

.tab-item {
  padding: 10px 28px;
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
  font-size: 1rem;
}

.tab-item.active {
  background: #D9B382;
  border-color: #b3894b;
  color: #1F2F1A;
  box-shadow: 0 4px 10px rgba(170,130,70,0.15);
}

.pending-badge {
  background: #D97A3E;
  color: white;
  padding: 2px 10px;
  border-radius: 30px;
  font-size: 0.75rem;
  margin-left: 6px;
}

/* 通用面板 */
.tab-panel {
  background: rgba(255, 255, 255, 0.45);
  backdrop-filter: blur(8px);
  border-radius: 32px;
  padding: 24px;
  border: 1px solid rgba(160, 180, 130, 0.3);
  box-shadow: 0 10px 20px -8px rgba(50, 70, 20, 0.08);
}

/* 筛选栏 */
.filter-bar {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 12px 16px;
  margin-bottom: 20px;
}

.filter-tabs {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}

.filter-tab {
  padding: 8px 18px;
  border-radius: 40px;
  font-weight: 550;
  color: #2C5438;
  cursor: pointer;
  border: 1px solid transparent;
  background: rgba(255,255,250,0.4);
  font-size: 0.9rem;
  white-space: nowrap;
  transition: 0.2s;
}

.filter-tab.active {
  background: #D9B382;
  border-color: #b3894b;
  color: #1F2F1A;
}

.search-box {
  display: flex;
  align-items: center;
  background: rgba(255,255,255,0.7);
  border-radius: 40px;
  padding: 2px 2px 2px 16px;
  border: 1px solid #cbd6bc;
}

.search-box input {
  border: none;
  background: transparent;
  padding: 8px 4px;
  outline: none;
  width: 180px;
  min-width: 120px;
}

.search-box button {
  background: #D9B382;
  border: none;
  padding: 6px 18px;
  border-radius: 40px;
  font-weight: 600;
  color: #1F3A1F;
  cursor: pointer;
  white-space: nowrap;
}

/* 表格 */
.table-wrapper {
  width: 100%;
  overflow-x: auto;
  -webkit-overflow-scrolling: touch;
  border-radius: 20px;
  margin-top: 8px;
}

.table-wrapper::-webkit-scrollbar {
  height: 6px;
}

.table-wrapper::-webkit-scrollbar-track {
  background: #e2e9da;
  border-radius: 10px;
}

.table-wrapper::-webkit-scrollbar-thumb {
  background: #bbad8c;
  border-radius: 10px;
}

table {
  width: 100%;
  border-collapse: collapse;
  min-width: 900px;
}

th {
  text-align: left;
  padding: 16px 12px;
  color: #2F5835;
  border-bottom: 2px solid #bed0ae;
  font-weight: 600;
  font-size: 0.9rem;
  white-space: nowrap;
}

td {
  padding: 16px 12px;
  color: #1F3C20;
  vertical-align: middle;
  line-height: 1.4;
  border-bottom: none;
}

tbody tr {
  position: relative;
}

tbody tr::after {
  content: '';
  position: absolute;
  left: 0;
  bottom: 0;
  width: 100%;
  height: 1px;
  background: #d8e4cc;
}

.empty-cell {
  text-align: center;
  padding: 40px;
  color: #7a9a6a;
}

.user-cell {
  display: flex;
  align-items: center;
  gap: 12px;
}

.avatar {
  width: 40px;
  height: 40px;
  background: #b6cfaa;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #1F4727;
}

/* 徽章 */
.badge {
  display: inline-block;
  padding: 4px 12px;
  border-radius: 30px;
  font-size: 0.75rem;
  font-weight: 500;
  vertical-align: middle;
  line-height: 1.4;
  white-space: nowrap;
}

.badge-active { background: #d9e3cf; color: #3A6B3A; }
.badge-inactive { background: #f0d8d4; color: #a05040; }
.badge-pending { background: #f3e1c2; color: #8a5e2e; }
.badge-approved { background: #d9e3cf; color: #3A6B3A; }
.badge-rejected { background: #f0d8d4; color: #a05040; }

/* 技能标签 */
.skill-tag {
  display: inline-block;
  background: #e0dcc8;
  color: #1F3A1F;
  padding: 4px 12px;
  border-radius: 30px;
  font-size: 0.75rem;
  margin-right: 6px;
  margin-bottom: 4px;
}

/* 员工头像 */
.emp-avatar {
  width: 50px;
  height: 50px;
  border-radius: 50%;
  object-fit: cover;
  border: 1px solid #d8e4cc;
}

/* 操作按钮 */
.action-group {
  display: flex;
  align-items: center;
  gap: 6px;
  flex-wrap: wrap;
}

.btn-action {
  background: rgba(250,245,230,0.7);
  border: 1px solid #bccdae;
  border-radius: 30px;
  padding: 6px 14px;
  font-size: 0.8rem;
  color: #2A4E2A;
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  gap: 4px;
  white-space: nowrap;
  transition: 0.15s;
}

.btn-action:hover {
  background: #e4d6bd;
}

.btn-action.btn-primary {
  background: #D9B382;
  border-color: #b3894b;
  color: #1F3A1F;
}

.btn-action.btn-primary:hover {
  background: #c9a06e;
}

.btn-action.btn-danger {
  color: #c05040;
  border-color: #d8b8b0;
}

.btn-action.btn-danger:hover {
  background: rgba(200, 100, 80, 0.1);
}

.btn-action.btn-enable {
  color: #67c23a;
  border-color: #c8deb5;
}

.btn-action.btn-enable:hover {
  background: rgba(100, 180, 80, 0.1);
}

/* 分页 */
.pagination {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  margin-top: 24px;
  flex-wrap: wrap;
}

.page-item {
  width: 36px;
  height: 36px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 18px;
  background: rgba(255,255,240,0.6);
  border: 1px solid #b7c6a4;
  cursor: pointer;
  color: #2F5835;
  transition: 0.2s;
}

.page-item:hover:not(.disabled) {
  background: rgba(220, 200, 160, 0.4);
}

.page-item.active {
  background: #D9B382;
  border-color: #b3894b;
}

.page-item.disabled {
  opacity: 0.4;
  cursor: not-allowed;
}

.page-ellipsis {
  color: #6F8E6A;
  padding: 0 4px;
}

/* 抽屉 */
.drawer-overlay {
  position: fixed;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background: rgba(0,0,0,0.1);
  backdrop-filter: blur(3px);
  z-index: 100;
  display: flex;
  align-items: center;
  justify-content: flex-end;
}

.drawer {
  width: 480px;
  max-width: 90%;
  height: 100vh;
  background: rgba(255,255,250,0.95);
  backdrop-filter: blur(20px);
  box-shadow: -10px 0 30px rgba(30,50,10,0.1);
  border-left: 1px solid #d4dec4;
  padding: 24px 20px;
  overflow-y: auto;
}

.drawer-header {
  display: flex;
  justify-content: space-between;
  margin-bottom: 20px;
}

.drawer-title {
  font-size: 1.4rem;
  font-weight: 650;
  color: #1B4721;
  display: flex;
  align-items: center;
  gap: 8px;
}

.close-btn {
  font-size: 1.8rem;
  cursor: pointer;
  color: #5F7E55;
  line-height: 1;
}

.drawer-content {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.detail-section {
  background: rgba(255,255,250,0.5);
  border-radius: 24px;
  padding: 18px;
}

.section-title {
  font-weight: 600;
  color: #3A5A30;
  margin-bottom: 16px;
  font-size: 1rem;
  display: flex;
  align-items: center;
  gap: 8px;
}

.detail-row {
  display: flex;
  margin-bottom: 10px;
}

.detail-row:last-child {
  margin-bottom: 0;
}

.detail-label {
  width: 90px;
  color: #476A47;
  font-weight: 500;
  font-size: 0.9rem;
}

.detail-value {
  flex: 1;
  color: #1D3822;
  font-size: 0.9rem;
}

/* 照片展示 */
.photo-gallery {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
}

.photo-thumb {
  width: 80px;
  height: 80px;
  object-fit: cover;
  border-radius: 12px;
  cursor: pointer;
  border: 1px solid #d8e4cc;
  transition: transform 0.2s;
}

.photo-thumb:hover {
  transform: scale(1.05);
}

/* 工号显示 */
.cs-number-display {
  background: #d9e3cf;
  color: #3A6B3A;
  padding: 4px 14px;
  border-radius: 30px;
  font-weight: 600;
  font-size: 0.95rem;
}

/* 工号输入 */
.cs-number-input {
  display: flex;
  gap: 8px;
  width: 100%;
}

.cs-number-input input {
  flex: 1;
  padding: 10px 14px;
  border-radius: 24px;
  border: 1.5px solid #b6caa8;
  background: rgba(255,255,250,0.8);
  outline: none;
  font-size: 0.9rem;
  color: #1F3C20;
}

.cs-number-input input:focus {
  border-color: #9ab88a;
}

.btn-assign {
  padding: 10px 18px;
  border-radius: 24px;
  background: #5F8B4C;
  border: none;
  color: white;
  font-weight: 600;
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 4px;
  transition: 0.2s;
}

.btn-assign:hover:not(:disabled) {
  background: #4a7a3c;
}

.btn-assign:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

/* 模态框 */
.modal-overlay {
  position: fixed;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background: rgba(0,0,0,0.1);
  backdrop-filter: blur(3px);
  z-index: 100;
  display: flex;
  align-items: center;
  justify-content: center;
}

.modal {
  width: 480px;
  max-width: 90%;
  background: rgba(255,255,250,0.95);
  backdrop-filter: blur(20px);
  border-radius: 32px;
  padding: 28px 24px;
  border: 1px solid #d4dec4;
}

.modal-title {
  font-size: 1.4rem;
  font-weight: 650;
  color: #1B4721;
  margin-bottom: 20px;
}

.form-group {
  margin-bottom: 16px;
}

.form-group label {
  display: block;
  margin-bottom: 6px;
  color: #2F5835;
  font-weight: 500;
  font-size: 0.9rem;
}

.form-group input {
  width: 100%;
  padding: 12px 16px;
  border-radius: 24px;
  border: 1.5px solid #b6caa8;
  background: rgba(255,255,250,0.8);
  outline: none;
  font-size: 0.95rem;
  color: #1F3C20;
}

.form-group input:focus {
  border-color: #9ab88a;
}

.form-group input:disabled {
  background: rgba(230,230,220,0.5);
  color: #888;
}

.modal-actions {
  display: flex;
  gap: 12px;
  margin-top: 20px;
}

.btn-modal {
  flex: 1;
  padding: 14px;
  border-radius: 48px;
  background: #D9B382;
  border: none;
  color: #1F3A1F;
  font-weight: 600;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  transition: 0.2s;
}

.btn-modal:hover:not(:disabled) {
  background: #c9a06e;
}

.btn-modal:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.btn-modal.secondary {
  background: transparent;
  border: 1.5px solid #b1c2a3;
  color: #3d6239;
}

.btn-modal.secondary:hover {
  background: rgba(200,210,170,0.2);
}
</style>
