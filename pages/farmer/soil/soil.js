/**
 * 页面：土壤监测（pages/farmer/soil/soil.js）
 * 当前为硬件演示界面：湿度 / 温度 / 24 小时趋势均使用模拟数据，
 * 接入真实土壤传感器后可替换 loadReadings() 里的数据来源
 */
const PLOTS = [
  {
    id: 'A',
    name: '1号地',
    moisture: 62,
    temp: 18.6,
    battery: 86,
    signal: '良好',
    deviceId: 'SM-A-0246',
    sampling: '10 分钟'
  },
  {
    id: 'B',
    name: '2号地',
    moisture: 48,
    temp: 20.1,
    battery: 73,
    signal: '一般',
    deviceId: 'SM-B-0193',
    sampling: '10 分钟'
  },
  {
    id: 'C',
    name: '3号地',
    moisture: 76,
    temp: 17.8,
    battery: 91,
    signal: '良好',
    deviceId: 'SM-C-0311',
    sampling: '10 分钟'
  }
]

const MOISTURE_MIN = 45
const MOISTURE_MAX = 75
const TEMP_MIN = 10
const TEMP_MAX = 30

Page({
  data: {
    plots: PLOTS,
    activePlotId: PLOTS[0].id,
    plot: PLOTS[0],
    metric: 'moisture',
    history: [],
    stats: { max: 0, min: 0, avg: 0, unit: '%' },
    moistureState: 'normal',
    moistureStateText: '适宜',
    tempState: 'normal',
    tempStateText: '正常',
    tempPercent: 47,
    advice: '',
    updatedAt: '',
    moistureMin: MOISTURE_MIN,
    moistureMax: MOISTURE_MAX,
    tempMin: TEMP_MIN,
    tempMax: TEMP_MAX
  },

  onLoad() {
    this.applyPlot(PLOTS[0])
  },

  onReady() {
    this.renderTrend()
  },

  onShow() {
    this.setData({ updatedAt: this.nowText() })
  },

  onPullDownRefresh() {
    this.refreshReadings(false)
  },

  /** 把某个地块的数据铺到页面上 */
  applyPlot(plot) {
    const history = this.buildHistory(plot)
    this.setData({
      plot,
      history,
      updatedAt: this.nowText()
    })
    this.updateDerived(history)
    this.renderTrend()
  },

  /** 根据当前地块生成 24 小时演示数据 */
  buildHistory(plot) {
    const points = []
    for (let hour = 0; hour < 24; hour += 1) {
      const moisture = plot.moisture
        + Math.sin(((hour - 8) / 24) * Math.PI * 2) * 5
        + Math.sin(hour / 3) * 1.2
      const temp = plot.temp
        + Math.sin(((hour - 9) / 24) * Math.PI * 2) * 4.5
        + Math.sin(hour / 2.4) * 0.4
      points.push({
        hour,
        moisture: Math.round(moisture),
        temp: Math.round(temp * 10) / 10
      })
    }
    return points
  },

  /** 计算状态、趋势统计和灌溉建议 */
  updateDerived(history) {
    const plot = this.data.plot
    const metric = this.data.metric
    const values = history.map((item) => (metric === 'moisture' ? item.moisture : item.temp))
    const max = Math.max.apply(null, values)
    const min = Math.min.apply(null, values)
    const avg = values.reduce((sum, value) => sum + value, 0) / values.length

    let moistureState = 'normal'
    let moistureStateText = '适宜'
    if (plot.moisture < MOISTURE_MIN) {
      moistureState = 'dry'
      moistureStateText = '偏干'
    } else if (plot.moisture > MOISTURE_MAX) {
      moistureState = 'wet'
      moistureStateText = '偏湿'
    }

    let tempState = 'normal'
    let tempStateText = '正常'
    if (plot.temp < TEMP_MIN) {
      tempState = 'low'
      tempStateText = '偏低'
    } else if (plot.temp > TEMP_MAX) {
      tempState = 'high'
      tempStateText = '偏高'
    }

    let advice = '墒情适宜，暂时无需灌溉；建议 2 小时后复查一次。'
    if (plot.moisture < MOISTURE_MIN) {
      advice = '土壤偏干，建议今天傍晚滴灌 20-30 分钟，随后复查湿度。'
    } else if (plot.moisture > MOISTURE_MAX) {
      advice = '土壤湿度偏高，建议暂停灌溉并检查排水，避免根系缺氧。'
    }
    if (plot.temp < TEMP_MIN) {
      advice += ' 地温偏低，可适当覆盖保温。'
    } else if (plot.temp > TEMP_MAX) {
      advice += ' 地温偏高，建议避开正午浇水。'
    }

    this.setData({
      stats: {
        max: metric === 'moisture' ? Math.round(max) : Math.round(max * 10) / 10,
        min: metric === 'moisture' ? Math.round(min) : Math.round(min * 10) / 10,
        avg: metric === 'moisture' ? Math.round(avg) : Math.round(avg * 10) / 10,
        unit: metric === 'moisture' ? '%' : '°C'
      },
      moistureState,
      moistureStateText,
      tempState,
      tempStateText,
      tempPercent: Math.max(0, Math.min(100, Math.round((plot.temp / 40) * 100))),
      advice
    })
  },

  /** 切换地块 */
  onPlotTap(e) {
    const id = e.currentTarget.dataset.id
    if (id === this.data.activePlotId) {
      return
    }
    const plot = this.data.plots.find((item) => item.id === id)
    if (!plot) {
      return
    }
    this.setData({ activePlotId: id })
    this.applyPlot(plot)
  },

  /** 切换趋势指标 */
  onMetricTap(e) {
    const metric = e.currentTarget.dataset.metric
    if (metric === this.data.metric) {
      return
    }
    this.setData({ metric })
    this.updateDerived(this.data.history)
    this.renderTrend()
  },

  /** 刷新演示读数（真实接入后改为拉取传感器数据） */
  onRefresh() {
    this.refreshReadings(true)
  },

  refreshReadings(showToast) {
    const delta = Math.round((Math.random() * 4 - 2) * 10) / 10
    const plots = this.data.plots.map((item) => {
      if (item.id !== this.data.activePlotId) {
        return item
      }
      const moisture = Math.max(20, Math.min(95, Math.round(item.moisture + delta)))
      const temp = Math.round((item.temp + delta / 4) * 10) / 10
      return Object.assign({}, item, { moisture, temp })
    })
    const plot = plots.find((item) => item.id === this.data.activePlotId)
    const history = this.buildHistory(plot)
    this.setData({
      plots,
      plot,
      history,
      updatedAt: this.nowText()
    })
    this.updateDerived(history)
    this.renderTrend()
    if (showToast) {
      wx.showToast({ title: '已刷新演示数据', icon: 'none' })
    }
    wx.stopPullDownRefresh()
  },

  /** 绑定新传感器 */
  onBindDevice() {
    wx.showModal({
      title: '绑定土壤传感器',
      content: '当前为演示界面。接入真实传感器后，填写设备编号即可同步土壤湿度与温度数据。',
      showCancel: false,
      confirmText: '知道了',
      confirmColor: '#1B4530'
    })
  },

  /** 延后一点绘制，确保 canvas 已完成布局 */
  renderTrend() {
    setTimeout(() => this.drawTrend(), 60)
  },

  /** 绘制 24 小时趋势折线图 */
  drawTrend() {
    const history = this.data.history
    if (!history.length) {
      return
    }
    const metric = this.data.metric
    const isMoisture = metric === 'moisture'
    const values = history.map((item) => (isMoisture ? item.moisture : item.temp))

    const system = wx.getSystemInfoSync()
    const ratio = system.windowWidth / 750
    const width = 634 * ratio
    const height = 280 * ratio
    const padLeft = 16 * ratio
    const padRight = 16 * ratio
    const padTop = 22 * ratio
    const padBottom = 30 * ratio
    const plotWidth = width - padLeft - padRight
    const plotHeight = height - padTop - padBottom

    let max = Math.max.apply(null, values)
    let min = Math.min.apply(null, values)
    const span = max - min || 1
    max += span * 0.2
    min -= span * 0.2

    const xOf = (index) => padLeft + (plotWidth * index) / (values.length - 1)
    const yOf = (value) => padTop + plotHeight * (1 - (value - min) / (max - min))

    const ctx = wx.createCanvasContext('trend', this)
    ctx.clearRect(0, 0, width, height)

    // 横向网格
    ctx.setLineWidth(1)
    ctx.setStrokeStyle('#EFE8D6')
    for (let i = 0; i < 4; i += 1) {
      const y = padTop + (plotHeight * i) / 3
      ctx.beginPath()
      ctx.moveTo(padLeft, y)
      ctx.lineTo(width - padRight, y)
      ctx.stroke()
    }

    // 面积渐变
    const gradient = ctx.createLinearGradient(0, padTop, 0, padTop + plotHeight)
    if (isMoisture) {
      gradient.addColorStop(0, 'rgba(62, 115, 154, 0.24)')
      gradient.addColorStop(1, 'rgba(62, 115, 154, 0.02)')
    } else {
      gradient.addColorStop(0, 'rgba(192, 128, 63, 0.24)')
      gradient.addColorStop(1, 'rgba(192, 128, 63, 0.02)')
    }
    ctx.beginPath()
    ctx.moveTo(xOf(0), yOf(values[0]))
    values.forEach((value, index) => {
      ctx.lineTo(xOf(index), yOf(value))
    })
    ctx.lineTo(width - padRight, padTop + plotHeight)
    ctx.lineTo(padLeft, padTop + plotHeight)
    ctx.closePath()
    ctx.setFillStyle(gradient)
    ctx.fill()

    // 折线
    ctx.beginPath()
    ctx.moveTo(xOf(0), yOf(values[0]))
    values.forEach((value, index) => {
      ctx.lineTo(xOf(index), yOf(value))
    })
    ctx.setStrokeStyle(isMoisture ? '#3E739A' : '#C0803F')
    ctx.setLineWidth(2.4 * ratio)
    ctx.setLineCap('round')
    ctx.setLineJoin('round')
    ctx.stroke()

    // 关键点
    ctx.setFillStyle(isMoisture ? '#3E739A' : '#C0803F')
    for (let i = 0; i < values.length; i += 6) {
      ctx.beginPath()
      ctx.arc(xOf(i), yOf(values[i]), 2.6 * ratio, 0, Math.PI * 2)
      ctx.fill()
    }

    // 横向时间刻度
    ctx.setFillStyle('#A9A691')
    ctx.setFontSize(17 * ratio)
    ctx.setTextAlign('center')
    const ticks = [0, 6, 12, 18, 23]
    ticks.forEach((hour) => {
      ctx.fillText(hour + '时', xOf(hour), height - 8 * ratio)
    })

    ctx.draw()
  },

  nowText() {
    const now = new Date()
    const pad = (n) => (n < 10 ? '0' + n : '' + n)
    return pad(now.getHours()) + ':' + pad(now.getMinutes())
  }
})
