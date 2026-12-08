import React from 'react'

/* ============ 小组件 ============ */
export default function Tag({ children, g }) { return <span className={'tag' + (g ? ' g' : '')}>{children}</span> }
