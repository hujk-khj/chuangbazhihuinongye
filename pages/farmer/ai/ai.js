/**
 * 页面：AI 农技助手「猕博士」（pages/farmer/ai/ai.js）
 * 功能：农业科普对话 + 拍照识别缺什么肥
 */
const { BASE_URL } = require('../../../utils/config')
const { getAppUser, isFarmer } = require('../../../utils/auth')

Page({
  data: {
    username: '',
    input: '',
    sending: false,
    diagnosing: false,
    messages: [],
    scrollInto: '',
    chips: [
      '叶子发黄是缺什么肥？',
      '膨果期怎么施肥？',
      '溃疡病怎么预防？'
    ]
  },

  seq: 0,

  onLoad() {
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
    this.greet()
  },

  /** 开场白 */
  greet() {
    this.seq = 1
    this.setData({
      messages: [{
        id: 'm1',
        role: 'ai',
        text: '你好，我是猕博士。猕猴桃缺肥、施肥、修剪、病虫害，都可以问我；拿不准的时候，直接拍一张叶片照片，我帮你看。'
      }]
    })
  },

  nextId() {
    this.seq += 1
    return 'm' + this.seq
  },

  pushMessage(message) {
    const messages = this.data.messages.concat(message)
    this.setData({ messages, scrollInto: message.id })
  },

  /** 替换“正在思考”的占位消息 */
  replaceMessage(id, message) {
    const messages = this.data.messages.map((item) => (
      item.id === id ? Object.assign({ id }, message) : item
    ))
    this.setData({ messages, scrollInto: id })
  },

  onInput(e) {
    this.setData({ input: e.detail.value })
  },

  onChip(e) {
    const question = e.currentTarget.dataset.q
    if (!question) {
      return
    }
    this.ask(question)
  },

  onSend() {
    const question = (this.data.input || '').trim()
    if (!question) {
      return
    }
    this.setData({ input: '' })
    this.ask(question)
  },

  /** 发起一次问答 */
  ask(question) {
    if (this.data.sending || this.data.diagnosing) {
      return
    }

    const history = this.data.messages
      .filter((item) => item.text && item.role)
      .slice(-8)
      .map((item) => ({
        role: item.role === 'ai' ? 'assistant' : 'user',
        content: item.text
      }))

    this.pushMessage({ id: this.nextId(), role: 'user', text: question })
    const loadingId = this.nextId()
    this.pushMessage({ id: loadingId, role: 'ai', text: '猕博士正在思考…', loading: true })
    this.setData({ sending: true })

    wx.request({
      url: BASE_URL + '/api/farmer/ai/chat',
      method: 'POST',
      timeout: 90000,
      data: {
        username: this.data.username,
        question,
        history
      },
      success: (res) => {
        const body = res.data || {}
        if (res.statusCode === 200 && body.code === 0 && body.data && body.data.reply) {
          this.replaceMessage(loadingId, { role: 'ai', text: body.data.reply })
        } else {
          this.replaceMessage(loadingId, { role: 'ai', text: body.message || '猕博士暂时没答上来，请再问一次。' })
        }
      },
      fail: () => {
        this.replaceMessage(loadingId, { role: 'ai', text: '网络开小差了，请检查网络后再问一次。' })
      },
      complete: () => {
        this.setData({ sending: false })
      }
    })
  },

  /** 拍照 / 相册选图，识别缺什么肥 */
  onDiagnose() {
    if (this.data.diagnosing || this.data.sending) {
      return
    }
    wx.chooseMedia({
      count: 1,
      mediaType: ['image'],
      sizeType: ['compressed'],
      sourceType: ['camera', 'album'],
      success: (res) => {
        const file = (res.tempFiles || [])[0]
        if (!file) {
          return
        }
        this.diagnose(file.tempFilePath)
      }
    })
  },

  diagnose(filePath) {
    const note = (this.data.input || '').trim()
    const userText = note || '帮我看看这张叶片照片，缺什么肥？'
    this.pushMessage({ id: this.nextId(), role: 'user', text: userText, image: filePath })

    const loadingId = this.nextId()
    this.pushMessage({ id: loadingId, role: 'ai', text: '猕博士正在看叶片…', loading: true })
    this.setData({ diagnosing: true, input: '' })

    wx.uploadFile({
      url: BASE_URL + '/api/farmer/ai/diagnose',
      filePath,
      name: 'file',
      timeout: 120000,
      formData: {
        username: this.data.username,
        note
      },
      success: (res) => {
        let body = {}
        try {
          body = JSON.parse(res.data || '{}')
        } catch (e) {
          body = {}
        }
        if (res.statusCode === 200 && body.code === 0 && body.data) {
          this.replaceMessage(loadingId, { role: 'ai', diagnosis: body.data })
        } else {
          this.replaceMessage(loadingId, { role: 'ai', text: body.message || '这张照片没看清，靠近叶片再拍一张试试。' })
        }
      },
      fail: () => {
        this.replaceMessage(loadingId, { role: 'ai', text: '图片上传失败，请检查网络后重试。' })
      },
      complete: () => {
        this.setData({ diagnosing: false })
      }
    })
  },

  /** 预览消息里的照片 */
  onPreviewImage(e) {
    const url = e.currentTarget.dataset.url
    if (url) {
      wx.previewImage({ urls: [url], current: url })
    }
  }
})
