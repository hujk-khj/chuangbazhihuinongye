/**
 * 页面：商品详情（pages/product/product.js）
 * 功能：根据商品 id 请求后端接口，展示封面、名称、售价、简介等信息；
 *       若商品关联了溯源码，可跳转查看该批次的溯源档案。
 */
const { BASE_URL, resolveImageUrl } = require('../../utils/config')
const { getUserId } = require('../../utils/auth')
const { toDataUrl } = require('../../utils/image')

Page({
  data: {
    loading: true,    // 加载中
    error: '',        // 错误提示
    product: null,    // 商品详情
    favorited: false  // 当前用户是否已收藏该商品
  },

  onLoad(options) {
    const id = options.id
    if (!id) {
      this.setData({ loading: false, error: '未获取到商品信息，请返回商城重新选择' })
      return
    }
    this.setData({ productId: id })
    this.loadProduct(id)
  },

  /** 请求后端商品详情接口 */
  loadProduct(id) {
    this.setData({ loading: true, error: '' })

    wx.request({
      url: BASE_URL + '/api/products/' + encodeURIComponent(id),
      method: 'GET',
      timeout: 10000,
      success: (res) => {
        if (res.statusCode === 200 && res.data && res.data.code === 0) {
          // 封面先留空显示印章占位，随后转成 base64 再渲染（微信不允许 http 图片）
          const raw = res.data.data || null
          const product = raw ? Object.assign({}, raw, {
            coverUrl: resolveImageUrl(raw.coverImage),
            coverImage: ''
          }) : null
          this.setData({
            loading: false,
            product
          })
          // 已登录用户自动记录浏览足迹（失败不影响页面展示）
          if (product && product.id) {
            this.recordBrowse(product.id)
            this.loadFavoriteStatus(product.id)
            this.fillCover()
          }
          return
        }
        const message = (res.data && res.data.message) || '商品不存在或已下架'
        this.setData({ loading: false, error: message })
      },
      fail: (err) => {
        console.error('商品详情接口请求失败：', err)
        this.setData({
          loading: false,
          error: '网络请求失败，请检查后端服务是否启动'
        })
      }
    })
  },

  /** 把封面转成 base64 后填充 */
  fillCover() {
    const product = this.data.product
    if (!product || !product.coverUrl) return
    toDataUrl(product.coverUrl).then((dataUrl) => {
      if (dataUrl) {
        this.setData({ 'product.coverImage': dataUrl })
      }
    })
  },

  /** 记录浏览历史：未登录则跳过，登录后在“我的”页可查看 */
  recordBrowse(productId) {
    const userId = getUserId()
    if (!userId) return
    wx.request({
      url: BASE_URL + '/api/history/browse',
      method: 'POST',
      data: { userId, productId: Number(productId) },
      fail: (err) => console.error('浏览记录上报失败：', err)
    })
  },

  /** 查询当前用户是否已收藏该商品 */
  loadFavoriteStatus(productId) {
    const userId = getUserId()
    if (!userId) return
    wx.request({
      url: BASE_URL + '/api/favorites/check',
      method: 'GET',
      data: { userId, productId: Number(productId) },
      success: (res) => {
        if (res.statusCode === 200 && res.data && res.data.code === 0 && res.data.data) {
          this.setData({ favorited: !!res.data.data.favorited })
        }
      },
      fail: (err) => console.error('收藏状态查询失败：', err)
    })
  },

  /** 点击收藏 / 取消收藏 */
  onFavoriteTap() {
    const product = this.data.product
    const userId = getUserId()
    if (!product) return
    if (!userId) {
      wx.showToast({ title: '请先登录后再收藏', icon: 'none' })
      return
    }
    wx.request({
      url: BASE_URL + '/api/favorites/toggle',
      method: 'POST',
      data: { userId, productId: Number(product.id) },
      success: (res) => {
        if (res.statusCode === 200 && res.data && res.data.code === 0 && res.data.data) {
          const favorited = !!res.data.data.favorited
          this.setData({ favorited })
          wx.showToast({ title: favorited ? '已加入收藏' : '已取消收藏', icon: 'none' })
          return
        }
        wx.showToast({ title: (res.data && res.data.message) || '操作失败，请重试', icon: 'none' })
      },
      fail: (err) => {
        console.error('收藏操作失败：', err)
        wx.showToast({ title: '网络异常，请稍后重试', icon: 'none' })
      }
    })
  },

  /** 点击封面放大查看 */
  onPreviewCover() {
    const product = this.data.product
    const url = product && (product.coverUrl || product.coverImage)
    if (!url) return
    wx.previewImage({
      current: url,
      urls: [url]
    })
  },

  /** 封面图加载失败：输出原因，并回退为印章占位，避免出现空白块 */
  onImageError(e) {
    console.error('商品封面加载失败：', e.detail)
    this.setData({ 'product.coverImage': '' })
  },

  /** 点击“立即购买”：确认下单后记录购买量，再引导联系基地客服发货 */
  onBuyTap() {
    const product = this.data.product
    if (!product) return

    const userId = getUserId()
    if (!userId) {
      wx.showModal({
        title: '请先登录',
        content: '登录后才能下单，并记录您的购买信息。',
        confirmText: '去登录',
        success: (res) => {
          if (res.confirm) {
            wx.navigateTo({ url: '/pages/login/login' })
          }
        }
      })
      return
    }

    wx.showModal({
      title: '确认下单',
      content: '确认购买「' + product.name + '」？下单后请联系基地客服 400-000-0000 安排发货。',
      confirmText: '确认购买',
      success: (res) => {
        if (res.confirm) {
          this.recordPurchase(product.id)
        }
      }
    })
  },

  /** 上报购买记录：每次确认下单生成一条记录，用于后台统计购买量 */
  recordPurchase(productId) {
    const userId = getUserId()
    if (!userId) return
    wx.showLoading({ title: '提交中…', mask: true })
    wx.request({
      url: BASE_URL + '/api/purchases',
      method: 'POST',
      data: { userId, productId: Number(productId) },
      success: (res) => {
        wx.hideLoading()
        if (res.statusCode === 200 && res.data && res.data.code === 0) {
          wx.showModal({
            title: '下单成功',
            content: '已记录您的购买，请联系基地客服 400-000-0000 安排发货。',
            showCancel: false,
            confirmText: '知道了'
          })
          return
        }
        wx.showToast({ title: (res.data && res.data.message) || '下单失败，请重试', icon: 'none' })
      },
      fail: (err) => {
        wx.hideLoading()
        console.error('购买记录上报失败：', err)
        wx.showToast({ title: '网络异常，请稍后重试', icon: 'none' })
      }
    })
  },

  /** 查看该商品关联的溯源档案 */
  onTraceTap() {
    const product = this.data.product
    if (!product || !product.traceKey) return
    wx.navigateTo({
      url: '/pages/trace/trace?key=' + encodeURIComponent(product.traceKey)
    })
  },

  /** 失败后重试 */
  onRetry() {
    if (this.data.productId) {
      this.loadProduct(this.data.productId)
    }
  },

  /** 返回商城列表 */
  onBackShop() {
    wx.navigateBack({
      fail: () => wx.reLaunch({ url: '/pages/shop/shop' })
    })
  }
})
