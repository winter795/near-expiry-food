<template>
  <div class="cs-applications-page">
    <el-card>
      <template #header>
        <span>客服申请</span>
      </template>

      <div class="toolbar">
        <el-select v-model="status" placeholder="审核状态" style="width: 150px" @change="loadApplications">
          <el-option label="全部" value="" />
          <el-option label="待审核" value="pending" />
          <el-option label="已通过" value="approved" />
          <el-option label="已拒绝" value="rejected" />
        </el-select>
      </div>

      <el-table :data="applications" v-loading="loading" style="width: 100%">
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="realName" label="姓名" width="120" />
        <el-table-column prop="idCard" label="身份证号" width="180" />
        <el-table-column prop="phone" label="手机号" width="120" />
        <el-table-column prop="email" label="邮箱" width="180" />
        <el-table-column prop="experience" label="工作经历" min-width="150" show-overflow-tooltip />
        <el-table-column prop="approvalStatus" label="状态" width="100">
          <template #default="{ row }">
            <el-tag v-if="row.approvalStatus === 'approved'" type="success" size="small">已通过</el-tag>
            <el-tag v-else-if="row.approvalStatus === 'pending'" type="warning" size="small">待审核</el-tag>
            <el-tag v-else type="danger" size="small">已拒绝</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="申请时间" width="160" />
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <template v-if="row.approvalStatus === 'pending'">
              <el-button size="small" type="success" @click="handleApprove(row)">通过</el-button>
              <el-button size="small" type="danger" @click="handleReject(row)">拒绝</el-button>
            </template>
            <span v-else>-</span>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        v-model:current-page="page"
        v-model:page-size="pageSize"
        :total="total"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next"
        @size-change="loadApplications"
        @current-change="loadApplications"
        style="margin-top: 20px"
      />
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'

const loading = ref(false)
const applications = ref([])
const page = ref(1)
const pageSize = ref(10)
const total = ref(0)
const status = ref('')

const loadApplications = async () => {
  loading.value = true
  try {
    const res = await request.get('/admin/cs-applications', { page: page.value, pageSize: pageSize.value, status: status.value })
    applications.value = res.data?.records || []
    total.value = res.data?.total || 0
  } finally {
    loading.value = false
  }
}

const handleApprove = async (row) => {
  await request.put(`/admin/cs-applications/${row.id}/approve`, { status: 'approved' })
  ElMessage.success('已通过')
  loadApplications()
}

const handleReject = async (row) => {
  await request.put(`/admin/cs-applications/${row.id}/approve`, { status: 'rejected' })
  ElMessage.success('已拒绝')
  loadApplications()
}

onMounted(() => {
  loadApplications()
})
</script>

<style scoped>
.cs-applications-page {
  padding: 20px;
}

.toolbar {
  margin-bottom: 20px;
  display: flex;
  gap: 10px;
}
</style>
