import React, { useEffect, useState } from 'react'
import {
  fetchProfile, listReports, generateReport, updateReportItem, finalizeReport, reopenReport,
} from '../api/data'
import SectionTitle from '../components/SectionTitle'
import Empty from '../components/Empty'
import Toast, { useToast } from '../components/Toast'
import Sheet from '../components/Sheet'

const RESULT_CYCLE = ['✓', '✗', '']
const STATUS_CN = { DRAFT: '初稿 · 待周五定稿', FINAL: '终稿 · 已锁定' }

/* ============ 听读背周报：周三初稿 / 周五终稿 ============ */
export default function Report({ role, profile }) {
  const [classId, setClassId] = useState(null)
  const [reports, setReports] = useState([])
  const [current, setCurrent] = useState(null)
  const [busy, setBusy] = useState(false)
  const [editing, setEditing] = useState(null) // { itemId, field }
  const [editValue, setEditValue] = useState('')
  const [summary, setSummary] = useState('')
  const { toast, show } = useToast()
  const canEdit = role === 'teacher' || role === 'admin' || role === 'assistant'

  const load = () => listReports(classId).then(setReports)
  useEffect(() => {
    fetchProfile().then(p => {
      const cid = p.classId || null
      if (cid) { setClassId(cid); loadFor(cid) }
    })
  }, [])

  async function loadFor(cid) {
    const list = await listReports(cid)
    setReports(list)
    if (list.length) setCurrent(list[0])
  }

  async function generate(refresh) {
    if (!classId) { show('err', '当前账号还没有可用的班级'); return }
    setBusy(true)
    try {
      const { data, error } = await generateReport({
        classId, title: '五上同步 · 本周听读背汇总', refresh,
      })
      if (error) { show('err', `生成失败：${error.message}`); return }
      setCurrent(data)
      await loadFor(classId)
      show('ok', refresh ? '已按本周数据刷新（手工改判保留）' : '已生成周三初稿')
    } finally { setBusy(false) }
  }

  async function patch(itemId, field, value) {
    if (!current) return
    const { data, error } = await updateReportItem(current.id, itemId, { [field]: value })
    if (error) { show('err', `保存失败：${error.message}`); return }
    setCurrent(data)
    await loadFor(classId)
    show('ok', '已保存改判')
  }

  function openEditor(item, field) {
    setEditing({ itemId: item.id, field })
    setEditValue(item[field] || '')
  }

  async function saveEditor() {
    const e = editing
    setEditing(null)
    if (!e) return
    await patch(e.itemId, e.field, editValue)
  }

  async function doFinalize() {
    if (!current) return
    const { data, error } = await finalizeReport(current.id, summary)
    if (error) { show('err', `定稿失败：${error.message}`); return }
    setCurrent(data)
    await loadFor(classId)
    show('ok', '已定稿，学生端可见全班汇总')
  }

  async function doReopen() {
    if (!current) return
    const { data, error } = await reopenReport(current.id)
    if (error) { show('err', `重新打开失败：${error.message}`); return }
    setCurrent(data)
    await loadFor(classId)
    show('ok', '已重新打开，操作已留痕')
  }

  const editable = canEdit && current?.status === 'DRAFT'

  return (
    <div>
      <Toast toast={toast} />
      <SectionTitle>听读背周报</SectionTitle>
      <div className="report-toolbar">
        <select value={current?.id || ''} onChange={e => setCurrent(reports.find(r => r.id === Number(e.target.value)))}>
          {reports.length === 0 && <option value="">暂无周报</option>}
          {reports.map(r => <option key={r.id} value={r.id}>{r.weekStart} ~ {r.weekEnd} · {STATUS_CN[r.status]}</option>)}
        </select>
        <div className="chips" style={{ marginTop: 8 }}>
          {canEdit && <button className="btn sm" disabled={busy} onClick={() => generate(false)}>生成周三初稿</button>}
          {canEdit && current?.status === 'DRAFT' && <button className="btn sm" disabled={busy} onClick={() => generate(true)}>刷新本周数据</button>}
          {canEdit && current?.status === 'DRAFT' && <button className="btn primary sm" onClick={doFinalize}>周五定稿</button>}
          {canEdit && current?.status === 'FINAL' && <button className="btn sm" onClick={doReopen}>重新打开</button>}
        </div>
      </div>

      {!current ? <Empty text="还没有周报，点「生成周三初稿」开始" /> : <div className="report" key={current.id}>
        <div className="report-head">
          <span className="right">{STATUS_CN[current.status]}</span>
          <div className="title">{current.title || '五上同步　周日下午 1:30 - 3:30'}</div>
          <div className="sub">听　｜　读（P51-57）　｜　背（PB Let's talk）</div>
          <div className="muted small" style={{ marginTop: 6 }}>
            {current.weekStart} ~ {current.weekEnd}
            {current.reopenCount > 0 ? ` · 已重新打开 ${current.reopenCount} 次` : ''}
          </div>
        </div>
        <table className="rtable">
          <thead><tr><th>姓名</th><th>听</th><th>读（P51-57）</th><th>背（PB Let's talk）</th></tr></thead>
          <tbody>
            {(current.items || []).map(item => {
              const cell = (field, noteField) => {
                const value = item[field]
                const note = item[noteField]
                return <>
                  <span
                    className={value === '✓' ? 'mark-s' : value === '✗' ? 'mark-x' : 'mark-none'}
                    onClick={() => editable && openEditor(item, field)}
                    title={editable ? '点击切换 ✓ / ✗ / 空' : ''}
                  >{value || '—'}</span>
                  {note ? <span className="note"> {note}</span> : null}
                  {editable && <button className="mini" style={{ marginLeft: 6 }} onClick={() => openEditor(item, noteField)}>改</button>}
                </>
              }
              return <tr key={item.id}>
                <td className="name">
                  {item.rankNo ? <span className="rank">{item.rankNo}</span> : null}
                  {item.studentName || `学生${item.studentId}`}
                  {editable && <button className="mini" style={{ marginLeft: 6 }}
                    onClick={() => openEditor(item, 'rankNo')}>圈号</button>}
                </td>
                <td>{cell('listenResult', 'listenNote')}</td>
                <td>{cell('readResult', 'readNote')}</td>
                <td>{cell('reciteResult', 'reciteNote')}</td>
              </tr>
            })}
          </tbody>
        </table>
      </div>}

      {current?.status === 'FINAL' && <div className="card" style={{ marginTop: 12 }}>
        <SectionTitle>本周总体评语</SectionTitle>
        <div className="muted small">{current.summary || '（未填写）'}</div>
        <div className="muted small" style={{ marginTop: 8 }}>定稿人：{current.finalByName || '老师'} · {current.finalAt || ''}</div>
      </div>}

      <Sheet
        open={!!editing}
        title={editing ? `修改：${editing.field}` : ''}
        placeholder={editing?.field?.includes('Result') ? '输入 ✓ / ✗ / 留空' : '输入内容'}
        confirmText="保存"
        onCancel={() => setEditing(null)}
        onConfirm={saveEditor}
        value={editValue}
        onValueChange={setEditValue}
      />
    </div>
  )
}
