import React from 'react'
import { ROLE_CN } from '../constants'
import SectionTitle from '../components/SectionTitle'

/* ============ 我的 ============ */
export default function Mine({ profile, onRole, onSignOut, session }) {
  return <div>
    <section className="hero mine-hero">
      <div className="mine-avatar">{profile.display_name?.[0] || 'U'}</div>
      <h2>{profile.display_name}</h2>
      <p>{profile.class_name} · {ROLE_CN[profile.role]}</p>
    </section>
    <SectionTitle>切换角色（体验用）</SectionTitle>
    <div className="chips role-chips">
      {Object.entries(ROLE_CN).map(([k, v]) => <button key={k} className={profile.role === k ? 'on' : ''} onClick={() => onRole(k)}>{v}</button>)}
    </div>
    <SectionTitle>账号信息</SectionTitle>
    <div className="card"><div className="kv"><span>登录账号</span><span className="muted">{session?.user?.username || session?.user?.name || '已登录'}</span></div>
      <div className="kv"><span>当前班级</span><span>{profile.class_name}</span></div></div>
    <button className="danger" onClick={onSignOut}>退出登录</button>
  </div>
}
