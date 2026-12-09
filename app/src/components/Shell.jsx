import React, { useEffect, useMemo } from 'react'
import { ROLE_CN } from '../constants'
import Home from '../pages/Home'
import Homework from '../pages/Homework'
import Checkin from '../pages/Checkin'
import TextbookLibrary from '../pages/TextbookLibrary'
import Report from '../pages/Report'
import Stats from '../pages/Stats'
import AdminList from '../pages/AdminList'
import Mine from '../pages/Mine'

/* ============ 应用外壳：顶栏、页面路由、底部导航 ============ */
export default function Shell({ role, profile, page, setPage, session, onRole, onSignOut, error }) {
  const tabs = useMemo(() => ({
    admin: [['home', '首页'], ['homework', '作业'], ['textbooks', '教材'], ['checkin', '打卡'], ['reports', '周报'], ['classes', '班级'], ['users', '用户'], ['mine', '我的']],
    teacher: [['home', '首页'], ['homework', '作业'], ['textbooks', '教材'], ['checkin', '打卡'], ['reports', '周报'], ['stats', '统计'], ['mine', '我的']],
    assistant: [['home', '首页'], ['homework', '作业'], ['checkin', '打卡'], ['reports', '周报'], ['mine', '我的']],
    student: [['home', '首页'], ['homework', '作业'], ['checkin', '打卡'], ['reports', '周报'], ['mine', '我的']],
  })[role], [role])

  // 页面不在当前角色的导航里时回到首页（例如快捷入口跳到了没有权限的页）
  useEffect(() => { if (!tabs.find(t => t[0] === page)) setPage('home') }, [role, page])

  return (
    <div className="app">
      <header className="topbar">
        <div className="brand"><span className="brand-mark">班</span><span>班级小管家</span></div>
        <div className="top-right">
          <span className="role-chip">{ROLE_CN[role]}</span>
          <span className="user-name">{profile.display_name}</span>
        </div>
      </header>
      <main className="main">
        {error && <div className="err-banner">{error}</div>}
        {page === 'home' && <Home role={role} profile={profile} setPage={setPage} />}
        {page === 'homework' && <Homework role={role} profile={profile} />}
        {page === 'textbooks' && <TextbookLibrary role={role} />}
        {page === 'checkin' && <Checkin role={role} profile={profile} />}
        {page === 'reports' && <Report role={role} profile={profile} />}
        {page === 'stats' && <Stats />}
        {page === 'classes' && <AdminList kind="classes" />}
        {page === 'users' && <AdminList kind="users" />}
        {page === 'mine' && <Mine profile={profile} onRole={onRole} onSignOut={onSignOut} session={session} />}
      </main>
      <nav className="tabbar">
        {tabs.map(([k, label]) => (
          <button key={k} className={page === k ? 'on' : ''} onClick={() => setPage(k)}>{label}</button>
        ))}
      </nav>
    </div>
  )
}
