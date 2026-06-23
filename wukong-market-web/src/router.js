import { createRouter, createWebHistory } from 'vue-router'

const routes = [
  // Consumer storefront
  { path: '/', component: () => import('./views/consumer/MarketplaceHome.vue') },
  { path: '/category', component: () => import('./views/consumer/CategorySearch.vue') },
  { path: '/plugins/:id', component: () => import('./views/consumer/PluginDetail.vue'), props: true },
  { path: '/install/:id', component: () => import('./views/consumer/InstallFlow.vue'), props: true },

  // Developer portal
  { path: '/dev', component: () => import('./views/developer/DevPortal.vue'),
    children: [
      { path: '', component: () => import('./views/developer/DevOverview.vue') },
      { path: 'publish', component: () => import('./views/developer/PublishWizard.vue') },
      { path: 'analytics', component: () => import('./views/developer/Analytics.vue') },
      { path: 'keys', component: () => import('./views/developer/ApiKeys.vue') },
    ] },

  // Ops / review console
  { path: '/ops', component: () => import('./views/ops/OpsConsole.vue'),
    children: [
      { path: '', component: () => import('./views/ops/ReviewQueue.vue') },
      { path: 'governance', component: () => import('./views/ops/Governance.vue') },
      { path: 'payouts', component: () => import('./views/ops/Payouts.vue') },
    ] },

  { path: '/:pathMatch(.*)*', redirect: '/' },
]

export const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior() { return { top: 0 } },
})
