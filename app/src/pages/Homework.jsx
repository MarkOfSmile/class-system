import React, { useEffect, useState } from 'react'
import { listHomework, createHomework } from '../api/data'
import Tag from '../components/Tag'
import Status from '../components/Status'
import Empty from '../components/Empty'
import SectionTitle from '../components/SectionTitle'
import Toast, { useToast } from '../components/Toast'

/* ============ 作业 ============ */
export default function Homework({ role, profile }) {
  const [items, setItems] = useState([])
  const [title, setTitle] = useState('')
  const [subject, setSubject] = useState('语文')
  const [content, setContent] = useState('')
  const [deadline, setDeadline] = useState('')
  const [busy, setBusy] = useState(false)
  const [formError, setFormError] = useState('')
  const { toast, show } = useToast()
  const canPublish = role === 'teacher' || role === 'admin'

  const load = () => listHomework().then(setItems)
  useEffect(() => { load() }, [])

  async function publish(e) {
    e.preventDefault()
    if (busy) return
    const cleanTitle = title.trim()
    // 校验必须给出明确提示，不能静默 return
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
        ownerName: profile?.display_name,
      })
      if (error) {
        setFormError(`发布失败：${error.message}`)
        show('err', `发布失败：${error.message}`)
        return
      }
      setTitle(''); setContent(''); setDeadline('')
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
          <div className="card-foot"><span className="muted small">{h.owner_name || '老师'}</span><Status s={h.status} /></div>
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
        <label>要求</label><textarea value={content} onChange={e => setContent(e.target.value)} placeholder="作业内容与要求" />
        <label>截止时间</label><input type="datetime-local" value={deadline} onChange={e => setDeadline(e.target.value)} />
        {formError && <div className="form-error">{formError}</div>}
        <button type="submit" className="primary" disabled={busy}>{busy ? '发布中…' : '发布作业'}</button>
      </form>}
    </div>
  )
}
