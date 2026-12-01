/**
 * 页面：果树档案（pages/tree/detail.js）
 * 功能：查看果树成长阶段、每一次照料记录，并新增行动记录（支持图片）
 */
const { BASE_URL } = require('../../utils/config')
const { getAppUser } = require('../../utils/auth')

/** 六种照料动作，与后端 TreeApiController 保持一致 */
const ACTIONS = [
  { key: 'WATER', name: '浇水', glyph: '水', theme: 'water' },
  { key: 'FERTILIZE', name: '施肥', glyph: '肥', theme: 'fertilize' },
  { key: 'WEED', name: '除草', glyph: '草', theme: 'weed' },
  { key: 'PRUNE', name: '修剪', glyph: '剪', theme: 'prune' },
  { key: 'PHOTO', name: '拍照', glyph: '拍', theme: 'photo' },
  { key: 'HARVEST', name: '采摘', glyph: '收', theme: 'harvest' }
]

Page({
  data: {
    user: null,
    treeKey: '',
    tree: null,
    logs: [],
    loading: true,
    actions: ACTIONS,
    // 记录弹层
    showLog: false,
    currentAction: null,
    note: '',
    images: [],
    submitting: false
  },

  onLoad(options) {
    this.setData({ treeKey: options.treeKey || '' })
  },

  onShow() {
    const user = getAppUser()
    if (!user) {
      wx.reLaunch({ url: '/pages/login/login' })
      return
    }
    this.setData({ user })
    this.loadDetail()
  },

  /** 加载果树详情与成长记录 */
  loadDetail() {
    const { user, treeKey } = this.data
    if (!user) {
      return
    }
    if (!treeKey) {
      this.setData({ loading: false })
      wx.showToast({ title: '果树信息缺失', icon: 'none' })
      return
    }
    this.setData({ loading: true })
    wx.request({
      url: BASE_URL + '/api/tree/' + encodeURIComponent(treeKey) + '?userId=' + user.id,
      method: 'GET',
      timeout: 10000,
      success: (res) => {
        if (res.statusCode === 200 && res.data && res.data.code === 0) {
          const tree = res.data.data
          this.setData({ tree, logs: tree.logs || [] })
        } else {
          wx.showToast({ title: (res.data && res.data.message) || '果树加载失败', icon: 'none' })
        }
      },
      fail: () => wx.showToast({ title: '网络异常，请稍后重试', icon: 'none' }),
      complete: () => this.setData({ loading: false })
    })
  },

  /** 点击某个照料动作，打开记录弹层 */
  openLog(e) {
    const key = e.currentTarget.dataset.action
    const action = ACTIONS.find((item) => item.key === key)
    if (!action) {
      return
    }
    this.setData({
      showLog: true,
      currentAction: action,
      note: '',
      images: []
    })
  },

  closeLog() {
    if (this.data.submitting) {
      return
    }
    this.setData({ showLog: false })
  },

  onNoteInput(e) {
    this.setData({ note: e.detail.value })
  },

  /** 选择最多 3 张记录照片 */
  chooseImages() {
    const left = 3 - this.data.images.length
    if (left <= 0) {
      return
    }
    wx.chooseMedia({
      count: left,
      mediaType: ['image'],
      sourceType: ['camera', 'album'],
      sizeType: ['compressed'],
      success: (res) => {
        const paths = (res.tempFiles || []).map((file) => file.tempFilePath)
        this.setData({ images: this.data.images.concat(paths) })
      }
    })
  },

  removeImage(e) {
    const index = Number(e.currentTarget.dataset.index)
    const images = this.data.images.slice()
    images.splice(index, 1)
    this.setData({ images })
  },

  /** 预览记录图片 */
  previewLogImage(e) {
    const logIndex = Number(e.currentTarget.dataset.log)
    const imgIndex = Number(e.currentTarget.dataset.img)
    const log = this.data.logs[logIndex]
    if (!log || !log.images || !log.images.length) {
      return
    }
    wx.previewImage({ current: log.images[imgIndex], urls: log.images })
  },

  previewLocalImage(e) {
    const urls = this.data.images
    wx.previewImage({ current: e.currentTarget.dataset.src, urls })
  },

  /** 压缩图片，降低上传体积 */
  compress(path) {
    return new Promise((resolve) => {
      wx.compressImage({
        src: path,
        quality: 80,
        success: (res) => resolve(res.tempFilePath),
        fail: () => resolve(path)
      })
    })
  },

  /** 上传单张图片，返回后端文件名 */
  uploadOne(path) {
    return new Promise((resolve, reject) => {
      wx.uploadFile({
        url: BASE_URL + '/api/tree/upload',
        filePath: path,
        name: 'file',
        success: (res) => {
          let body = {}
          try {
            body = JSON.parse(res.data)
          } catch (err) {
            body = {}
          }
          if (res.statusCode === 200 && body.code === 0 && body.data) {
            resolve(body.data.fileName)
          } else {
            reject(body.message || '图片上传失败')
          }
        },
        fail: () => reject('图片上传失败')
      })
    })
  },

  /** 提交本次行动记录 */
  async submitLog() {
    if (this.data.submitting || !this.data.currentAction) {
      return
    }
    const { user, treeKey, currentAction, note, images } = this.data
    this.setData({ submitting: true })
    wx.showLoading({ title: '正在记录…', mask: true })

    try {
      let fileNames = []
      if (images.length) {
        const compressed = await Promise.all(images.map((path) => this.compress(path)))
        fileNames = await Promise.all(compressed.map((path) => this.uploadOne(path)))
      }

      await new Promise((resolve, reject) => {
        wx.request({
          url: BASE_URL + '/api/tree/' + encodeURIComponent(treeKey) + '/log',
          method: 'POST',
          timeout: 10000,
          data: {
            userId: user.id,
            action: currentAction.key,
            content: note,
            images: fileNames
          },
          success: (res) => {
            if (res.statusCode === 200 && res.data && res.data.code === 0) {
              resolve(res.data.data)
            } else {
              reject((res.data && res.data.message) || '记录失败')
            }
          },
          fail: () => reject('网络异常，请稍后重试')
        })
      })

      wx.hideLoading()
      this.setData({ showLog: false, submitting: false })
      wx.showToast({ title: '已记录', icon: 'success' })
      this.loadDetail()
    } catch (err) {
      wx.hideLoading()
      this.setData({ submitting: false })
      wx.showToast({ title: typeof err === 'string' ? err : '记录失败', icon: 'none' })
    }
  }
})
