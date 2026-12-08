import React, { useState } from 'react'
import { cloud } from '../api/cloud'

/* ============ 登录页 ============ */
export default function Login({ onDone }) {
  const [phone, setPhone] = useState('')
  const [code, setCode] = useState('')
  const [pending, setPending] = useState(null)
  const [err, setErr] = useState('')
  const [busy, setBusy] = useState(false)
  const [sent, setSent] = useState(false)

  async function sendCode() {
    setErr('')
    if (!/^1\d{10}$/.test(phone)) { setErr('请输入正确的 11 位手机号'); return }
    setBusy(true)
    const res = await cloud.auth.sendOtp({ phone })
    setBusy(false)
    if (res.error) { setErr(res.error.message); return }
    setPending({ phone, ...res.data })
    setSent(true)
  }

  async function submit(e) {
    e.preventDefault()
    setErr('')
    if (!pending) { setErr('请先获取验证码'); return }
    setBusy(true)
    const res = await cloud.auth.verifyOtp({
      phone: pending.phone, verificationId: pending.verificationId,
      isExistingUser: pending.isExistingUser, token: code,
    })
    setBusy(false)
    if (res.error) { setErr(res.error.message); return }
    onDone(res.data.session)
  }

  async function wechat() {
    setErr('')
    const res = await cloud.auth.signInWithOAuth({ provider: 'wechat', redirectTo: location.origin })
    if (res.error) { setErr(res.error.message); return }
    location.assign(res.data.url)
  }

  return (
    <div className="login-page">
      <div className="login-hero">
        <div className="login-logo">班</div>
        <h1>班级小管家</h1>
        <p>作业 · 打卡 · 发音纠正，一个都不少</p>
      </div>
      <form className="login-card" onSubmit={submit}>
        <label>手机号</label>
        <input value={phone} onChange={e => { setPhone(e.target.value); setSent(false) }} placeholder="11 位手机号" inputMode="numeric" />
        <label>验证码</label>
        <div className="code-row">
          <input value={code} onChange={e => setCode(e.target.value)} placeholder="验证码" inputMode="numeric" />
          <button type="button" className="code-btn" onClick={sendCode} disabled={busy}>{sent ? '重新获取' : '获取验证码'}</button>
        </div>
        {err && <div className="err">{err}</div>}
        <button className="primary" type="submit" disabled={busy}>{busy ? '请稍候…' : '登录 / 注册'}</button>
        <div className="divider"><span>或</span></div>
        <button type="button" className="wechat-btn" onClick={wechat}>微信登录</button>
        <p className="tip">首次登录默认为老师角色，可在「我的」中切换</p>
      </form>
    </div>
  )
}
