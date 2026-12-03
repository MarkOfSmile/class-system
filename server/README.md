# 班级小管家 · 后端服务（class-buddy-server）

Spring Boot 3.5.16 + Java 17 + MySQL 8.4 + Flyway + JWT（HS256）实现的班级小管家后端。
无状态 API，统一响应体 `{code, message, data}`，DTO 全部使用 Java `record`，工程内无中文文件名。

## 一、环境要求

| 组件 | 版本 |
| --- | --- |
| JDK | 17（已在 17.0.20.1 验证） |
| Maven | 3.9+ |
| MySQL | 8.4 LTS（本地验证使用隔离的 MySQL 9.6 实例，DDL 兼容） |
| Redis | 不强制依赖，本工程未使用 |

上层目录 `/Users/ken/IdeaProjects/code/class-system/docker-compose.yml` 提供了 MySQL 8.4 + Redis 7 的本地编排，可直接：

```bash
cd /Users/ken/IdeaProjects/code/class-system
docker compose up -d
```

也可手动建库（utf8mb4）：

```sql
CREATE DATABASE class_buddy DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'classbuddy'@'%' IDENTIFIED BY 'Cb@2026dev';
GRANT ALL PRIVILEGES ON class_buddy.* TO 'classbuddy'@'%';
```

## 二、启动

```bash
cd server
mvn spring-boot:run
# 或
mvn clean package -DskipTests
java -jar target/class-buddy-server-0.1.0.jar
```

默认端口 `8080`，默认激活 `dev` profile。启动后 Flyway 自动执行 `V1__init.sql` 建 10 张表；
JPA `ddl-auto: none`，表结构完全由 Flyway 管理。

指定生产 profile（会关闭 dev-login）：

```bash
java -jar target/class-buddy-server-0.1.0.jar --spring.profiles.active=prod
```

## 三、配置说明

| 配置 | 默认值 | 说明 |
| --- | --- | --- |
| `spring.datasource.url` | `jdbc:mysql://localhost:3306/class_buddy?...` | MySQL 连接 |
| `spring.datasource.username` | `classbuddy` | 数据库账号 |
| `spring.datasource.password` | `Cb@2026dev` | 数据库密码 |
| `spring.flyway.enabled` | `true` | 自动迁移 |
| `jwt.secret` | 开发环境默认值 | **HS256 密钥，至少 32 字节**，生产必须用 `JWT_SECRET` 覆盖 |
| `jwt.expiration-ms` | `604800000` | 令牌有效期（7 天） |
| `wx.appid` / `wx.secret` | 空 | 用 `WX_APPID` / `WX_SECRET` 环境变量注入 |
| `wx.code2session-url` | `https://api.weixin.qq.com/sns/jscode2session` | 可替换为代理/测试网关 |
| `class-buddy.dev-login-enabled` | `false` | 仅在 `application-dev.yml` 置为 `true` |

依赖说明：Flyway 10+ 把 MySQL 支持拆到独立模块，因此 pom 中同时包含
`flyway-core` 与 `flyway-mysql`（版本由 `flyway.version=11.20.3` 覆盖，已验证 MySQL 9.4 及以下，覆盖 8.4）。
`mysql-connector-j` 为 runtime 作用域。

## 四、账号与登录

### 1. 微信登录（真实）

```bash
curl -X POST http://localhost:8080/api/auth/wx-login \
  -H 'Content-Type: application/json' -d '{"code":"<小程序 wx.login 的 code>"}'
```

服务端会真实调用可配置的 code2session，用返回的 `openid` 查找用户，首次登录自动创建 `STUDENT` 账号，
然后签发 JWT。**未配置 `wx.appid` / `wx.secret` 时返回明确的 503**，不会伪造 openid、不会假登录成功。

### 2. 开发登录（仅 dev）

```bash
curl -X POST http://localhost:8080/api/auth/dev-login \
  -H 'Content-Type: application/json' \
  -d '{"displayName":"Admin","role":"ADMIN"}'
```

`role` 取值：`ADMIN` / `TEACHER` / `ASSISTANT` / `STUDENT`。
返回 `{token, tokenType:"Bearer", expiresInSeconds, user}`。相同 `displayName + role` 会得到同一个账号
（确定性 openid `dev:<uuid>`），不会因重复调用触发唯一约束冲突。

`dev-login` 由三道条件控制：`@Profile("dev")` + `@ConditionalOnProperty(class-buddy.dev-login-enabled=true)`
+ `AuthService` 内 `Environment.acceptsProfiles("dev")`。非 dev profile 下端点不注册（404）。

### 3. 后续请求带上令牌

```bash
curl http://localhost:8080/api/auth/me -H 'Authorization: Bearer <token>'
```

## 云数据库启动（阿里云 RDS）

使用 `cloud` profile 时，数据库连接必须通过环境变量注入，密码不写入配置文件：

```bash
export DB_URL='jdbc:mysql://rm-xxxx.pg.rds.aliyuncs.com:3306/class_buddy?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&sslMode=REQUIRED'
export DB_USERNAME='classbuddy'
export DB_PASSWORD='你的数据库密码'
export JWT_SECRET='至少32字节的高熵随机密钥'

java -jar target/class-buddy-server-0.1.0.jar --spring.profiles.active=cloud
```

首次启动前，在 RDS 中创建数据库 `class_buddy`（utf8mb4 / utf8mb4_unicode_ci）和最小权限应用账号。Flyway 会自动建表；如果目标数据库已有表，请先确认是否允许 `baseline-on-migrate`。

**网络与安全要求**：

1. 将后端服务器的 IP 加入 RDS 白名单；不要把数据库端口直接开放到 `0.0.0.0/0`。
2. 应用账号只授予 `class_buddy.*` 的 `SELECT / INSERT / UPDATE / DELETE / CREATE / ALTER / INDEX` 权限，Flyway 迁移需要建表权限。
3. 示例使用 `sslMode=REQUIRED` 加密连接；生产环境建议下载 RDS CA 证书并改用 `sslMode=VERIFY_IDENTITY` 验证服务器证书。
4. 后端部署到与 RDS 相同的阿里云 VPC 内网时，使用内网地址，性能和安全性更好。

## 五、统一响应与错误码

成功：`{"code":200,"message":"ok","data":{...}}`；失败：`{"code":<HTTP状态码>,"message":"...","data":null}`。

| code | 场景 |
| --- | --- |
| 400 | 参数校验失败、业务规则拒绝（如超过 3 轮重录、作业已截止） |
| 401 | 未认证 / JWT 无效或过期 |
| 403 | 权限不足、非本班成员 |
| 404 | 资源不存在 |
| 409 | 数据库唯一冲突（重复成员、重复提交等） |
| 502/503 | 微信 code2session 上游错误 / 未配置微信登录 |
| 500 | 未预期异常（记录日志，不暴露堆栈） |

`GlobalExceptionHandler` 统一处理 `ApiException`、参数校验异常、认证/授权异常、数据库唯一冲突。
`@CurrentUser` 参数解析器把 JWT 解析出的 `AuthUser` 注入 Controller。

## 六、接口清单

所有接口除登录外都要求 `Authorization: Bearer <token>`。

| 方法 | 路径 | 权限 | 说明 |
| --- | --- | --- | --- |
| POST | `/api/auth/wx-login` | 公开 | 微信 code2session 登录 |
| POST | `/api/auth/dev-login` | 公开（仅 dev） | 开发登录 |
| GET | `/api/auth/me` | 登录 | 当前用户 |
| GET | `/api/classes` | 登录 | 管理员看全部；其他仅看已加入的班级 |
| POST | `/api/classes` | ADMIN | 建班，创建者自动成为班级 ADMIN 成员 |
| GET | `/api/classes/{id}/members` | 本班成员 | 成员列表 |
| POST | `/api/classes/{id}/members` | 本班老师/助教/管理员 | 添加成员，body `{"userId":1,"roleInClass":"STUDENT"}`；添加学生时自动建 `students` 档案 |
| DELETE | `/api/classes/{id}/members/{userId}` | 本班老师/助教/管理员 | 移除成员（同时支持 `?userId=` 形式） |
| GET | `/api/homework?classId=&status=` | 本班成员 | 作业列表；学生看不到 `pending_approval` / `draft` |
| POST | `/api/homework` | 本班老师/助教/管理员 | 老师/管理员发布为 `published`，助教发布为 `pending_approval` |
| GET | `/api/homework/{id}` | 本班成员 | 作业详情 |
| POST | `/api/homework/{id}/submissions` | 本班学生 | 提交/重交自己的作业，body `{"content":"...","imageUrls":["..."]}` |
| POST | `/api/homework/submissions/{id}/grade` | 老师/助教/管理员 | 批改，body `{"grade":"A","comment":"..."}` |
| GET | `/api/checkin/tasks?classId=` | 本班成员 | 打卡任务列表 |
| POST | `/api/checkin/tasks` | 本班老师/助教/管理员 | 新建任务，`cycle` 支持 `DAILY` / `WEEKLY` |
| GET | `/api/checkin/tasks/{id}/records?date=YYYY-MM-DD` | 本班成员 | 学生仅看自己的记录；老师/助教看本班全部 |
| POST | `/api/checkin/records` | 本班学生 | 打卡，支持 `parentRecordId` 重录（`round` 自动 +1，最多 3 轮） |
| POST | `/api/checkin/records/{id}/corrections` | 老师/助教/管理员 | 发音纠正，写入纠正记录并通知学生 |
| GET | `/api/checkin/records/{id}/chain` | 本班成员 | 重录链（按 round 升序）+ 每轮纠正 |
| GET | `/api/checkin/weekly?classId=&weekStart=YYYY-MM-DD` | 本班成员 | 周报，返回周一至周日 7 天的任务数/应交/已交/缺交 |
| GET | `/api/notifications?unreadOnly=true` | 登录 | 当前用户通知列表与未读数 |

权限要点：

- `ADMIN` 全局可见；`TEACHER` / `ASSISTANT` 只能访问自己作为有效成员加入的班级，且需具备本班管理角色；
  `STUDENT` 只能读写自己的提交/打卡记录。
- 重录要求父记录与本次的 `taskId / studentId / checkinDate` 一致；父记录被标记为 `superseded`；
  数据库唯一键 `(task_id, student_id, checkin_date, round)` 兜底，重复轮次返回 409。
- 新作业发布、作业批改、发音纠正会写入 `notifications`。

## 七、安全说明

1. **无状态 JWT**：`SessionCreationPolicy.STATELESS`，关闭 CSRF，不使用 Cookie/Session；
   令牌签名算法 HS256，密钥长度强制 ≥ 32 字节（`JwtTokenService` 构造时校验，不足则启动失败）。
2. **生产必须**通过 `JWT_SECRET` 注入高熵密钥，替换 `application.yml` 中的开发默认值，并按需缩短有效期。
3. **不要伪造微信登录**：未配置 appid/secret 时 `/api/auth/wx-login` 返回 503；
   上游返回 `errcode != 0` 或缺 `openid` 时返回 502，绝不生成假用户。
4. **dev-login 仅限本地**：切换 `--spring.profiles.active=prod`（或非 dev）后该端点自动消失；
   上线前同时更换数据库默认口令 `Cb@2026dev`。
5. 所有写接口都有角色/班级数据权限校验；参数用 Jakarta Validation 校验；
   数据库唯一冲突统一映射为 409，避免 500 与信息泄露。
6. 生产建议补充：HTTPS、网关限流、CORS 白名单、密钥轮换与令牌吊销（如需吊销可引入 Redis 黑名单，
   当前工程未强制依赖 Redis）、审计日志与手机号等敏感字段脱敏。

## 八、测试

```bash
cd server
mvn test      # 16 个测试
mvn verify    # 编译 + 测试 + 打包可执行 jar
```

测试内容：

- `JwtTokenServiceTest`：短密钥拒绝、签发/解析往返、篡改令牌、过期令牌。
- `WxLoginServiceTest`：未配置时 503 且**不发起 HTTP 调用**、正常 openid 解析、微信 errcode 透传 502。
- `CheckinRoundsTest`：重录轮次边界（最多 3 轮）。
- `ClassBuddyApplicationTests`：Spring 上下文加载 + MockMvc 冒烟（401、503、dev-login 签发 JWT、`/me`）。
  该测试排除数据源/JPA/Flyway 自动配置并用 `@MockitoBean` 注入 Repository，因此**不需要本地 MySQL**。

## 九、自检结果与限制

已完成自检：

- `mvn verify` 通过，16/16 测试通过，生成可执行 jar。
- `V1__init.sql` 在隔离 MySQL 实例上实际执行成功：10 张表、全部 `utf8mb4_unicode_ci`、
  6 组唯一索引、JSON/ENUM/`round`/`is_read` 列类型正确。
- 应用连接真实 MySQL 启动成功：Flyway 应用 V1、JPA 与全部 Repository 查询正常初始化、
  10 张表可读写；并端到端验证了登录、建班、成员添加/删除、409 冲突、作业发布/提交/批改、
  助教 `pending_approval`、打卡三轮重录与第 4 轮拒绝、纠正、链、周报、通知、401/403/404/400。

限制与后续工作：

- 本机 `localhost:3306` 已有一个 MySQL 实例，但用 compose 中的 `classbuddy/Cb@2026dev` 与
  `root/Root@cb2026` 均无法认证（应为其他用途的实例、凭据不同）。因此真实启动验证使用了
  **独立临时 MySQL 实例（端口 3307、独立 datadir，验证后已清理）**，未改动现有 3306 实例。
  临时实例版本为 Homebrew MySQL 9.6（Flyway 11.20.3 已验证至 9.4），未在字面上的 MySQL 8.4 上跑过；
  使用 compose 的 `mysql:8.4` 即为目标环境。
- 未提供真实微信 `appid/secret`，因此未与微信服务器联调；代码路径通过 mock 测试与 503 分支验证。
- `pending_approval` 作业目前只有发布与查询，审批通过（改为 `published`）的端点不在本次需求范围内。
- 音频/图片以 URL 字符串 (`audio_url` / `image_urls`) 存储，文件上传与对象存储需另行接入。
- 通知只提供 `GET` 列表，未提供“标记已读”端点；`is_read` 字段已在表中预留。
- `students.parent_openids`（家长 openid 列表）已建表并映射，当前接口未暴露维护入口。
