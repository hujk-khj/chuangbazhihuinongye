/**
 * 小程序账号本地存储工具
 * 登录成功后把账号信息存到本地，各页面通过这里读取当前用户
 */
const STORAGE_KEY = 'appUser'

/** 读取当前登录用户，未登录返回 null */
function getAppUser() {
  const user = wx.getStorageSync(STORAGE_KEY)
  return user && user.id ? user : null
}

/** 保存登录用户 */
function setAppUser(user) {
  wx.setStorageSync(STORAGE_KEY, {
    id: user.id,
    username: user.username,
    role: user.role === 'FARMER' ? 'FARMER' : 'USER'
  })
}

/** 当前账号是否为农户 */
function isFarmer() {
  const user = getAppUser()
  return !!(user && user.role === 'FARMER')
}

/** 退出登录 */
function clearAppUser() {
  wx.removeStorageSync(STORAGE_KEY)
}

/** 当前用户 id，未登录返回 null */
function getUserId() {
  const user = getAppUser()
  return user ? user.id : null
}

module.exports = {
  getAppUser,
  setAppUser,
  clearAppUser,
  getUserId,
  isFarmer
}
