/* ============ Java 后端 HTTP 客户端 ============ */
// 默认本机 8080；用 VITE_API_BASE='' 构建则走同源相对路径（Nginx 反代 /api 的场景）
const RAW_BASE = import.meta.env.VITE_API_BASE
const BASE = (RAW_BASE === undefined ? 'http://localhost:8080' : RAW_BASE).replace(/\/+$/, '')

const TOKEN_KEY = 'cb_token'

export function getToken() {
  return localStorage.getItem(TOKEN_KEY) || ''
}

export function setToken(token) {
  if (token) localStorage.setItem(TOKEN_KEY, token)
  else localStorage.removeItem(TOKEN_KEY)
}

export function clearToken() {
  localStorage.removeItem(TOKEN_KEY)
}

/**
 * 统一请求：自动带 Bearer token，解包 { code, message, data } 里的 data。
 * 非 2xx 时抛出 Error(message)，由调用方 catch。
 */
export async function request(path, { method = 'GET', body } = {}) {
  const headers = { Accept: 'application/json' }
  const token = getToken()
  if (token) headers.Authorization = `Bearer ${token}`
  if (body !== undefined) headers['Content-Type'] = 'application/json'

  let response
  try {
    response = await fetch(`${BASE}${path}`, {
      method,
      headers,
      body: body === undefined ? undefined : JSON.stringify(body),
    })
  } catch {
    throw new Error(`无法连接后端服务（${BASE}），请确认服务已启动`)
  }

  let payload = null
  try {
    payload = await response.json()
  } catch {
    // 后端返回非 JSON（例如网关错误页），保留 null
  }

  if (!response.ok) {
    const message = payload?.message || `请求失败（HTTP ${response.status}）`
    const error = new Error(message)
    error.status = response.status
    throw error
  }
  return payload?.data
}
