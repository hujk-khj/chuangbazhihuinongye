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
    favorited: false, // 当前用户是否已收藏该商品
    // 评价相关
    reviews: [],
    displayReviews: [],
    reviewExpanded: false,
    reviewCount: 0,
    reviewAverageText: '0.0',
    averageStars: [],
    reviewDistribution: [],
    canReview: false,
    reviewed: false,
    myRating: 0,
    myContent: '',
    reviewActionText: '登录后评价',
    reviewOpen: false,
    formRating: 5,
    formContent: '',
    ratingHint: '非常满意',
    submitting: false,
    scoreOptions: [1, 2, 3, 4, 5]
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

  /** 从登录页返回时刷新评价资格 */
  onShow() {
    const product = this.data.product
    if (product && product.id) {
      this.loadReviews(product.id)
    }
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
            this.loadReviews(product.id)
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

  /** 查询商品评价、平均星级与当前用户评价资格 */
  loadReviews(productId) {
    const userId = getUserId()
    wx.request({
      url: BASE_URL + '/api/reviews',
      method: 'GET',
      data: { productId: Number(productId), userId: userId || '' },
      success: (res) => {
        if (res.statusCode === 200 && res.data && res.data.code === 0 && res.data.data) {
          this.applyReviewData(res.data.data, userId)
        }
      },
      fail: (err) => console.error('商品评价加载失败：', err)
    })
  },

  /** 把后端评价数据同步到页面，并生成星级展示数组 */
  applyReviewData(data, userId) {
    const reviews = (data.reviews || []).map((item) => Object.assign({}, item, {
      stars: this.buildStars(item.rating),
      initial: (item.userName || '果').slice(0, 1)
    }))
    let actionText = '登录后评价'
    if (userId) {
      actionText = data.reviewed ? '修改评价' : (data.canReview ? '写评价' : '购买后可评价')
    }
    this.setData({
      reviews,
      displayReviews: this.data.reviewExpanded ? reviews : reviews.slice(0, 3),
      reviewCount: data.count || 0,
      reviewAverageText: data.averageText || '0.0',
      averageStars: this.buildStars(Math.round(Number(data.average) || 0)),
      reviewDistribution: data.distribution || [],
      canReview: !!data.canReview,
      reviewed: !!data.reviewed,
      myRating: data.myRating || 0,
      myContent: data.myContent || '',
      reviewActionText: actionText
    })
  },

  /** 生成 5 颗星的选中状态 */
  buildStars(rating) {
    const value = Number(rating) || 0
    return [1, 2, 3, 4, 5].map((item) => ({ key: item, on: item <= value }))
  },

  /** 展开全部评价，默认只展示最近 3 条 */
  expandReviews() {
    this.setData({
      reviewExpanded: true,
      displayReviews: this.data.reviews
    })
  },

  /** 点击评价按钮：未登录去登录，未购买提示，已购买打开评价面板 */
  onWriteReviewTap() {
    const product = this.data.product
    if (!product) return
    const userId = getUserId()
    if (!userId) {
      wx.showModal({
        title: '请先登录',
        content: '登录后才能查看评价资格并写评价。',
        confirmText: '去登录',
        success: (res) => {
          if (res.confirm) {
            wx.navigateTo({ url: '/pages/login/login' })
          }
        }
      })
      return
    }
    if (!this.data.canReview) {
      wx.showToast({ title: '购买过该商品后才能评价', icon: 'none' })
      return
    }
    const rating = this.data.reviewed ? this.data.myRating : 5
    const content = this.data.reviewed ? this.data.myContent : ''
    this.setData({
      reviewOpen: true,
      formRating: rating,
      formContent: content,
      ratingHint: this.ratingHintOf(rating)
    })
  },

  /** 选择星级 */
  onRatingTap(e) {
    const score = Number(e.currentTarget.dataset.score) || 5
    this.setData({
      formRating: score,
      ratingHint: this.ratingHintOf(score)
    })
  },

  /** 星级对应的文字提示 */
  ratingHintOf(score) {
    return ['', '不满意', '一般', '还不错', '满意', '非常满意'][score] || '非常满意'
  },

  /** 输入评价内容 */
  onReviewInput(e) {
    this.setData({ formContent: e.detail.value })
  },

  /** 关闭评价面板 */
  closeReview() {
    if (this.data.submitting) return
    this.setData({ reviewOpen: false })
  },

  /** 阻止弹层内部点击冒泡到遮罩 */
  noop() {},

  /** 提交评价：后端会再次校验是否购买过 */
  submitReview() {
    const product = this.data.product
    const userId = getUserId()
    if (!product || !userId || this.data.submitting) return
    if (!this.data.canReview) {
      wx.showToast({ title: '购买过该商品后才能评价', icon: 'none' })
      return
    }
    const rating = Number(this.data.formRating)
    if (rating < 1 || rating > 5) {
      wx.showToast({ title: '请选择星级', icon: 'none' })
      return
    }
    this.setData({ submitting: true })
    wx.request({
      url: BASE_URL + '/api/reviews',
      method: 'POST',
      data: {
        userId,
        productId: Number(product.id),
        rating,
        content: (this.data.formContent || '').trim()
      },
      success: (res) => {
        this.setData({ submitting: false })
        if (res.statusCode === 200 && res.data && res.data.code === 0 && res.data.data) {
          this.applyReviewData(res.data.data, userId)
          this.setData({ reviewOpen: false })
          wx.showToast({ title: '评价已提交', icon: 'success' })
          return
        }
        wx.showToast({ title: (res.data && res.data.message) || '评价失败，请重试', icon: 'none' })
      },
      fail: (err) => {
        this.setData({ submitting: false })
        console.error('提交评价失败：', err)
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
          // 下单成功后立即获得评价资格，并刷新评价状态
          this.setData({ canReview: true })
          this.loadReviews(productId)
          wx.showModal({
            title: '下单成功',
            content: '已记录您的购买，请联系基地客服 400-000-0000 安排发货。现在为这件商品写评价吗？',
            confirmText: '去评价',
            cancelText: '稍后',
            success: (modalRes) => {
              if (modalRes.confirm) {
                this.onWriteReviewTap()
              }
            }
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
