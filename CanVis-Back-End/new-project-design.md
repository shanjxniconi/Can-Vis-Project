# 新项目设计文档（v3：多品牌 DBC 规则库）

> 基于 GStar/ESONA 结构裁剪。第一版做多品牌 DBC 上传、解析、入库与手工维护；
> 数据结构见 `database-design.md`；命令速查见 `terminal-instructions.md`。

## 1. 目标与范围

**做**：

- 按品牌上传单个 `.dbc`/`.txt`（≤20MB），解析 `BO_` / `SG_`，写入
  `CV_DBC_IMPORT` + `CV_DBC_RULE`。
- 按 `(BRAND, SHA-256)` 幂等；导入按业务键差异同步：报文按 `(BRAND, CAN_ID)`、规则按 `(BRAND, CAN_ID, RULE_NAME)` 原地更新/新增，仅删除新文件缺失的旧导入规则，默认保护手工规则（可选 `overwriteManual` 覆盖）。
- Criteria 分页查询规则（品牌/报文/CAN ID/信号名/发送节点），以及手工新增、修改、
  单条删除、批量删除。
- 保留 GStar 的工程骨架：Maven 分层、5757 注册中心、Ant + 存储过程的版本化建表、
  JPA + Hikari、`IXxxDao` + `XxxDaoImpl`、Record + Builder 的 DTO。

**不做（第一版）**：

- 文件落库（无 `CV_FILE` / `CV_FILE_CHUNK`，无 shared-file 模块）。
- Job/Task 包装（无 `CV_INGEST_JOB` / `CV_ANALYSIS_JOB`，导入是同步请求）。
- CSV 解码与结果入库（后续版本：≤20MB、≤100001 行，按已入库规则解码）。
- analysis 指标（`CV_ANALYSIS_RESULT` 首版不建）。
- Kafka、Auth、Key、ESP、et-data-lib、Dozer。
- GraphQL 与 dashboard（当前只有 core；后续给前端加 GraphQL 时再建，分页基础设施 `PageInfo`/`PageConvertor` 已保留）。

## 2. 技术选型

| 项 | 选择 |
| --- | --- |
| JDK | 17（release 17） |
| Spring Boot | 2.6.15，`javax.persistence`（暂不迁 jakarta） |
| 持久化 | Spring Data JPA + Hibernate 5.6.15.Final + HikariCP |
| 数据库 | MySQL 8，schema `canvis`，表前缀 `CV_` |
| 建表 | Ant + 存储过程 + `SCHEMA_VERSIONS`（方案 A） |
| 注册中心 | 自研 5757，`simple` / `none` |
| 构建 | Maven 多模块，离线可用（`mvn -o`） |

## 3. 模块结构

```
CanVis-Back-End
├── pom.xml                          # canvis-workspace
├── canvis-root-pom                 # canvis-pom：版本 + 插件
├── canvis-library
│   ├── canvis-library-utility      # com.canvis.lib.utility
│   ├── canvis-library-spring       # com.canvis.lib.spring
│   └── canvis-library-persist      # DDL 存储过程 + SCHEMA_VERSIONS（无业务表）
├── canvis-shared
│   ├── canvis-shared-registry
│   │   ├── canvis-registry-server  # com.canvis.reg.srv，5757
│   │   └── canvis-registry-monitor # com.canvis.reg.monitor，8081 /reg
├── canvis-service
│   ├── canvis-service-core         # com.canvis.service.core，8080 /core
│   └── canvis-service-persist      # SQL + 存储过程 + Ant（service 的子模块）
├── canvis-db                       # 只编排 reset/upgrade
├── deploy                          # Dockerfile / k8s / nginx
├── docs
├── swagger
├── database-design.md
└── new-project-design.md
```

依赖方向：`core → library-spring → library-utility`；`monitor → library-spring`；
`registry-server` 只依赖 JDK + slf4j + commons-lang3；`canvis-db` / persist 不含 Java。

## 4. 运行时

| 服务 | 端口 | context-path | 说明 |
| --- | --- | --- | --- |
| `canvis-registry-service` | 5757 / 8080 | — | Socket 注册 + HTTP 健康检查 |
| `canvis-monitor-service` | 8081 | `/reg` | 注册中心监控 |
| `canvis-core-service` | 8080 | `/core` | DBC 规则库 |

注册协议（`simple` 模式）：

```
客户端 → 5757:  register=<namespace>|<srvName>|http|<serviceUrl>|<appName>
心跳:            ping（5s）
服务端 → 客户端:  Base64 编码的配置消息（cfg:...）
```

`none` 模式不连注册中心；`canvis.cluster.reg-server` 默认 `localhost:5757`。

## 5. 领域模型

```
DbcImport (CV_DBC_IMPORT)          DbcRule (CV_DBC_RULE)
  uuid                               uuid
  brand                              brand
  fileName                           importUuid  ──► DbcImport.uuid
  fileHash (UK: brand+hash)          msgName / transmitterName / msgDlc / canId
  ruleCount                          ruleName
  importedAt                         startBit / bitLength / byteOrder / signed
                                     factor / offsetValue / minValue / maxValue
                                     ruleUnit / receivers / ruleFormula / valJson

ExtraFormula (CV_EXTRA_FORMULA)
  uuid / ruleUuid (UK, 1:1 DbcRule.uuid) / formulaType (NORMAL|COUNTER)
  counterBits (1..64, null 用 rule.bitLength)
  formula / description
```

解析规则：

- `BO_ <id> <name>: <dlc> <transmitter>` 开始一个报文；`id & 0x1FFFFFFF`。
- `SG_ <name> [M|mN] : <start>|<len>@<0|1><+|-> (<factor>,<offset>) [<min>|<max>] "<unit>" <receivers>`。
- `@0` → `MOTOROLA`，`@1` → `INTEL`；`-` → `SIGNED=true`。
- `VAL_ <id> <signal> <value> "<text>" ...` 解析为值标签，按 `(CAN_ID, 信号名)` 关联信号，
  导入后写入 `VAL_TXT`，对外 DTO 字段为 `valJson`（JSON 数组）；`SG_MUL_VAL_` 暂不解析。
- 其他段落（`CM_`、`BA_`、`SG_MUL_VAL_`…）忽略。
- 公式校验：字符白名单 + 递归下降语法校验（限制长度/嵌套/函数参数）；NORMAL 只允许变量 x 且必须含 x；
  COUNTER 允许 x/c/span 且至少一个；不使用 eval/SpEL。求值由 `FormulaEvaluator` 用 BigDecimal 完成。

## 6. API

所有路径都带 core 的 context-path，前缀为 `/core`。

| 方法 | 路径 | 入参 | 返回 |
| --- | --- | --- | --- |
| POST | `/core/dbc/upload` | multipart：`brand`、`file`（单个 `.dbc`/`.txt`，≤20MB）；可选 query `overwriteManual`（默认 false） | `DbcImportResponse` |
| GET | `/core/dbc/getRule/{uuid}` | `uuid`（路径参数） | `DbcRuleDto` |
| GET | `/core/dbc/getRules` | `brand`、`msgName`、`canId`、`ruleName`、`transmitterName` | `List<DbcRuleDto>`（按 id 升序） |
| POST | `/core/dbc/add` | `DbcRuleRequest` | `DbcRuleDto` |
| PUT | `/core/dbc/update/{uuid}` | `uuid`（路径参数）、部分 `DbcRuleRequest`（null/空白=不修改） | `DbcRuleDto` |
| DELETE | `/core/dbc/delete/{uuid}` | `uuid`（路径参数） | 204，无响应体 |
| DELETE | `/core/dbc/delete-batch` | JSON 数组 `["uuid", ...]` | 204，无响应体 |
| POST | `/core/dbc/extraFormula/add` | `ruleUuid`、`formula`、可选 `formulaType`（默认 NORMAL）、`counterBits`、`description` | `ExtraFormulaDto` |
| GET | `/core/dbc/extraFormula/get/{uuid}` | 路径 uuid | `ExtraFormulaDto` |
| GET | `/core/dbc/getExtraFormulaByRuleUuid/{ruleUuid}` | 路径 ruleUuid | `ExtraFormulaDto` |
| PUT | `/core/dbc/extraFormula/update/{uuid}` | 路径 uuid；部分 `formula`/`formulaType`/`counterBits`/`description` | `ExtraFormulaDto` |
| DELETE | `/core/dbc/extraFormula/delete/{uuid}` | 路径 uuid | 204，无响应体 |
| GET | `/core/health-check` | — | `HealthCheckDto[]` |

`DbcImportResponse`：`brand, fileName, importUuid, fileHash, ruleCount, messageCount, duplicate, importedAt, added, updated, deleted, skippedManual, preservedManual, overwrittenManual`。`duplicate=true` 时六个计数均为 0；手工规则以 `importUuid` 为空识别。

`ExtraFormulaDto`：`id, uuid, ruleUuid, formulaType, counterBits, formula, description, created, updated`。
`formulaType` 默认 `NORMAL`；`COUNTER` 的公式变量为 `x`（DBC 计算值）、`c`（有符号跳变计数）、
`span`（`2^counterBits * rule.factor`）。

错误：参数/格式错误 400（`ErrorResponseDto`），未找到 404，数据库异常 500。

## 7. 数据库与 DDL

四张表：`CV_DBC_IMPORT`、`CV_DBC_RULE`、`CV_EXTRA_FORMULA`、`SCHEMA_VERSIONS`。字段见 `database-design.md`。

建表机制（方案 A，照搬 GStar）：

- 存储过程：`CREATE_TABLE` / `ALTER_TABLE` / `ALTER_CONSTRAINT` / `CREATE_INDEX` / `DROP_INDEX` 等 18 个。
- 每个对象执行前查 `SCHEMA_VERSIONS(NAME, VERSION)`；版本号只追加。
- 表脚本固定写法：

```sql
CALL CREATE_TABLE('CV_DBC_RULE',1,'ID','LONG','','NOT NULL','PRIMARY KEY');
CALL ALTER_TABLE('CV_DBC_RULE','CV_DBC_RULE.UUID',1,'ADD','UUID','CHAR(64)','','NOT NULL');

-- v2: 多品牌
CALL ALTER_TABLE('CV_DBC_RULE','CV_DBC_RULE.BRAND',2,'ADD','BRAND','VARCHAR(64)','','NOT NULL');
CALL DROP_INDEX('CV_DBC_RULE','CV_DBC_RULE.UK_2',2);
CALL ALTER_CONSTRAINT('CV_DBC_RULE','CV_DBC_RULE.UK_3',2,'ADD',' ADD CONSTRAINT ... UNIQUE (BRAND, MSG_NAME, CAN_ID, RULE_NAME)');
```

- 唯一命令（仓库根目录）：

```bash
mvn clean install -P reset_canvis_db -pl canvis-service/canvis-service-persist
mvn clean install -P upgrade_canvis_db -pl canvis-service/canvis-service-persist
```

- `canvis-library-persist` 提供 18 个 DDL 存储过程并创建 `SCHEMA_VERSIONS`；
  `canvis-service-persist` 通过 Ant 先调用它，再执行 DBC 表脚本。

- Ant：`<sql delimiter="/" delimitertype="row">` 执行过程；`<sql delimiter=";" delimitertype="normal">` 执行表脚本。
- `ddl-auto=none`，应用不建表。

## 8. DAO 设计

```java
public interface IDbcRuleDao extends JpaRepository<DbcRule, Long>, JpaSpecificationExecutor<DbcRule> {
  Optional<DbcRule> findByUuid(String uuid);
  boolean existsByBrandAndCanIdAndRuleName(String brand, Integer canId, String ruleName);
  List<DbcRule> findByBrandAndCanIdOrderByRuleNameAsc(String brand, Integer canId);
  int deleteByUuidIn(Collection<String> uuids);
}

@Repository
public class DbcRuleDaoImpl {
  public PageInfo<?> page(DbcRuleQuery query, PageInfo<?> pageInfo) {
    return PageConvertor.convert(dao.findAll(spec, PageRequest.of(...)), pageInfo);
  }
  public DbcRule findByUuid(String uuid) { ... throw new DataNotFoundError(...); }
}
```

**分层约定（与 GStar 一致）**：

- Entity 只在 DAO/Service 内部使用，字段用 JavaBean getter/setter，`extends BaseEntity`。
- 对外一律用 DTO：`DbcRuleDto` / `DbcImportDto` / `DbcRuleRequest`，
  全部是 `record`，内部 `Builder`（`of().field(...).build()`）。
- 转换集中在 `converters/DbcRuleConverter`、`converters/DbcImportConverter`；
  Controller 不接触 Entity。
- 分页返回 `PageInfo<T>`，Service 负责把 Entity 页映射为 DTO 页。

## 9. 配置

| 键 | 默认 | 说明 |
| --- | --- | --- |
| `server.port` | 8080 / 8081 | core / monitor |
| `server.servlet.context-path` | `/core` / `/reg` | 服务前缀 |
| `spring.datasource.url` | `${canvis.db.url:jdbc:mysql://localhost:3306/canvis...}` | 连接 |
| `spring.jpa.database-platform` | `com.canvis.lib.spring.jpa.CanvisMySQLDialect` | 方言（regexp/位与） |
| `spring.jpa.hibernate.naming.physical-strategy` | `PhysicalNamingStrategyStandardImpl` | 保留 `CV_*` 大写表名 |
| `spring.servlet.multipart.max-file-size` | `20MB` | 单个 DBC 上限 |
| `spring.servlet.multipart.max-request-size` | `200MB` | 多文件上传总上限 |
| `canvis.cluster.namespace` | `cv-loc` | 命名空间 |
| `canvis.cluster.srv-name` / `srv-port` / `srv-server` | core 8080 | 注册地址 |
| `canvis.cluster.rs-mode` | `none` | `none` / `simple` |
| `canvis.cluster.reg-server` | `localhost:5757` | 注册中心 |
| `canvis.db.user` / `password` | `canvis` | 数据库账号 |

## 10. 构建与启动

```bash
mvn -o clean install                                  # 全量构建 + 测试、产出 jar
mvn clean install -P reset_canvis_db -pl canvis-service/canvis-service-persist   # 重建库

docker compose build                                  # 构建全部应用镜像
docker compose up canvis                              # 全栈 + nginx 网关，入口 6080
docker compose up canvis-core-service                 # 只起 core（自动带 registry；数据库用宿主机 MySQL），8080
cd canvis-service && docker compose up canvis-core-service   # 子目录单服务入口
```

数据库不容器化：core 通过 `CANVIS_DB_URL` 连宿主机/外部 MySQL（compose 默认
`host.docker.internal:3306`），建表、升级、重置只走 `mvn ... -P <op> -pl canvis-service/canvis-service-persist`，
与 GStar 一致，不需要建表容器；应用基础镜像用内部 `framework/jdk:17.0` 与
`utilities/nginx:1.14`，构建不访问 Docker Hub。
registry 未启动时 core 用 `rs-mode=none` 也可独立工作。`canvis` 是 nginx 网关，
按 context-path 把 `/core`、`/reg`、`/registry` 分发给各子服务，对标 GStar 的 `esona`。
`canvis-service/docker-compose.yml` 通过 `include` 复用根目录定义。

## 11. 与 GStar 的裁剪

| 保留 | 删除 |
| --- | --- |
| Maven 分层与 `canvis-pom` | et-pom / et-data-lib / Dozer |
| 5757 注册中心 + 监控 | Kafka、Auth、Key、ESP、Workflow、GraphQL |
| Ant + 存储过程 + SCHEMA_VERSIONS | 36 张重复表、多 schema |
| `IXxxDao` + `XxxDaoImpl` | Job/Task 包装 |
| `BaseEntity` / `PageInfo` / `HealthCheckService` / `DefaultGlobalExceptionHandler` | 文件服务（`CV_FILE` 等） |
| `CanvisClusterConfig` / `SimpleRegistry*` | `FileServiceBroker`、broker 横切 |

## 12. 后续

1. CSV 解码：上传 → 按 `(msgName, canId)` 找规则 → 位解析 → 按 ExtraFormula（NORMAL/COUNTER）转换
   → 返回结构化结果（不落库），限制 20MB / 100001 行。公式求值器已提供（`FormulaEvaluator`、
   `ExtraFormulaEvaluator`、`CounterState`），CSV 上传接口尚未接入。
2. analysis：规则明确后建 `CV_ANALYSIS_RESULT`，沿用 `AnalysisRule(code, apply)` 扩展点。
3. 解码结果导出、规则版本对比、DBC 增量合并策略细化。
4. GraphQL 层：新增 `canvis-graphql` 模块给前端聚合查询；分页直接复用
   `PageInfo` + `PageConvertor`，`DbcRuleService.getRulesPage(query, pageInfo)`
   已预留（REST 的 `/dbc/getRules` 仍返回完整 List）。
