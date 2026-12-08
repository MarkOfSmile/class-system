import React from 'react'

const STATUS_CN = {
  active: '进行中', submitted: '已打卡', corrected: '已纠正', closed: '已结束',
  superseded: '已被重录', graded: '已批改', published: '进行中', pending_approval: '待审批',
}

export default function Status({ s }) {
  return <span className={'status ' + (s === 'corrected' ? 'ok' : '')}>{STATUS_CN[s] || s}</span>
}
