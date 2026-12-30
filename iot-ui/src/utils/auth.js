import Cookies from 'js-cookie'

const TokenKey = 'Admin-Token'

/**
 * cookie 公共属性。
 *
 * js-cookie 3.x 的默认 path 本来就是 '/'，这里显式写出来有两个原因：
 *   1. 意图明确，不依赖第三方库的默认值；
 *   2. set / remove 必须用完全相同的 path，否则 remove 会删到一个不存在的 cookie 上
 *      —— 一旦以后有人给 set 加了 path 却忘记同步 remove，就会出现「退出登录后 token 还在」。
 */
const COOKIE_OPTIONS = { path: '/' }

export function getToken() {
  return Cookies.get(TokenKey)
}

/**
 * 写入登录令牌（会话级 cookie）。
 *
 * 这里【故意不设 expires】：token 是会话态，关闭浏览器即失效。
 * 登录页那个勾选框是「记住密码」——只负责把账号密码回填到表单，
 * 不负责延长登录状态，所以不要按它来给这个 cookie 加有效期。
 * 若将来确实要做「保持登录」，应同时调整后端 token.expireTime，
 * 并保证两边的有效期一致，否则会出现「看着还在登录态、第一个请求就 401」。
 */
export function setToken(token) {
  return Cookies.set(TokenKey, token, COOKIE_OPTIONS)
}

export function removeToken() {
  return Cookies.remove(TokenKey, COOKIE_OPTIONS)
}
