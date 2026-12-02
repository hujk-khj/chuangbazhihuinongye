/**
 * 页面：溯源详情（pages/trace/trace.js）
 * 功能：根据扫码得到的唯一 key，请求后端接口并展示溯源信息
 */
const { BASE_URL } = require('../../utils/config')
const { toDataUrl } = require('../../utils/image')

// 七个溯源环节配置，与后端字段一一对应（field 为文字，imageField 为图片数组）
// 田间四环节：种植、施肥、管护、采摘；经营三环节：包装、质检报告、田仓发货
const STAGE_CONFIG = [
  { field: 'planting', imageField: 'plantingImages', name: '种植', en: 'PLANTING' },
  { field: 'fertilizing', imageField: 'fertilizingImages', name: '施肥', en: 'FERTILIZING' },
  { field: 'care', imageField: 'careImages', name: '管护', en: 'CARE' },
  { field: 'harvesting', imageField: 'harvestingImages', name: '采摘', en: 'HARVESTING' },
  { field: 'packaging', imageField: 'packagingImages', name: '包装', en: 'PACKAGING' },
  { field: 'qualityReport', imageField: 'qualityImages', name: '质检报告', en: 'QUALITY INSPECTION' },
  { field: 'sales', imageField: 'salesImages', name: '田仓发货', en: 'SHIPPING' }
]

/**
 * 从扫码内容中提取唯一溯源码
 * 支持两种形式：纯 key（WBKC-XXXX）、包含 key 的链接
 */
function extractKey(raw) {
  if (!raw) return ''
  const text = String(raw).trim()
  const matched = text.match(/WBKC-[0-9A-Z]{16}/i)
  return matched ? matched[0].toUpperCase() : text
}

Page({
  data: {
    loading: true,      // 加载中
    error: '',          // 错误提示
    record: null,       // 溯源记录
    stages: []          // 组装后的环节列表
  },

  onLoad(options) {
    // 支持 key / code 两种参数名
    const key = extractKey(options.key || options.code || '')
    if (!key) {
      this.setData({
        loading: false,
        error: '未获取到溯源码，请重新扫码'
      })
      return
    }
    this.setData({ traceKey: key })
    this.loadTrace(key)
  },

  /** 请求后端溯源接口 */
  loadTrace(key) {
    this.setData({ loading: true, error: '' })

    wx.request({
      url: BASE_URL + '/api/traces/' + encodeURIComponent(key),
      method: 'GET',
      timeout: 10000,
      success: (res) => {
        // 接口约定：code === 0 为成功
        if (res.statusCode === 200 && res.data && res.data.code === 0) {
          const record = res.data.data || {}
          const stages = this.buildStages(record)
          this.setData({
            loading: false,
            record,
            stages
          })
          // 环节图片转 base64 后逐张填充（微信不允许 http 图片链接）
          this.fillStageImages(stages)
          return
        }

        // 溯源码不存在等情况
        const message = (res.data && res.data.message) || '未查询到该溯源码'
        this.setData({ loading: false, error: message })
      },
      fail: (err) => {
        console.error('溯源接口请求失败：', err)
        this.setData({
          loading: false,
          error: '网络请求失败，请检查后端服务是否启动'
        })
      }
    })
  },

  /** 把后端字段组装成页面展示用的环节数组 */
  buildStages(record) {
    return STAGE_CONFIG.map((item) => {
      const rawImages = record[item.imageField] || []
      return {
        name: item.name,
        en: item.en,
        value: record[item.field] || '暂无记录',
        // images 用于展示（转 base64 后填充），rawImages 保留原地址用于大图预览
        images: rawImages.map(() => ''),
        rawImages
      }
    })
  },

  /** 逐张把环节图片转成 base64 后回填 */
  fillStageImages(stages) {
    stages.forEach((stage, stageIndex) => {
      (stage.rawImages || []).forEach((url, imageIndex) => {
        toDataUrl(url).then((dataUrl) => {
          if (!dataUrl) return
          this.setData({ ['stages[' + stageIndex + '].images[' + imageIndex + ']']: dataUrl })
        })
      })
    })
  },

  /** 图片加载失败时输出原因，便于排查 */
  onImageError(e) {
    console.error('环节图片加载失败：', e.detail)
  },

  /** 点击图片放大查看，可左右滑动浏览全部环节图片 */
  onPreviewImage(e) {
    const stageIndex = Number(e.currentTarget.dataset.stage)
    const imageIndex = Number(e.currentTarget.dataset.img)
    const stage = (this.data.stages || [])[stageIndex]
    const current = stage && stage.rawImages ? stage.rawImages[imageIndex] : ''
    if (!current) return
    const urls = []
    ;(this.data.stages || []).forEach((item) => {
      (item.rawImages || []).forEach((url) => urls.push(url))
    })
    wx.previewImage({
      current,
      urls: urls.length ? urls : [current]
    })
  },

  /** 失败后重试 */
  onRetry() {
    if (this.data.traceKey) {
      this.loadTrace(this.data.traceKey)
    }
  },

  /** 再次扫码 */
  onScanAgain() {
    wx.scanCode({
      onlyFromCamera: false,
      scanType: ['qrCode', 'barCode'],
      success: (res) => {
        const key = extractKey(res.result)
        if (!key) {
          wx.showToast({ title: '未识别到溯源码', icon: 'none' })
          return
        }
        this.setData({ traceKey: key })
        this.loadTrace(key)
      },
      fail: () => {
        wx.showToast({ title: '已取消扫码', icon: 'none' })
      }
    })
  },

  /** 返回首页 */
  onBackHome() {
    wx.reLaunch({ url: '/pages/index/index' })
  },

  /** 复制溯源码 */
  onCopyKey() {
    const key = this.data.traceKey
    if (!key) return
    wx.setClipboardData({
      data: key,
      success: () => wx.showToast({ title: '溯源码已复制', icon: 'none' })
    })
  },

  /** 保存带溯源码的二维码到手机相册 */
  onSaveQr() {
    const key = this.data.traceKey
    if (!key) return
    wx.showLoading({ title: '正在保存' })
    wx.downloadFile({
      url: BASE_URL + '/api/traces/' + encodeURIComponent(key) + '/qrcode',
      success: (res) => {
        if (res.statusCode !== 200) {
          wx.hideLoading()
          wx.showToast({ title: '二维码生成失败', icon: 'none' })
          return
        }
        wx.saveImageToPhotosAlbum({
          filePath: res.tempFilePath,
          success: () => {
            wx.hideLoading()
            wx.showToast({ title: '已保存到相册', icon: 'success' })
          },
          fail: (err) => {
            wx.hideLoading()
            const message = String((err && err.errMsg) || '')
            // 用户拒绝相册权限时，引导去设置页重新授权
            if (message.indexOf('auth deny') > -1 || message.indexOf('authorize') > -1) {
              wx.showModal({
                title: '需要相册权限',
                content: '请在设置中允许保存图片到相册',
                confirmText: '去设置',
                success: (r) => {
                  if (r.confirm) wx.openSetting()
                }
              })
            } else {
              wx.showToast({ title: '保存失败', icon: 'none' })
            }
          }
        })
      },
      fail: () => {
        wx.hideLoading()
        wx.showToast({ title: '下载失败，请检查网络', icon: 'none' })
      }
    })
  }
})
