/**
 * 页面：农户工作台（pages/farmer/farmer.js）
 * 农户账号登录后进入：溯源码录入、缺肥样本采集的总入口
 */
const { BASE_URL } = require('../../utils/config')
const { getAppUser, clearAppUser, isFarmer } = require('../../utils/auth')

Page({
  data: {
    username: '',
    traceCount: 0,
    sampleCount: 0,
    careCount: 0,
    fertPendingCount: 0
  },

  onShow() {
    const user = getAppUser()
    if (!user) {
      wx.reLaunch({ url: '/pages/login/login' })
      return
    }
    if (!isFarmer()) {
      wx.reLaunch({ url: '/pages/index/index' })
      return
    }
    this.setData({ username: user.username })
    this.loadCounts()
  },

  /** 分别统计溯源码、样本数量 */
  loadCounts() {
    const username = this.data.username
    const fetchCount = (url) => new Promise((resolve) => {
      wx.request({
        url: BASE_URL + url,
        data: { username },
        timeout: 8000,
        success: (res) => {
          const body = res.data || {}
          if (res.statusCode === 200 && body.code === 0 && body.data) {
            resolve(body.data.count || 0)
            return
          }
          resolve(0)
        },
        fail: () => resolve(0)
      })
    })

    Promise.all([
      fetchCount('/api/farmer/traces'),
      fetchCount('/api/farmer/samples'),
      fetchCount('/api/tree/care/pending')
    ]).then(([traces, samples, care]) => {
      this.setData({ traceCount: traces, sampleCount: samples, careCount: care })
    })

    // 缺肥求助：读取待用户购买的条数，用于入口角标
    wx.request({
      url: BASE_URL + '/api/tree/fertilizer/list',
      timeout: 8000,
      success: (res) => {
        if (res.statusCode === 200 && res.data && res.data.code === 0) {
          this.setData({ fertPendingCount: (res.data.data || {}).pendingCount || 0 })
        }
      }
    })
  },

  goAi() {
    wx.navigateTo({ url: '/pages/farmer/ai/ai' })
  },

  goTraces() {
    wx.navigateTo({ url: '/pages/farmer/traces/traces' })
  },

  goSamples() {
    wx.navigateTo({ url: '/pages/farmer/samples/samples' })
  },

  goRequests() {
    wx.navigateTo({ url: '/pages/farmer/requests/requests' })
  },

  goFertilizer() {
    wx.navigateTo({ url: '/pages/farmer/fertilizer/fertilizer' })
  },

  goMonitor() {
    wx.navigateTo({ url: '/pages/farmer/monitor/monitor' })
  },

  goSoil() {
    wx.navigateTo({ url: '/pages/farmer/soil/soil' })
  },

  /** 切换账号 */
  onLogout() {
    clearAppUser()
    wx.reLaunch({ url: '/pages/login/login' })
  }
})
