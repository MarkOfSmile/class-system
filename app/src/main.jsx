import React, { useEffect, useMemo, useState } from 'react'
import { createRoot } from 'react-dom/client'
import { cloud, unwrap } from './cloud'
import './style.css'

/* ============ 工具 ============ */
const TODAY = () => new Date().toISOString().slice(0, 10)
const WEEKDAYS = ['周日', '周一', '周二', '周三', '周四', '周五', '周六']
function fullDate(d) { return `${d.getMonth() + 1}月${d.getDate()}日` }
function weekRange() {
  const now = new Date()
  const day = now.getDay() || 7
  const mon = new Date(now); mon.setDate(now.getDate() - day + 1)
  const sun = new Date(mon); sun.setDate(mon.getDate() + 6)
  return { start: mon.toISOString().slice(0, 10), end: sun.toISOString().slice(0, 10), label: `${fullDate(mon)} – ${fullDate(sun)}` }
}
const ROLE_CN = { admin: '管理员', teacher: '老师', assistant: '助教', student: '学生' }
const AVATAR_COLORS = ['#4F7CFF', '#10B981', '#FF9F43', '#8B5CF6', '#EF4444']

/* ============ 数据访问 ============ */
async function ensureProfile(session) {
  if (!session) return null
  const uid = session.user.id
  const { data, error } = await cloud.database.from('profiles').select('*').eq('owner_id', uid).maybeSingle()
  if (error) throw error
  if (data) return data
  const name = session.user.name || session.user.phone || '用户'
  const created = unwrap(await cloud.database.from('profiles').insert({
    display_name: name, role: 'teacher', class_name: '三年级(2)班'
  }).select())
  return created[0]
}

/* ============ 登录页 ============ */
function Login({ onDone }) {
  const [phone, setPhone] = useState('')
  const [code, setCode] = useState('')
  const [pending, setPending] = useState(null)
  const [err, setErr] = useState('')
  const [busy, setBusy] = useState(false)
  const [sent, setSent] = useState(false)

  async function sendCode() {
    setErr('')
    if (!/^1\d{10}$/.test(phone)) { setErr('请输入正确的 11 位手机号'); return }
    setBusy(true)
    const res = await cloud.auth.sendOtp({ phone })
    setBusy(false)
    if (res.error) { setErr(res.error.message); return }
    setPending({ phone, ...res.data })
    setSent(true)
  }

  async function submit(e) {
    e.preventDefault()
    setErr('')
    if (!pending) { setErr('请先获取验证码'); return }
    setBusy(true)
    const res = await cloud.auth.verifyOtp({
      phone: pending.phone, verificationId: pending.verificationId,
      isExistingUser: pending.isExistingUser, token: code,
    })
    setBusy(false)
    if (res.error) { setErr(res.error.message); return }
    onDone(res.data.session)
  }

  async function wechat() {
    setErr('')
    const res = await cloud.auth.signInWithOAuth({ provider: 'wechat', redirectTo: location.origin })
    if (res.error) { setErr(res.error.message); return }
    location.assign(res.data.url)
  }

  return (
    <div className="login-page">
      <div className="login-hero">
        <div className="login-logo">班</div>
        <h1>班级小管家</h1>
        <p>作业 · 打卡 · 发音纠正，一个都不少</p>
      </div>
      <form className="login-card" onSubmit={submit}>
        <label>手机号</label>
        <input value={phone} onChange={e => { setPhone(e.target.value); setSent(false) }} placeholder="11 位手机号" inputMode="numeric" />
        <label>验证码</label>
        <div className="code-row">
          <input value={code} onChange={e => setCode(e.target.value)} placeholder="验证码" inputMode="numeric" />
          <button type="button" className="code-btn" onClick={sendCode} disabled={busy}>{sent ? '重新获取' : '获取验证码'}</button>
        </div>
        {err && <div className="err">{err}</div>}
        <button className="primary" type="submit" disabled={busy}>{busy ? '请稍候…' : '登录 / 注册'}</button>
        <div className="divider"><span>或</span></div>
        <button type="button" className="wechat-btn" onClick={wechat}>微信登录</button>
        <p className="tip">首次登录默认为老师角色，可在「我的」中切换</p>
      </form>
    </div>
  )
}

/* ============ 主应用 ============ */
function App() {
  const [session, setSession] = useState(null)
  const [profile, setProfile] = useState(null)
  const [checking, setChecking] = useState(true)
  const [page, setPage] = useState('home')
  const [error, setError] = useState('')

  // 启动时先处理 OAuth 回调（微信登录），再恢复会话
  useEffect(() => {
    ;(async () => {
      try {
        const url = new URL(location.href)
        let s = null
        if (url.searchParams.has('code')) {
          const provider = url.searchParams.get('provider')
          const handler = provider === 'wechat' ? cloud.auth.handleWechatWebCallback : cloud.auth.handleWorkBuddyCallback
          if (handler) {
            const r = await handler.call(cloud.auth)
            s = r.data || null
            for (const k of ['code', 'state', 'provider']) url.searchParams.delete(k)
            history.replaceState(null, '', url.pathname + url.search + url.hash)
          }
        }
        if (!s) { const r = await cloud.auth.getSession(); s = r.data || null }
        setSession(s)
      } catch (e) { setError(e.message || '登录状态恢复失败') }
      finally { setChecking(false) }
    })()
  }, [])

  useEffect(() => {
    if (!session) { setProfile(null); return }
    ensureProfile(session).then(setProfile).catch(e => setError(e.message))
  }, [session])

  const role = profile?.role || 'teacher'

  async function signOut() {
    await cloud.auth.signOut()
    setSession(null); setProfile(null); setPage('home')
  }

  if (checking) return <div className="center">加载中…</div>
  if (!session) return <><Login onDone={setSession} />{error && <div className="toast-err">{error}</div>}</>
  if (!profile) return <div className="center">初始化资料中…</div>

  return (
    <Shell role={role} profile={profile} page={page} setPage={setPage}
      session={session} onRole={r => setProfile({ ...profile, role: r })} onSignOut={signOut} error={error} />
  )
}

function Shell({ role, profile, page, setPage, session, onRole, onSignOut, error }) {
  const tabs = useMemo(() => ({
    admin: [['home', '首页'], ['classes', '班级'], ['users', '用户'], ['mine', '我的']],
    teacher: [['home', '首页'], ['homework', '作业'], ['checkin', '打卡'], ['stats', '统计'], ['mine', '我的']],
    assistant: [['home', '首页'], ['homework', '作业'], ['checkin', '打卡'], ['mine', '我的']],
    student: [['home', '首页'], ['homework', '作业'], ['checkin', '打卡'], ['mine', '我的']],
  })[role], [role])

  useEffect(() => { if (!tabs.find(t => t[0] === page)) setPage('home') }, [role])

  return (
    <div className="app">
      <header className="topbar">
        <div className="brand"><span className="brand-mark">班</span><span>班级小管家</span></div>
        <div className="top-right">
          <span className="role-chip">{ROLE_CN[role]}</span>
          <span className="user-name">{profile.display_name}</span>
        </div>
      </header>
      <main className="main">
        {error && <div className="err-banner">{error}</div>}
        {page === 'home' && <Home role={role} profile={profile} setPage={setPage} />}
        {page === 'homework' && <Homework role={role} profile={profile} />}
        {page === 'checkin' && <Checkin role={role} profile={profile} />}
        {page === 'stats' && <Stats />}
        {page === 'classes' && <AdminList kind="classes" />}
        {page === 'users' && <AdminList kind="users" />}
        {page === 'mine' && <Mine profile={profile} onRole={onRole} onSignOut={onSignOut} session={session} />}
      </main>
      <nav className="tabbar">
        {tabs.map(([k, label]) => (
          <button key={k} className={page === k ? 'on' : ''} onClick={() => setPage(k)}>{label}</button>
        ))}
      </nav>
    </div>
  )
}

/* ============ 首页 ============ */
function Home({ role, profile, setPage }) {
  const [homework, setHomework] = useState([])
  const [records, setRecords] = useState([])
  useEffect(() => {
    cloud.database.from('homework').select('*').order('created_at', { ascending: false }).limit(5)
      .then(r => setHomework(r.data || []))
    cloud.database.from('checkin_records').select('*').order('created_at', { ascending: false }).limit(30)
      .then(r => setRecords(r.data || []))
  }, [])
  const todayCount = records.filter(r => r.checkin_date === TODAY()).length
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
      <div className="section-title">快捷入口</div>
      <div className="quick-grid">
        {role !== 'student' && <button onClick={() => setPage('homework')}>布置作业</button>}
        <button onClick={() => setPage('checkin')}>打卡管理</button>
        {role !== 'student' && <button onClick={() => setPage('stats')}>每周统计</button>}
        <button onClick={() => setPage('mine')}>我的资料</button>
      </div>
      <div className="section-title">最近作业</div>
      {homework.length === 0 ? <Empty text="还没有作业，去布置第一条吧" /> :
        homework.map(h => <div className="card" key={h.id}>
          <div className="card-head"><Tag>{h.subject}</Tag><span className="muted">{h.deadline || '未设截止'}</span></div>
          <div className="card-title">{h.title}</div>
          <div className="muted small">{h.content || '暂无说明'}</div>
        </div>)}
    </div>
  )
}

/* ============ 作业 ============ */
function Homework({ role, profile }) {
  const [items, setItems] = useState([])
  const [title, setTitle] = useState('')
  const [subject, setSubject] = useState('语文')
  const [content, setContent] = useState('')
  const [deadline, setDeadline] = useState('')
  const [busy, setBusy] = useState(false)
  const canPublish = role === 'teacher' || role === 'admin'

  const load = () => cloud.database.from('homework').select('*').order('created_at', { ascending: false }).then(r => setItems(r.data || []))
  useEffect(() => { load() }, [])

  async function publish(e) {
    e.preventDefault()
    if (!title.trim()) return
    setBusy(true)
    const { error } = await cloud.database.from('homework').insert({
      title: title.trim(), subject, content, deadline: deadline || null,
      owner_name: profile.display_name, status: 'active',
    })
    setBusy(false)
    if (error) { alert(error.message); return }
    setTitle(''); setContent(''); setDeadline(''); load()
  }

  return (
    <div>
      <div className="section-title">作业列表</div>
      {items.length === 0 ? <Empty text="暂无作业" /> : items.map(h => (
        <div className="card" key={h.id}>
          <div className="card-head"><Tag>{h.subject}</Tag><span className="muted small">{h.deadline || '不限时间'}</span></div>
          <div className="card-title">{h.title}</div>
          <div className="muted small">{h.content || '暂无说明'}</div>
          <div className="card-foot"><span className="muted small">{h.owner_name || '老师'}</span><Status s={h.status} /></div>
        </div>
      ))}
      {canPublish && <form className="form-card" onSubmit={publish}>
        <div className="section-title">发布新作业</div>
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

/* ============ 打卡 ============ */
function Checkin({ role, profile }) {
  const [tasks, setTasks] = useState([])
  const [records, setRecords] = useState([])
  const [corrections, setCorrections] = useState([])
  const [title, setTitle] = useState('')
  const [taskType, setTaskType] = useState('读课文打卡')
  const [submitType, setSubmitType] = useState('语音')
  const [busy, setBusy] = useState(false)
  const canCreate = role === 'teacher' || role === 'admin'

  const load = () => Promise.all([
    cloud.database.from('checkin_tasks').select('*').order('created_at', { ascending: false }),
    cloud.database.from('checkin_records').select('*').order('created_at', { ascending: false }),
    cloud.database.from('pronunciation_corrections').select('*').order('created_at', { ascending: false }),
  ]).then(([t, r, c]) => { setTasks(t.data || []); setRecords(r.data || []); setCorrections(c.data || []) })
  useEffect(() => { load() }, [])

  async function createTask(e) {
    e.preventDefault()
    if (!title.trim()) return
    setBusy(true)
    const { error } = await cloud.database.from('checkin_tasks').insert({
      title: title.trim(), task_type: taskType, submit_type: submitType,
      requirement: '按要求完成每日打卡', cycle: '每日', owner_name: profile.display_name, status: 'active',
    })
    setBusy(false)
    if (error) { alert(error.message); return }
    setTitle(''); load()
  }

  async function doCheckin(task) {
    const note = prompt('打卡说明（可留空）：') || ''
    const { error } = await cloud.database.from('checkin_records').insert({
      task_id: task.id, task_title: task.title, student_name: profile.display_name,
      note, owner_name: profile.display_name, media_url: null, checkin_date: TODAY(),
      parent_record_id: null, round: 1, status: 'submitted',
    })
    if (error) { alert(error.message); return }
    load()
  }

  async function correct(record) {
    const tip = prompt('给学生的发音纠正提示：')
    if (!tip) return
    const round = corrections.filter(c => c.record_id === record.id).length + 1
    const { error } = await cloud.database.from('pronunciation_corrections').insert({
      record_id: record.id, teacher_name: profile.display_name, tip, round, is_read: false,
    })
    if (error) { alert(error.message); return }
    await cloud.database.from('checkin_records').update({ status: 'corrected' }).eq('id', record.id)
    load()
  }

  async function reRecord(record) {
    const note = prompt('重录说明（可留空）：') || ''
    const { error } = await cloud.database.from('checkin_records').insert({
      task_id: record.task_id, task_title: record.task_title, student_name: profile.display_name,
      note, owner_name: profile.display_name, media_url: null, checkin_date: TODAY(),
      parent_record_id: record.id, round: (record.round || 1) + 1, status: 'submitted',
    })
    if (error) { alert(error.message); return }
    load()
  }

  const todayRecords = records.filter(r => r.checkin_date === TODAY())

  return (
    <div>
      <div className="section-title">打卡任务</div>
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
        <div className="section-title">新建打卡任务</div>
        <label>任务名称</label><input value={title} onChange={e => setTitle(e.target.value)} placeholder="例如：每日读课文打卡" />
        <label>类型</label>
        <div className="chips">{['听写打卡', '读课文打卡', '口算打卡', '自定义'].map(s => <button type="button" key={s} className={taskType === s ? 'on' : ''} onClick={() => setTaskType(s)}>{s}</button>)}</div>
        <label>提交形式</label>
        <div className="chips">{['图片', '语音', '图片+语音'].map(s => <button type="button" key={s} className={submitType === s ? 'on' : ''} onClick={() => setSubmitType(s)}>{s}</button>)}</div>
        <button className="primary" disabled={busy}>{busy ? '创建中…' : '创建任务'}</button>
      </form>}
      <div className="section-title">打卡记录与发音纠正</div>
      {records.length === 0 ? <Empty text="还没有打卡记录" /> : records.map(r => {
        const cs = corrections.filter(c => c.record_id === r.id)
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

/* ============ 每周统计 ============ */
function Stats() {
  const [records, setRecords] = useState([])
  useEffect(() => { cloud.database.from('checkin_records').select('*').then(r => setRecords(r.data || [])) }, [])
  const { start, end, label } = weekRange()
  const weekly = records.filter(r => r.checkin_date >= start && r.checkin_date <= end)
  const byStudent = {}
  const byDay = {}
  weekly.forEach(r => {
    const who = r.student_name || r.owner_name || '未知'
    byStudent[who] = (byStudent[who] || 0) + 1
    byDay[r.checkin_date] = (byDay[r.checkin_date] || 0) + 1
  })
  const ranked = Object.entries(byStudent).sort((a, b) => b[1] - a[1])

  return <div>
    <section className="hero stats-hero">
      <div className="hero-top">本周 · {label}</div>
      <h2>每周打卡统计</h2>
      <div className="hero-stats">
        <div><b>{weekly.length}</b><span>本周打卡人次</span></div>
        <div><b>{ranked.length}</b><span>参与学生</span></div>
        <div><b>{Object.keys(byDay).length}</b><span>打卡天数</span></div>
      </div>
    </section>
    <div className="section-title">每人打卡次数</div>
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

/* ============ 管理端占位 ============ */
function AdminList({ kind }) {
  return <div><div className="section-title">{kind === 'classes' ? '班级管理' : '用户管理'}</div>
    <Empty text={`${kind === 'classes' ? '班级' : '用户'}数据将在正式部署后接入云端`} /></div>
}

/* ============ 我的 ============ */
function Mine({ profile, onRole, onSignOut, session }) {
  return <div>
    <section className="hero mine-hero">
      <div className="mine-avatar">{profile.display_name?.[0] || 'U'}</div>
      <h2>{profile.display_name}</h2>
      <p>{profile.class_name} · {ROLE_CN[profile.role]}</p>
    </section>
    <div className="section-title">切换角色（体验用）</div>
    <div className="chips role-chips">
      {Object.entries(ROLE_CN).map(([k, v]) => <button key={k} className={profile.role === k ? 'on' : ''} onClick={() => onRole(k)}>{v}</button>)}
    </div>
    <div className="section-title">账号信息</div>
    <div className="card"><div className="kv"><span>登录账号</span><span className="muted">{session?.user?.phone || session?.user?.email || '已登录'}</span></div>
      <div className="kv"><span>当前班级</span><span>{profile.class_name}</span></div></div>
    <button className="danger" onClick={onSignOut}>退出登录</button>
  </div>
}

/* ============ 小组件 ============ */
function Tag({ children, g }) { return <span className={'tag' + (g ? ' g' : '')}>{children}</span> }
function Status({ s }) {
  const map = { active: '进行中', submitted: '已打卡', corrected: '已纠正', closed: '已结束' }
  return <span className={'status ' + (s === 'corrected' ? 'ok' : '')}>{map[s] || s}</span>
}
function Empty({ text }) { return <div className="empty">{text}</div> }

createRoot(document.getElementById('root')).render(<App />)
