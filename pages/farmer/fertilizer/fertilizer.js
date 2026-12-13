/**
 * 页面：缺肥求助（pages/farmer/fertilizer/fertilizer.js）
 * 农户巡园时判断果树缺什么肥，选择果树上报，用户端收到提醒后购买对应肥料
 */
const { BASE_URL } = require('../../../utils/config')
const { getAppUser, isFarmer } = require('../../../utils/auth')

/** 缺肥类型、推荐肥料与典型症状，选择后自动带出建议肥料 */
const DEFICIT_OPTIONS = [
  { type: '缺氮', fertilizer: '尿素（含氮 46%）', hint: '老叶发黄、新梢细弱、长势慢' },
  { type: '缺磷', fertilizer: '过磷酸钙', hint: '叶片暗绿发紫、根系发育差' },
  { type: '缺钾', fertilizer: '硫酸钾', hint: '叶缘焦枯、果实偏小、易落果' },
  { type: '缺钙', fertilizer: '硝酸钙', hint: '新叶卷曲、果面出现裂口' },
  { type: '缺镁', fertilizer: '硫酸镁', hint: '叶脉间失绿、老叶先黄' },
  { type: '缺微量元素', fertilizer: '螯合微肥（硼锌铁）', hint: '小叶、黄化、坐果率低' }
]

Page({
  data: {
    username: '',
    // 可上报的果树：来自农户端果树列表
    trees: [],
    treeLabels: [],
    treeIndex: -1,
    // 缺肥类型选择
    deficitLabels: DEFICIT_OPTIONS.map((item) => item.type),
    deficitIndex: 0,
    deficitHint: DEFICIT_OPTIONS[0].hint,
    // 建议肥料可手动修改
    fertilizerName: DEFICIT_OPTIONS[0].fertilizer,
    note: '',
    // 全部求助记录
    requests: [],
    pendingCount: 0,
    loading: true,
    submitting: false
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
    this.loadTrees()
    this.loadRequests()
  },

  onPullDownRefresh() {
    this.loadTrees()
    this.loadRequests()
  },

  /** 拉取全部果树，供农户选择要上报的树 */
  loadTrees() {
    wx.request({
      url: BASE_URL + '/api/tree/care/trees',
      timeout: 10000,
      success: (res) => {
        if (res.statusCode === 200 && res.data && res.data.code === 0) {
          const trees = res.data.data || []
          const treeIndex = trees.length ? Math.max(this.data.treeIndex, 0) : -1
          this.setData({
            trees,
            treeLabels: trees.map((tree) => tree.label),
            treeIndex
          })
        }
      },
      fail: (err) => console.error('果树列表加载失败：', err)
    })
  },

  /** 拉取全部缺肥求助，查看用户是否已购买 */
  loadRequests() {
    wx.request({
      url: BASE_URL + '/api/tree/fertilizer/list',
      timeout: 10000,
      success: (res) => {
        if (res.statusCode === 200 && res.data && res.data.code === 0) {
          const data = res.data.data || {}
          this.setData({
            requests: data.requests || [],
            pendingCount: data.pendingCount || 0,
            loading: false
          })
          return
        }
        this.setData({ loading: false })
      },
      fail: () => this.setData({ loading: false }),
      complete: () => wx.stopPullDownRefresh()
    })
  },

  onTreeChange(e) {
    this.setData({ treeIndex: Number(e.detail.value) })
  },

  /** 切换缺肥类型：同步带出推荐肥料与症状提示 */
  onDeficitChange(e) {
    const index = Number(e.detail.value)
    const option = DEFICIT_OPTIONS[index]
    this.setData({
      deficitIndex: index,
      deficitHint: option.hint,
      fertilizerName: option.fertilizer
    })
  },

  onFertilizerInput(e) {
    this.setData({ fertilizerName: e.detail.value })
  },

  onNoteInput(e) {
    this.setData({ note: e.detail.value })
  },

  /** 提交缺肥上报 */
  submit() {
    const { username, trees, treeIndex, deficitLabels, deficitIndex, fertilizerName, note, submitting } = this.data
    if (submitting) {
      return
    }
    if (treeIndex < 0 || !trees[treeIndex]) {
      wx.showToast({ title: '请选择要上报的果树', icon: 'none' })
      return
    }
    if (!fertilizerName.trim()) {
      wx.showToast({ title: '请填写建议购买的肥料', icon: 'none' })
      return
    }

    this.setData({ submitting: true })
    wx.request({
      url: BASE_URL + '/api/tree/' + encodeURIComponent(trees[treeIndex].treeKey) + '/fertilizer',
      method: 'POST',
      timeout: 10000,
      data: {
        farmerName: username,
        deficitType: deficitLabels[deficitIndex],
        fertilizerName: fertilizerName.trim(),
        note: note.trim()
      },
      success: (res) => {
        this.setData({ submitting: false })
        if (res.statusCode === 200 && res.data && res.data.code === 0) {
          this.setData({ note: '' })
          wx.showToast({ title: '已通知用户购买', icon: 'success' })
          this.loadRequests()
          return
        }
        wx.showToast({ title: (res.data && res.data.message) || '上报失败', icon: 'none' })
      },
      fail: () => {
        this.setData({ submitting: false })
        wx.showToast({ title: '网络异常，请稍后重试', icon: 'none' })
      }
    })
  }
})
