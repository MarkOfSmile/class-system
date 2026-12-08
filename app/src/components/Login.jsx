import React, { useState } from 'react'
import { login } from '../api/data'

/* ============ 登录页：账号密码直接对接 Java 后端 ============ */
export default function Login({ onDone }) {
  const [username, setUsername] = useState('admin')
  const [password, setPassword] = useState('admin')
  const [err, setErr] = useState('')
  const [busy, setBusy] = useState(false)

  async function submit(e) {
    e.preventDefault()
    if (!username.trim() || !password) { setErr('请输入账号和密码'); return }
    setErr('')
    setBusy(true)
    try {
      onDone(await login({ username, password }))
    } catch (error) {
      setErr(error.message || '登录失败')
    } finally {
      setBusy(false)
    }
  }

  function quick(u, p) {
    setUsername(u)
    setPassword(p)
    setErr('')
  }

  return (
    <div className="login-page">
      <div className="login-hero">
        <div className="login-logo">班</div>
        <h1>班级小管家</h1>
        <p>作业 · 打卡 · 发音纠正，一个都不少</p>
      </div>
      <form className="login-card" onSubmit={submit}>
        <label>账号</label>
        <input value={username} onChange={e => setUsername(e.target.value)}
          placeholder="登录账号" autoComplete="username" />
        <label>密码</label>
        <input type="password" value={password} onChange={e => setPassword(e.target.value)}
          placeholder="登录密码" autoComplete="current-password" />
        {err && <div className="err">{err}</div>}
        <button className="primary" type="submit" disabled={busy}>{busy ? '登录中…' : '登录'}</button>
        <p className="tip">演示账号（点击填入）：</p>
        <div className="chips">
          <button type="button" onClick={() => quick('admin', 'admin')}>admin / admin</button>
          <button type="button" onClick={() => quick('teacher', '111111')}>teacher / 111111</button>
          <button type="button" onClick={() => quick('student', '111111')}>student / 111111</button>
        </div>
      </form>
    </div>
  )
}
