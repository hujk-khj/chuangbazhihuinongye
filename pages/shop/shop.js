/**
 * 页面：优选商城（pages/shop/shop.js）
 * 功能：从后端商品接口拉取已上架商品，展示为商品列表；
 *       点击商品进入详情页查看完整信息。
 */
const { BASE_URL, resolveImageUrl } = require('../../utils/config')
const { toDataUrl } = require('../../utils/image')

Page({
  data: {
    loading: true,   // 加载中
    error: '',       // 错误提示
    products: []     // 商品列表
  },

  onLoad() {
    this.loadProducts()
  },

  /** 下拉刷新列表 */
  onPullDownRefresh() {
    this.loadProducts(() => wx.stopPullDownRefresh())
  },

  /** 请求后端商品列表接口 */
  loadProducts(done) {
    this.setData({ loading: true, error: '' })

    wx.request({
      url: BASE_URL + '/api/products',
      method: 'GET',
      timeout: 10000,
      success: (res) => {
        // 接口约定：code === 0 为成功
        if (res.statusCode === 200 && res.data && res.data.code === 0) {
          // 封面先留空（显示印章占位），随后逐张转成 base64 再填充，
          // 规避微信不允许 <image> 加载 http 链接的限制
          const list = (res.data.data || []).map((item) => Object.assign({}, item, {
            coverUrl: resolveImageUrl(item.coverImage),
            coverImage: ''
          }))
          this.setData({
            loading: false,
            products: list
          })
          this.fillCovers(list)
        } else {
          const message = (res.data && res.data.message) || '商品加载失败，请稍后重试'
          this.setData({ loading: false, error: message })
        }
        if (typeof done === 'function') done()
      },
      fail: (err) => {
        console.error('商品列表接口请求失败：', err)
        this.setData({
          loading: false,
          error: '网络请求失败，请检查后端服务是否启动'
        })
        if (typeof done === 'function') done()
      }
    })
  },

  /** 逐张把封面转成 base64 并回填，避免一次性 setData 体积过大 */
  fillCovers(list) {
    list.forEach((item, index) => {
      if (!item.coverUrl) return
      toDataUrl(item.coverUrl).then((dataUrl) => {
        if (!dataUrl) return
        this.setData({ ['products[' + index + '].coverImage']: dataUrl })
      })
    })
  },

  /** 点击商品卡片，进入详情页 */
  onProductTap(e) {
    const id = e.currentTarget.dataset.id
    if (!id) return
    wx.navigateTo({
      url: '/pages/product/product?id=' + id
    })
  },

  /** 封面图加载失败：输出原因，并回退为印章占位，避免出现空白块 */
  onImageError(e) {
    console.error('商品封面加载失败：', e.detail)
    const id = e.currentTarget.dataset.id
    const index = this.data.products.findIndex((item) => String(item.id) === String(id))
    if (index > -1) {
      this.setData({ ['products[' + index + '].coverImage']: '' })
    }
  },

  /**
   * 点击右下角“扫码溯源”：调用微信扫一扫
   * 扫码结果会通过 console.log 输出到开发者工具终端（Console 面板）
   */
  onScanTap() {
    wx.scanCode({
      // 允许从相册选择二维码
      onlyFromCamera: false,
      // 识别二维码 / 条形码
      scanType: ['qrCode', 'barCode'],
      success: (res) => {
        // ---------- 扫码结果输出到终端 ----------
        console.log('========== 扫码成功 ==========')
        console.log('扫码内容 result：', res.result)
        console.log('码类型 scanType：', res.scanType)
        console.log('字符集 charSet：', res.charSet)
        console.log('原始数据 rawData：', res.rawData)
        console.log('完整返回对象：', res)
        console.log('==============================')

        // 扫码结果为空时给出提示
        if (!res.result) {
          wx.showToast({
            title: '未读取到溯源码内容',
            icon: 'none'
          })
          return
        }

        // 跳转到溯源详情页，由详情页请求后端接口并展示溯源信息
        wx.navigateTo({
          url: '/pages/trace/trace?key=' + encodeURIComponent(res.result)
        })
      },
      fail: (err) => {
        // ---------- 失败原因输出到终端 ----------
        console.error('========== 扫码失败 ==========')
        console.error('错误信息 errMsg：', err.errMsg)
        console.error('完整错误对象：', err)

        // 区分“用户主动取消”和“识别失败”
        const canceled = err.errMsg && err.errMsg.indexOf('cancel') > -1
        wx.showToast({
          title: canceled ? '已取消扫码' : '扫码失败，请重试',
          icon: 'none'
        })
      }
    })
  },

  /** 失败后重试 */
  onRetry() {
    this.loadProducts()
  },

  /** 返回首页 */
  onBackHome() {
    wx.reLaunch({ url: '/pages/index/index' })
  }
})
