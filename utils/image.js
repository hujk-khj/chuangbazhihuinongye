/**
 * 图片工具（utils/image.js）
 *
 * 背景：微信新版基础库不再允许 <image> 直接加载 http 链接
 * （报错 12001：图片链接不再支持 HTTP 协议），而本地开发后端只有 http。
 * 解决思路：用 wx.request 以 arraybuffer 拉取图片，再转成 base64 data URI
 * 交给 <image> 渲染，开发者工具与真机都能正常显示。
 */

const { BASE_URL } = require('./config')

// 已转换过的图片缓存：url -> dataUrl，避免同一图片重复下载
const cache = {}

/** 根据后缀推断 MIME 类型 */
function mimeOf(url) {
  const clean = String(url).split('?')[0].toLowerCase()
  if (clean.endsWith('.png')) return 'image/png'
  if (clean.endsWith('.gif')) return 'image/gif'
  if (clean.endsWith('.webp')) return 'image/webp'
  return 'image/jpeg'
}

/**
 * 把 http 图片地址转换为 base64 data URI
 * 失败或地址为空时返回 ''（页面会显示印章占位）
 */
function toDataUrl(url) {
  if (!url) return Promise.resolve('')
  if (String(url).indexOf('data:') === 0) return Promise.resolve(url)
  if (cache[url] !== undefined) return Promise.resolve(cache[url])

  // 相对路径补全为完整地址
  const full = String(url).charAt(0) === '/' ? BASE_URL + url : url

  return new Promise((resolve) => {
    wx.request({
      url: full,
      method: 'GET',
      responseType: 'arraybuffer',
      timeout: 15000,
      success: (res) => {
        if (res.statusCode === 200 && res.data) {
          try {
            const dataUrl = 'data:' + mimeOf(full) + ';base64,' + wx.arrayBufferToBase64(res.data)
            cache[url] = dataUrl
            resolve(dataUrl)
            return
          } catch (e) {
            // 转换失败按无图处理
          }
        }
        cache[url] = ''
        resolve('')
      },
      fail: (err) => {
        console.error('图片转 base64 失败：', err)
        cache[url] = ''
        resolve('')
      }
    })
  })
}

module.exports = {
  toDataUrl
}
