Page({
  data: {
    tasks: [
      { id: 1, type: '听写打卡', title: '语文听写打卡', cycle: '每日', done: 31, total: 37 },
      { id: 2, type: '读课文打卡', title: '每日读课文打卡', cycle: '每日', done: 26, total: 37 },
      { id: 3, type: '口算打卡', title: '口算每日练', cycle: '周一/三/五', done: 34, total: 37 },
    ],
    records: [
      { id: 1, title: '语文听写打卡', date: '12月3日 07:42', media: '图片 ×1', status: '已打卡' },
      { id: 2, title: '每日读课文打卡', date: '12月3日 07:55', media: '语音 0:48', status: '已纠正' },
      { id: 3, title: '每日读课文打卡', date: '12月2日 08:10', media: '语音 1:02', status: '补卡' },
    ],
  },
})
