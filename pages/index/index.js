Page({
  data: {
    dateText: '',
    userName: '王老师',
    className: '三年级(2)班',
    role: '老师',
    stats: [
      { label: '进行中作业', value: 3 },
      { label: '今日打卡', value: 30 },
      { label: '待批改', value: 5 },
    ],
    homework: [
      { id: 1, subject: '语文', title: '《小蝌蚪找妈妈》生字抄写', due: '今天 20:00' },
      { id: 2, subject: '数学', title: '口算练习册 P12–P13', due: '今天 21:00' },
      { id: 3, subject: '英语', title: '跟读 Unit 3 录音', due: '12月2日 20:00' },
    ],
  },
  onLoad() {
    const d = new Date()
    const weeks = ['周日', '周一', '周二', '周三', '周四', '周五', '周六']
    this.setData({ dateText: `${d.getMonth() + 1}月${d.getDate()}日 ${weeks[d.getDay()]}` })
  },
  goPage(e) {
    wx.navigateTo({ url: e.currentTarget.dataset.url })
  },
  switchTab(e) {
    wx.switchTab({ url: e.currentTarget.dataset.url })
  },
})
