import { request, setToken } from './http'

/*
 * 数据适配层：页面用的是「本地字段名」，后端返回的是驼峰 DTO。
 * 这里集中做一次映射，页面代码不需要跟着后端字段走。
 */

const ROLE_KEY = { ADMIN: 'admin', TEACHER: 'teacher', ASSISTANT: 'assistant', STUDENT: 'student' }
const ROLE_CN_BACK = { admin: 'ADMIN', teacher: 'TEACHER', assistant: 'ASSISTANT', student: 'STUDENT' }
const CYCLE_CN = { DAILY: '每日', WEEKLY: '每周' }
// 后端 published/closed 映射到页面既有的 active/closed 文案
const HOMEWORK_STATUS = { published: 'active', pending_approval: 'active', closed: 'closed', rejected: 'closed' }

let classIdCache = null

/* ============ 登录与资料 ============ */
export async function login({ username, password }) {
  const result = await request('/api/auth/password-login', {
    method: 'POST', body: { username: username.trim(), password },
  })
  setToken(result.token)
  return fetchProfile()
}

export async function fetchProfile() {
  const me = await request('/api/auth/me')
  const classes = await request('/api/classes').catch(() => [])
  const first = Array.isArray(classes) ? classes[0] : null
  if (first) classIdCache = first.id
  return {
    id: me.id,
    username: me.username,
    display_name: me.displayName,
    role: ROLE_KEY[me.role] || 'student',
    class_name: first?.name || '未加入班级',
  }
}

export async function ensureProfile() {
  return fetchProfile()
}

async function currentClassId() {
  if (classIdCache) return classIdCache
  const classes = await request('/api/classes')
  classIdCache = Array.isArray(classes) && classes[0] ? classes[0].id : null
  if (!classIdCache) throw new Error('当前账号还没有可用的班级，请联系管理员')
  return classIdCache
}

/* ============ 作业 ============ */
function toHomework(h) {
  return {
    id: h.id,
    title: h.title,
    subject: h.subject || '作业',
    content: h.content || '',
    deadline: h.deadlineAt ? String(h.deadlineAt).replace('T', ' ').slice(0, 16) : '',
    status: HOMEWORK_STATUS[h.status] || h.status,
    owner_name: '老师',
    created_at: h.createdAt,
  }
}

export async function listHomework({ limit } = {}) {
  try {
    const rows = await request('/api/homework')
    const mapped = (rows || []).map(toHomework)
    return limit ? mapped.slice(0, limit) : mapped
  } catch {
    return []
  }
}

export async function createHomework({ title, subject, content, deadline }) {
  try {
    const classId = await currentClassId()
    const created = await request('/api/homework', {
      method: 'POST',
      body: {
        classId,
        title,
        subject,
        content: content || null,
        // datetime-local 值形如 2026-12-09T20:00，补秒后即为后端可解析的 LocalDateTime
        deadlineAt: deadline ? (deadline.length === 16 ? `${deadline}:00` : deadline) : null,
        submitType: 'text_image',
      },
    })
    return { data: [toHomework(created)], error: null }
  } catch (error) {
    return { data: null, error }
  }
}

/* ============ 打卡 ============ */
function toTask(t) {
  return {
    id: t.id,
    title: t.title,
    task_type: t.taskType || '打卡',
    submit_type: t.submitType || '语音',
    cycle: CYCLE_CN[t.cycle] || t.cycle,
    created_at: t.createdAt,
  }
}

function toRecord(r, taskTitles) {
  return {
    id: r.id,
    task_id: r.taskId,
    task_title: taskTitles[r.taskId] || '打卡',
    student_name: r.studentName || (r.studentId ? `学生${r.studentId}` : ''),
    owner_name: r.studentName || '',
    note: r.note || '',
    checkin_date: r.checkinDate,
    round: r.round,
    status: r.status,
    created_at: r.createdAt,
  }
}

export async function listCheckinTasks() {
  try {
    const rows = await request('/api/checkin/tasks')
    return (rows || []).map(toTask)
  } catch {
    return []
  }
}

/** 打卡记录按任务维度查询，这里合并成一张全量列表（按创建时间倒序）。 */
async function fetchRecords() {
  try {
    const tasks = await request('/api/checkin/tasks').catch(() => [])
    const taskTitles = Object.fromEntries((tasks || []).map(t => [t.id, t.title]))
    const groups = await Promise.all((tasks || []).map(t =>
      request(`/api/checkin/tasks/${t.id}/records`).catch(() => [])))
    return groups.flat().map(r => toRecord(r, taskTitles))
      .sort((a, b) => String(b.created_at || '').localeCompare(String(a.created_at || '')))
  } catch {
    return []
  }
}

export async function listCheckinRecords() {
  return fetchRecords()
}

export async function listCheckinRecordsDesc({ limit } = {}) {
  const rows = await fetchRecords()
  return limit ? rows.slice(0, limit) : rows
}

/** 发音纠正在重录链接口里返回，这里按记录聚合去重。 */
export async function listCorrections(records) {
  const source = records || (await listCheckinRecordsDesc({ limit: 30 }))
  const chains = await Promise.all(source.slice(0, 30).map(r =>
    request(`/api/checkin/records/${r.id}/chain`).catch(() => null)))
  const seen = new Set()
  const result = []
  chains.forEach(chain => {
    (chain?.nodes || []).forEach(node => {
      (node.corrections || []).forEach(c => {
        if (seen.has(c.id)) return
        seen.add(c.id)
        result.push({
          id: c.id,
          record_id: c.recordId ?? node.record?.id,
          tip: c.tip || '',
          round: c.round,
          teacher_name: '老师',
          created_at: c.createdAt,
        })
      })
    })
  })
  return result
}

/** 打卡页首屏：任务、记录、发音纠正一起拉取 */
export async function listCheckinData() {
  const tasks = await listCheckinTasks()
  const records = await fetchRecords()
  const corrections = await listCorrections(records)
  return [tasks, records, corrections]
}

export async function createCheckinTask({ title, taskType, submitType }) {
  try {
    const classId = await currentClassId()
    const created = await request('/api/checkin/tasks', {
      method: 'POST',
      body: {
        classId, title, taskType, submitType,
        requirement: '按要求完成每日打卡', cycle: 'DAILY',
      },
    })
    return { data: [toTask(created)], error: null }
  } catch (error) {
    return { data: null, error }
  }
}

export async function createCheckinRecord({ task, note }) {
  try {
    const created = await request('/api/checkin/records', {
      method: 'POST', body: { taskId: task.id, note: note || null },
    })
    return { data: created, error: null }
  } catch (error) {
    return { data: null, error }
  }
}

export async function correctPronunciation({ recordId, tip, round }) {
  try {
    await request(`/api/checkin/records/${recordId}/corrections`, {
      method: 'POST', body: { tip, round },
    })
    return { error: null }
  } catch (error) {
    return { error }
  }
}

export async function rerecord({ record, note }) {
  try {
    const created = await request('/api/checkin/records', {
      method: 'POST', body: { taskId: record.task_id, note: note || null, parentRecordId: record.id },
    })
    return { data: created, error: null }
  } catch (error) {
    return { error }
  }
}

export { ROLE_CN_BACK }
