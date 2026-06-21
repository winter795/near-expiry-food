import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const routes = [
  {
    path: '/',
    name: 'Login',
    component: () => import('../views/Login.vue')
  },
  {
    path: '/register-merchant',
    name: 'RegisterMerchant',
    component: () => import('../views/RegisterMerchant.vue')
  },
  {
    path: '/register-cs',
    name: 'RegisterCS',
    component: () => import('../views/RegisterCS.vue')
  },
  // 商家端
  {
    path: '/merchant',
    component: () => import('../views/merchant/MerchantLayout.vue'),
    meta: { requiresAuth: true, role: 'merchant' },
    children: [
      { path: '', redirect: '/merchant/dashboard' },
      { path: 'dashboard', name: 'MerchantDashboard', component: () => import('../views/merchant/Dashboard.vue') },
      { path: 'products', name: 'MerchantProducts', component: () => import('../views/merchant/Products.vue') },
      { path: 'orders', name: 'MerchantOrders', component: () => import('../views/merchant/Orders.vue') },
      { path: 'returns', name: 'MerchantReturns', component: () => import('../views/merchant/Returns.vue') },

      { path: 'messages', name: 'MerchantMessages', component: () => import('../views/merchant/Messages.vue') },
      { path: 'settings', name: 'MerchantSettings', component: () => import('../views/merchant/Settings.vue') },
      { path: 'employees', name: 'MerchantEmployees', component: () => import('../views/merchant/Employees.vue') },
      { path: 'inventory', name: 'MerchantInventory', component: () => import('../views/merchant/Inventory.vue') }
    ]
  },
  // 管理员端
  {
    path: '/admin',
    component: () => import('../views/admin/AdminLayout.vue'),
    meta: { requiresAuth: true, role: 'admin' },
    children: [
      { path: '', redirect: '/admin/dashboard' },
      { path: 'dashboard', name: 'AdminDashboard', component: () => import('../views/admin/Dashboard.vue') },
      { path: 'users', name: 'AdminUsers', component: () => import('../views/admin/Users.vue') },
      { path: 'merchants', name: 'AdminMerchants', component: () => import('../views/admin/Merchants.vue') },
      { path: 'register-applications', name: 'AdminRegisterApplications', component: () => import('../views/admin/RegisterApplications.vue') },
      { path: 'products', name: 'AdminProducts', component: () => import('../views/admin/Products.vue') },
      { path: 'orders', name: 'AdminOrders', component: () => import('../views/admin/Orders.vue') },
      { path: 'announcements', name: 'AdminAnnouncements', component: () => import('../views/admin/Announcements.vue') },
      { path: 'logs', name: 'AdminLogs', component: () => import('../views/admin/Logs.vue') },
      { path: 'customer-services', name: 'AdminCustomerServices', component: () => import('../views/admin/CustomerServices.vue') }
    ]
  },
  // 客服端
  {
    path: '/cs',
    component: () => import('../views/cs/CsLayout.vue'),
    meta: { requiresAuth: true, role: 'cs' },
    children: [
      { path: '', redirect: '/cs/workbench' },
      { path: 'workbench', name: 'CsWorkbench', component: () => import('../views/cs/Workbench.vue') },
      { path: 'chats', name: 'CsChats', component: () => import('../views/cs/Chats.vue') },
      { path: 'products', name: 'CsProducts', component: () => import('../views/cs/ProductBrowse.vue') },
      { path: 'messages', name: 'CsMessages', component: () => import('../views/cs/Messages.vue') },
      { path: 'profile', name: 'CsProfile', component: () => import('../views/cs/Profile.vue') },
      { path: 'order-detail', name: 'CsOrderDetail', component: () => import('../views/cs/OrderDetail.vue') }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to, from, next) => {
  const authStore = useAuthStore()

  if (to.meta.requiresAuth && !authStore.token) {
    next('/')
  } else if (to.meta.role && authStore.role !== to.meta.role) {
    // 根据角色跳转到对应首页
    if (authStore.role === 'customer') next('/home')
    else if (authStore.role === 'merchant') next('/merchant/dashboard')
    else if (authStore.role === 'admin') next('/admin/dashboard')
    else if (authStore.role === 'cs') next('/cs/workbench')
    else next('/')
  } else {
    next()
  }
})

export default router
