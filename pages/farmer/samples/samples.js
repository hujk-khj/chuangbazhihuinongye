/**
 * 页面：农户工作台（pages/farmer/farmer.js）
 * 农户账号登录后进入：拍照采集树苗缺肥样本，查看自己已上传的样本
 */
const { BASE_URL } = require('../../../utils/config')
const { getAppUser, clearAppUser, isFarmer } = require('../../../utils/auth')
const { toDataUrl } = require('../../../utils/image')

const LABELS = ['待标注', '缺氮', '缺磷', '缺钾', '缺铁', '缺钙']

Page({
  data: {
    username: '',
    labels: LABELS,
    labelIndex: 0,
    note: '',
    photoPath: '',
    samples: [],
    count: 0,
    uploading: false,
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
    this.loadSamples()
  },

  /** 拉取当前农户上传的样本 */
  loadSamples() {
    const username = this.data.username
    if (!username) return

    wx.request({
      url: BASE_URL + '/api/farmer/samples',
      method: 'GET',
      data: { username },
      timeout: 10000,
      success: (res) => {
        const body = res.data || {}
        if (res.statusCode === 200 && body.code === 0 && body.data) {
          const list = (body.data.samples || []).map(item => ({ ...item, image: '' }))
          this.setData({ samples: list, count: body.data.count || list.length })
          this.fillImages(list)
          return
        }
        this.setData({ error: body.message || '样本加载失败' })
      },
      fail: (err) => {
        console.error('样本列表请求失败：', err)
        this.setData({ error: '网络请求失败，请检查后端服务是否启动' })
      }
    })
  },

  /** 逐张把 http 图片转成 base64，避免 <image> 拒绝 http 链接 */
  fillImages(list) {
    list.forEach((item, index) => {
      toDataUrl(item.url).then((dataUrl) => {
        if (!dataUrl) return
        this.setData({ ['samples[' + index + '].image']: dataUrl })
      })
    })
  },

  /** 拍照或从相册选择一张树苗照片 */
  onChoosePhoto() {
    wx.chooseMedia({
      count: 1,
      mediaType: ['image'],
      sizeType: ['compressed'],
      sourceType: ['camera', 'album'],
      success: (res) => {
        const file = res.tempFiles && res.tempFiles[0]
        if (file) {
          this.setData({ photoPath: file.tempFilePath, error: '' })
        }
      }
    })
  },

  onLabelChange(e) {
    this.setData({ labelIndex: Number(e.detail.value) })
  },

  onNoteInput(e) {
    this.setData({ note: e.detail.value })
  },

  /** 上传样本到后端 */
  onUpload() {
    if (this.data.uploading) return
    if (!this.data.photoPath) {
      this.setData({ error: '请先拍摄或选择一张树苗照片' })
      return
    }

    this.setData({ uploading: true, error: '' })
    wx.uploadFile({
      url: BASE_URL + '/api/farmer/samples',
      filePath: this.data.photoPath,
      name: 'file',
      formData: {
        username: this.data.username,
        label: this.data.labels[this.data.labelIndex],
        note: this.data.note
      },
      timeout: 30000,
      success: (res) => {
        let body = {}
        try {
          body = JSON.parse(res.data)
        } catch (e) {
          // 返回内容不是 JSON 时按失败处理
        }
        if (res.statusCode === 200 && body.code === 0) {
          wx.showToast({ title: '样本已上传', icon: 'success' })
          this.setData({ photoPath: '', note: '', labelIndex: 0, uploading: false })
          this.loadSamples()
          return
        }
        this.setData({ uploading: false, error: body.message || '上传失败，请稍后重试' })
      },
      fail: (err) => {
        console.error('样本上传失败：', err)
        this.setData({ uploading: false, error: '网络请求失败，请检查后端服务是否启动' })
      }
    })
  },

  /** 返回工作台 */
  onBack() {
    const pages = getCurrentPages()
    if (pages.length > 1) {
      wx.navigateBack()
      return
    }
    wx.reLaunch({ url: '/pages/farmer/farmer' })
  },

  /** 切换账号：退出当前农户账号，回到登录页 */
  onLogout() {
    clearAppUser()
    wx.reLaunch({ url: '/pages/login/login' })
  }
})
