<template>
  <div class="workbench">
    <!-- 统计卡片 -->
    <div class="stats-grid">
      <div class="stat-card">
        <div class="stat-icon">
          <i class="fas fa-comments"></i>
        </div>
        <div class="stat-info">
          <h3>总会话数</h3>
          <div class="stat-number">{{ stats.totalSessions.toLocaleString() }}</div>
          <div style="color:#6F8E6A; font-size:0.8rem;">较昨日 +{{ stats.sessionGrowth }}%</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon">
          <i class="fas fa-calendar-day"></i>
        </div>
        <div class="stat-info">
          <h3>今日会话</h3>
          <div class="stat-number">{{ stats.todaySessions }}</div>
          <div style="color:#6F8E6A;">进行中 {{ stats.activeSessions }} 个</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon">
          <i class="fas fa-clock"></i>
        </div>
        <div class="stat-info">
          <h3>待处理</h3>
          <div class="stat-number">{{ stats.pendingSessions }}</div>
          <div style="color:#D97A3E;">需回复 {{ stats.awaitingReplies }} 条</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon">
          <i class="fas fa-smile"></i>
        </div>
        <div class="stat-info">
          <h3>满意度</h3>
          <div class="stat-number">{{ stats.satisfaction }}%</div>
          <div style="color:#6F8E6A;">好评率</div>
        </div>
      </div>
    </div>

    <!-- 近期会话列表 -->
    <div class="recent-sessions">
      <div class="card-header" style="margin-bottom: 0.8rem;">
        <span><i class="fas fa-list-ul"></i> 近期待处理会话</span>
        <router-link to="/cs/chats" class="view-all">
          查看全部 <i class="fas fa-arrow-right"></i>
        </router-link>
      </div>
      <table class="sessions-table" v-if="recentSessions.length > 0">
        <thead>
          <tr>
            <th>用户</th>
            <th>订单/问题</th>
            <th>状态</th>
            <th>等待时长</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="session in recentSessions" :key="session.id">
            <td>
              <i class="fas fa-user-circle"></i> {{ session.customerName }}
            </td>
            <td>{{ session.orderNo ? '订单 ' + session.orderNo : session.lastMessage }}</td>
            <td>
              <span v-if="session.status === 'waiting'" class="badge-waiting">待回复</span>
              <span v-else-if="session.status === 'active'" class="badge-active">进行中</span>
              <span v-else-if="session.status === 'urgent'" class="badge-urgent">紧急</span>
              <span v-else>{{ session.status }}</span>
            </td>
            <td>{{ session.waitTime || '—' }}</td>
            <td>
              <router-link v-if="session.status === 'waiting'" :to="'/cs/chats?session=' + session.id" class="action-reply">
                <i class="fas fa-reply"></i> 回复
              </router-link>
              <router-link v-else-if="session.status === 'active'" :to="'/cs/chats?session=' + session.id" class="action-continue">
                继续
              </router-link>
              <router-link v-else-if="session.status === 'urgent'" :to="'/cs/chats?session=' + session.id" class="action-urgent">
                <i class="fas fa-exclamation-circle"></i> 处理
              </router-link>
            </td>
          </tr>
        </tbody>
      </table>
      <div v-else class="empty-state">
        <i class="fas fa-check-circle"></i>
        <p>暂无待处理会话</p>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import request from '@/utils/request'

const router = useRouter()

const stats = reactive({
  totalSessions: 0,
  todaySessions: 0,
  activeSessions: 0,
  pendingSessions: 0,
  awaitingReplies: 0,
  satisfaction: 0,
  sessionGrowth: 0
})

const recentSessions = ref([])

const loadStats = async () => {
  try {
    const res = await request.get('/chat/stats')
    const data = res.data || {}

    stats.totalSessions = data.totalSessions || 0
    stats.todaySessions = data.todaySessions || 0
    stats.activeSessions = data.activeSessions || 0
    stats.pendingSessions = data.pendingSessions || 0
    stats.awaitingReplies = data.awaitingReplies || 0
    stats.satisfaction = data.satisfaction || 0
    stats.sessionGrowth = data.sessionGrowth || 0

    // 近期待处理会话
    if (data.recentSessions) {
      recentSessions.value = data.recentSessions.slice(0, 5)
    }
  } catch (e) {
    console.error('加载统计数据失败', e)
  }
}

onMounted(() => {
  loadStats()
})
</script>

<style scoped>
.workbench {
  padding: 16px 20px;
  flex: 1;
  min-height: 0;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

/* 统计卡片 */
.stats-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
  margin-bottom: 16px;
  flex-shrink: 0;
}

.stat-card {
  background: rgba(255, 255, 255, 0.55);
  backdrop-filter: blur(8px);
  border-radius: 28px;
  padding: 1rem;
  border: 1px solid rgba(160, 180, 130, 0.3);
  box-shadow: 0 10px 20px -8px rgba(50, 70, 20, 0.08);
  transition: all 0.2s;
  display: flex;
  align-items: center;
  gap: 12px;
  min-width: 0;
}

.stat-card:hover {
  background: rgba(255, 255, 250, 0.7);
}

.stat-icon {
  width: 48px;
  height: 48px;
  background: rgba(235, 220, 180, 0.4);
  border-radius: 20px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 1.5rem;
  color: #7F9A70;
  flex-shrink: 0;
}

.stat-info h3 {
  font-size: 0.9rem;
  font-weight: 500;
  color: #4A6F4A;
  margin-bottom: 4px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.stat-number {
  font-size: 1.5rem;
  font-weight: 700;
  color: #1F4A2A;
}

.stat-info div:last-child {
  white-space: nowrap;
}

/* 近期会话 */
.recent-sessions {
  background: rgba(255, 255, 255, 0.4);
  backdrop-filter: blur(8px);
  border-radius: 28px;
  padding: 1.4rem;
  border: 1px solid rgba(170, 190, 140, 0.2);
  flex: 1;
  min-height: 0;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

.sessions-table tbody {
  display: block;
  max-height: 200px;
  overflow-y: auto;
}

.sessions-table thead,
.sessions-table tbody tr {
  display: table;
  width: 100%;
  table-layout: fixed;
}

.view-all {
  color: #A67B44;
  cursor: pointer;
  font-weight: 500;
  text-decoration: none;
  white-space: nowrap;
}

.view-all:hover {
  color: #8B6234;
}

.sessions-table {
  width: 100%;
  border-collapse: collapse;
  table-layout: fixed;
  overflow: hidden;
}

.sessions-table th {
  text-align: left;
  padding: 12px 8px;
  color: #476A47;
  border-bottom: 1px solid #cbd6bc;
  font-weight: 600;
  white-space: nowrap;
}

.sessions-table td {
  padding: 12px 8px;
  border-bottom: 1px solid #dfe8d4;
  color: #1C3B1E;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  max-width: 200px;
}

.badge-waiting, .badge-active, .badge-urgent {
  padding: 2px 10px;
  border-radius: 30px;
  font-size: 0.8rem;
  white-space: nowrap;
}

.badge-waiting {
  background: #f3e1c2;
  color: #8a5e2e;
}

.badge-active {
  background: #e2f0e2;
  color: #4a7a4a;
}

.badge-urgent {
  background: #f0d8d4;
  color: #a05040;
}

.action-reply, .action-continue, .action-urgent {
  color: #5F8B4C;
  cursor: pointer;
  text-decoration: none;
  font-weight: 500;
}

.action-urgent {
  color: #A05040;
}

.empty-state {
  text-align: center;
  padding: 40px;
  color: #6F8F6A;
}

.empty-state i {
  font-size: 3rem;
  margin-bottom: 12px;
}

/* 响应式 */
@media (max-width: 1200px) {
  .stats-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}
</style>
