# 架构说明

## 1. 分层与依赖

```
canvis-workspace (pom)
├── canvis-root-pom                 # 版本/插件管理，不写业务
├── canvis-library
│   ├── canvis-library-utility      # 纯 JDK 工具 + 集群/注册中心客户端 + DTO/异常
│   ├── canvis-library-spring       # 依赖 spring-data-jpa，提供方言/分页/异常处理
│   └── canvis-library-persist      # 版本化 DDL 存储过程 + SCHEMA_VERSIONS（无业务表）
├── canvis-shared
│   ├── canvis-registry-server      # 5757，纯 JDK HttpServer + Socket
│   └── canvis-registry-monitor     # 8081 /reg，Spring Boot
├── canvis-service
│   ├── canvis-service-core         # 8080 /core，DBC 规则库
│   └── canvis-service-persist      # 子模块：DBC 表 SQL + Ant（复用 library-persist 过程）
└── canvis-db                       # 只编排 reset/upgrade
```

依赖规则：

- 编译期：`core → library-spring → library-utility`；`monitor → library-spring`；
  `registry-server → 仅 JDK/slf4j/commons-lang3`。
- 运行期：core 不调用其他业务服务；注册中心只下发配置，不参与请求链路。
- 禁止：service 依赖 shared 的 Java 代码；shared 依赖 service；library 反向依赖 service。

## 分页与未来的 GraphQL

- core 的 REST 接口返回 `List<T>` / `T[]`，与 GStar 的 service-core 一致。
- 分页基础设施保留在 library 中，供后续 GraphQL 使用：
  - `PageInfo<T>`（library-utility）：`pageSize/pageNum/totalCount/hasNext/oriQuery`；
  - `PageHelper`（library-utility）：从查询参数构造 `PageInfo`，生成上一页/下一页；
  - `PageConvertor`（library-spring）：Spring Data `Page` → `PageInfo`；
  - `RestContextProxy` / `CursorPaginationHelper`（library-spring）：游标分页。
- `DbcRuleDaoImpl.page(query, pageInfo)` 与 `DbcRuleService.getRulesPage(query, pageInfo)`
  是给 GraphQL 预留的分页入口，目前没有 REST 调用方。
- 尚未创建 dashboard/graphql 模块；新增时应作为独立的 service 模块，不在 core 内写前端聚合逻辑。

## 2. 运行时

```
client ──► core :8080 /core ──► MySQL :3306 canvis
                  │
                  └─(可选 simple 模式注册)─► registry :5757
monitor :8081 /reg ──(注册/读配置)──────────► registry
```

core 的 `rs-mode=none` 时完全不连注册中心；`simple` 时按
`register=namespace|srvName|http|serviceUrl|appName` 注册，5s 心跳，60s 未 ping 视为下线。

## 3. DBC 业务链路

```
POST /core/dbc/upload (multipart: brand + file；可选 query overwriteManual)
  └─ DbcImportService
       ├─ 校验 brand / 文件：非空、.dbc 或 .txt、≤20MB
       ├─ SHA-256，按 (brand, hash) 判重
       ├─ DbcParser：BO_ / SG_ / VAL_ → DbcMessage / DbcSignal
       ├─ 每报文：DbcRuleSyncService.syncModule(brand, canId, rules, overwriteManual)
       │    ├─ 按 (canId, ruleName) 差异同步：新增/原地更新/删除旧导入规则
       │    └─ 手工规则（importUuid 为空）默认保留，overwriteManual=true 才覆盖
       └─ 更新 RULE_COUNT，返回单个 DbcImportResponse（含同步计数）

GET/POST/PUT/DELETE /core/dbc/{getRule/{uuid},getRules,add,update/{uuid},delete,delete-batch}
  └─ DbcRuleService → DbcRuleDaoImpl → IDbcRuleDao
```

要点：

- 品牌是一等字段：判重、唯一约束、同步、查询全部带 `brand`。
- 解析与入库在同一个事务里；任何一行格式错误整批回滚（400）。
- 原始 DBC 字节只存在于请求内存，不落库。
- 哈希命中直接返回，`duplicate=true`、`messageCount=0`（未重新解析），六个同步计数均为 0。
- 差异同步保留已存在导入规则的 `id`/`uuid`/`created`，只更新业务字段、`importUuid` 与 `updated`；
  新文件缺失的旧导入规则删除，手工规则默认保护，响应给出 `added/updated/deleted/skippedManual/preservedManual/overwrittenManual`。
- 手工新增/修改要求 `(brand, canId, ruleName)` 唯一；删除按 UUID。
- `DbcParser` 解析 `BO_`/`SG_`/`VAL_`，`CM_`/`BA_`/`SG_MUL_VAL_` 等段落忽略；信号行必须匹配完整的
  `start|length@order± (factor,offset) [min|max] "unit" receivers` 格式；信号名后的
  `M`/`m<value>`/`m<value>M` 复用标记会被接受并忽略。
- `VAL_` 值标签按 `(CAN_ID, 信号名)` 关联，导入时序列化为 `valJson` 写入 `VAL_TXT`。

## 4. DAO 约定

```java
public interface IDbcRuleDao extends JpaRepository<DbcRule, Long>, JpaSpecificationExecutor<DbcRule> { ... }

@Repository
public class DbcRuleDaoImpl {          // 不实现接口
  private final IDbcRuleDao dao;
  public PageInfo<?> page(...) { ... PageConvertor.convert(dao.findAll(spec, pageable), pageInfo); }
}
```

- 接口只声明派生查询 / `@Query`；实现类负责组合 `Specification`、排序与分页。
- 分页统一走 `PageConvertor`，返回 `PageInfo`（字段 `data/pageSize/pageNum/totalCount`）。
- 查询不到单条时抛 `DataNotFoundError`（由 `DefaultGlobalExceptionHandler` 转 404）。

DTO 约定（与 GStar 一致）：

- Controller/Service 对外只用 `record` DTO（`DbcRuleDto`、`DbcRuleRequest`、
  `DbcImportResponse` 等），每个都有 `of().field(...).build()` 的 Builder。
- Entity 不出 DAO/Service 边界；`converters/` 负责 Entity ↔ DTO。
- 分页在 Service 层把 `PageInfo<Entity>` 映射为 `PageInfo<Dto>`。

## 5. 建表机制

- `canvis-library/canvis-library-persist` 安装 18 个 DDL 存储过程并引导 `SCHEMA_VERSIONS`，
  自身不含业务表。GStar 的 `esona-library-persist` 之所以有表，是因为 `library-spring` 提供
  audit/task/event/template/element 等共享 DAO；CanVis 的 library 没有这类领域对象，
  强行建表只会产生无主表，因此这里只承接 library 级 schema 工具链。
  `canvis-service/canvis-service-persist/build/ant/build.xml` 先 `ant` 调用它，
  再执行 DBC 表脚本，定义 `reset-schema-all` / `upgrade-schema-all`。
- `canvis-library-persist` 以 `delimiter="/"` 安装存储过程，`canvis-service.xml` 再以
  `delimiter=";"` 执行 `canvis-tables/*.sql`。
- `SCHEMA_VERSIONS(NAME, VERSION)` 保证每个对象只执行一次；版本号只增不改。
- 唯一入口（在 `canvis-service/` 下）：`mvn clean install -P reset_canvis_db -pl canvis-service-persist`。
- `canvis-db` 只转发到 persist，不持有任何 SQL。

## 6. 与 GStar 的差异

| 项 | GStar | CanVis |
| --- | --- | --- |
| 业务 | ESP/工作流/内容/多服务 | 单服务 DBC 规则库 |
| 跨服务调用 | 大量 Broker | 无 |
| 表 | service/shared 重复建（36 张重叠） | 一表一 owner，无重复 |
| Job 模型 | CV_INGEST_JOB / CV_ANALYSIS_JOB | 不建，导入是同步请求 |
| 文件 | shared-file 存库 | 不落库 |
| Auth/Key/Kafka/Dozer | 有 | 全部移除 |
| DDL | 存储过程 + SCHEMA_VERSIONS | 相同（方案 A），入口改为 profile 命令 |
