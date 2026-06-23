import { defineStore } from 'pinia'

// Holds the three bearer credentials (persisted to localStorage) + toast notifications.
// The "Connect" panel can bootstrap a developer + instance + keys from the admin token.
const LS = 'wk_session'

function load() {
  try { return JSON.parse(localStorage.getItem(LS) || '{}') } catch { return {} }
}

export const useSession = defineStore('session', {
  state: () => ({
    adminToken: load().adminToken || '',
    devKey: load().devKey || '',
    devId: load().devId || '',
    instanceKey: load().instanceKey || '',
    instanceId: load().instanceId || '',
    toasts: [],
    _seq: 0,
  }),
  getters: {
    hasAdmin: (s) => !!s.adminToken,
    hasDev: (s) => !!s.devKey,
    hasInstance: (s) => !!s.instanceKey,
  },
  actions: {
    persist() {
      localStorage.setItem(LS, JSON.stringify({
        adminToken: this.adminToken, devKey: this.devKey, devId: this.devId,
        instanceKey: this.instanceKey, instanceId: this.instanceId,
      }))
    },
    setAdmin(t) { this.adminToken = t.trim(); this.persist() },
    setDev(key, id) { this.devKey = key; this.devId = id; this.persist() },
    setInstance(key, id) { this.instanceKey = key; this.instanceId = id; this.persist() },
    clear() { this.adminToken = ''; this.devKey = ''; this.devId = ''; this.instanceKey = ''; this.instanceId = ''; this.persist() },
    toast(message, kind = 'ok') {
      const id = ++this._seq
      this.toasts.push({ id, message, kind })
      setTimeout(() => { this.toasts = this.toasts.filter((t) => t.id !== id) }, 4200)
    },
  },
})
