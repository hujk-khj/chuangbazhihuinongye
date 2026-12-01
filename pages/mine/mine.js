/**
 * 页面：我的（pages/mine/mine.js）
 * 功能：账号信息、浏览记录、我的收藏
 */
const { BASE_URL, resolveImageUrl } = require('../../utils/config')
const { getAppUser, clearAppUser } = require('../../utils/auth')

Page({
  data: {
    user: null,          // 当前登录用户
    browseList: [],      // 浏览记录
    favoriteList: [],    // 收藏的商品
    avatarText: '',      // 头像文字
    loading: true,       // 是否正在加载记录
    error: ''            // 加载失败提示
  },

  onShow() {
    const user = getAppUser()
    // 未登录统一回到登录页
    if (!user) {
      wx.reLaunch({ url: '/pages/login/login' })
      return
    }
    this.setData({ user, avatarText: (user.username || '我').slice(0, 1) })
    this.loadData(user.id)
  },

  /** 拉取浏览记录与收藏列表 */
  loadData(userId) {
    if (!userId) return
    this.setData({ loading: true, error: '' })

    // 两个接口都结束后再收起加载态
    let pending = 2
    const finishOne = () => {
      pending -= 1
      if (pending <= 0) {
        this.setData({ loading: false })
      }
    }

    // 浏览记录
    wx.request({
      url: BASE_URL + '/api/history/browse?userId=' + userId,
      method: 'GET',
      timeout: 10000,
      success: (res) => {
        if (res.statusCode === 200 && res.data && res.data.code === 0) {
          // 封面地址统一转换为当前环境可访问的地址
          const list = (res.data.data || []).map((item) => Object.assign({}, item, {
            coverImage: resolveImageUrl(item.coverImage)
          }))
          this.setData({ browseList: list })
        } else {
          this.setData({ error: (res.data && res.data.message) || '记录加载失败，请稍后重试' })
        }
      },
      fail: (err) => {
        console.error('浏览记录加载失败：', err)
        this.setData({ error: '网络异常，请检查后端服务是否启动' })
      },
      complete: finishOne
    })

    // 收藏列表
    wx.request({
      url: BASE_URL + '/api/favorites?userId=' + userId,
      method: 'GET',
      timeout: 10000,
      success: (res) => {
        if (res.statusCode === 200 && res.data && res.data.code === 0) {
          // 封面地址统一转换为当前环境可访问的地址
          const list = (res.data.data || []).map((item) => Object.assign({}, item, {
            coverImage: resolveImageUrl(item.coverImage)
          }))
          this.setData({ favoriteList: list })
        } else {
          this.setData({ error: (res.data && res.data.message) || '收藏加载失败，请稍后重试' })
        }
      },
      fail: (err) => {
        console.error('收藏列表加载失败：', err)
        this.setData({ error: '网络异常，请检查后端服务是否启动' })
      },
      complete: finishOne
    })
  },

  /** 重新加载记录 */
  onRetry() {
    if (this.data.user) {
      this.loadData(this.data.user.id)
    }
  },

  /** 点击浏览记录，回到商品详情 */
  onBrowseTap(e) {
    const id = e.currentTarget.dataset.id
    if (!id) return
    wx.navigateTo({ url: '/pages/product/product?id=' + id })
  },

  /** 点击收藏条目，进入商品详情 */
  onFavoriteTap(e) {
    const id = e.currentTarget.dataset.id
    if (!id) return
    wx.navigateTo({ url: '/pages/product/product?id=' + id })
  },

  /** 退出登录：清除本地账号并回到登录页 */
  onLogout() {
    wx.showModal({
      title: '退出登录',
      content: '确定要退出当前账号吗？',
      success: (res) => {
        if (!res.confirm) return
        clearAppUser()
        wx.reLaunch({ url: '/pages/login/login' })
      }
    })
  },

  /** 去商城逛逛 */
  onGoShop() {
    wx.navigateTo({ url: '/pages/shop/shop' })
  },

  /** 进入我的果园 */
  onOrchardTap() {
    wx.navigateTo({ url: '/pages/tree/tree' })
  }
})
