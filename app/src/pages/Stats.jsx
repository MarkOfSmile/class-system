import React, { useEffect, useState } from 'react'
import { AVATAR_COLORS } from '../constants'
import { weekRange } from '../utils/date'
import { listCheckinRecords } from '../api/data'
import Empty from '../components/Empty'
import SectionTitle from '../components/SectionTitle'

/* ============ 纯函数：每周统计聚合 ============ */
export function aggregateWeekly(records, { start, end }) {
  const weekly = records.filter(r => r.checkin_date >= start && r.checkin_date <= end)
  const byStudent = {}
  const byDay = {}
  weekly.forEach(r => {
    const who = r.student_name || r.owner_name || '未知'
    byStudent[who] = (byStudent[who] || 0) + 1
    byDay[r.checkin_date] = (byDay[r.checkin_date] || 0) + 1
  })
  const ranked = Object.entries(byStudent).sort((a, b) => b[1] - a[1])
  return { weekly, byDay, ranked }
}

/* ============ 每周统计 ============ */
export default function Stats() {
  const [records, setRecords] = useState([])
  useEffect(() => { listCheckinRecords().then(setRecords) }, [])
  const range = weekRange()
  const { weekly, byDay, ranked } = aggregateWeekly(records, range)

  return <div>
    <section className="hero stats-hero">
      <div className="hero-top">本周 · {range.label}</div>
      <h2>每周打卡统计</h2>
      <div className="hero-stats">
        <div><b>{weekly.length}</b><span>本周打卡人次</span></div>
        <div><b>{ranked.length}</b><span>参与学生</span></div>
        <div><b>{Object.keys(byDay).length}</b><span>打卡天数</span></div>
      </div>
    </section>
    <SectionTitle>每人打卡次数</SectionTitle>
    {ranked.length === 0 ? <Empty text="本周暂无打卡数据" /> : ranked.map(([name, n], i) => (
      <div className="rank-row" key={name}>
        <span className="rank-no" style={{ background: AVATAR_COLORS[i % AVATAR_COLORS.length] }}>{i + 1}</span>
        <span className="rank-name">{name}</span>
        <div className="bar"><i style={{ width: `${n / ranked[0][1] * 100}%` }} /></div>
        <b>{n}</b>
      </div>
    ))}
  </div>
}
