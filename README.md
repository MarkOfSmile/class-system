# 班级小管家 · class-system

面向班级日常教学的作业与打卡管理工具，支持管理员、老师、助教、学生四类角色。

项目包含三种形态：

1. **React Web 版**：已部署，可通过链接直接访问。
2. **Java 后端服务**：Spring Boot 3 + MySQL，提供完整 REST API，可部署到阿里云服务器。
3. **原生微信小程序工程**：当前为页面演示版本，尚未接入 Java 后端。

> 当前线上 Web 版使用平台云服务；本地 Java 后端与阿里云 RDS 方案用于自建部署。两套数据源目前相互独立，尚未切换。

## 功能概览

### 账号与班级

- 四类角色：管理员、老师、助教、学生
- JWT 登录鉴权
- 微信登录（需配置微信 AppID 和 AppSecret）
- 班级创建、成员添加与移除
- 学生档案与家长微信关联字段

### 作业管理

- 老师/助教发布作业
- 设置科目、内容、截止时间、提交形式
- 学生提交文字和图片
- 老师/助教批改，支持等级与评语
- 助教发布的作业进入待审批状态

### 打卡管理

- 听写打卡、读课文打卡、口算打卡、自定义打卡
- 图片或语音提交
- 每日、指定星期、单次任务
- 个人历史记录与连续天数
- 班级按人、按任务、按日期查看

### 发音纠正

- 老师/助教发布纠正语音和文字提示
- 学生重新录制并提交
- 通过 `parent_record_id` 和 `round` 形成纠正链
- 最多 3 轮重录，原始记录不覆盖

### 每周统计

- 本周总打卡人次
- 人均打卡次数
- 日均打卡率
- 周一至周日趋势
- 学生个人次数排行

## 技术栈

| 部分 | 技术 |
| --- | --- |
| Web 前端 | React 18、Vite、JavaScript |
| Java 后端 | Spring Boot 3、Java 17、Spring Security、JWT |
| 数据访问 | MyBatis（XML 手写 SQL）、Flyway |
| 自建数据库 | MySQL 8.4 LTS |
| 当前线上数据层 | 平台云服务（PostgreSQL） |
| 小程序 | 原生 WXML / WXSS / JavaScript |
| 部署 | systemd、Nginx、阿里云 ECS + RDS |

## 目录结构

```text
class-system/
├── app/                         # React Web 前端
│   ├── src/
│   │   ├── main.jsx             # 应用启动入口
│   │   ├── App.jsx              # 会话、角色与页面路由
│   │   ├── api/                 # 云服务客户端与数据访问
│   │   ├── components/          # 登录、应用壳与通用组件
│   │   ├── pages/               # 首页、作业、打卡、统计、我的
│   │   ├── utils/               # 日期与统计工具
│   │   └── style.css            # 全局样式
│   ├── package.json
│   └── vite.config.js
├── pages/                       # 原生微信小程序页面
│   ├── index/                   # 首页
│   ├── homework/                # 作业
│   ├── checkin/                 # 打卡
│   ├── stats/                   # 统计
│   └── mine/                    # 我的
├── server/                      # Java 后端
│   ├── src/main/java/com/zmy/classbuddy/
│   ├── src/main/resources/
│   │   └── db/migration/        # Flyway 建表脚本
│   ├── src/test/                # 自动化测试
│   ├── deploy/                  # systemd / Nginx / 部署脚本
│   └── pom.xml
├── docs/                        # 开发与安全说明
├── docker-compose.yml           # 本地 MySQL + Redis
├── 班级小管家-设计审查稿.html      # 功能、数据库 ER、交互原型
├── 班级小管家-技术实现方案.html    # React + Java + MySQL 技术方案
└── README.md
```

## 快速开始

### 1. 启动本地数据库

需要已安装 Docker Desktop：

```bash
cd /Users/ken/IdeaProjects/code/class-system
docker compose up -d
```

默认连接信息：

| 项目 | 值 |
| --- | --- |
| 地址 | `127.0.0.1:3306` |
| 数据库 | `class_buddy` |
| 应用账号 | `classbuddy` |
| 应用密码 | `Cb@2026dev` |
| Root 密码 | `Root@cb2026` |

> 以上密码仅用于本地开发。生产环境必须通过环境变量或密钥管理服务注入，并更换默认密码。

### 2. 启动 Java 后端

环境要求：JDK 17+、Maven 3.9+。

```bash
cd /Users/ken/IdeaProjects/code/class-system/server
mvn spring-boot:run
```

默认端口：`8080`。首次启动会通过 Flyway 自动创建业务表（当前到 V3）。

首次启动会自动写入演示数据（可用 `SEED_DEMO_DATA=false` 关闭）：

| 账号 | 密码 | 角色 |
| --- | --- | --- |
| `admin` | `admin` | 管理员 |
| `teacher` | `111111` | 老师 |
| `student` | `111111` | 学生 |

账号密码登录：

```bash
curl -X POST http://localhost:8080/api/auth/password-login \
  -H 'Content-Type: application/json' \
  -d '{"username":"admin","password":"admin"}'
```

> 未单独设置密码的账号统一使用默认密码 `111111`，首次登录成功后自动写入 BCrypt 散列。
> 生产环境用 `ALLOW_DEFAULT_PASSWORD=false` 关闭该兜底。

返回令牌后，后续请求携带：

```http
Authorization: Bearer <token>
```

### 3. 启动 Web 前端

```bash
cd /Users/ken/IdeaProjects/code/class-system/app
npm install
npm run dev
```

默认地址：`http://localhost:5173`。登录使用账号密码，页面上可直接点击填入演示账号。

前端默认请求 `http://localhost:8080`。后端部署到其他地址时用环境变量覆盖：

```bash
VITE_API_BASE=https://api.example.com npm run build
```

构建：

```bash
npm run build
```

### 4. 微信小程序

将项目根目录导入微信开发者工具，填写你自己的小程序 AppID。当前小程序页面使用本地演示数据，尚未接入 Java API。

## 当前线上 Web 版

访问地址：

```text
https://class-buddy-38261.app.workbuddy.host/?sharecode=GJ3K3LT2PH
```

该版本直接使用平台云服务，不依赖本地 Java 服务。

## Java 后端部署

详细步骤见 [`server/deploy/README.md`](server/deploy/README.md)。

目标架构：

```text
用户 → Nginx :80 → Spring Boot :8080 → 阿里云 RDS MySQL
```

使用云数据库时，通过环境变量注入连接信息：

```bash
export DB_URL='jdbc:mysql://your-rds-host:3306/class_buddy?sslMode=REQUIRED'
export DB_USERNAME='classbuddy'
export DB_PASSWORD='your-password'
export JWT_SECRET='at-least-32-byte-random-secret'
export CORS_ALLOWED_ORIGINS='https://your-frontend-domain'
export STORAGE_LOCAL_PATH='/var/lib/class-buddy/uploads'

java -jar target/class-buddy-server-0.1.0.jar --spring.profiles.active=cloud
```

## 主要接口

| 模块 | 方法 | 路径 | 说明 |
| --- | --- | --- | --- |
| 认证 | POST | `/api/auth/password-login` | 账号密码登录 |
| 认证 | POST | `/api/auth/wx-login` | 微信登录 |
| 认证 | POST | `/api/auth/dev-login` | 开发登录，仅 dev 环境 |
| 认证 | GET | `/api/auth/me` | 当前用户 |
| 班级 | GET/POST | `/api/classes` | 班级列表与创建 |
| 班级 | GET/POST | `/api/classes/{id}/members` | 成员管理 |
| 作业 | GET/POST | `/api/homework` | 作业列表与发布 |
| 作业 | POST | `/api/homework/{id}/submissions` | 提交作业 |
| 作业 | POST | `/api/homework/submissions/{id}/grade` | 批改作业 |
| 打卡 | GET/POST | `/api/checkin/tasks` | 打卡任务 |
| 打卡 | POST | `/api/checkin/records` | 提交打卡或重录 |
| 打卡 | POST | `/api/checkin/records/{id}/corrections` | 纠正发音 |
| 打卡 | GET | `/api/checkin/records/{id}/chain` | 查询纠正链 |
| 打卡 | GET | `/api/checkin/weekly` | 每周统计 |
| 通知 | GET | `/api/notifications` | 消息列表 |
| 通知 | POST | `/api/notifications/{id}/read`、`/api/notifications/read-all` | 标记本人通知已读 |
| 作业 | POST | `/api/homework/{id}/review` | 管理员/老师审批助教作业 |
| 学生 | GET/PUT | `/api/students/me` | 本人档案与家长信息 |
| 学生 | GET/PUT | `/api/students/{id}` | 本班 staff/admin 维护学生档案 |
| 文件 | POST/GET | `/api/files`、`/api/files/{fileName}` | 本地上传与读取图片/语音 |
| 首页 | GET | `/api/dashboard?classId=` | 按角色返回首页统计 |

完整说明见 [`server/README.md`](server/README.md)。

## 测试

```bash
cd server
mvn clean verify
```

当前包含 JWT、微信登录异常分支、打卡轮次边界和应用上下文等测试。

## 文档

- [设计审查稿](班级小管家-设计审查稿.html)：功能说明、数据库 ER 图、交互原型
- [技术实现方案](班级小管家-技术实现方案.html)：架构、接口、SQL 与部署设计
- [后端说明](server/README.md)：配置、登录、接口与错误码
- [外网部署说明](server/deploy/README.md)：阿里云 ECS + RDS 部署
- [开发贡献说明](docs/CONTRIBUTING.md)：分支、提交与开发规范
- [安全说明](docs/SECURITY.md)：密钥、数据库与漏洞报告
- [前后端重构评估](docs/BACKEND_REFACTOR.md)：参考分层规范与分阶段重构方案

## 已知限制

- 当前线上 Web 版与本地 Java 后端使用不同数据源，尚未完成切换。
- 原生小程序尚未接入云数据库。
- 文件上传为本地磁盘基础实现，不支持多实例共享和容器持久化；生产多实例需替换为对象存储。
- 系统服务部署必须将 `STORAGE_LOCAL_PATH` 配置到持久化目录并设置目录写权限。
- 作业审批、通知已读、学生家长信息维护与首页统计已提供 Java API，前端尚未接入。
- 正式上线前需要配置域名、HTTPS、ICP 备案及生产密钥。

## 许可证

本项目暂未声明开源许可证。如需开源，请先添加合适的 `LICENSE` 文件。
