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
    totalLogs: 0,
    totalDays: 0,
    // 领养弹层
    showAdopt: false,
    adoptName: '',
    varieties: ['徐香', '翠香', '红阳', '海沃德'],
    varietyIndex: 0,
    submitting: false,
    // 猕猴桃科普卡片
    sciTab: 'habit',
    sciTabs: [
      { key: 'habit', label: '生长习性' },
      { key: 'planting', label: '种植知识' },
      { key: 'study', label: '研学实践' }
    ],
    sciHabits: [
      { title: '喜温喜湿', desc: '适宜年均温 12～18℃，生长期需充足水分与柔和光照，忌强风与积水。' },
      { title: '藤本攀爬', desc: '枝蔓沿架面攀援生长，需要搭架引蔓，保持架面通风透光。' },
      { title: '雌雄异株', desc: '雌株结果、雄株提供花粉，花期依靠风力与蜜蜂完成授粉。' },
      { title: '需冷休眠', desc: '冬季需要一定低温积累，来年萌芽开花才整齐，果实品质更好。' }
    ],
    sciPlanting: [
      { title: '建园搭架', desc: '选择排水良好的缓坡地，采用 T 形架或棚架引导枝蔓生长。' },
      { title: '整形修剪', desc: '冬季更新主蔓、夏季摘心疏枝，平衡营养生长与结果。' },
      { title: '水肥管理', desc: '萌芽期与果实膨大期重点补水，以有机肥为主、配合磷钾肥。' },
      { title: '绿色防控', desc: '保持通风透光，及时清理病枝落叶，以预防为主减少用药。' }
    ]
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
          this.setData({ trees, totalLogs, totalDays })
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

  /** 切换科普卡片标签：生长习性 / 种植知识 / 研学实践 */
  onSciTabTap(e) {
    const key = e.currentTarget.dataset.key
    if (key && key !== this.data.sciTab) {
      this.setData({ sciTab: key })
    }
  },

  /** 点击果树卡片进入详情 */
  onTreeTap(e) {
    const key = e.currentTarget.dataset.key
    if (!key) {
      return
    }
    wx.navigateTo({ url: '/pages/tree/detail?treeKey=' + key })
  },

  /** 打开领养弹层 */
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
