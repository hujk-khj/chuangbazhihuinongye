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

/** 照料动作对应的小动画：水壶 / 肥料袋 / 镰刀 / 剪刀 / 相机 */
const FX_MAP = {
  WATER: 'water',
  FERTILIZE: 'fertilize',
  WEED: 'weed',
  PRUNE: 'prune',
  PHOTO: 'photo'
}

/** 各动作的打卡冷却天数：浇水、施肥、除草每周 1 次，修剪每两周 1 次，拍照不限 */
const FX_COOLDOWN = {
  WATER: 7,
  FERTILIZE: 7,
  WEED: 7,
  PRUNE: 14
}

/** 解析记录时间（如「11月30日 08:10」），跨年时按上一年处理 */
function parseLogTime(text) {
  const match = /(\d{1,2})月(\d{1,2})日\s+(\d{1,2}):(\d{2})/.exec(text || '')
  if (!match) {
    return 0
  }
  const now = new Date()
  let time = new Date(
    now.getFullYear(),
    Number(match[1]) - 1,
    Number(match[2]),
    Number(match[3]),
    Number(match[4])
  ).getTime()
  // 解析结果明显晚于当前时间，说明是去年 12 月的记录
  if (time > now.getTime() + 86400000) {
    time = new Date(
      now.getFullYear() - 1,
      Number(match[1]) - 1,
      Number(match[2]),
      Number(match[3]),
      Number(match[4])
    ).getTime()
  }
  return time
}

Page({
  data: {
    user: null,
    treeKey: '',
    tree: null,
    logs: [],
    loading: true,
    actions: ACTIONS,
    // 当前播放的照料小动画：water / fertilize / weed / photo
    fx: '',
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

  /** 点击照料动作：先播放小动画，再打开记录弹层 */
  openLog(e) {
    const key = e.currentTarget.dataset.action
    const action = ACTIONS.find((item) => item.key === key)
    if (!action) {
      return
    }

    // 采摘需要成熟，其余动作按冷却天数打卡
    if (!this.canAct(key, action.name)) {
      return
    }

    const fx = FX_MAP[key] || ''
    if (!fx) {
      this.openSheet(action)
      return
    }

    // 连续点击时清掉上一次的定时器，避免弹层重复打开
    if (this._sheetTimer) {
      clearTimeout(this._sheetTimer)
    }
    this.setData({ fx })
    // 动画约 0.95 秒播完，再打开弹层，避免弹层把动画盖住
    this._sheetTimer = setTimeout(() => {
      this._sheetTimer = null
      this.setData({ fx: '' })
      this.openSheet(action)
    }, 950)
  },

  /** 打开记录弹层 */
  openSheet(action) {
    this.setData({
      showLog: true,
      currentAction: action,
      note: ''
    })
  },

  /**
   * 判断本次动作能否打卡
   * 采摘：必须到成熟阶段，且整棵树只能采一次
   * 其他：按 FX_COOLDOWN 的天数限制，避免一天内反复操作
   */
  canAct(key, name) {
    const tree = this.data.tree
    if (!tree) {
      return false
    }

    if (key === 'HARVEST') {
      if ((tree.stageIndex || 0) < 4) {
        wx.showToast({ title: '果树还没成熟，成熟后才能采摘', icon: 'none' })
        return false
      }
      const picked = this.data.logs.some((log) => log.action === 'HARVEST')
      if (picked) {
        wx.showToast({ title: '这棵树已经采摘过了', icon: 'none' })
        return false
      }
      return true
    }

    const gap = FX_COOLDOWN[key] || 0
    if (!gap) {
      return true
    }

    // 找出该动作最近一次打卡时间（timeText 形如 2026-11-30 08:10）
    let last = 0
    this.data.logs.forEach((log) => {
      if (log.action !== key) {
        return
      }
      const time = parseLogTime(log.timeText)
      if (time > last) {
        last = time
      }
    })
    if (!last) {
      return true
    }

    const passed = (Date.now() - last) / 86400000
    if (passed < gap) {
      const remain = Math.max(1, Math.ceil(gap - passed))
      wx.showToast({ title: `每 ${gap} 天可${name}一次，还需 ${remain} 天`, icon: 'none' })
      return false
    }
    return true
  },

  onUnload() {
    if (this._sheetTimer) {
      clearTimeout(this._sheetTimer)
      this._sheetTimer = null
    }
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

  /** 提交本次行动记录（打卡即可，无需上传图片） */
  async submitLog() {
    if (this.data.submitting || !this.data.currentAction) {
      return
    }
    const { user, treeKey, currentAction, note } = this.data
    this.setData({ submitting: true })
    wx.showLoading({ title: '正在记录…', mask: true })

    try {
      await new Promise((resolve, reject) => {
        wx.request({
          url: BASE_URL + '/api/tree/' + encodeURIComponent(treeKey) + '/log',
          method: 'POST',
          timeout: 10000,
          data: {
            userId: user.id,
            action: currentAction.key,
            content: note,
            images: []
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
