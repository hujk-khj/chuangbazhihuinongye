// 页面：扫码溯源首页（pages/index/index.js）
// 页面只保留「进入商城」入口，扫码溯源在商城页内完成

Page({
  data: {
    // 溯源流程环节（仅用于首页展示）
    stages: ['种植', '施肥', '采摘', '包装', '销售']
  },

  /** 点击“进入商城”：跳转商品列表页 */
  onShopTap() {
    wx.navigateTo({
      url: '/pages/shop/shop'
    })
  },

  /** 点击右上角“我的”：进入账号与记录页 */
  onMineTap() {
    wx.navigateTo({
      url: '/pages/mine/mine'
    })
  },

  /** 点击果树领养卡片：进入我的果园 */
  onOrchardTap() {
    wx.navigateTo({
      url: '/pages/tree/tree'
    })
  },

  /** 点击预约卡片：进入线下入园采摘预约 */
  onBookingTap() {
    wx.navigateTo({
      url: '/pages/booking/booking'
    })
  }
})
