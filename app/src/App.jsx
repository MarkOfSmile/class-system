import React, { useEffect, useState } from 'react'
import { cloud } from './api/cloud'
import { ensureProfile } from './api/data'
import Login from './components/Login'
import Shell from './components/Shell'

/* ============ 主应用：会话恢复、资料初始化、路由状态、登出 ============ */
export default function App() {
  const [session, setSession] = useState(null)
  const [profile, setProfile] = useState(null)
  const [checking, setChecking] = useState(true)
  const [page, setPage] = useState('home')
  const [error, setError] = useState('')

  // 启动时先处理 OAuth 回调（微信登录），再恢复会话
  useEffect(() => {
    ;(async () => {
      try {
        const url = new URL(location.href)
        let s = null
        if (url.searchParams.has('code')) {
          const provider = url.searchParams.get('provider')
          const handler = provider === 'wechat' ? cloud.auth.handleWechatWebCallback : cloud.auth.handleWorkBuddyCallback
          if (handler) {
            const r = await handler.call(cloud.auth)
            s = r.data || null
            for (const k of ['code', 'state', 'provider']) url.searchParams.delete(k)
            history.replaceState(null, '', url.pathname + url.search + url.hash)
          }
        }
        if (!s) { const r = await cloud.auth.getSession(); s = r.data || null }
        setSession(s)
      } catch (e) { setError(e.message || '登录状态恢复失败') }
      finally { setChecking(false) }
    })()
  }, [])

  useEffect(() => {
    if (!session) { setProfile(null); return }
    ensureProfile(session).then(setProfile).catch(e => setError(e.message))
  }, [session])

  const role = profile?.role || 'teacher'

  async function signOut() {
    await cloud.auth.signOut()
    setSession(null); setProfile(null); setPage('home')
  }

  if (checking) return <div className="center">加载中…</div>
  if (!session) return <><Login onDone={setSession} />{error && <div className="toast-err">{error}</div>}</>
  if (!profile) return <div className="center">初始化资料中…</div>

  return (
    <Shell role={role} profile={profile} page={page} setPage={setPage}
      session={session} onRole={r => setProfile({ ...profile, role: r })} onSignOut={signOut} error={error} />
  )
}
