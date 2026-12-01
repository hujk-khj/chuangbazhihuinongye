/**
 * 页面：我的果园（pages/tree/tree.js）
 * 功能：展示当前用户领养的果树、领养新果树、进入果树档案
 */
const { BASE_URL } = require('../../utils/config')
const { getAppUser } = require('../../utils/auth')

Page({
  data: {
    user: null,
    trees: [],
    loading: true,
    error: '',
    heroStage: 3,
    totalLogs: 0,
    totalDays: 0,
    // 领养弹层
    showAdopt: false,
    adoptName: '',
    varieties: ['徐香', '翠香', '红阳', '海沃德'],
    varietyIndex: 0,
    submitting: false
  },

  onShow() {
    const user = getAppUser()
    if (!user) {
      wx.reLaunch({ url: '/pages/login/login' })
      return
    }
    this.setData({ user })
    this.loadTrees()
  },

  /** 拉取我的果园 */
  loadTrees() {
    const user = this.data.user
    if (!user) {
      return
    }
    this.setData({ loading: true, error: '' })
    wx.request({
      url: BASE_URL + '/api/tree/list?userId=' + user.id,
      method: 'GET',
      timeout: 10000,
      success: (res) => {
        if (res.statusCode === 200 && res.data && res.data.code === 0) {
          const trees = res.data.data || []
          const totalLogs = trees.reduce((sum, item) => sum + (item.logCount || 0), 0)
          const totalDays = trees.reduce((sum, item) => sum + (item.days || 0), 0)
          // 头图取最成熟的一棵果树的阶段图；没有果树时用默认阶段图，保证头图始终有画面
          const heroStage = trees.length
            ? trees.reduce((max, item) => Math.max(max, item.stageImage || 1), 1)
            : 3
          this.setData({ trees, totalLogs, totalDays, heroStage })
        } else {
          this.setData({ error: (res.data && res.data.message) || '果园加载失败，请稍后重试' })
        }
      },
      fail: () => this.setData({ error: '网络异常，请检查后端服务是否启动' }),
      complete: () => this.setData({ loading: false })
    })
  },

  /** 重新加载果园 */
  retryLoad() {
    if (this.data.user) {
      this.loadTrees()
    }
  },

  /** 头图加载失败时回退到默认阶段图，保证始终有画面 */
  onHeroImgError() {
    if (this.data.heroStage !== 3) {
      this.setData({ heroStage: 3 })
    }
  },

  openAdopt() {
    this.setData({ showAdopt: true, adoptName: '', varietyIndex: 0 })
  },

  closeAdopt() {
    if (this.data.submitting) {
      return
    }
    this.setData({ showAdopt: false })
  },

  onNameInput(e) {
    this.setData({ adoptName: e.detail.value })
  },

  onVarietyChange(e) {
    this.setData({ varietyIndex: Number(e.detail.value) })
  },

  /** 提交领养 */
  confirmAdopt() {
    if (this.data.submitting) {
      return
    }
    const user = this.data.user
    const name = (this.data.adoptName || '').trim()
    if (!name) {
      wx.showToast({ title: '先给果树起个名字吧', icon: 'none' })
      return
    }

    this.setData({ submitting: true })
    wx.request({
      url: BASE_URL + '/api/tree/adopt',
      method: 'POST',
      timeout: 10000,
      data: {
        userId: user.id,
        username: user.username,
        name,
        variety: this.data.varieties[this.data.varietyIndex]
      },
      success: (res) => {
        if (res.statusCode === 200 && res.data && res.data.code === 0) {
          const tree = res.data.data
          wx.showToast({ title: '领养成功', icon: 'success' })
          this.setData({ showAdopt: false })
          setTimeout(() => {
            wx.navigateTo({ url: '/pages/tree/detail?treeKey=' + tree.treeKey })
            this.loadTrees()
          }, 500)
        } else {
          wx.showToast({ title: (res.data && res.data.message) || '领养失败', icon: 'none' })
        }
      },
      fail: () => wx.showToast({ title: '网络异常，请稍后重试', icon: 'none' }),
      complete: () => this.setData({ submitting: false })
    })
  },

  /** 进入果树档案 */
  onTreeTap(e) {
    const key = e.currentTarget.dataset.key
    if (!key) {
      return
    }
    wx.navigateTo({ url: '/pages/tree/detail?treeKey=' + key })
  }
})
