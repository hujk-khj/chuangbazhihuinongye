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

/** 各动作的打卡冷却天数：按猕猴桃真实养护节奏设定
 *  浇水：生长季 5-7 天一次（高温期 3-5 天），取 5 天
 *  施肥：全年 4-5 次，生长季约每月一次，取 30 天
 *  除草：每 15 天清理一次树盘杂草
 *  修剪：每月疏枝一次
 */
const FX_COOLDOWN = {
  WATER: 5,
  FERTILIZE: 30,
  WEED: 15,
  PRUNE: 30
}

/** 真实养护节奏说明，展示在果树档案页 */
const CARE_RULES = [
  { key: 'WATER', name: '浇水', glyph: '水', theme: 'water', rule: '生长季每 5-7 天一次，高温干旱 3-5 天一次', gap: 5 },
  { key: 'FERTILIZE', name: '施肥', glyph: '肥', theme: 'fertilize', rule: '全年 4-5 次，生长季约每月一次', gap: 30 },
  { key: 'WEED', name: '除草', glyph: '草', theme: 'weed', rule: '每 15 天清理一次树盘杂草', gap: 15 },
  { key: 'PRUNE', name: '修剪', glyph: '剪', theme: 'prune', rule: '每月疏枝一次，冬季进行重剪', gap: 30 }
]

/** 成龄猕猴桃一年的物候循环：落叶 → 长叶 → 开花 → 结果 → 成熟 */
const GROW_CALENDAR = [
  { month: '11-2月', text: '落叶休眠' },
  { month: '3-4月', text: '萌芽长叶' },
  { month: '5-6月', text: '开花授粉' },
  { month: '6-9月', text: '果实膨大' },
  { month: '9-10月', text: '成熟采收' }
]

/** 每次照料后的反馈文案，让用户直观感受到果树在变化 */
const AFTER_TIPS = {
  WATER: '浇水完成，叶片更水润了',
  FERTILIZE: '施肥完成，树势更壮了',
  WEED: '除草完成，小猕更精神了',
  PRUNE: '修剪完成，树形更舒展了',
  PHOTO: '照片已存入成长记录',
  HARVEST: '采摘完成，硕果已收下'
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
    // 果树可视化成长：随浇水、施肥、除草、修剪逐步变高变亮
    growth: { scale: 1, saturate: 1, brightness: 1, vitality: 0, height: 28 },
    // 真实养护节奏与生长日历
    careSchedule: [],
    growCalendar: GROW_CALENDAR,
    // 农户上报的缺肥提醒，用户可在这里直接购买肥料
    fertilizerRequests: [],
    buyingId: 0,
    // 记录弹层
    showLog: false,
    currentAction: null,
    note: '',
    images: [],
    submitting: false,
    // 照料任务：每次照料自动同步农户端，农户 24 小时内回传现场视频
    careRequests: [],
    pendingCareCount: 0,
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
    this.startRefreshTimer()
  },

  onHide() {
    this.stopRefreshTimer()
  },

  /** 下拉刷新：立即拉取最新的委托与成长记录 */
  onPullDownRefresh() {
    this.loadDetail()
  },

  /**
   * 页面停留期间定时刷新
   * 农户上传视频完成委托后，用户端无需退出页面也能自动看到结果
   */
  startRefreshTimer() {
    this.stopRefreshTimer()
    this._refreshTimer = setInterval(() => this.loadDetail(true), 8000)
  },

  stopRefreshTimer() {
    if (this._refreshTimer) {
      clearInterval(this._refreshTimer)
      this._refreshTimer = null
    }
  },

  /** 加载果树详情与成长记录（silent=true 用于定时静默刷新，不弹错误提示） */
  loadDetail(silent) {
    const { user, treeKey } = this.data
    if (!user) {
      return
    }
    if (!treeKey) {
      this.setData({ loading: false })
      wx.showToast({ title: '果树信息缺失', icon: 'none' })
      return
    }
    if (!this.data.tree) {
      this.setData({ loading: true })
    }
    wx.request({
      url: BASE_URL + '/api/tree/' + encodeURIComponent(treeKey) + '?userId=' + user.id,
      method: 'GET',
      timeout: 10000,
      success: (res) => {
        if (res.statusCode === 200 && res.data && res.data.code === 0) {
          const tree = res.data.data
          this.setData({ tree, logs: tree.logs || [] })
          this.computeGrowth()
          this.computeSchedule()
        } else {
          if (!silent) {
            wx.showToast({ title: (res.data && res.data.message) || '果树加载失败', icon: 'none' })
          }
        }
      },
      fail: () => {
        if (!silent) {
          wx.showToast({ title: '网络异常，请稍后重试', icon: 'none' })
        }
      },
      complete: () => {
        this.setData({ loading: false })
        wx.stopPullDownRefresh()
      }
    })
    this.loadCareRequests()
    this.loadFertilizerRequests()
  },

  /** 统计某动作在成长记录里出现的次数 */
  countAction(action) {
    return (this.data.logs || []).reduce((sum, log) => sum + (log.action === action ? 1 : 0), 0)
  },

  /**
   * 根据累计照料次数计算果树形态
   * 浇水越多叶片越亮、越饱和；施肥让树势更壮（略放大）；除草修剪让树更精神
   */
  computeGrowth() {
    const water = this.countAction('WATER')
    const fert = this.countAction('FERTILIZE')
    const weed = this.countAction('WEED')
    const prune = this.countAction('PRUNE')
    const care = water + fert + weed + prune

    const vitality = Math.min(
      100,
      42 + Math.min(water, 4) * 9 + Math.min(fert, 3) * 10 + Math.min(weed, 2) * 6 + Math.min(prune, 2) * 7
    )
    // 每累计 1 次照料，树体放大 2%，最多比初始状态高出约 20%
    const scale = (0.94 + Math.min(care, 10) * 0.02).toFixed(2)
    const saturate = (0.92 + Math.min(water + fert, 8) * 0.07).toFixed(2)
    const brightness = (0.94 + Math.min(water + weed, 6) * 0.025).toFixed(2)
    const height = 28 + care * 2

    this.setData({ growth: { scale, saturate, brightness, vitality, height } })
  },

  /** 依据真实养护周期计算每种动作上次时间与下次建议 */
  computeSchedule() {
    const logs = this.data.logs || []
    const today = Date.now()
    const rows = CARE_RULES.map((rule) => {
      let last = 0
      logs.forEach((log) => {
        if (log.action !== rule.key) {
          return
        }
        const time = parseLogTime(log.timeText)
        if (time > last) {
          last = time
        }
      })

      if (!last) {
        return {
          key: rule.key,
          name: rule.name,
          glyph: rule.glyph,
          theme: rule.theme,
          rule: rule.rule,
          lastText: '还没有记录',
          status: 'due',
          statusText: '今天就可以' + rule.name
        }
      }

      const passed = Math.floor((today - last) / 86400000)
      const remain = rule.gap - passed
      if (remain <= 0) {
        return {
          key: rule.key,
          name: rule.name,
          glyph: rule.glyph,
          theme: rule.theme,
          rule: rule.rule,
          lastText: passed + ' 天前',
          status: 'due',
          statusText: '该' + rule.name + '了'
        }
      }
      return {
        key: rule.key,
        name: rule.name,
        glyph: rule.glyph,
        theme: rule.theme,
        rule: rule.rule,
        lastText: passed + ' 天前',
        status: remain <= 2 ? 'soon' : 'ok',
        statusText: remain <= 2 ? remain + ' 天后再' + rule.name : remain + ' 天后'
      }
    })
    this.setData({ careSchedule: rows })
  },

  /** 加载农户上报的缺肥提醒 */
  loadFertilizerRequests() {
    const { user, treeKey } = this.data
    if (!user || !treeKey) {
      return
    }
    wx.request({
      url: BASE_URL + '/api/tree/' + encodeURIComponent(treeKey) + '/fertilizer?userId=' + user.id,
      method: 'GET',
      timeout: 10000,
      success: (res) => {
        if (res.statusCode === 200 && res.data && res.data.code === 0) {
          this.setData({ fertilizerRequests: res.data.data || [] })
        }
      },
      fail: (err) => console.error('缺肥提醒加载失败：', err)
    })
  },

  /** 点击「去购买」：确认后模拟下单 */
  buyFertilizer(e) {
    const id = Number(e.currentTarget.dataset.id)
    const item = this.data.fertilizerRequests.find((row) => row.id === id)
    if (!item || item.purchased || this.data.buyingId) {
      return
    }
    wx.showModal({
      title: '购买肥料',
      content: `农户反馈这棵树${item.deficitType}，建议购买「${item.fertilizerName}」。确认下单吗？`,
      confirmText: '确认购买',
      confirmColor: '#1B4530',
      success: (res) => {
        if (res.confirm) {
          this.doPurchase(id)
        }
      }
    })
  },

  /** 提交购买：状态变为已购买，农户端同步可见 */
  doPurchase(id) {
    const { user } = this.data
    this.setData({ buyingId: id })
    wx.showLoading({ title: '正在下单…', mask: true })
    wx.request({
      url: BASE_URL + '/api/tree/fertilizer/' + id + '/purchase',
      method: 'POST',
      timeout: 10000,
      data: { userId: user.id },
      success: (res) => {
        wx.hideLoading()
        this.setData({ buyingId: 0 })
        if (res.statusCode === 200 && res.data && res.data.code === 0) {
          wx.showToast({ title: '已下单，农户将尽快施肥', icon: 'success' })
          this.loadFertilizerRequests()
          return
        }
        wx.showToast({ title: (res.data && res.data.message) || '下单失败', icon: 'none' })
      },
      fail: () => {
        wx.hideLoading()
        this.setData({ buyingId: 0 })
        wx.showToast({ title: '网络异常，请稍后重试', icon: 'none' })
      }
    })
  },

  /** 加载这棵树的照料委托列表（含农户回传的视频） */
  loadCareRequests() {
    const { user, treeKey } = this.data
    if (!user || !treeKey) {
      return
    }
    wx.request({
      url: BASE_URL + '/api/tree/' + encodeURIComponent(treeKey) + '/requests?userId=' + user.id,
      method: 'GET',
      timeout: 10000,
      success: (res) => {
        if (res.statusCode === 200 && res.data && res.data.code === 0) {
          const careRequests = res.data.data || []
          this.setData({
            careRequests,
            pendingCareCount: careRequests.filter((item) => !item.done).length
          })
        }
      },
      fail: (err) => console.error('照料任务加载失败：', err)
    })
  },

  /** 点击「同步农户」提示：说明任务已自动下发 */
  showSyncTip() {
    wx.showToast({ title: '每次照料会自动同步农户，24 小时内回传视频', icon: 'none' })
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
    this.stopRefreshTimer()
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

    let careTaskCreated = false
    try {
      const result = await new Promise((resolve, reject) => {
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
      careTaskCreated = !!(result && result.careTaskCreated)

      wx.hideLoading()
      this.setData({ showLog: false, submitting: false })
      // 照料已完成并自动同步农户端，农户需在 24 小时内回传现场视频
      wx.showToast({
        title: careTaskCreated ? '已同步农户 · 24小时内回传' : (AFTER_TIPS[currentAction.key] || '已记录'),
        icon: 'none'
      })
      this.loadDetail()
    } catch (err) {
      wx.hideLoading()
      this.setData({ submitting: false })
      wx.showToast({ title: typeof err === 'string' ? err : '记录失败', icon: 'none' })
    }
  }
})
