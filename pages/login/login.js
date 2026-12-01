/**
 * 页面：登录（pages/login/login.js）
 * 小程序启动首页：未登录时展示登录 / 注册表单，已登录直接进入首页
 */
const { BASE_URL } = require('../../utils/config')
const { getAppUser, setAppUser } = require('../../utils/auth')

Page({
  data: {
    mode: 'login',      // login 登录 / register 注册
    username: '',
    password: '',
    submitting: false,
    error: ''
  },

  onLoad() {
    // 已登录则跳过登录页
    if (getAppUser()) {
      wx.reLaunch({ url: '/pages/index/index' })
    }
  },

  onUsernameInput(e) {
    this.setData({ username: e.detail.value, error: '' })
  },

  onPasswordInput(e) {
    this.setData({ password: e.detail.value, error: '' })
  },

  /** 切换登录 / 注册 */
  onSwitchMode(e) {
    this.setData({ mode: e.currentTarget.dataset.mode, error: '' })
  },

  /** 提交登录或注册 */
  onSubmit() {
    if (this.data.submitting) return

    const username = (this.data.username || '').trim()
    const password = (this.data.password || '').trim()
    if (username.length < 2) {
      this.setData({ error: '用户名至少 2 个字符' })
      return
    }
    if (password.length < 6) {
      this.setData({ error: '密码至少 6 位' })
      return
    }

    const isRegister = this.data.mode === 'register'
    this.setData({ submitting: true, error: '' })

    wx.request({
      url: BASE_URL + '/api/user/' + (isRegister ? 'register' : 'login'),
      method: 'POST',
      data: { username, password },
      timeout: 10000,
      success: (res) => {
        const body = res.data || {}
        if (res.statusCode === 200 && body.code === 0 && body.data) {
          setAppUser(body.data)
          wx.showToast({ title: isRegister ? '注册成功' : '登录成功', icon: 'success' })
          // 登录成功进入首页
          wx.reLaunch({ url: '/pages/index/index' })
          return
        }
        this.setData({ submitting: false, error: body.message || '操作失败，请稍后重试' })
      },
      fail: (err) => {
        console.error('登录接口请求失败：', err)
        this.setData({ submitting: false, error: '网络请求失败，请检查后端服务是否启动' })
      }
    })
  }
})
