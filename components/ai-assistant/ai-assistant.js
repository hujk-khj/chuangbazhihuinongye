// AI 智能助手：点击小人，拍照识别果子成熟度
const { BASE_URL } = require('../../utils/config')

Component({
  data: {
    open: false,
    loading: false,
    imagePath: '',
    result: null,
    error: '',
    mascotFrames: [
      '/images/ai-mascot-front.png',
      '/images/ai-mascot-side.png',
      '/images/ai-mascot-back.png'
    ],
    mascotFrame: 0
  },

  lifetimes: {
    attached() {
      this.startMascotTurn()
    },
    detached() {
      this.stopMascotTurn()
    }
  },

  pageLifetimes: {
    show() {
      this.startMascotTurn()
    },
    hide() {
      this.stopMascotTurn()
    }
  },

  methods: {
    /** 正面为主：正面停留更久，侧身只做短暂点缀 */
    mascotDwell(frame) {
      if (frame === 0) {
        return 6000 + Math.random() * 3000
      }
      if (frame === 1) {
        return 1500 + Math.random() * 900
      }
      return 1600 + Math.random() * 900
    },

    /** 正面始终是主视角，侧身、背面只短暂出现后回到正面 */
    turnNext() {
      this._turnTimer = null
      if (this.data.open) {
        return
      }
      const current = this.data.mascotFrame
      const random = Math.random()
      let next = 0
      if (current === 0) {
        // 多数时间保持正面，偶尔侧身看一眼
        next = random < 0.78 ? 1 : 0
      } else if (current === 1) {
        if (this._afterBack) {
          // 看完背面后，经侧面一定回正面
          next = 0
          this._afterBack = false
        } else {
          // 侧身后大概率直接回正面，小概率再转到背面
          next = random < 0.82 ? 0 : 2
        }
      } else {
        // 背面只短暂停留，随后经侧面回正面
        this._afterBack = true
        next = 1
      }
      if (next !== current) {
        this.setData({ mascotFrame: next })
      }
      this._turnTimer = setTimeout(() => this.turnNext(), this.mascotDwell(next))
    },

    startMascotTurn() {
      this.stopMascotTurn()
      if (this.data.open) {
        return
      }
      this._afterBack = false
      this.setData({ mascotFrame: 0 })
      this._turnTimer = setTimeout(() => this.turnNext(), this.mascotDwell(0))
    },

    stopMascotTurn() {
      if (this._turnTimer) {
        clearTimeout(this._turnTimer)
        this._turnTimer = null
      }
    },

    /** 点击小人：打开面板并直接唤起拍照 */
    onMascotTap() {
      if (this.data.loading) {
        return
      }
      this.stopMascotTurn()
      this.setData({ open: true, error: '', mascotFrame: 0 })
      if (!this.data.result) {
        this.chooseImage()
      }
    },

    onClose() {
      if (this.data.loading) {
        return
      }
      this.setData({ open: false })
      this.startMascotTurn()
    },

    /** 拍照或从相册选择一张果子照片 */
    chooseImage() {
      wx.chooseMedia({
        count: 1,
        mediaType: ['image'],
        sourceType: ['camera', 'album'],
        sizeType: ['compressed'],
        success: (res) => {
          const file = res.tempFiles && res.tempFiles[0]
          if (!file) {
            return
          }
          this.compressAndUpload(file.tempFilePath)
        }
      })
    },

    /** 压缩后再上传，降低流量与识别耗时 */
    compressAndUpload(path) {
      wx.compressImage({
        src: path,
        quality: 80,
        success: (res) => this.upload(res.tempFilePath),
        fail: () => this.upload(path)
      })
    },

    /** 上传到后端 AI 接口 */
    upload(filePath) {
      this.setData({ loading: true, error: '', result: null, imagePath: filePath })
      wx.uploadFile({
        url: BASE_URL + '/api/ai/ripeness',
        filePath,
        name: 'file',
        success: (res) => {
          let body = {}
          try {
            body = JSON.parse(res.data)
          } catch (e) {
            body = {}
          }
          if (res.statusCode === 200 && body.code === 0 && body.data) {
            this.setData({
              result: Object.assign({ badgeClass: this.badgeOf(body.data.ripeness) }, body.data),
              loading: false
            })
          } else {
            this.setData({
              loading: false,
              error: body.message || '识别失败，请稍后重试'
            })
          }
        },
        fail: () => {
          this.setData({
            loading: false,
            error: '网络异常，请检查后端服务是否已启动'
          })
        }
      })
    },

    /** 成熟度对应的结果配色 */
    badgeOf(ripeness) {
      if (ripeness === '适熟') {
        return 'is-ripe'
      }
      if (ripeness === '未成熟' || ripeness === '接近成熟') {
        return 'is-unripe'
      }
      if (ripeness === '过熟') {
        return 'is-over'
      }
      return 'is-unknown'
    },

    onRetry() {
      this.setData({ result: null, imagePath: '', error: '' })
      this.chooseImage()
    }
  }
})
