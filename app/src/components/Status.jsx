import React from 'react'

const STATUS_CN = { active: '进行中', submitted: '已打卡', corrected: '已纠正', closed: '已结束' }

export default function Status({ s }) {
  return <span className={'status ' + (s === 'corrected' ? 'ok' : '')}>{STATUS_CN[s] || s}</span>
}
