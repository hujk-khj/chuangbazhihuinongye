/**
 * 页面：农户协同任务（pages/farmer/requests/requests.js）
 * 用户每次浇水/施肥/除草/修剪/拍照后自动生成任务，农户需在 24 小时内上传现场视频回传用户端
 */
const { BASE_URL } = require('../../../utils/config')
const { getAppUser, isFarmer } = require('../../../utils/auth')

Page({
  data: {
    username: '',
    // 待处理 / 最近已完成
    pending: [],
    done: [],
    loading: true,
    // 正在上传的委托 id
    uploadingId: 0,
    // 展开视频的委托 id（已完成列表点击展开播放）
    playingId: 0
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
    this.loadRequests()
  },

  /** 拉取待处理与最近完成的委托 */
  loadRequests() {
    const fetch = (url) => new Promise((resolve) => {
      wx.request({
        url: BASE_URL + url,
        timeout: 10000,
        success: (res) => {
          const body = res.data || {}
          if (res.statusCode === 200 && body.code === 0 && body.data) {
            resolve(body.data.requests || [])
            return
          }
          resolve([])
        },
        fail: () => resolve([])
      })
    })

    Promise.all([
      fetch('/api/tree/care/pending'),
      fetch('/api/tree/care/done')
    ]).then(([pending, done]) => {
      this.setData({ pending, done, loading: false })
      wx.stopPullDownRefresh()
    })
  },

  /** 农户上传现场视频完成委托 */
  uploadVideo(e) {
    const id = Number(e.currentTarget.dataset.id)
    if (!id || this.data.uploadingId) {
      return
    }
    wx.chooseMedia({
      count: 1,
      mediaType: ['video'],
      maxDuration: 60,
      camera: 'back',
      success: (res) => {
        const file = res.tempFiles && res.tempFiles[0]
        if (!file || !file.tempFilePath) {
          return
        }
        this.doUpload(id, file.tempFilePath)
      },
      fail: (err) => {
        // 用户取消选择不提示错误
        if (err && err.errMsg && err.errMsg.indexOf('cancel') === -1) {
          wx.showToast({ title: '无法打开相机或相册', icon: 'none' })
        }
      }
    })
  },

  /** 执行视频上传并标记完成 */
  doUpload(id, filePath) {
    this.setData({ uploadingId: id })
    wx.showLoading({ title: '视频上传中…', mask: true })
    wx.uploadFile({
      url: BASE_URL + '/api/tree/care/' + id + '/video',
      filePath,
      name: 'file',
      timeout: 120000,
      success: (res) => {
        wx.hideLoading()
        this.setData({ uploadingId: 0 })
        let body = {}
        try {
          body = JSON.parse(res.data || '{}')
        } catch (e) {
          body = {}
        }
        if (res.statusCode === 200 && body.code === 0) {
          wx.showToast({ title: '已完成，视频已回传', icon: 'success' })
          this.loadRequests()
          return
        }
        wx.showToast({ title: body.message || '上传失败，请重试', icon: 'none' })
      },
      fail: () => {
        wx.hideLoading()
        this.setData({ uploadingId: 0 })
        wx.showToast({ title: '网络异常，请稍后重试', icon: 'none' })
      }
    })
  },

  /** 展开 / 收起已完成委托的视频 */
  toggleVideo(e) {
    const id = Number(e.currentTarget.dataset.id)
    this.setData({ playingId: this.data.playingId === id ? 0 : id })
  }
})
