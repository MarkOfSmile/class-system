import React, { useEffect, useState } from 'react'
import { isToday } from '../utils/date'
import {
  listCheckinData, createCheckinTask, createCheckinRecord, correctPronunciation, rerecord,
  listTextbooks, listIssues, createIssue, deleteIssue, saveTranscript,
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
  const [textbooks, setTextbooks] = useState([])
  const [unitId, setUnitId] = useState('')
  const [audioId, setAudioId] = useState('')
  const [skill, setSkill] = useState('READ')
  // issuesByRecord: recordId -> [{ id, word, issueType, suggestion }]
  const [issuesByRecord, setIssuesByRecord] = useState({})
  const { toast, show } = useToast()
  const canCreate = role === 'teacher' || role === 'admin'
  const SKILLS = { LISTEN: '听', SPEAK: '说', READ: '读', WRITE: '写', RECITE: '背' }
  const ISSUE_CN = { MISREAD: '读错', MISSING: '漏词', EXTRA: '多词', PRONUNCIATION: '发音不准' }
  const [issueEditor, setIssueEditorState] = useState(null)
  const [issueWord, setIssueWord] = useState('')
  const [issueType, setIssueType] = useState('MISREAD')
  const [issueSuggestion, setIssueSuggestion] = useState('')

  const load = () => listCheckinData()
    .then(([t, r, c]) => {
      setTasks(t); setRecords(r); setCorrections(c)
      // 老师/助教加载每张录音的错词标注
      if (role === 'teacher' || role === 'admin' || role === 'assistant') {
        Promise.all(r.map(record => listIssues(record.id).then(list => [record.id, list])))
          .then(pairs => setIssuesByRecord(Object.fromEntries(pairs)))
      }
    })
  useEffect(() => {
    load()
    listTextbooks().then(setTextbooks)
  }, [])

  const units = textbooks.flatMap(b => (b.units || []).map(u => ({ ...u, bookName: b.name })))
  const audios = units.find(u => String(u.id) === String(unitId))?.audio || []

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
        skill: audioId ? skill : null,
        textbookAudioId: audioId ? Number(audioId) : null,
        pageRef: audios.find(a => String(a.id) === String(audioId))?.pageRef || null,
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

  function setIssueEditor(record) {
    setIssueEditorState(record)
    setIssueWord('')
    setIssueType('MISREAD')
    setIssueSuggestion('')
  }

  async function addIssue() {
    if (!issueEditor) return
    const word = issueWord.trim()
    if (!word) { show('err', '请填写错词'); return }
    const { error } = await createIssue(issueEditor.id, {
      word, issueType, suggestion: issueSuggestion.trim() || null,
    })
    if (error) { show('err', `标注失败：${error.message}`); return }
    setIssueEditorState(null)
    show('ok', `已标注「${word}」`)
    await load()
  }

  async function removeIssue(recordId, issueId) {
    const { error } = await deleteIssue(issueId)
    if (error) { show('err', `删除失败：${error.message}`); return }
    show('ok', '已删除标注')
    await load()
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
        <label>教材音频（可选）</label>
        <select value={unitId} onChange={e => { setUnitId(e.target.value); setAudioId('') }}>
          <option value="">不关联教材音频</option>
          {units.map(u => <option key={u.id} value={u.id}>{u.bookName} · {u.title}{u.pageRange ? `（${u.pageRange}）` : ''}</option>)}
        </select>
        {unitId && <>
          <label>选择音频</label>
          <select value={audioId} onChange={e => setAudioId(e.target.value)}>
            <option value="">请选择</option>
            {audios.map(a => <option key={a.id} value={a.id}>{a.title} · {SKILLS[a.skill] || a.skill}</option>)}
          </select>
          {audioId && <>
            <label>技能列（周报三列取听/读/背）</label>
            <div className="chips">{['LISTEN', 'READ', 'RECITE'].map(s => <button type="button" key={s} className={skill === s ? 'on' : ''} onClick={() => setSkill(s)}>{SKILLS[s]}</button>)}</div>
          </>}
        </>}
        {formError && <div className="form-error">{formError}</div>}
        <button type="submit" className="primary" disabled={busy}>{busy ? '创建中…' : '创建任务'}</button>
      </form>}
      <SectionTitle>打卡记录与发音纠正</SectionTitle>
      {records.length === 0 ? <Empty text="还没有打卡记录" /> : records.map(r => {
        const cs = correctionsByRecord[r.id] || []
        return <div className="card" key={r.id}>
          <div className="card-head"><Tag g>{r.task_title || '打卡'}</Tag><span className="muted small">{r.checkin_date} · 第 {r.round || 1} 轮</span></div>
          <div className="muted small">{r.student_name || r.owner_name}{r.note ? ' · ' + r.note : ''}</div>
          <div className="card-foot">
            <Status s={r.status} />
            {canCreate && <button className="mini" onClick={() => setIssueEditor(r)}>标注错词</button>}
            {canCreate && (r.task_title || '').includes('读') && <button className="mini" onClick={() => setPending({ kind: 'correct', record: r })}>纠正发音</button>}
            {role === 'student' && cs.length > 0 && <button className="mini fill" onClick={() => setPending({ kind: 'rerecord', record: r })}>重新录制</button>}
          </div>
          {(issuesByRecord[r.id] || []).length > 0 && <div className="issue-list">
            {issuesByRecord[r.id].map(issue => <div className="issue" key={issue.id}>
              <span className="issue-tag">{ISSUE_CN[issue.issueType] || '读错'}</span>
              <b>{issue.word}</b>{issue.suggestion ? ` · ${issue.suggestion}` : ''}
              {canCreate && <button className="mini" style={{ float: 'right' }} onClick={() => removeIssue(r.id, issue.id)}>删除</button>}
            </div>)}
          </div>}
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
      {issueEditor && <div className="sheet-mask" onClick={() => setIssueEditorState(null)}>
        <div className="sheet" onClick={e => e.stopPropagation()}>
          <div className="sheet-title">标注错词 · {issueEditor.student_name || '学生'}</div>
          <label>错词 / 片段</label>
          <input value={issueWord} onChange={e => setIssueWord(e.target.value)} placeholder="例如：leaves / Where" />
          {issueEditor.transcript && <>
            <label>从转写文本点选</label>
            <div className="chips">{(issueEditor.transcript.match(/[A-Za-z']+/g) || [])
              .filter((w, i, a) => a.indexOf(w) === i).slice(0, 15)
              .map(w => <button type="button" key={w} onClick={() => setIssueWord(w)}>{w}</button>)}</div>
          </>}
          <label>问题类型</label>
          <div className="chips">{Object.entries(ISSUE_CN).map(([k, v]) =>
            <button type="button" key={k} className={issueType === k ? 'on' : ''} onClick={() => setIssueType(k)}>{v}</button>)}</div>
          <label>纠正提示</label>
          <input value={issueSuggestion} onChange={e => setIssueSuggestion(e.target.value)} placeholder="例如：are 背成了 is" />
          <div className="sheet-actions">
            <button type="button" className="mini" onClick={() => setIssueEditorState(null)}>取消</button>
            <button type="button" className="mini fill" onClick={addIssue}>保存标注</button>
          </div>
        </div>
      </div>}
    </div>
  )
}
