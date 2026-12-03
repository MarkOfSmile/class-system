Page({
  data: {
    userName: '王老师',
    className: '三年级(2)班',
    role: '老师',
    menu: [
      { key: 'classes', text: '班级管理' },
      { key: 'users', text: '用户管理' },
      { key: 'notify', text: '消息通知' },
      { key: 'help', text: '使用帮助' },
    ],
  },
  onTap(e) {
    wx.showToast({ title: '该功能暂无可用页面', icon: 'none' })
  },
})
