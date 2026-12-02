/**
 * 页面：登录（pages/login/login.js）
 * 小程序启动首页：每次进入都展示登录 / 注册表单，登录成功后进入首页
 */
const { BASE_URL } = require('../../utils/config')
const { getAppUser, setAppUser } = require('../../utils/auth')

Page({
  data: {
    mode: 'login',      // login 登录 / register 注册
    role: 'USER',       // 注册角色：USER 普通用户 / FARMER 农户
    username: '',
    password: '',
    submitting: false,
    error: ''
  },

  onLoad() {
    // 每次进入小程序都展示登录页；若之前登录过，只回填用户名方便快速登录
    const last = getAppUser()
    if (last && last.username) {
      this.setData({ username: last.username })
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

  /** 注册时选择端口：普通用户 / 农户 */
  onChooseRole(e) {
    this.setData({ role: e.currentTarget.dataset.role, error: '' })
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
      data: isRegister
        ? { username, password, role: this.data.role }
        : { username, password },
      timeout: 10000,
      success: (res) => {
        const body = res.data || {}
        if (res.statusCode === 200 && body.code === 0 && body.data) {
          // 农户注册后进入待审核状态，不直接登录，等最高管理员审核通过
          if (isRegister && body.data.pending) {
            this.setData({
              submitting: false,
              mode: 'login',
              password: '',
              error: '农户申请已提交，最高管理员审核通过后即可登录'
            })
            wx.showModal({
              title: '申请已提交',
              content: '农户账号需要最高管理员审核，通过后就能登录农户工作台。',
              showCancel: false,
              confirmText: '知道了'
            })
            return
          }
          setAppUser(body.data)
          wx.showToast({ title: isRegister ? '注册成功' : '登录成功', icon: 'success' })
          // 按账号角色进入对应端口：农户进工作台，普通用户进商城首页
          const target = body.data.role === 'FARMER'
            ? '/pages/farmer/farmer'
            : '/pages/index/index'
          wx.reLaunch({ url: target })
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
