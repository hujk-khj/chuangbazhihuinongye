// 页面：扫码溯源首页（pages/index/index.js）

Page({
  data: {
    // 溯源流程数据：种植 → 施肥管护 → 采摘分拣 → 质检 → 包装 → 物流销售
    steps: [
      { id: 1, name: '种植', en: 'PLANTING', desc: '优选品种，山地生态栽种' },
      { id: 2, name: '施肥管护', en: 'CARE', desc: '有机施肥，绿色病虫害管护' },
      { id: 3, name: '采摘分拣', en: 'HARVEST', desc: '人工采摘，按果径分级分拣' },
      { id: 4, name: '质检', en: 'INSPECTION', desc: '农残检测，品质合格方可入库' },
      { id: 5, name: '包装', en: 'PACKING', desc: '分级包装，逐箱赋码溯源' },
      { id: 6, name: '物流销售', en: 'LOGISTICS', desc: '冷链运输，直达消费者餐桌' }
    ]
  },

  /**
   * 点击“立即扫码”：调用微信扫一扫
   * 扫码结果会通过 console.log 输出到开发者工具终端（Console 面板）
   */
  onScanTap() {
    wx.scanCode({
      // 允许从相册选择二维码
      onlyFromCamera: false,
      // 识别二维码 / 条形码
      scanType: ['qrCode', 'barCode'],
      success: (res) => {
        // ---------- 扫码结果输出到终端 ----------
        console.log('========== 扫码成功 ==========')
        console.log('扫码内容 result：', res.result)
        console.log('码类型 scanType：', res.scanType)
        console.log('字符集 charSet：', res.charSet)
        console.log('原始数据 rawData：', res.rawData)
        console.log('完整返回对象：', res)
        console.log('==============================')

        // 扫码结果为空时给出提示
        if (!res.result) {
          wx.showToast({
            title: '未读取到溯源码内容',
            icon: 'none'
          })
          return
        }

        // 跳转到溯源详情页，由详情页请求后端接口并展示溯源信息
        wx.navigateTo({
          url: '/pages/trace/trace?key=' + encodeURIComponent(res.result)
        })
      },
      fail: (err) => {
        // ---------- 失败原因输出到终端 ----------
        console.error('========== 扫码失败 ==========')
        console.error('错误信息 errMsg：', err.errMsg)
        console.error('完整错误对象：', err)

        // 区分“用户主动取消”和“识别失败”
        const canceled = err.errMsg && err.errMsg.indexOf('cancel') > -1
        wx.showToast({
          title: canceled ? '已取消扫码' : '扫码失败，请重试',
          icon: 'none'
        })
      }
    })
  }
})
