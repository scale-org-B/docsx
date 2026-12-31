// 比对相关路由配置
export default [
  {
    path: '/compare',
    name: 'Compare',
    redirect: '/compare/menu'
  },
  {
    path: '/compare/menu',
    name: 'CompareMenu',
    component: () => import('@/views/compare/CompareMenu.vue'),
    meta: {
      title: '文档比对',
      icon: 'document',
      requiresAuth: true
    }
  },
  {
    path: '/compare/:type',
    name: 'CompareDetail',
    component: () => import('@/views/compare/CompareDetail.vue'),
    meta: {
      title: '比对详情',
      requiresAuth: true
    }
  },
  {
    path: '/compare/tasks',
    name: 'TaskList',
    component: () => import('@/views/compare/TaskList.vue'),
    meta: {
      title: '比对任务',
      icon: 'list',
      requiresAuth: true
    }
  }
]
