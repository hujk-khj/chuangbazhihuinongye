/**
 * 页面：溯源录入 / 编辑（pages/farmer/trace-form/trace-form.js）
 * 手机拍照上传各环节照片，保存后生成溯源码与二维码
 */
const { BASE_URL } = require('../../../utils/config')
const { getAppUser, isFarmer } = require('../../../utils/auth')
const { toDataUrl } = require('../../../utils/image')

const STAGE_TEMPLATE = [
  { key: 'planting', label: '种植', textField: 'planting', placeholder: '种苗来源、定植时间、果园位置…' },
  { key: 'fertilizing', label: '施肥管护', textField: 'fertilizing', placeholder: '肥料种类、施肥时间、用量…' },
  { key: 'care', label: '日常管护', textField: 'care', placeholder: '修剪、灌溉、病虫害防治…' },
  { key: 'harvesting', label: '采摘', textField: 'harvesting', placeholder: '采摘时间、成熟度、天气…' },
  { key: 'packaging', label: '包装', textField: 'packaging', placeholder: '分拣标准、包装规格、装箱时间…' },
  { key: 'quality', label: '质检报告', textField: 'qualityReport', placeholder: '农残检测、糖度检测等结果…' },
  { key: 'sales', label: '物流销售', textField: 'sales', placeholder: '发货渠道、物流方式、到达时效…' }
]

function buildStages(detail) {
  return STAGE_TEMPLATE.map((stage) => ({
    ...stage,
    text: detail ? (detail[stage.textField] || '') : '',
    photos: []
  }))
}

Page({
  data: {
    username: '',
    traceKey: '',
    productName: '',
    stages: buildStages(null),
    code: '',
    codeGenerated: false,
    qrcodeUrl: '',
    saving: false,
    uploading: false,
    error: ''
  },

  onLoad(options) {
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
    if (options && options.key) {
      this.setData({ traceKey: options.key })
      this.loadDetail(options.key)
    }
  },

  /** 编辑已有溯源记录 */
  loadDetail(traceKey) {
    wx.request({
      url: BASE_URL + '/api/farmer/traces/' + traceKey,
      data: { username: this.data.username },
      timeout: 10000,
      success: (res) => {
        const body = res.data || {}
        if (res.statusCode === 200 && body.code === 0 && body.data) {
          const detail = body.data
          const stages = buildStages(detail)
          this.setData({
            productName: detail.productName || '',
            stages,
            code: detail.code || '',
            codeGenerated: !!detail.codeGenerated,
            qrcodeUrl: detail.qrcodeUrl || ''
          })
          this.fillImages(stages, detail.images || {})
          return
        }
        this.setData({ error: body.message || '记录加载失败' })
      },
      fail: () => this.setData({ error: '网络请求失败，请检查后端服务' })
    })
  },

  /** 历史照片回填（http 图片转 base64 才能显示） */
  fillImages(stages, images) {
    stages.forEach((stage, stageIndex) => {
      const urls = images[stage.key] || []
      if (!urls.length) return

      const photos = urls.map((url) => ({
        fileName: url.split('/').pop(),
        src: '',
        isNew: false
      }))
      this.setData({ ['stages[' + stageIndex + '].photos']: photos })

      urls.forEach((url, photoIndex) => {
        toDataUrl(url).then((dataUrl) => {
          if (!dataUrl) return
          this.setData({
            ['stages[' + stageIndex + '].photos[' + photoIndex + '].src']: dataUrl
          })
        })
      })
    })
  },

  onProductInput(e) {
    this.setData({ productName: e.detail.value, error: '' })
  },

  onStageInput(e) {
    const index = e.currentTarget.dataset.index
    this.setData({ ['stages[' + index + '].text']: e.detail.value })
  },

  /** 拍摄 / 选择环节照片，逐张上传 */
  onAddPhoto(e) {
    const index = e.currentTarget.dataset.index
    const stage = this.data.stages[index]
    const remain = 9 - stage.photos.length
    if (remain <= 0) {
      wx.showToast({ title: '每个环节最多 9 张', icon: 'none' })
      return
    }

    wx.chooseMedia({
      count: remain,
      mediaType: ['image'],
      sizeType: ['compressed'],
      sourceType: ['camera', 'album'],
      success: async (res) => {
        const files = res.tempFiles || []
        this.setData({ uploading: true, error: '' })
        for (const file of files) {
          try {
            const uploaded = await this.uploadImage(file.tempFilePath)
            const photos = this.data.stages[index].photos.concat([{
              fileName: uploaded.fileName,
              src: file.tempFilePath,
              isNew: true
            }])
            this.setData({ ['stages[' + index + '].photos']: photos })
          } catch (err) {
            console.error('图片上传失败：', err)
            this.setData({ error: err.message || '图片上传失败，请重试' })
          }
        }
        this.setData({ uploading: false })
      }
    })
  },

  uploadImage(filePath) {
    return new Promise((resolve, reject) => {
      wx.uploadFile({
        url: BASE_URL + '/api/farmer/upload',
        filePath,
        name: 'file',
        formData: { username: this.data.username },
        timeout: 30000,
        success: (res) => {
          let body = {}
          try {
            body = JSON.parse(res.data)
          } catch (e) {
            // 非 JSON 响应按失败处理
          }
          if (res.statusCode === 200 && body.code === 0 && body.data) {
            resolve(body.data)
            return
          }
          reject(new Error(body.message || '图片上传失败'))
        },
        fail: () => reject(new Error('网络请求失败，图片上传失败'))
      })
    })
  },

  onRemovePhoto(e) {
    const stageIndex = e.currentTarget.dataset.stage
    const photoIndex = e.currentTarget.dataset.photo
    const stage = this.data.stages[stageIndex]
    if (!stage.photos[photoIndex] || !stage.photos[photoIndex].isNew) {
      wx.showToast({ title: '已保存的照片不支持删除', icon: 'none' })
      return
    }
    const photos = stage.photos.filter((item, index) => index !== photoIndex)
    this.setData({ ['stages[' + stageIndex + '].photos']: photos })
  },

  /** 保存（新建或更新） */
  onSave() {
    if (this.data.saving || this.data.uploading) return
    const productName = (this.data.productName || '').trim()
    if (!productName) {
      this.setData({ error: '请输入产品名称' })
      return
    }

    const payload = { productName }
    const images = {}
    this.data.stages.forEach((stage) => {
      payload[stage.textField] = (stage.text || '').trim()
      const newNames = stage.photos.filter(item => item.isNew).map(item => item.fileName)
      if (newNames.length) {
        images[stage.key] = newNames
      }
    })
    payload.images = images

    const isEdit = !!this.data.traceKey
    this.setData({ saving: true, error: '' })
    wx.request({
      url: BASE_URL + '/api/farmer/traces' + (isEdit ? '/' + this.data.traceKey : '')
        + '?username=' + encodeURIComponent(this.data.username),
      method: isEdit ? 'PUT' : 'POST',
      data: payload,
      header: { 'content-type': 'application/json' },
      timeout: 20000,
      success: (res) => {
        const body = res.data || {}
        if (res.statusCode === 200 && body.code === 0 && body.data) {
          const data = body.data
          const stages = this.data.stages.map(stage => ({
            ...stage,
            photos: stage.photos.map(photo => ({ ...photo, isNew: false }))
          }))
          this.setData({
            saving: false,
            traceKey: data.traceKey,
            code: data.code || '',
            codeGenerated: !!data.codeGenerated,
            qrcodeUrl: data.qrcodeUrl || '',
            stages
          })
          wx.showToast({ title: isEdit ? '已保存' : '已创建', icon: 'success' })
          return
        }
        this.setData({ saving: false, error: body.message || '保存失败，请重试' })
      },
      fail: () => this.setData({ saving: false, error: '网络请求失败，请检查后端服务' })
    })
  },

  /** 生成对外溯源码 */
  onGenerateCode() {
    if (!this.data.traceKey) {
      this.setData({ error: '请先保存记录，再生成溯源码' })
      return
    }
    wx.request({
      url: BASE_URL + '/api/farmer/traces/' + this.data.traceKey + '/code'
        + '?username=' + encodeURIComponent(this.data.username),
      method: 'POST',
      timeout: 15000,
      success: (res) => {
        const body = res.data || {}
        if (res.statusCode === 200 && body.code === 0 && body.data) {
          this.setData({
            code: body.data.code,
            codeGenerated: true,
            qrcodeUrl: body.data.qrcodeUrl,
            error: ''
          })
          wx.showToast({ title: '溯源码已生成', icon: 'success' })
          return
        }
        this.setData({ error: body.message || '生成失败，请完善种植/施肥/采摘信息' })
      },
      fail: () => this.setData({ error: '网络请求失败，请检查后端服务' })
    })
  },

  /** 保存溯源码二维码到相册 */
  onSaveQr() {
    const path = this.data.qrcodeUrl || ('/api/traces/' + this.data.code + '/qrcode')
    wx.downloadFile({
      url: BASE_URL + path,
      success: (res) => {
        if (res.statusCode !== 200) {
          wx.showToast({ title: '二维码下载失败', icon: 'none' })
          return
        }
        wx.saveImageToPhotosAlbum({
          filePath: res.tempFilePath,
          success: () => wx.showToast({ title: '已保存到相册', icon: 'success' }),
          fail: () => wx.showToast({ title: '保存失败，请允许相册权限', icon: 'none' })
        })
      },
      fail: () => wx.showToast({ title: '网络请求失败', icon: 'none' })
    })
  }
})
