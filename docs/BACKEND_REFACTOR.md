# 后端重构评估

参考基线：`purchase/sourcing/sourcing-negotiation` 及其工程规范。

## 结论

可以重构，但不能直接照搬五模块 DDD 结构。

参考项目采用：

```text
sourcing-negotiation-api
sourcing-negotiation-application
sourcing-negotiation-domain
sourcing-negotiation-infrastructure
sourcing-negotiation-web
```

这套结构解决的是：多团队并行、多个聚合与状态机、跨域调用、外部适配器替换、编译依赖隔离。

当前 class-buddy 后端：

- 单个 Spring Boot 应用，单模块构建
- 10 个 Service、9 个 Controller、12 个实体
- 业务边界清晰，没有跨域 RPC
- 已有 42 个自动化测试

直接拆五个 Maven 模块，收益低于维护成本，属于过度设计。

## 应学习的原则

| 原则 | 参考项目做法 | 当前项目是否适用 |
| --- | --- | --- |
| 状态流转封装在实体 | `checkEditable()`、`submit()` | 适用，当前 Service 直接 `setStatus()` |
| 读写职责分离 | CmdService / QueryService | 适用，作业和打卡服务混合读写 |
| 事务边界明确 | 写事务收敛到仓储实现 | 部分适用，JPA 下可保留 Service 写事务 |
| DTO 不泄漏实体 | Web/Application DTO 分层 | 已基本做到，DTO 使用 record |
| 依赖倒置 | domain 定义仓储接口 | JPA Repository 已是接口，暂不额外包一层 |
| 统一权限校验 | Passport + QueryScope | 已由 `AccessControl` 集中实现 |
| 软删除 | `delete_at > 0` | 当前以状态字段软停用，业务语义不同，不必照搬 |
| 多租户 | `tenant_id` 自动过滤 | 当前为单校部署，暂不需要 |

## 不建议照搬的部分

1. **五模块拆分**：当前没有跨域调用，拆模块只会增加 pom、包路径和发布复杂度。
2. **PO / Entity / Info / Bo / Root 全套对象**：当前只有 JPA 实体和 DTO，没有 MyBatis PO；强行增加转换层会产生大量样板代码。
3. **仓储再包一层接口**：Spring Data JPA Repository 已经是接口，再加 `XxxRepository` + `XxxRepositoryImpl` 的收益很低。
4. **Service 完全禁止事务**：参考项目的事务落在 MyBatis 仓储，JPA 下写用例在 Service 开事务更自然。应保留“一个写用例一个事务 owner”，而不是机械搬到仓储。
5. **为每个查询建 FindService**：当前查询规模小，按业务拆分 Query Service 即可。

## 重构方案

### 阶段一：领域行为收敛（低风险，已实施）

- `HomeworkEntity` 封装创建、审批、可提交性判断。
- `HomeworkSubmissionEntity` 封装提交与批改状态变更。
- `HomeworkService` 只做权限校验、加载实体、调用领域方法、保存、发通知。
- 保持现有 REST 接口、数据库结构和响应字段不变。

### 阶段二：读写服务分离

- 将 `HomeworkService` 拆为：
  - `HomeworkCommandService`：创建、审批、提交、批改
  - `HomeworkQueryService`：列表、详情、可见性过滤
- 将 `CheckinService` 拆为：
  - `CheckinCommandService`：建任务、打卡、重录、纠正
  - `CheckinQueryService`：任务、记录、纠正链、周统计
- Controller 按读写分别注入，不改 URL。

### 阶段三：按业务模块整理包结构

```text
com.zmy.classbuddy
├── common
├── security
├── config
└── module
    ├── auth
    ├── klass
    ├── homework
    ├── checkin
    ├── student
    ├── dashboard
    ├── notification
    └── file
```

每个模块内部保留 `controller / service / entity / repository / dto`。这是“包级模块化”，不拆 Maven 子模块。

### 阶段四：契约与质量门禁

- 禁止 Controller 直接依赖 Repository。
- 禁止 Service 直接修改状态字段，统一走实体方法。
- 写方法必须明确事务边界。
- 新增业务状态流转必须有测试。
- 对外响应禁止直接返回 JPA 实体。
- 领域异常统一使用业务异常类型，不把 HTTP 状态散落到实体。

## 当前不做的重构

- 不拆五个 Maven 模块。
- 不引入 MyBatis-Plus 替换 JPA。
- 不增加 PO/Info/Bo/Root 五套对象。
- 不引入多租户和复杂数据权限引擎。

## 验收标准

阶段一完成后：

- 现有 API 路径和响应结构不变。
- 42 个现有测试全部通过。
- 作业审批、提交、批改的状态判断不再散落在 Service。
- `mvn verify` 构建成功。
