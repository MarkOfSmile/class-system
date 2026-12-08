/* ============ 日期工具 ============ */
export const TODAY = () => new Date().toISOString().slice(0, 10)

// 判断某条记录的日期是否为今天，用于首页与打卡页的今日过滤
export const isToday = (date) => date === TODAY()

export function fullDate(d) { return `${d.getMonth() + 1}月${d.getDate()}日` }

export function weekRange() {
  const now = new Date()
  const day = now.getDay() || 7
  const mon = new Date(now); mon.setDate(now.getDate() - day + 1)
  const sun = new Date(mon); sun.setDate(mon.getDate() + 6)
  return { start: mon.toISOString().slice(0, 10), end: sun.toISOString().slice(0, 10), label: `${fullDate(mon)} – ${fullDate(sun)}` }
}
