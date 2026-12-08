import React, { useEffect, useState } from 'react'
import { listHomework, createHomework } from '../api/data'
import Tag from '../components/Tag'
import Status from '../components/Status'
import Empty from '../components/Empty'
import SectionTitle from '../components/SectionTitle'

/* ============ 作业 ============ */
export default function Homework({ role, profile }) {
  const [items, setItems] = useState([])
  const [title, setTitle] = useState('')
  const [subject, setSubject] = useState('语文')
  const [content, setContent] = useState('')
  const [deadline, setDeadline] = useState('')
  const [busy, setBusy] = useState(false)
  const canPublish = role === 'teacher' || role === 'admin'

  const load = () => listHomework().then(setItems)
  useEffect(() => { load() }, [])

  async function publish(e) {
    e.preventDefault()
    if (!title.trim()) return
    setBusy(true)
    const { error } = await createHomework({
      title: title.trim(), subject, content, deadline,
      ownerName: profile.display_name,
    })
    setBusy(false)
    if (error) { alert(error.message); return }
    setTitle(''); setContent(''); setDeadline(''); load()
  }

  return (
    <div>
      <SectionTitle>作业列表</SectionTitle>
      {items.length === 0 ? <Empty text="暂无作业" /> : items.map(h => (
        <div className="card" key={h.id}>
          <div className="card-head"><Tag>{h.subject}</Tag><span className="muted small">{h.deadline || '不限时间'}</span></div>
          <div className="card-title">{h.title}</div>
          <div className="muted small">{h.content || '暂无说明'}</div>
          <div className="card-foot"><span className="muted small">{h.owner_name || '老师'}</span><Status s={h.status} /></div>
        </div>
      ))}
      {canPublish && <form className="form-card" onSubmit={publish}>
        <SectionTitle>发布新作业</SectionTitle>
        <label>标题</label><input value={title} onChange={e => setTitle(e.target.value)} placeholder="例如：语文生字抄写" />
        <label>科目</label>
        <div className="chips">{['语文', '数学', '英语', '科学'].map(s => <button type="button" key={s} className={subject === s ? 'on' : ''} onClick={() => setSubject(s)}>{s}</button>)}</div>
        <label>要求</label><textarea value={content} onChange={e => setContent(e.target.value)} placeholder="作业内容与要求" />
        <label>截止时间</label><input value={deadline} onChange={e => setDeadline(e.target.value)} placeholder="例如：今天 20:00" />
        <button className="primary" disabled={busy}>{busy ? '发布中…' : '发布作业'}</button>
      </form>}
    </div>
  )
}
