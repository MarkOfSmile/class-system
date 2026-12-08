import React, { useCallback, useEffect, useRef, useState } from 'react'

/*
 * 轻量反馈：用一个固定的 toast 代替 alert()。
 * 原因：alert / prompt 在微信等内置浏览器里可能被直接屏蔽，导致「点了没反应」。
 */
export function useToast() {
  const [toast, setToast] = useState(null)
  const timer = useRef(null)

  const show = useCallback((kind, text) => {
    setToast({ kind, text })
    clearTimeout(timer.current)
    timer.current = setTimeout(() => setToast(null), 2800)
  }, [])

  useEffect(() => () => clearTimeout(timer.current), [])

  return { toast, show }
}

export default function Toast({ toast }) {
  if (!toast) return null
  return <div className={`toast ${toast.kind || ''}`}>{toast.text}</div>
}
