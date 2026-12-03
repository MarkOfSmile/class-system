# 开发贡献说明

## 分支约定

- `main`：稳定代码，禁止直接推送未验证修改
- `feature/<name>`：新功能
- `fix/<name>`：问题修复
- `docs/<name>`：文档调整
- `chore/<name>`：构建、依赖与工程配置

## 提交信息

使用简洁的 Conventional Commits 风格：

```text
feat: 新增每周打卡统计
fix: 修复纠正链返回顺序
docs: 补充云数据库部署说明
refactor: 重构作业提交服务
test: 补充打卡轮次边界测试
```

## 开发流程

1. 从最新 `main` 创建功能分支。
2. 完成代码与必要的测试。
3. 更新对应 README 或设计文档。
4. 本地执行验证。
5. 提交 Pull Request，说明变更内容、影响范围和测试结果。

## 后端验证

```bash
cd server
mvn clean verify
```

要求：

- 新增业务逻辑应补充单元测试或集成测试。
- 不得绕过安全校验或关闭测试来让构建通过。
- 数据库结构变更必须新增 Flyway 脚本，不允许直接修改已执行的 `V1__init.sql`。
- 接口必须经过认证、角色和班级数据范围校验。

## 前端验证

```bash
cd app
npm install
npm run build
```

要求：

- 不得将数据库密码、JWT 密钥、微信 AppSecret 写入前端代码。
- 新接口调用应处理加载、失败和空数据状态。
- 提交前检查控制台无异常。

## 代码规范

- Java 包名统一小写，根包固定为 `com.zmy.classbuddy`。
- 实体、Repository、Service、Controller 按现有分层放置。
- 对外 DTO 使用 `record`，不直接返回 JPA 实体。
- 前端组件保持单一职责，数据访问与页面展示分离。
- 不提交构建产物、日志、`.env`、私钥和本机配置文件。

## Pull Request 检查清单

- [ ] 功能符合设计文档
- [ ] 后端测试通过
- [ ] 前端构建通过
- [ ] 未包含密码、Token、私钥等敏感信息
- [ ] 已更新必要文档
- [ ] 数据库变更新增 Flyway 脚本
- [ ] 已考虑越权、重复提交和异常场景
