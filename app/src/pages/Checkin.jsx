import React, { useEffect, useState } from 'react'
import { isToday } from '../utils/date'
import {
  listCheckinData, createCheckinTask, createCheckinRecord, correctPronunciation, rerecord,
} from '../api/data'
import Tag from '../components/Tag'
import Status from '../components/Status'
import Empty from '../components/Empty'
import SectionTitle from '../components/SectionTitle'

/* ============ 纯函数：纠正分组 ============ */
// 按 record_id 归组，供渲染时快速取用
export function groupCorrectionsByRecord(corrections) {
  return corrections.reduce((map, c) => {
    ;(map[c.record_id] || (map[c.record_id] = [])).push(c)
    return map
  }, {})
}

// 当前记录已纠正的轮数，作为下一轮序号
export function roundsFor(corrections, recordId) {
  return corrections.filter(c => c.record_id === recordId).length + 1
}

/* ============ 打卡 ============ */
export default function Checkin({ role, profile }) {
  const [tasks, setTasks] = useState([])
  const [records, setRecords] = useState([])
  const [corrections, setCorrections] = useState([])
  const [title, setTitle] = useState('')
  const [taskType, setTaskType] = useState('读课文打卡')
  const [submitType, setSubmitType] = useState('语音')
  const [busy, setBusy] = useState(false)
  const canCreate = role === 'teacher' || role === 'admin'

  const load = () => listCheckinData()
    .then(([t, r, c]) => { setTasks(t); setRecords(r); setCorrections(c) })
  useEffect(() => { load() }, [])

  async function createTask(e) {
    e.preventDefault()
    if (!title.trim()) return
    setBusy(true)
    const { error } = await createCheckinTask({
      title: title.trim(), taskType, submitType, ownerName: profile.display_name,
    })
    setBusy(false)
    if (error) { alert(error.message); return }
    setTitle(''); load()
  }

  async function doCheckin(task) {
    const note = prompt('打卡说明（可留空）：') || ''
    const { error } = await createCheckinRecord({ task, studentName: profile.display_name, note })
    if (error) { alert(error.message); return }
    load()
  }

  async function correct(record) {
    const tip = prompt('给学生的发音纠正提示：')
    if (!tip) return
    const round = roundsFor(corrections, record.id)
    const { error } = await correctPronunciation({
      recordId: record.id, teacherName: profile.display_name, tip, round,
    })
    if (error) { alert(error.message); return }
    load()
  }

  async function reRecord(record) {
    const note = prompt('重录说明（可留空）：') || ''
    const { error } = await rerecord({ record, studentName: profile.display_name, note })
    if (error) { alert(error.message); return }
    load()
  }

  const todayRecords = records.filter(r => isToday(r.checkin_date))
  const correctionsByRecord = groupCorrectionsByRecord(corrections)

  return (
    <div>
      <SectionTitle>打卡任务</SectionTitle>
      {tasks.length === 0 ? <Empty text="暂无打卡任务" /> : tasks.map(t => {
        const done = todayRecords.filter(r => r.task_id === t.id).length
        return <div className="card" key={t.id}>
          <div className="card-head"><Tag g>{t.task_type}</Tag><span className="muted small">{t.cycle}</span></div>
          <div className="card-title">{t.title}</div>
          <div className="muted small">提交形式：{t.submit_type} · 今日已打卡 {done} 人</div>
          {role === 'student' && <button className="ghost" onClick={() => doCheckin(t)}>今日打卡</button>}
        </div>
      })}
      {canCreate && <form className="form-card" onSubmit={createTask}>
        <SectionTitle>新建打卡任务</SectionTitle>
        <label>任务名称</label><input value={title} onChange={e => setTitle(e.target.value)} placeholder="例如：每日读课文打卡" />
        <label>类型</label>
        <div className="chips">{['听写打卡', '读课文打卡', '口算打卡', '自定义'].map(s => <button type="button" key={s} className={taskType === s ? 'on' : ''} onClick={() => setTaskType(s)}>{s}</button>)}</div>
        <label>提交形式</label>
        <div className="chips">{['图片', '语音', '图片+语音'].map(s => <button type="button" key={s} className={submitType === s ? 'on' : ''} onClick={() => setSubmitType(s)}>{s}</button>)}</div>
        <button className="primary" disabled={busy}>{busy ? '创建中…' : '创建任务'}</button>
      </form>}
      <SectionTitle>打卡记录与发音纠正</SectionTitle>
      {records.length === 0 ? <Empty text="还没有打卡记录" /> : records.map(r => {
        const cs = correctionsByRecord[r.id] || []
        return <div className="card" key={r.id}>
          <div className="card-head"><Tag g>{r.task_title || '打卡'}</Tag><span className="muted small">{r.checkin_date} · 第 {r.round || 1} 轮</span></div>
          <div className="muted small">{r.student_name || r.owner_name}{r.note ? ' · ' + r.note : ''}</div>
          {cs.map(c => <div className="correction" key={c.id}>{c.teacher_name}纠正（第{c.round}轮）：{c.tip}</div>)}
          <div className="card-foot">
            <Status s={r.status} />
            {canCreate && (r.task_title || '').includes('读') && <button className="mini" onClick={() => correct(r)}>纠正发音</button>}
            {role === 'student' && cs.length > 0 && <button className="mini fill" onClick={() => reRecord(r)}>重新录制</button>}
          </div>
        </div>
      })}
    </div>
  )
}
