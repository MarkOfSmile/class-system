# 教材音频作业 · 发音标注 · 听读背周报 技术方案（草案 v1）

> 面向用户提供的手写周报样例（五上同步 · 周日 13:30–15:30 · 听 / 读 P51-57 / 背 PB Let's talk）设计。
> 本方案为**增量改造**：保留现有 `homework` / `checkin_tasks` / `checkin_records` / `pronunciation_corrections` 体系，不推翻重来。
> 决策基线（2026-12-09 确认）：① 内置教材库；② 发音识别一期先跑通流程、错词由老师人工标注（预留自动识别接口）；③ 周报周三出初稿、周五定稿；④ 本轮先出方案与原型，确认后再写代码。

---

## 一、需求解读与映射

| 手写表直觉 | 系统里的对象 | 一期做法 |
|---|---|---|
| 「五上同步」「PB Let's talk」「P51-57」 | `textbook` → `textbook_unit` → `textbook_audio` | 内置教材库，管理员/老师导入教材、单元、页码范围与配套音频 |
| 表头「听 / 读 / 背」 | `skill` 维度（LISTEN / READ / RECITE，另有 SPEAK / WRITE 备用） | 发布作业时选技能类型，一个作业/打卡任务只对应一个技能列 |
| 每格 `✓` / `✗` | `weekly_report_item.result` | 由周报生成任务按规则预填，老师可在初稿中手工改判 |
| 「leaves.」「interesting.lotus.」「少个 Where」「do.meals 错了」 | `pronunciation_issue`（错词/漏词/多词/发音问题） | 老师听学生录音后逐条标注，一期不做自动识别 |
| 圈号 ①②③④ | `weekly_report_item.rank_no` | 可手工填写/拖动排序，作为讲评顺序，不参与成绩计算 |
| 每周三/周五两份 | `weekly_report.status = DRAFT / FINAL` | 同一周一条报告，周三生成初稿，周五老师确认后转终稿并锁定 |

**关键设计原则**：错词标注挂在「学生录音记录」上，而不是挂在周报上。周报只是把一周内的标注聚合展示。这样老师平时随手标注，周五不需要重复劳动。

---

## 二、数据模型（新增 V4 migration）

### 2.1 新表

```sql
-- 教材
CREATE TABLE textbooks (
  id          BIGINT NOT NULL AUTO_INCREMENT,
  name        VARCHAR(128) NOT NULL COMMENT '如：人教版 PEP 五年级上册 / 五上同步',
  publisher   VARCHAR(64) DEFAULT NULL,
  grade       VARCHAR(32) DEFAULT NULL,
  term        VARCHAR(16) DEFAULT NULL COMMENT '上/下',
  status      VARCHAR(20) NOT NULL DEFAULT 'active',
  created_at  DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='教材';

-- 单元 / 章节（承载页码范围，如 P51-57）
CREATE TABLE textbook_units (
  id          BIGINT NOT NULL AUTO_INCREMENT,
  textbook_id BIGINT NOT NULL,
  title       VARCHAR(128) NOT NULL COMMENT '如：Unit 5 There is a big bed',
  page_from   VARCHAR(16) DEFAULT NULL COMMENT 'P51',
  page_to     VARCHAR(16) DEFAULT NULL COMMENT 'P57',
  sort_no     INT NOT NULL DEFAULT 0,
  status      VARCHAR(20) NOT NULL DEFAULT 'active',
  PRIMARY KEY (id),
  KEY idx_tu_book (textbook_id, sort_no),
  CONSTRAINT fk_tu_book FOREIGN KEY (textbook_id) REFERENCES textbooks(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='教材单元/章节';

-- 配套音频（一段音频 = 一个可发布的素材）
CREATE TABLE textbook_audio (
  id           BIGINT NOT NULL AUTO_INCREMENT,
  unit_id      BIGINT NOT NULL,
  title        VARCHAR(128) NOT NULL COMMENT '如：Let''s talk / 课文 P51-52',
  audio_url    VARCHAR(512) NOT NULL,
  duration_sec INT DEFAULT NULL,
  skill        VARCHAR(16) NOT NULL COMMENT 'LISTEN/READ/RECITE/SPEAK/WRITE',
  page_ref     VARCHAR(32) DEFAULT NULL COMMENT '如 P51-57',
  transcript   TEXT DEFAULT NULL COMMENT '原文/脚本，供标注时对照',
  sort_no      INT NOT NULL DEFAULT 0,
  status       VARCHAR(20) NOT NULL DEFAULT 'active',
  created_at   DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_ta_unit (unit_id, skill),
  CONSTRAINT fk_ta_unit FOREIGN KEY (unit_id) REFERENCES textbook_units(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='教材配套音频';

-- 错词标注：挂在打卡记录上，一期由老师人工录入
CREATE TABLE pronunciation_issues (
  id          BIGINT NOT NULL AUTO_INCREMENT,
  record_id   BIGINT NOT NULL,
  word        VARCHAR(128) NOT NULL COMMENT '错词/漏词片段，如 leaves、are、Where',
  issue_type  VARCHAR(20) NOT NULL DEFAULT 'MISREAD' COMMENT 'MISREAD读错/MISSING漏词/EXTRA多词/PRONunciation发音不准',
  suggestion  VARCHAR(255) DEFAULT NULL COMMENT '纠正提示，如「are 背成了 is」',
  created_by  BIGINT NOT NULL,
  is_read     TINYINT NOT NULL DEFAULT 0,
  created_at  DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_pi_record (record_id),
  KEY idx_pi_word (word),
  CONSTRAINT fk_pi_record FOREIGN KEY (record_id) REFERENCES checkin_records(id) ON DELETE CASCADE,
  CONSTRAINT fk_pi_creator FOREIGN KEY (created_by) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='发音错词标注';

-- 周报主表：一周一条，周三初稿 / 周五终稿
CREATE TABLE weekly_reports (
  id            BIGINT NOT NULL AUTO_INCREMENT,
  class_id      BIGINT NOT NULL,
  week_start    DATE NOT NULL COMMENT '周一',
  week_end      DATE NOT NULL COMMENT '周日',
  title         VARCHAR(128) DEFAULT NULL COMMENT '如：五上同步 周日 13:30-15:30',
  status        VARCHAR(16) NOT NULL DEFAULT 'DRAFT' COMMENT 'DRAFT初稿/FINAL终稿',
  draft_at      DATETIME(3) DEFAULT NULL,
  final_at      DATETIME(3) DEFAULT NULL,
  final_by      BIGINT DEFAULT NULL,
  summary       TEXT DEFAULT NULL COMMENT '老师总体评语',
  created_at    DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_report_week (class_id, week_start),
  KEY idx_report_status (status, week_start),
  CONSTRAINT fk_report_class FOREIGN KEY (class_id) REFERENCES classes(id) ON DELETE CASCADE,
  CONSTRAINT fk_report_finalby FOREIGN KEY (final_by) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='听读背周报';

-- 周报明细：学生 × 三列
CREATE TABLE weekly_report_items (
  id             BIGINT NOT NULL AUTO_INCREMENT,
  report_id      BIGINT NOT NULL,
  student_id     BIGINT NOT NULL,
  listen_result  VARCHAR(8) DEFAULT NULL COMMENT '✓/✗/空',
  read_result    VARCHAR(8) DEFAULT NULL,
  recite_result  VARCHAR(8) DEFAULT NULL,
  listen_note    VARCHAR(500) DEFAULT NULL,
  read_note      VARCHAR(500) DEFAULT NULL,
  recite_note    VARCHAR(500) DEFAULT NULL,
  rank_no        INT DEFAULT NULL COMMENT '手写图上的讲评顺序圈号',
  is_manual      TINYINT NOT NULL DEFAULT 0 COMMENT '老师是否手工改判',
  PRIMARY KEY (id),
  UNIQUE KEY uk_report_item (report_id, student_id),
  KEY idx_ri_report (report_id),
  CONSTRAINT fk_ri_report FOREIGN KEY (report_id) REFERENCES weekly_reports(id) ON DELETE CASCADE,
  CONSTRAINT fk_ri_student FOREIGN KEY (student_id) REFERENCES students(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='周报学生明细';
```

### 2.2 现有表增量字段

```sql
ALTER TABLE homework
  ADD COLUMN textbook_audio_id BIGINT DEFAULT NULL COMMENT '发布作业选的教材音频',
  ADD COLUMN skill VARCHAR(16) DEFAULT NULL COMMENT 'LISTEN/READ/RECITE/SPEAK/WRITE';

ALTER TABLE checkin_tasks
  ADD COLUMN textbook_audio_id BIGINT DEFAULT NULL,
  ADD COLUMN skill VARCHAR(16) DEFAULT NULL,
  ADD COLUMN page_ref VARCHAR(32) DEFAULT NULL COMMENT '如 P51-57 / PB Let''s talk';

ALTER TABLE checkin_records
  ADD COLUMN transcript TEXT DEFAULT NULL COMMENT '一期：老师听写录入的转写文本；二期：ASR 结果',
  ADD COLUMN duration_sec INT DEFAULT NULL,
  ADD COLUMN recognize_status VARCHAR(16) DEFAULT 'MANUAL' COMMENT 'MANUAL人工/PENDING待识别/DONE已识别（二期预留）';
```

> 二期接自动语音评测时，只需往 `checkin_records.transcript` 与 `pronunciation_issues` 写入结果，**表结构不用再改**。

---

## 三、API 设计（增量）

| 模块 | 方法 & 路径 | 说明 |
|---|---|---|
| 教材库 | `GET/POST /api/textbooks` | 教材列表 / 新建 |
| 教材库 | `GET/POST /api/textbooks/{id}/units` | 单元列表 / 新建（带页码范围） |
| 教材库 | `GET/POST /api/units/{id}/audio` | 音频列表 / 新建（音频走现有 `FileController` 上传） |
| 教材库 | `DELETE /api/textbook-audio/{id}` | 下架音频（有作业引用时禁止删除） |
| 作业 | `POST /api/homework`（扩展 body） | 新增 `textbookAudioId`、`skill`，发布时携带 |
| 打卡 | `POST /api/checkin/tasks`（扩展 body） | 新增 `textbookAudioId`、`skill`、`pageRef` |
| 打卡 | `POST /api/checkin/records`（扩展 body） | 新增 `durationSec`、`transcript` |
| 标注 | `GET/POST /api/checkin/records/{id}/issues` | 查看 / 新增错词标注 |
| 标注 | `DELETE /api/issues/{id}` | 删除错词 |
| 周报 | `POST /api/reports/generate?weekStart=YYYY-MM-DD` | 生成/重建某周初稿（幂等） |
| 周报 | `GET /api/reports?weekStart=&classId=` | 周报列表/详情，初稿与终稿同一条记录 |
| 周报 | `PATCH /api/reports/{id}/items/{itemId}` | 老师改判 ✓/✗、备注、错词、圈号 |
| 周报 | `POST /api/reports/{id}/finalize` | 周五定稿：锁定，之后需「重新打开」才能改 |
| 周报 | `GET /api/reports/{id}/export` | 导出图片/PDF（一期可先给打印样式） |

权限沿用现有 `AccessControl`：教材库维护限老师/管理员；周报改判限本班老师/助教；终稿后学生端只读。

---

## 四、周报生成与定稿规则

### 4.1 时间轴

```
周三 09:00  ── 定时任务：为所有 active 班级生成当周 DRAFT 周报
周三～周五  ── 老师随时打开初稿，改判格子、补错词、写评语
周五 18:00  ── 定时任务提醒老师定稿（不自动定稿，避免误判）
老师点定稿  ── status=FINAL，记录 finalAt/finalBy，学生端可见
```

> 生成时机：周三取 **本周一至周三** 已提交的打卡数据；周五定稿时前端**重新聚合适周数据**展示给老师确认（后端提供 `POST /api/reports/{id}/refresh` 重新汇总周五前的数据，保留手工改判标记 `is_manual=1` 的不覆盖）。

### 4.2 每格判定规则（预填，可手工改）

| 列 | 数据来源 | 预填规则 |
|---|---|---|
| 听 | `checkin_tasks.skill=LISTEN` + 当周 `checkin_records` | 当周有提交 → `✓`；无提交 → `✗`；错词附在 `listen_note` |
| 读 | `skill=READ` + 页码范围 | 同上，错词从 `pronunciation_issues` 聚合，如 `interesting. lotus.` |
| 背 | `skill=RECITE` + 段落（如 PB Let's talk） | 同上，漏词用 `MISSING` 标注，如「少个 Where」 |
| 空 | 该生该列本周无任务 | 留空（对应手写表里雷皓扬只打了听的 ✗） |

### 4.3 错词展示格式

`read_note` / `recite_note` 存 JSON 数组或格式化文本，原型中渲染成手写表风格：

```
✓ interesting. lotus.              ← 读错词直接跟在 ✓ 后
✓ are 背成 is. some. 少个 Where      ← 漏词/替换词用短句
✗ colours. ways. young. leaves.    ← ✗ 也记录错词，便于讲评
```

---

## 五、前端页面与交互（原型对应）

原型文件：`docs/prototype/index.html`（单文件，双击即可在浏览器打开，无需后端）。

| 页面 | 关键交互 |
|---|---|
| ① 教材库 | 教材 → 单元 → 音频三级联动；显示页码范围、技能类型、试听按钮；「导入音频」入口 |
| ② 发布作业 | 选教材 → 选单元 → 选音频（试听）→ 选听说读写技能 → 填要求 → 发布；发布后出现在作业列表 |
| ③ 打卡与标注 | 学生端：跟着音频录音并提交；老师端：听录音 → 点「标注错词」→ 选词/输入词 + 纠正提示 → 保存 |
| ④ 周报初稿（周三） | 手写表样式：姓名 × 听/读/背；每格可点改判 ✓/✗；错词可见；显示「初稿 · 待定稿」 |
| ⑤ 周报终稿（周五） | 同一张表锁定展示；显示定稿人/时间、讲评圈号、导出/打印按钮 |

原型使用示例数据（蔡俊皓、雷皓扬、刘斯焜、钟天乐、胡效龙、王梓涵），完整还原你手写图上的格子内容与错词。

---

## 六、分期实施计划

| 阶段 | 内容 | 产出 |
|---|---|---|
| P0（本轮已完成） | 方案 + 可点击原型 | 本文档 + `docs/prototype/index.html` |
| P1 后端 | V4 migration、教材库 CRUD、作业/打卡扩展字段、错词标注接口、周报生成/改判/定稿接口、定时任务 | 可跑的 API + 单元测试 |
| P1 前端 | 教材库页、发布作业改造、录音提交与老师标注页、周报初稿/终稿页 | React 页面接入现有导航 |
| P1 验证 | 用原型里的示例数据跑通「发布→录音→标注→周三初稿→周五终稿」全链路 | 浏览器实测 + 截图 |
| P2（后续） | 自动 ASR/发音评测（填 `transcript` 与 `pronunciation_issues`）、家长端推送、导出 PDF/图片、微信通知 | 视需求再定 |

---

## 七、9 项决策基线（2026-12-09 定稿，P1 编码依据）

用户授权「按最稳妥的来」，逐项取值如下：

| # | 问题 | 最稳妥取值 | 理由 |
|---|---|---|---|
| 1 | 教材版本 | **教材名由用户自定义**，不硬编码出版社；内置一条示例「五上同步（PEP 五上）」，老师/管理员都能建教材 | 不绑死出版社，机构自编教材也能用 |
| 2 | 音频来源 | **老师上传为主**，系统提供导入接口；示例数据先用文字占位音频路径，不影响流程跑通 | 音频文件在老师手里，系统只管存和引用 |
| 3 | 「听」判定 | **当周该生有 LISTEN 任务提交即 ✓，无提交 ✗**；错词只作备注，不影响格子 | 最宽松，不因识别误差误判；老师可手工改判 |
| 4 | 「写」任务 | WRITE 作为任务类型保留，**不进周报三列**（周报只听/读/背），写的情况记在作业提交里 | 与手写表一致，避免第五列破坏版式 |
| 5 | 周期边界 | **自然周（周一 00:00 – 周日 23:59）**；周三初稿聚合周一–周三，周五定稿时用「刷新」补齐周一–周五，手工改判不覆盖 | 规则简单、可预期，补一天数据不会推翻老师已改判 |
| 6 | 定稿后修改 | **锁定**，提供「重新打开」接口，记录 `reopened_at/reopened_by/reopen_count` 留痕 | 默认不可误改，需要改时有审计轨迹 |
| 7 | 学生可见范围 | **终稿后全班可见**（与手写表一致），学生端只读，不可改判 | 手写表就是全班公示形态 |
| 8 | 标注交互 | **有 transcript 时支持点选词 + 自由输入双通道**，一期两者都实现 | 点选快、自由输入兜底（教材音频可能没文本） |
| 9 | 自动识别 | **一期人工标注；二期预留腾讯云/阿里云口径**：`transcript`、`recognize_status`、`word` 字段按通用结构存，接哪家都能写进来 | 不锁死厂商，表结构不返工 |

---

*文档版本：v1 草案 · 2026-12-09 · 待用户确认后进入编码阶段*
