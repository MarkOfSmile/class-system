// 单端口演示服务：静态托管前端构建产物 + 把 /api 代理到本地 Java 后端。
// 用途：本地没有 Nginx 时，用一个端口模拟生产形态，便于对外暴露单一地址。
// 用法：node tools/serve.mjs <webRoot> <port>
import { createServer, request as httpRequest } from 'node:http'
import { readFile } from 'node:fs/promises'
import { extname, join, normalize } from 'node:path'

const ROOT = process.argv[2] || 'app/dist-server'
const PORT = Number(process.argv[3] || 4180)
const API_HOST = '127.0.0.1'
const API_PORT = 8080

const MIME = {
  '.html': 'text/html; charset=utf-8',
  '.js': 'text/javascript; charset=utf-8',
  '.css': 'text/css; charset=utf-8',
  '.json': 'application/json; charset=utf-8',
  '.svg': 'image/svg+xml',
  '.png': 'image/png',
  '.jpg': 'image/jpeg',
  '.ico': 'image/x-icon',
  '.woff2': 'font/woff2',
}

function proxy(req, res, pathname) {
  const upstream = httpRequest(
    { host: API_HOST, port: API_PORT, path: pathname + new URL(req.url, 'http://x').search, method: req.method, headers: req.headers },
    upstreamRes => {
      res.writeHead(upstreamRes.statusCode || 502, upstreamRes.headers)
      upstreamRes.pipe(res)
    },
  )
  upstream.on('error', () => {
    res.writeHead(502, { 'Content-Type': 'application/json; charset=utf-8' })
    res.end(JSON.stringify({ code: 502, message: '后端服务未启动', data: null }))
  })
  req.pipe(upstream)
}

const server = createServer(async (req, res) => {
  const { pathname } = new URL(req.url, 'http://localhost')
  if (pathname.startsWith('/api/')) return proxy(req, res, pathname)

  const relative = normalize(decodeURIComponent(pathname)).replace(/^(\.\.[/\\])+/, '')
  let file = join(ROOT, relative)
  if (relative === '/' || relative === '\\' || relative === '') file = join(ROOT, 'index.html')

  try {
    const body = await readFile(file)
    res.writeHead(200, { 'Content-Type': MIME[extname(file)] || 'application/octet-stream' })
    res.end(body)
  } catch {
    // 单页应用路由回退
    try {
      const body = await readFile(join(ROOT, 'index.html'))
      res.writeHead(200, { 'Content-Type': MIME['.html'] })
      res.end(body)
    } catch {
      res.writeHead(404, { 'Content-Type': 'text/plain; charset=utf-8' })
      res.end('not found')
    }
  }
})

server.listen(PORT, process.env.HOST || '127.0.0.1', () => {
  console.log(`serving ${ROOT} on http://${process.env.HOST || '127.0.0.1'}:${PORT} (api -> ${API_HOST}:${API_PORT})`)
})
