import React, { useEffect, useState } from 'react'
import { ROLE_CN, WEEKDAYS } from '../constants'
import { fullDate, isToday } from '../utils/date'
import { listHomework, listCheckinRecordsDesc } from '../api/data'
import Tag from '../components/Tag'
import Empty from '../components/Empty'
import SectionTitle from '../components/SectionTitle'

/* ============ 首页 ============ */
export default function Home({ role, profile, setPage }) {
  const [homework, setHomework] = useState([])
  const [records, setRecords] = useState([])
  useEffect(() => {
    listHomework({ limit: 5 }).then(setHomework)
    listCheckinRecordsDesc({ limit: 30 }).then(setRecords)
  }, [])
  const todayCount = records.filter(r => isToday(r.checkin_date)).length
  const pending = homework.filter(h => h.status === 'active').length

  return (
    <div>
      <section className="hero">
        <div className="hero-top">{WEEKDAYS[new Date().getDay()]} · {fullDate(new Date())}</div>
        <h2>{profile.display_name}，你好</h2>
        <p>{profile.class_name} · {ROLE_CN[role]}</p>
        <div className="hero-stats">
          <div><b>{pending}</b><span>进行中作业</span></div>
          <div><b>{todayCount}</b><span>今日打卡</span></div>
          <div><b>{records.length}</b><span>累计记录</span></div>
        </div>
      </section>
      <SectionTitle>快捷入口</SectionTitle>
      <div className="quick-grid">
        {role !== 'student' && <button onClick={() => setPage('homework')}>布置作业</button>}
        <button onClick={() => setPage('checkin')}>打卡管理</button>
        {role !== 'student' && <button onClick={() => setPage('stats')}>每周统计</button>}
        <button onClick={() => setPage('mine')}>我的资料</button>
      </div>
      <SectionTitle>最近作业</SectionTitle>
      {homework.length === 0 ? <Empty text="还没有作业，去布置第一条吧" /> :
        homework.map(h => <div className="card" key={h.id}>
          <div className="card-head"><Tag>{h.subject}</Tag><span className="muted">{h.deadline || '未设截止'}</span></div>
          <div className="card-title">{h.title}</div>
          <div className="muted small">{h.content || '暂无说明'}</div>
        </div>)}
    </div>
  )
}
