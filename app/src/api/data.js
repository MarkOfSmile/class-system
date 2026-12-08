import { cloud, unwrap } from './cloud'
import { TODAY } from '../utils/date'

/* ============ profiles ============ */
export async function getProfile(uid) {
  const { data, error } = await cloud.database.from('profiles').select('*').eq('owner_id', uid).maybeSingle()
  if (error) throw error
  return data
}

export async function ensureProfile(session) {
  if (!session) return null
  const uid = session.user.id
  const data = await getProfile(uid)
  if (data) return data
  const name = session.user.name || session.user.phone || '用户'
  const created = unwrap(await cloud.database.from('profiles').insert({
    display_name: name, role: 'teacher', class_name: '三年级(2)班',
  }).select())
  return created[0]
}

/* ============ homework ============ */
// 按创建时间倒序；limit 可选，不传则取全部
export async function listHomework({ limit } = {}) {
  const query = cloud.database.from('homework').select('*').order('created_at', { ascending: false })
  const { data } = await (limit ? query.limit(limit) : query)
  return data || []
}

// 返回原始 { data, error }，由页面决定错误提示方式
export function createHomework({ title, subject, content, deadline, ownerName }) {
  return cloud.database.from('homework').insert({
    title, subject, content, deadline: deadline || null, owner_name: ownerName, status: 'active',
  })
}

/* ============ checkin ============ */
export async function listCheckinTasks() {
  const { data } = await cloud.database.from('checkin_tasks').select('*').order('created_at', { ascending: false })
  return data || []
}

// 无排序、无 limit，供统计页全量聚合
export async function listCheckinRecords() {
  const { data } = await cloud.database.from('checkin_records').select('*')
  return data || []
}

// 按创建时间倒序；limit 可选
export async function listCheckinRecordsDesc({ limit } = {}) {
  const query = cloud.database.from('checkin_records').select('*').order('created_at', { ascending: false })
  const { data } = await (limit ? query.limit(limit) : query)
  return data || []
}

export async function listCorrections() {
  const { data } = await cloud.database.from('pronunciation_corrections').select('*').order('created_at', { ascending: false })
  return data || []
}

// 打卡页首屏：任务、记录、发音纠正一起拉取
export function listCheckinData() {
  return Promise.all([listCheckinTasks(), listCheckinRecordsDesc(), listCorrections()])
}

export function createCheckinTask({ title, taskType, submitType, ownerName }) {
  return cloud.database.from('checkin_tasks').insert({
    title, task_type: taskType, submit_type: submitType,
    requirement: '按要求完成每日打卡', cycle: '每日', owner_name: ownerName, status: 'active',
  })
}

export function createCheckinRecord({ task, studentName, note }) {
  return cloud.database.from('checkin_records').insert({
    task_id: task.id, task_title: task.title, student_name: studentName,
    note, owner_name: studentName, media_url: null, checkin_date: TODAY(),
    parent_record_id: null, round: 1, status: 'submitted',
  })
}

export async function correctPronunciation({ recordId, teacherName, tip, round }) {
  const { error } = await cloud.database.from('pronunciation_corrections').insert({
    record_id: recordId, teacher_name: teacherName, tip, round, is_read: false,
  })
  if (error) return { error }
  await cloud.database.from('checkin_records').update({ status: 'corrected' }).eq('id', recordId)
  return { error: null }
}

export function rerecord({ record, studentName, note }) {
  return cloud.database.from('checkin_records').insert({
    task_id: record.task_id, task_title: record.task_title, student_name: studentName,
    note, owner_name: studentName, media_url: null, checkin_date: TODAY(),
    parent_record_id: record.id, round: (record.round || 1) + 1, status: 'submitted',
  })
}
