// 页面：品牌首页（pages/index/index.js）
// 首屏负责建立品牌感，同时直接展示当季商品，减少用户跳转流失

const { BASE_URL, resolveImageUrl } = require('../../utils/config')
const { toDataUrl } = require('../../utils/image')

Page({
  data: {
    // 溯源流程环节（仅用于首页展示）
    stages: ['种植', '施肥', '采摘', '包装', '销售'],
    // 当季鲜选：首页直接露出商品，最多展示 6 款
    products: [],
    productsLoading: true,
    productsError: '',
    reviewTotal: 0,
    // 今日采摘预约余位（来自 /api/pick/options，展示真实紧迫感）
    bookingLeft: -1,
    bookingClosed: false,
    bookingFull: false,
    bookingStatusText: ''
  },

  onLoad() {
    this.loadFeaturedProducts()
    this.loadBookingToday()
  },

  /** 请求预约余量，取今天（第一个日期）的余位，供预约卡展示 */
  loadBookingToday() {
    wx.request({
      url: BASE_URL + '/api/pick/options',
      method: 'GET',
      timeout: 10000,
      success: (res) => {
        if (res.statusCode === 200 && res.data && res.data.code === 0 && res.data.data) {
          // data 直接就是日期数组
          const days = Array.isArray(res.data.data) ? res.data.data : (res.data.data.days || [])
          const today = days[0]
          if (!today) return
          const closed = !!today.closed
          const left = Number(today.totalLeft) || 0
          let statusText = '今日余 ' + left + ' 位'
          if (closed) {
            statusText = '今日闭园'
          } else if (left <= 0) {
            statusText = '今日已约满'
          }
          this.setData({
            bookingLeft: left,
            bookingClosed: closed,
            bookingFull: closed || left <= 0,
            bookingStatusText: statusText
          })
        }
      },
      fail: (err) => console.error('首页预约余量加载失败：', err)
    })
  },

  /** 请求商品列表，首页只取前 6 款做横向鲜选 */
  loadFeaturedProducts() {
    this.setData({ productsLoading: true, productsError: '' })
    wx.request({
      url: BASE_URL + '/api/products',
      method: 'GET',
      timeout: 10000,
      success: (res) => {
        if (res.statusCode === 200 && res.data && res.data.code === 0) {
          const list = (res.data.data || []).slice(0, 6).map((item) => Object.assign({}, item, {
            coverUrl: resolveImageUrl(item.coverImage),
            coverImage: '',
            initial: (item.name || '果').slice(0, 1)
          }))
          const reviewTotal = list.reduce((sum, item) => sum + (Number(item.reviewCount) || 0), 0)
          this.setData({ productsLoading: false, products: list, reviewTotal })
          this.fillCovers(list)
          return
        }
        this.setData({ productsLoading: false, productsError: '商品加载失败' })
      },
      fail: (err) => {
        console.error('首页商品加载失败：', err)
        this.setData({ productsLoading: false, productsError: '网络异常' })
      }
    })
  },

  /** 封面转 base64 后再展示，规避小程序直接加载 http 图片的限制 */
  fillCovers(list) {
    list.forEach((item, index) => {
      if (!item.coverUrl) return
      toDataUrl(item.coverUrl).then((dataUrl) => {
        if (!dataUrl) return
        this.setData({ ['products[' + index + '].coverImage']: dataUrl })
      })
    })
  },

  /** 点击鲜选商品：进入商品详情 */
  onProductTap(e) {
    const id = e.currentTarget.dataset.id
    if (!id) return
    wx.navigateTo({
      url: '/pages/product/product?id=' + id
    })
  },

  /** 点击“进入商城”：跳转商品列表页 */
  onShopTap() {
    wx.navigateTo({
      url: '/pages/shop/shop'
    })
  },

  /** 点击右下角“扫码溯源”：调用微信扫一扫，结果进入溯源详情 */
  onScanTap() {
    wx.scanCode({
      onlyFromCamera: false,
      scanType: ['qrCode', 'barCode'],
      success: (res) => {
        if (!res.result) {
          wx.showToast({ title: '未读取到溯源码内容', icon: 'none' })
          return
        }
        wx.navigateTo({
          url: '/pages/trace/trace?key=' + encodeURIComponent(res.result)
        })
      },
      fail: (err) => {
        const canceled = err.errMsg && err.errMsg.indexOf('cancel') > -1
        wx.showToast({
          title: canceled ? '已取消扫码' : '扫码失败，请重试',
          icon: 'none'
        })
      }
    })
  },

  /** 点击右上角“我的”：进入账号与记录页 */
  onMineTap() {
    wx.navigateTo({
      url: '/pages/mine/mine'
    })
  },

  /** 点击果树领养卡片：进入我的果园 */
  onOrchardTap() {
    wx.navigateTo({
      url: '/pages/tree/tree'
    })
  },

  /** 点击预约卡片：进入线下入园采摘预约 */
  onBookingTap() {
    wx.navigateTo({
      url: '/pages/booking/booking'
    })
  }
})
