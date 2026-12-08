import React, { useEffect, useState } from 'react'
import { isToday } from '../utils/date'
import {
  listCheckinData, createCheckinTask, createCheckinRecord, correctPronunciation, rerecord,
} from '../api/data'
import Tag from '../components/Tag'
import Status from '../components/Status'
import Empty from '../components/Empty'
import SectionTitle from '../components/SectionTitle'
import Toast, { useToast } from '../components/Toast'
import Sheet from '../components/Sheet'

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
  const [formError, setFormError] = useState('')
  // pending: { kind: 'checkin' | 'correct' | 'rerecord', task?, record? }
  const [pending, setPending] = useState(null)
  const { toast, show } = useToast()
  const canCreate = role === 'teacher' || role === 'admin'

  const load = () => listCheckinData()
    .then(([t, r, c]) => { setTasks(t); setRecords(r); setCorrections(c) })
  useEffect(() => { load() }, [])

  async function createTask(e) {
    e.preventDefault()
    if (busy) return
    const cleanTitle = title.trim()
    if (!cleanTitle) {
      setFormError('请先填写任务名称，再点「创建任务」')
      show('err', '任务名称不能为空')
      return
    }
    setFormError('')
    setBusy(true)
    try {
      const { error } = await createCheckinTask({
        title: cleanTitle, taskType, submitType, ownerName: profile?.display_name,
      })
      if (error) {
        setFormError(`创建失败：${error.message}`)
        show('err', `创建失败：${error.message}`)
        return
      }
      setTitle('')
      show('ok', `已创建《${cleanTitle}》`)
      await load()
    } catch (err) {
      setFormError(`创建失败：${err.message || '未知错误'}`)
      show('err', '创建失败，请稍后重试')
    } finally {
      setBusy(false)
    }
  }

  async function confirmSheet(note) {
    const current = pending
    setPending(null)
    if (!current) return

    if (current.kind === 'checkin') {
      const { error } = await createCheckinRecord({ task: current.task, studentName: profile?.display_name, note })
      if (error) { show('err', `打卡失败：${error.message}`); return }
      show('ok', '打卡已提交')
      await load()
      return
    }

    if (current.kind === 'correct') {
      if (!note) { show('err', '请填写发音纠正内容'); return }
      const round = roundsFor(corrections, current.record.id)
      const { error } = await correctPronunciation({
        recordId: current.record.id, teacherName: profile?.display_name, tip: note, round,
      })
      if (error) { show('err', `提交失败：${error.message}`); return }
      show('ok', '发音纠正已提交')
      await load()
      return
    }

    if (current.kind === 'rerecord') {
      const { error } = await rerecord({ record: current.record, studentName: profile?.display_name, note })
      if (error) { show('err', `重录失败：${error.message}`); return }
      show('ok', '重录已提交')
      await load()
    }
  }

  const sheetConfig = {
    checkin: { title: '今日打卡说明', placeholder: '例如：已朗读第 3 课 2 遍（可留空）', confirmText: '提交打卡' },
    correct: { title: '发音纠正提示', placeholder: '例如：「上学」的「上」是第四声，再读一遍', confirmText: '提交纠正' },
    rerecord: { title: '重录说明', placeholder: '例如：按老师提示重录第 2 段（可留空）', confirmText: '提交重录' },
  }[pending?.kind] || {}

  const todayRecords = records.filter(r => isToday(r.checkin_date))
  const correctionsByRecord = groupCorrectionsByRecord(corrections)

  return (
    <div>
      <Toast toast={toast} />
      <SectionTitle>打卡任务</SectionTitle>
      {tasks.length === 0 ? <Empty text="暂无打卡任务" /> : tasks.map(t => {
        const done = todayRecords.filter(r => r.task_id === t.id).length
        return <div className="card" key={t.id}>
          <div className="card-head"><Tag g>{t.task_type}</Tag><span className="muted small">{t.cycle}</span></div>
          <div className="card-title">{t.title}</div>
          <div className="muted small">提交形式：{t.submit_type} · 今日已打卡 {done} 人</div>
          {role === 'student' && <button className="ghost" onClick={() => setPending({ kind: 'checkin', task: t })}>今日打卡</button>}
        </div>
      })}
      {canCreate && <form className="form-card" onSubmit={createTask} noValidate>
        <SectionTitle>新建打卡任务</SectionTitle>
        <label>任务名称</label>
        <input
          className={formError && !title.trim() ? 'invalid' : ''}
          value={title}
          onChange={e => { setTitle(e.target.value); if (formError) setFormError('') }}
          placeholder="例如：每日读课文打卡"
        />
        <label>类型</label>
        <div className="chips">{['听写打卡', '读课文打卡', '口算打卡', '自定义'].map(s => <button type="button" key={s} className={taskType === s ? 'on' : ''} onClick={() => setTaskType(s)}>{s}</button>)}</div>
        <label>提交形式</label>
        <div className="chips">{['图片', '语音', '图片+语音'].map(s => <button type="button" key={s} className={submitType === s ? 'on' : ''} onClick={() => setSubmitType(s)}>{s}</button>)}</div>
        {formError && <div className="form-error">{formError}</div>}
        <button type="submit" className="primary" disabled={busy}>{busy ? '创建中…' : '创建任务'}</button>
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
            {canCreate && (r.task_title || '').includes('读') && <button className="mini" onClick={() => setPending({ kind: 'correct', record: r })}>纠正发音</button>}
            {role === 'student' && cs.length > 0 && <button className="mini fill" onClick={() => setPending({ kind: 'rerecord', record: r })}>重新录制</button>}
          </div>
        </div>
      })}
      <Sheet
        open={!!pending}
        title={sheetConfig.title}
        placeholder={sheetConfig.placeholder}
        confirmText={sheetConfig.confirmText}
        onCancel={() => setPending(null)}
        onConfirm={confirmSheet}
      />
    </div>
  )
}
