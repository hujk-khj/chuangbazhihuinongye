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

/**
 * 把后端返回的图片地址转换成当前环境可访问的地址
 *
 * 背景：后台可能把图片存成 http://127.0.0.1:8080/image/xxx.jpg 这样的绝对地址，
 * 在开发者工具里能显示，但真机上 127.0.0.1 指向手机自己，图片就会变成空白。
 *
 * 规则：
 * 1. 127.0.0.1 / localhost 开头的地址，统一替换成当前环境的 BASE_URL；
 * 2. 以 / 开头的相对地址，补全为 BASE_URL + 路径；
 * 3. 其他 http(s) 外链原样返回。
 */
function resolveImageUrl(url) {
  if (!url) return ''
  const value = String(url).trim()
  if (!value) return ''

  if (/^https?:\/\/(127\.0\.0\.1|localhost)(:\d+)?\//i.test(value)) {
    return value.replace(/^https?:\/\/(127\.0\.0\.1|localhost)(:\d+)?/i, BASE_URL)
  }
  if (value.charAt(0) === '/') {
    return BASE_URL + value
  }
  return value
}

module.exports = {
  BASE_URL,
  DEV_BASE_URL,
  LAN_BASE_URL,
  resolveImageUrl
}
