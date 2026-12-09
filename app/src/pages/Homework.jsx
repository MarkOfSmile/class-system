import React, { useEffect, useState } from 'react'
import { listHomework, createHomework, listTextbooks } from '../api/data'
import Tag from '../components/Tag'
import Status from '../components/Status'
import Empty from '../components/Empty'
import SectionTitle from '../components/SectionTitle'
import Toast, { useToast } from '../components/Toast'

const SKILLS = ['LISTEN', 'SPEAK', 'READ', 'WRITE', 'RECITE']
const SKILL_CN = { LISTEN: '听', SPEAK: '说', READ: '读', WRITE: '写', RECITE: '背' }

/* ============ 作业 ============ */
export default function Homework({ role, profile }) {
  const [items, setItems] = useState([])
  const [title, setTitle] = useState('')
  const [subject, setSubject] = useState('语文')
  const [content, setContent] = useState('')
  const [deadline, setDeadline] = useState('')
  const [skill, setSkill] = useState('READ')
  const [textbooks, setTextbooks] = useState([])
  const [unitId, setUnitId] = useState('')
  const [audioId, setAudioId] = useState('')
  const [busy, setBusy] = useState(false)
  const [formError, setFormError] = useState('')
  const { toast, show } = useToast()
  const canPublish = role === 'teacher' || role === 'admin'

  const load = () => listHomework().then(setItems)
  useEffect(() => {
    load()
    listTextbooks().then(setTextbooks)
  }, [])

  const units = textbooks.flatMap(b => (b.units || []).map(u => ({ ...u, bookName: b.name })))
  const audios = units.find(u => String(u.id) === String(unitId))?.audio || []

  async function publish(e) {
    e.preventDefault()
    if (busy) return
    const cleanTitle = title.trim()
    if (!cleanTitle) {
      setFormError('请先填写作业标题，再点「发布作业」')
      show('err', '作业标题不能为空')
      return
    }
    setFormError('')
    setBusy(true)
    try {
      const { error } = await createHomework({
        title: cleanTitle, subject, content, deadline,
        skill: audioId ? skill : null,
        textbookAudioId: audioId ? Number(audioId) : null,
      })
      if (error) {
        setFormError(`发布失败：${error.message}`)
        show('err', `发布失败：${error.message}`)
        return
      }
      setTitle(''); setContent(''); setDeadline(''); setAudioId(''); setUnitId('')
      show('ok', `已发布《${cleanTitle}》`)
      await load()
    } catch (err) {
      setFormError(`发布失败：${err.message || '未知错误'}`)
      show('err', '发布失败，请稍后重试')
    } finally {
      setBusy(false)
    }
  }

  return (
    <div>
      <Toast toast={toast} />
      <SectionTitle>作业列表</SectionTitle>
      {items.length === 0 ? <Empty text="暂无作业" /> : items.map(h => (
        <div className="card" key={h.id}>
          <div className="card-head"><Tag>{h.subject}</Tag><span className="muted small">{h.deadline || '不限时间'}</span></div>
          <div className="card-title">{h.title}</div>
          <div className="muted small">{h.content || '暂无说明'}</div>
          <div className="card-foot"><span className="muted small">{h.skill ? SKILL_CN[h.skill] + ' · ' : ''}{h.owner_name || '老师'}</span><Status s={h.status} /></div>
        </div>
      ))}
      {canPublish && <form className="form-card" onSubmit={publish} noValidate>
        <SectionTitle>发布新作业</SectionTitle>
        <label>标题</label>
        <input
          className={formError && !title.trim() ? 'invalid' : ''}
          value={title}
          onChange={e => { setTitle(e.target.value); if (formError) setFormError('') }}
          placeholder="例如：语文生字抄写"
        />
        <label>科目</label>
        <div className="chips">{['语文', '数学', '英语', '科学'].map(s => <button type="button" key={s} className={subject === s ? 'on' : ''} onClick={() => setSubject(s)}>{s}</button>)}</div>
        <label>教材音频（可选）</label>
        <select value={unitId} onChange={e => { setUnitId(e.target.value); setAudioId('') }}>
          <option value="">不关联教材音频</option>
          {units.map(u => <option key={u.id} value={u.id}>{u.bookName} · {u.title}{u.pageRange ? `（${u.pageRange}）` : ''}</option>)}
        </select>
        {unitId && <>
          <label>选择音频</label>
          <select value={audioId} onChange={e => setAudioId(e.target.value)}>
            <option value="">请选择</option>
            {audios.map(a => <option key={a.id} value={a.id}>{a.title} · {SKILL_CN[a.skill] || a.skill}{a.pageRef ? ` · ${a.pageRef}` : ''}</option>)}
          </select>
          {audioId && <>
            <label>任务类型（听说读写）</label>
            <div className="chips">{SKILLS.map(s => <button type="button" key={s} className={skill === s ? 'on' : ''} onClick={() => setSkill(s)}>{SKILL_CN[s]}</button>)}</div>
            {audios.find(a => String(a.id) === String(audioId))?.audioUrl && <audio
              controls
              src={audios.find(a => String(a.id) === String(audioId)).audioUrl}
              style={{ width: '100%', marginTop: 8 }}
            />}
          </>}
        </>}
        <label>要求</label><textarea value={content} onChange={e => setContent(e.target.value)} placeholder="作业内容与要求" />
        <label>截止时间</label><input type="datetime-local" value={deadline} onChange={e => setDeadline(e.target.value)} />
        {formError && <div className="form-error">{formError}</div>}
        <button type="submit" className="primary" disabled={busy}>{busy ? '发布中…' : '发布作业'}</button>
      </form>}
    </div>
  )
}
