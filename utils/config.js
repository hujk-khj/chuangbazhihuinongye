/**
 * 接口配置
 *
 * 地址选择规则：
 * - 微信开发者工具运行：使用 127.0.0.1。工具的“本机 IP”就是电脑本身，
 *   微信不允许请求与本机相同的局域网 IP，所以不能用电脑自身的 WLAN IP。
 * - 真机预览 / 体验版：使用电脑的局域网 IP（当前为 192.168.103.2），
 *   手机需与电脑处于同一 WiFi，且防火墙放行 8080 端口。
 *
 * 其他说明：
 * 1. 开发者工具需勾选「详情 → 本地设置 → 不校验合法域名」（project.private.config.json 已设 urlCheck=false）。
 * 2. 电脑 IP 变化后需同步修改 LAN_BASE_URL。
 * 3. 正式发布需在微信公众平台配置已备案的 HTTPS request 合法域名。
 */
const DEV_BASE_URL = 'http://127.0.0.1:8080'
// 当前 WLAN IPv4（2026-12-01 查询为 192.168.103.2）；换 WiFi 或重启路由后需重新查询并修改
const LAN_BASE_URL = 'http://192.168.103.2:8080'

/** 根据运行环境选择后端地址 */
function detectBaseUrl() {
  try {
    const info = typeof wx.getDeviceInfo === 'function'
      ? wx.getDeviceInfo()
      : wx.getSystemInfoSync()
    if (info && info.platform === 'devtools') {
      return DEV_BASE_URL
    }
  } catch (e) {
    // 获取环境信息失败时按真机处理
  }
  return LAN_BASE_URL
}

const BASE_URL = detectBaseUrl()

module.exports = {
  BASE_URL,
  DEV_BASE_URL,
  LAN_BASE_URL
}
