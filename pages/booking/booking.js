/**
 * 页面：预约采摘（pages/booking/booking.js）
 * 功能：选择日期 / 时段 / 人数 / 果树，提交线下入园预约；查看并取消我的预约
 */
const { BASE_URL } = require('../../utils/config')
const { getAppUser } = require('../../utils/auth')

Page({
  data: {
    user: null,
    loading: true,
    submitting: false,
    error: '',

    days: [],
    selectedDate: '',
    selectedDay: null,
    selectedSlot: '10:00',
    selectedSlotLabel: '10:00-12:00',
    slots: [
      { key: '10:00', label: '10:00-12:00' },
      { key: '12:00', label: '12:00-14:00' },
      { key: '14:00', label: '14:00-16:00' },
      { key: '16:00', label: '16:00-18:00' },
      { key: '18:00', label: '18:00-20:00' }
    ],

    partySize: 1,
    maxParty: 6,

    trees: [],
    treeOptions: ['园区统一安排'],
    treeIndex: 0,

    bookings: []
  },

  onShow() {
    const user = getAppUser()
    if (!user) {
      wx.reLaunch({ url: '/pages/login/login' })
      return
    }
    this.setData({ user })
    this.loadOptions()
    this.loadMine()
    this.loadTrees()
  },

  /** 未来 14 天余量 */
  loadOptions() {
    this.setData({ loading: true, error: '' })
    wx.request({
      url: BASE_URL + '/api/pick/options',
      method: 'GET',
      timeout: 10000,
      success: (res) => {
        if (res.statusCode === 200 && res.data && res.data.code === 0) {
          const days = res.data.data || []
          const current = days.find((item) => item.date === this.data.selectedDate)
          const target = (current && !current.full && !current.closed)
            ? current
            : days.find((item) => !item.full && !item.closed)
          if (target) {
            const slot = this.data.selectedSlot || '10:00'
            this.setData({
              days,
              selectedDate: target.date,
              selectedDay: target,
              selectedSlot: slot,
              selectedSlotLabel: this.slotLabel(slot)
            })
            this.syncPartyLimit()
          } else {
            this.setData({ days, selectedDate: '', selectedDay: null })
          }
        } else {
          this.setData({ error: (res.data && res.data.message) || '预约日期加载失败' })
        }
      },
      fail: () => this.setData({ error: '网络异常，请检查后端服务是否启动' }),
      complete: () => this.setData({ loading: false })
    })
  },

  /** 我的预约 */
  loadMine() {
    const user = this.data.user
    if (!user) return
    wx.request({
      url: BASE_URL + '/api/pick/mine?userId=' + user.id,
      method: 'GET',
      timeout: 10000,
      success: (res) => {
        if (res.statusCode === 200 && res.data && res.data.code === 0) {
          this.setData({ bookings: res.data.data || [] })
        }
      }
    })
  },

  /** 我的果树，用于选择预约果树 */
  loadTrees() {
    const user = this.data.user
    if (!user) return
    wx.request({
      url: BASE_URL + '/api/tree/list?userId=' + user.id,
      method: 'GET',
      timeout: 10000,
      success: (res) => {
        if (res.statusCode === 200 && res.data && res.data.code === 0) {
          const trees = res.data.data || []
          this.setData({
            trees,
            treeOptions: ['园区统一安排'].concat(
              trees.map((tree) => tree.name + ' · ' + (tree.plotNo || '园区果树'))
            )
          })
        }
      }
    })
  },

  /** 选择日期 */
  onDateTap(e) {
    const date = e.currentTarget.dataset.date
    const day = this.data.days.find((item) => item.date === date)
    if (!day) return
    if (day.closed) {
      wx.showToast({ title: '当天闭园，请选择其他日期', icon: 'none' })
      return
    }
    if (day.full) {
      wx.showToast({ title: '当天已约满，请选择其他日期', icon: 'none' })
      return
    }
    this.setData({
      selectedDate: date,
      selectedDay: day,
      selectedSlotLabel: this.slotLabel(this.data.selectedSlot)
    })
    this.syncPartyLimit()
  },

  /** 选择时段 */
  onSlotTap(e) {
    const slot = e.currentTarget.dataset.slot
    const day = this.data.selectedDay
    if (!day) {
      wx.showToast({ title: '请先选择日期', icon: 'none' })
      return
    }
    if (day.totalLeft <= 0 || day.closed) {
      wx.showToast({ title: '当天已无法预约', icon: 'none' })
      return
    }
    this.setData({ selectedSlot: slot, selectedSlotLabel: this.slotLabel(slot) })
    this.syncPartyLimit()
  },

  /** 按当天余量限制人数 */
  syncPartyLimit() {
    const day = this.data.selectedDay
    if (!day) return
    const maxParty = Math.max(1, Math.min(6, day.totalLeft))
    const partySize = Math.min(this.data.partySize, maxParty)
    this.setData({ maxParty, partySize })
  },

  /** 时段开始时间对应的展示文案 */
  slotLabel(key) {
    const slot = this.data.slots.find((item) => item.key === key)
    return slot ? slot.label : '10:00-12:00'
  },

  onMinus() {
    if (this.data.partySize <= 1) return
    this.setData({ partySize: this.data.partySize - 1 })
  },

  onPlus() {
    if (this.data.partySize >= this.data.maxParty) {
      wx.showToast({ title: '当前时段最多还可约 ' + this.data.maxParty + ' 人', icon: 'none' })
      return
    }
    this.setData({ partySize: this.data.partySize + 1 })
  },

  onTreeChange(e) {
    this.setData({ treeIndex: Number(e.detail.value) })
  },

  /** 提交预约 */
  submit() {
    if (this.data.submitting) return
    const user = this.data.user
    const day = this.data.selectedDay
    if (!user) {
      wx.reLaunch({ url: '/pages/login/login' })
      return
    }
    if (!day || !this.data.selectedDate) {
      wx.showToast({ title: '请先选择入园日期', icon: 'none' })
      return
    }
    if (day.closed || day.full) {
      wx.showToast({ title: '当天已无法预约', icon: 'none' })
      return
    }
    const left = day.totalLeft
    if (left <= 0) {
      wx.showToast({ title: '当天已约满，请换一个日期', icon: 'none' })
      return
    }

    const tree = this.data.treeIndex > 0 ? this.data.trees[this.data.treeIndex - 1] : null
    this.setData({ submitting: true })
    wx.request({
      url: BASE_URL + '/api/pick/book',
      method: 'POST',
      timeout: 10000,
      data: {
        userId: user.id,
        username: user.username,
        visitDate: this.data.selectedDate,
        slot: this.data.selectedSlot,
        partySize: this.data.partySize,
        treeName: tree ? tree.name : ''
      },
      success: (res) => {
        if (res.statusCode === 200 && res.data && res.data.code === 0) {
          const booking = res.data.data
          wx.showModal({
            title: '预约成功',
            content: booking.dateText + ' ' + booking.weekdayText + '\n'
              + booking.slotText + ' · ' + booking.durationText + ' · ' + booking.partySize + ' 人\n'
              + '请按预约时段入园，出示本页面即可。',
            showCancel: false,
            confirmText: '知道了'
          })
          this.setData({ partySize: 1, treeIndex: 0 })
          this.loadOptions()
          this.loadMine()
        } else {
          wx.showToast({ title: (res.data && res.data.message) || '预约失败', icon: 'none' })
        }
      },
      fail: () => wx.showToast({ title: '网络异常，请稍后重试', icon: 'none' }),
      complete: () => this.setData({ submitting: false })
    })
  },

  /** 取消预约 */
  cancel(e) {
    const id = e.currentTarget.dataset.id
    if (!id) return
    wx.showModal({
      title: '取消预约',
      content: '取消后会释放名额，确定取消这次预约吗？',
      success: (res) => {
        if (!res.confirm) return
        wx.request({
          url: BASE_URL + '/api/pick/' + id + '/cancel?userId=' + this.data.user.id,
          method: 'POST',
          timeout: 10000,
          success: (result) => {
            if (result.statusCode === 200 && result.data && result.data.code === 0) {
              wx.showToast({ title: '已取消', icon: 'success' })
              this.loadOptions()
              this.loadMine()
            } else {
              wx.showToast({ title: (result.data && result.data.message) || '取消失败', icon: 'none' })
            }
          },
          fail: () => wx.showToast({ title: '网络异常，请稍后重试', icon: 'none' })
        })
      }
    })
  },

  retryLoad() {
    this.loadOptions()
    this.loadMine()
  }
})
