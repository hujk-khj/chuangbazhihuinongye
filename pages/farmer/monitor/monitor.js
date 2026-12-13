/**
 * 页面：果园监控（pages/farmer/monitor/monitor.js）
 * 当前为硬件演示界面：摄像头画面用场景插画模拟，
 * 接入真实摄像头后可把 live 区域替换为视频流（如 <live-player> 或 HLS 播放）
 */
const CAMERAS = [
  { id: 'cam-01', name: '1号地 · 东侧', area: '1号地', online: true },
  { id: 'cam-02', name: '2号地 · 中坡', area: '2号地', online: true },
  { id: 'cam-03', name: '大棚 · 北侧', area: '大棚', online: false }
]

const ALERTS = [
  {
    id: 'a1',
    level: 'warn',
    title: '叶片疑似蚜虫',
    desc: '2号地 · 中坡，建议到现场复核',
    time: '今天 09:12',
    cameraId: 'cam-02',
    cameraName: '2号地 · 中坡'
  },
  {
    id: 'a2',
    level: 'ok',
    title: '新梢长势正常',
    desc: '1号地 · 东侧，未发现明显虫害',
    time: '今天 08:40',
    cameraId: 'cam-01',
    cameraName: '1号地 · 东侧'
  },
  {
    id: 'a3',
    level: 'muted',
    title: '设备离线',
    desc: '大棚 · 北侧，请检查电源与网络',
    time: '昨天 18:30',
    cameraId: 'cam-03',
    cameraName: '大棚 · 北侧'
  }
]

Page({
  data: {
    cameras: CAMERAS,
    activeCameraId: CAMERAS[0].id,
    activeCamera: CAMERAS[0],
    trees: [0, 1, 2, 3, 4, 5],
    clock: '',
    recording: false,
    scanning: false,
    scanResult: {
      hasPest: false,
      title: '今日巡检：未发现明显虫害',
      sub: '演示识别 · 覆盖 3 个地块 · 09:20 更新'
    },
    alerts: ALERTS,
    snapshots: [
      { id: 's1', time: '08:30', label: '晨光' },
      { id: 's2', time: '10:00', label: '上午' },
      { id: 's3', time: '12:30', label: '正午' },
      { id: 's4', time: '16:40', label: '午后' }
    ]
  },

  onLoad() {
    this.updateClock()
    this._clockTimer = setInterval(() => this.updateClock(), 1000)
  },

  onShow() {
    this.updateClock()
    if (!this._clockTimer) {
      this._clockTimer = setInterval(() => this.updateClock(), 1000)
    }
  },

  onHide() {
    this.stopClock()
  },

  onUnload() {
    this.stopClock()
    if (this._scanTimer) {
      clearTimeout(this._scanTimer)
      this._scanTimer = null
    }
  },

  updateClock() {
    const now = new Date()
    const pad = (n) => (n < 10 ? '0' + n : '' + n)
    this.setData({
      clock: pad(now.getHours()) + ':' + pad(now.getMinutes()) + ':' + pad(now.getSeconds())
    })
  },

  stopClock() {
    if (this._clockTimer) {
      clearInterval(this._clockTimer)
      this._clockTimer = null
    }
  },

  /** 切换摄像头 */
  onCameraTap(e) {
    const id = e.currentTarget.dataset.id
    const camera = this.data.cameras.find((item) => item.id === id)
    if (!camera) {
      return
    }
    this.setData({
      activeCameraId: camera.id,
      activeCamera: camera,
      recording: false
    })
    if (!camera.online) {
      wx.showToast({ title: '该设备当前离线', icon: 'none' })
    }
  },

  /** 抓拍：演示版把当前时间加入今日抓拍 */
  onSnapshot() {
    if (!this.data.activeCamera.online) {
      wx.showToast({ title: '设备离线，无法抓拍', icon: 'none' })
      return
    }
    const now = new Date()
    const pad = (n) => (n < 10 ? '0' + n : '' + n)
    const time = pad(now.getHours()) + ':' + pad(now.getMinutes())
    const list = [{
      id: 's' + Date.now(),
      time,
      label: this.data.activeCamera.area
    }].concat(this.data.snapshots).slice(0, 6)
    this.setData({ snapshots: list })
    wx.showToast({ title: '已抓拍（演示）', icon: 'success' })
  },

  /** 录像开关（演示） */
  onRecord() {
    if (!this.data.activeCamera.online) {
      wx.showToast({ title: '设备离线，无法录像', icon: 'none' })
      return
    }
    const recording = !this.data.recording
    this.setData({ recording })
    wx.showToast({
      title: recording ? '开始录像（演示）' : '已停止录像（演示）',
      icon: 'none'
    })
  },

  /** 云台控制占位 */
  onPtz() {
    wx.showToast({ title: '云台控制将在接入设备后开放', icon: 'none' })
  },

  /** 添加 / 绑定摄像头 */
  onAddDevice() {
    wx.showModal({
      title: '接入监控设备',
      content: '当前为演示界面。接入真实摄像头后，填写设备序列号即可在这里实时查看果园画面。',
      showCancel: false,
      confirmText: '知道了',
      confirmColor: '#1B4530'
    })
  },

  /** 虫情识别：演示版在安全 / 疑似虫害之间切换 */
  onScan() {
    if (this.data.scanning) {
      return
    }
    this.setData({ scanning: true })
    this._scanTimer = setTimeout(() => {
      const next = !this.data.scanResult.hasPest
      this.setData({
        scanning: false,
        scanResult: next
          ? {
              hasPest: true,
              title: '发现 1 处疑似虫害',
              sub: '2号地 · 叶片卷曲，建议现场复核'
            }
          : {
              hasPest: false,
              title: '今日巡检：未发现明显虫害',
              sub: '演示识别 · 覆盖 3 个地块 · 刚刚更新'
            }
      })
      wx.showToast({
        title: next ? '发现疑似虫害，请复核' : '巡检完成，未见异常',
        icon: 'none'
      })
    }, 1600)
  },

  /** 告警点进去直接切到对应摄像头 */
  onAlertTap(e) {
    const cameraId = e.currentTarget.dataset.camera
    const camera = this.data.cameras.find((item) => item.id === cameraId)
    if (!camera) {
      return
    }
    this.setData({ activeCameraId: camera.id, activeCamera: camera })
    wx.pageScrollTo({ scrollTop: 0, duration: 300 })
  },

  onSnapshotTap() {
    wx.showToast({ title: '演示抓拍画面，接入设备后可查看原图', icon: 'none' })
  }
})
