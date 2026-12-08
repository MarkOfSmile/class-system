import React from 'react'
import Empty from '../components/Empty'
import SectionTitle from '../components/SectionTitle'

/* ============ 管理端占位 ============ */
export default function AdminList({ kind }) {
  return <div><SectionTitle>{kind === 'classes' ? '班级管理' : '用户管理'}</SectionTitle>
    <Empty text={`${kind === 'classes' ? '班级' : '用户'}数据将在正式部署后接入云端`} /></div>
}
