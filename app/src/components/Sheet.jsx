import React, { useEffect, useState } from 'react'

/*
 * 底部输入面板：替代 window.prompt()
 * 原因：prompt 返回 null 时无法区分「用户取消」和「被浏览器屏蔽」，
 * 表现出来同样是「点了没反应」，这里改成页面内表单，行为可控。
 */
export default function Sheet({ open, title, placeholder, confirmText = '确定', onCancel, onConfirm,
                                value: controlledValue, onValueChange }) {
  const [value, setValue] = useState('')
  const controlled = controlledValue !== undefined && typeof onValueChange === 'function'
  const current = controlled ? controlledValue : value
  const change = next => controlled ? onValueChange(next) : setValue(next)

  useEffect(() => { if (open && !controlled) setValue('') }, [open, controlled])

  if (!open) return null
  return (
    <div className="sheet-mask" onClick={onCancel}>
      <div className="sheet" onClick={e => e.stopPropagation()}>
        <div className="sheet-title">{title}</div>
        <textarea value={current} onChange={e => change(e.target.value)} placeholder={placeholder} />
        <div className="sheet-actions">
          <button type="button" className="mini" onClick={onCancel}>取消</button>
          <button type="button" className="mini fill" onClick={() => onConfirm(current.trim())}>{confirmText}</button>
        </div>
      </div>
    </div>
  )
}
