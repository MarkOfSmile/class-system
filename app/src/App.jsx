import React, { useEffect, useState } from 'react'
import { clearToken, getToken } from './api/http'
import { fetchProfile } from './api/data'
import Login from './components/Login'
import Shell from './components/Shell'

/* ============ 主应用：会话恢复、路由状态、登出 ============ */
export default function App() {
  const [profile, setProfile] = useState(null)
  const [checking, setChecking] = useState(true)
  const [page, setPage] = useState('home')
  const [error, setError] = useState('')

  // 启动时用本地 token 换取当前用户资料，token 失效则回到登录页
  useEffect(() => {
    ;(async () => {
      if (!getToken()) { setChecking(false); return }
      try {
        setProfile(await fetchProfile())
      } catch (e) {
        clearToken()
        setError(e.message || '登录状态已失效，请重新登录')
      } finally {
        setChecking(false)
      }
    })()
  }, [])

  const role = profile?.role || 'student'
  const session = { user: profile ? { name: profile.display_name, username: profile.username } : null }

  function signOut() {
    clearToken()
    setProfile(null)
    setPage('home')
    setError('')
  }

  if (checking) return <div className="center">加载中…</div>
  if (!profile) return <><Login onDone={setProfile} />{error && <div className="toast-err">{error}</div>}</>

  return (
    <Shell role={role} profile={profile} page={page} setPage={setPage}
      session={session} onRole={r => setProfile({ ...profile, role: r })} onSignOut={signOut} error={error} />
  )
}
