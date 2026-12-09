import React, { useEffect, useState } from 'react'
import {
  listTextbooks, createTextbook, createUnit, createAudio, uploadAudio,
} from '../api/data'
import SectionTitle from '../components/SectionTitle'
import Empty from '../components/Empty'
import Toast, { useToast } from '../components/Toast'
import Sheet from '../components/Sheet'

const SKILLS = { LISTEN: '听', SPEAK: '说', READ: '读', WRITE: '写', RECITE: '背' }

/* ============ 教材库：教材 → 单元 → 音频 ============ */
export default function TextbookLibrary({ role }) {
  const [books, setBooks] = useState([])
  const [bookId, setBookId] = useState(null)
  const [unitId, setUnitId] = useState(null)
  const [sheet, setSheet] = useState(null)
  const [sheetValue, setSheetValue] = useState('')
  const [busy, setBusy] = useState(false)
  const { toast, show } = useToast()
  const canEdit = role === 'teacher' || role === 'admin' || role === 'assistant'

  const load = () => listTextbooks().then(list => {
    setBooks(list)
    if (!bookId && list.length) setBookId(list[0].id)
  })
  useEffect(() => { load() }, [])

  const book = books.find(b => b.id === bookId)
  const unit = book?.units?.find(u => u.id === unitId)

  function openSheet(kind) { setSheet(kind); setSheetValue('') }

  async function submitSheet() {
    const kind = sheet
    setSheet(null)
    if (!sheetValue.trim()) { show('err', '请填写内容'); return }
    setBusy(true)
    try {
      let result
      if (kind === 'book') result = await createTextbook({ name: sheetValue.trim(), publisher: null, grade: null, term: null })
      if (kind === 'unit') result = await createUnit({ textbookId: bookId, title: sheetValue.trim(), pageFrom: null, pageTo: null })
      if (result?.error) { show('err', result.error.message); return }
      await load()
      show('ok', '已保存')
    } finally { setBusy(false) }
  }

  async function onUpload(e) {
    const file = e.target.files?.[0]
    if (!file || !unitId) { show('err', '请先选择单元'); return }
    setBusy(true)
    try {
      const stored = await uploadAudio(file)
      const result = await createAudio({
        unitId, title: file.name.replace(/\.[^.]+$/, ''), audioUrl: stored.url,
        skill: 'READ', pageRef: null, transcript: null, durationSec: null,
      })
      if (result?.error) { show('err', result.error.message); return }
      await load()
      show('ok', '音频已上传')
    } catch (err) {
      show('err', err.message || '上传失败')
    } finally { setBusy(false); e.target.value = '' }
  }

  const sheetTitle = { book: '新建教材', unit: '新建单元', audio: '新增音频' }[sheet] || ''
  const sheetPlaceholder = { book: '例如：五上同步', unit: '例如：Unit 5 There is a big bed', audio: '音频标题' }[sheet] || ''

  return (
    <div>
      <Toast toast={toast} />
      <SectionTitle>教材库</SectionTitle>
      <div className="notice">教材 → 单元 → 音频三级结构。发布作业、创建打卡任务时可直接选用这里的音频。</div>
      <div className="grid2">
        <div className="card">
          <div className="row space"><h3>教材</h3>{canEdit && <button className="mini" onClick={() => openSheet('book')}>＋ 新建</button>}</div>
          {books.length === 0 ? <Empty text="暂无教材" /> : books.map(b =>
            <div className={`list-item ${b.id === bookId ? 'active' : ''}`} key={b.id}
              onClick={() => { setBookId(b.id); setUnitId(null) }}>
              <b style={{ fontSize: 13 }}>{b.name}</b>
              <div className="muted small">{b.publisher || '自定义教材'} · {(b.units || []).length} 个单元</div>
            </div>)}
        </div>
        <div>
          <div className="card">
            <div className="row space"><h3>单元</h3>{canEdit && book && <button className="mini" onClick={() => openSheet('unit')}>＋ 新建</button>}</div>
            {!book ? <Empty text="请先选择教材" /> : book.units.length === 0 ? <Empty text="暂无单元" /> :
              book.units.map(u => <div className={`list-item ${u.id === unitId ? 'active' : ''}`} key={u.id}
                onClick={() => setUnitId(u.id)}>
                <div className="row space"><b style={{ fontSize: 12.5 }}>{u.title}</b>{u.pageRange && <span className="tag o">{u.pageRange}</span>}</div>
                <div className="muted small">{(u.audio || []).length} 段音频</div>
              </div>)}
          </div>
          <div className="card">
            <div className="row space"><h3>配套音频</h3>{canEdit && unit && <label className="mini" style={{ cursor: 'pointer' }}>
              上传<input type="file" accept="audio/*" hidden onChange={onUpload} />
            </label>}</div>
            {!unit ? <Empty text="请先选择单元" /> : (unit.audio || []).length === 0 ? <Empty text="暂无音频" /> :
              unit.audio.map(a => <div className="list-item" key={a.id}>
                <div className="row">
                  <audio controls src={a.audioUrl} style={{ flex: 1, height: 32 }} />
                  <span className="tag">{SKILLS[a.skill] || a.skill}</span>
                </div>
                <div className="muted small" style={{ marginTop: 6 }}>{a.title}{a.pageRef ? ` · ${a.pageRef}` : ''}</div>
              </div>)}
          </div>
        </div>
      </div>
      <Sheet
        open={!!sheet}
        title={sheetTitle}
        placeholder={sheetPlaceholder}
        confirmText="保存"
        onCancel={() => setSheet(null)}
        onConfirm={submitSheet}
        value={sheetValue}
        onValueChange={setSheetValue}
      />
    </div>
  )
}
