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
   */
  onScanTap() {
    wx.scanCode({
      // 允许从相册选择二维码
      onlyFromCamera: false,
      // 只识别二维码 / 条形码
      scanType: ['qrCode', 'barCode'],
      success: (res) => {
        // 开发阶段先弹窗展示扫描结果，便于调试
        wx.showModal({
          title: '扫码成功',
          content: '溯源码：' + res.result,
          showCancel: false
        })
        // TODO: 接入后端后，跳转到溯源详情页
        // wx.navigateTo({
        //   url: '/pages/trace/trace?code=' + encodeURIComponent(res.result)
        // })
      },
      fail: () => {
        // 用户取消扫码或识别失败时的轻提示
        wx.showToast({
          title: '未识别到溯源码',
          icon: 'none'
        })
      }
    })
  },

  /**
   * 点击底部功能入口
   * @param {Object} e 事件对象，e.currentTarget.dataset.key 区分入口
   */
  onEntryTap(e) {
    const key = e.currentTarget.dataset.key

    // 各入口对应的目标页面，接入后取消注释即可
    const routes = {
      farmer: '/pages/farmer/farmer', // 农户录入
      mine: '/pages/mine/mine',       // 我的
      about: '/pages/about/about'     // 关于我们
    }

    const url = routes[key]
    if (!url) return

    // TODO: 对应页面创建后替换为真实跳转
    // wx.navigateTo({ url })
    wx.showToast({
      title: '功能建设中',
      icon: 'none'
    })
  }
})
