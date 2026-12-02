/**
 * 页面：溯源码列表（pages/farmer/traces/traces.js）
 */
const { BASE_URL } = require('../../../utils/config')
const { getAppUser, isFarmer } = require('../../../utils/auth')
const { toDataUrl } = require('../../../utils/image')

Page({
  data: {
    username: '',
    traces: [],
    loading: false,
    error: ''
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
    this.loadTraces()
  },

  loadTraces() {
    this.setData({ loading: true, error: '' })
    wx.request({
      url: BASE_URL + '/api/farmer/traces',
      data: { username: this.data.username },
      timeout: 10000,
      success: (res) => {
        const body = res.data || {}
        if (res.statusCode === 200 && body.code === 0 && body.data) {
          const list = (body.data.traces || []).map(item => ({ ...item, image: '' }))
          this.setData({ traces: list, loading: false })
          this.fillCovers(list)
          return
        }
        this.setData({ loading: false, error: body.message || '溯源码加载失败' })
      },
      fail: (err) => {
        console.error('溯源列表请求失败：', err)
        this.setData({ loading: false, error: '网络请求失败，请检查后端服务' })
      }
    })
  },

  fillCovers(list) {
    list.forEach((item, index) => {
      if (!item.cover) return
      toDataUrl(item.cover).then((url) => {
        if (url) {
          this.setData({ ['traces[' + index + '].image']: url })
        }
      })
    })
  },

  goNew() {
    wx.navigateTo({ url: '/pages/farmer/trace-form/trace-form' })
  },

  goDetail(e) {
    wx.navigateTo({
      url: '/pages/farmer/trace-form/trace-form?key=' + e.currentTarget.dataset.key
    })
  }
})
