# CanVis Back-End

CanVis 是 DataHub 的 **DBC 规则库** 服务：上传 DBC 文件、解析成结构化信号规则并入库，
供后续 CSV 解码使用。本仓库从 GStar/ESONA 裁剪而来，保留 Maven 分层、5757 自研注册中心、
Ant + 存储过程版本化建表、JPA + Hikari 与 `IXxxDao`/`XxxDaoImpl` 双层 DAO，
去掉了 Kafka、Auth、Key、ESP、et-data-lib、Dozer、文件服务与 Job/Task 包装；GraphQL 留到接入前端时再加，`PageInfo`/`PageConvertor` 等分页设施已保留。

- groupId：`com.canvis`，包前缀 `com.canvis`，表前缀 `CV_`
- 数据库：MySQL 8，schema `canvis`
- Spring Boot 2.6.15 / Java 17 / Hibernate 5.6.15.Final（`javax.persistence`）

## 模块

| 模块 | 说明 |
| --- | --- |
| `canvis-root-pom` | 根 pom，统一版本与插件（`canvis-pom`） |
| `canvis-library/canvis-library-utility` | 工具库：HttpUtil、JsonUtil、DateUtils、PageHelper、集群配置、注册中心客户端 |
| `canvis-library/canvis-library-spring` | Spring 公共库：MySQL 方言、分页转换、RestContext 代理、健康检查、全局异常处理 |
| `canvis-library/canvis-library-persist` | library 级持久化：版本化 DDL 存储过程 + `SCHEMA_VERSIONS` 引导（无业务表） |
| `canvis-service/canvis-service-core` | 核心服务，8080，context-path `/core`：DBC 上传/解析/查询 |
| `canvis-service/canvis-service-persist` | core 的表定义（SQL）、存储过程与 Ant 建表脚本（`canvis-service` 的子模块） |
| `canvis-shared/canvis-shared-registry/canvis-registry-server` | 5757 自研注册中心 |
| `canvis-shared/canvis-shared-registry/canvis-registry-monitor` | 注册中心监控页，8081，context-path `/reg` |
| `canvis-db` | 只做编排：委托 persist 模块完成 reset/upgrade |
| `deploy` | Dockerfile、k8s、nginx 网关配置与镜像 |

依赖方向单向：`service → library + 自身 persist`，`shared → library`。当前没有跨服务
Broker 调用；core 独立可跑。

## 构建

```bash
mvn -o clean install          # 编译 + 测试 + 安装到本地仓库
mvn -o test                   # 只跑单元测试（不连数据库）
```

离线构建使用 `-o`，要求本地仓库已缓存 Spring Boot 2.6.15 等依赖。仓库根
`.mvn/settings.xml` 是项目专属 Maven settings（无任何仓库/凭据/profile 配置），
`.mvn/maven.config` 通过 `-s`/`-gs` 强制所有本项目的 Maven 命令使用它（并用 `-nsu`
关闭 SNAPSHOT 更新检查）：因此不会读取 `~/.m2/settings.xml` 里的 GStar 私有仓库，
也不会访问 GStar 的 Nexus，只用 Maven Central 和本地仓库。从仓库根目录或
`canvis-service` 下执行 `mvn clean install` 都自动生效。

## 建库（唯一入口）

DDL 由 Ant + MySQL 存储过程执行，`ddl-auto=none`，应用不会自动建表。
**升级/重建数据库必须执行下面这条命令**（仓库根目录，模块路径写全）：

```bash
mvn clean install -P reset_canvis_db -pl canvis-service/canvis-service-persist
```

也可以先 `cd canvis-service`，再执行 `-pl canvis-service-persist`（同一模块的短路径）。

它等价于 `reset-schema-all`：drop/create `canvis` 库 → 由 `canvis-library-persist`
安装 DDL 存储过程并建 `SCHEMA_VERSIONS` → 执行 `canvis_dbc_import.sql`、
`canvis_dbc_rule.sql`。只追加版本的日常升级使用：

```bash
mvn clean install -P upgrade_canvis_db -pl canvis-service/canvis-service-persist
```

连接参数默认 `localhost:3306 / canvis / canvis`，可用 `-Dcanvis.db.url=...`、
`-Dcanvis.db.admin.url=...`、`-Dcanvis.db.user=...`、`-Dcanvis.db.password=...` 覆盖；
`canvis.db.admin.url` 不带 schema，仅用于 drop/create database。
普通构建 `skip.upgrade.db=true`，不会连接数据库。

## 启动

先构建 jar（compose 只负责把已有 jar 打进镜像）：

```bash
mvn -o clean install -DskipTests
```

两个入口，按需选择：

```bash
# 全栈 + nginx 网关，一个入口 http://localhost:6080
docker compose up --build canvis

# 只起 core 及 registry（数据库用本机 MySQL），http://localhost:8080/core
docker compose up canvis-core-service
```

也可以只起单个服务：`docker compose up canvis-registry-service`（5757 + HTTP 8080）、
`docker compose up canvis-monitor-service`（8081，`/reg`）。

`canvis-service/docker-compose.yml` 通过 `include` 复用根目录的服务定义，所以也能在
子目录里单独构建/启动 core：

```bash
cd canvis-service
docker compose build canvis-core-service
docker compose up canvis-core-service      # 自动带上 registry
```

网关 `canvis` 是 nginx 反向代理（对标 GStar 的 `esona`），按 context-path 分发：
`/core/` → core、`/reg/` → monitor、`/registry/` → registry、`/health-check` → core。

改了代码后重新 `mvn -o clean install -DskipTests`，再用 `docker compose up --build ...`
重建镜像（否则 compose 会复用旧镜像）。完整命令速查见
[`terminal-instructions.md`](terminal-instructions.md)。

数据库不容器化（与 GStar 一致）：compose 只起应用，core 通过 `CANVIS_DB_URL`
连宿主机的 MySQL（默认 `host.docker.internal:3306/canvis`，账号 `canvis/canvis`）。
建表、升级、重置唯一入口是上面的 Maven profile，不需要任何“建表容器”：

```bash
mvn clean install -P reset_canvis_db -pl canvis-service/canvis-service-persist
```

基础镜像用内部镜像 `framework/jdk:17.0` 与 `utilities/nginx:1.14`，构建不访问 Docker Hub；
需要换环境时用 `CANVIS_BASE_IMAGE` / `CANVIS_NGINX_IMAGE` 覆盖。若容器连不到宿主机
MySQL，把 `CANVIS_DB_URL` 指向局域网内可达的数据库即可（见 terminal-instructions）。

也可以直接跑 jar（先 `mvn -o package`）：

```bash
java -jar canvis-service/canvis-service-core/target/canvis-service-core.jar
```

core 默认 `rs-mode=none`（不注册）；连本地注册中心时加
`--canvis.cluster.rs-mode=simple --canvis.cluster.reg-server=localhost:5757`。
注册中心的 HTTP 健康检查也占用 8080，本地同时启动 registry 与 core 时给 core 加
`--server.port=18080`（compose 中两个容器端口互不冲突）。

| 服务 | 端口 | context-path | 健康检查 |
| --- | --- | --- | --- |
| gateway (`canvis`) | 6080 | — | `/health-check`、`/`（路由表） |
| registry | 5757 / 8080 | — | `http://localhost:8080/reg/health-check` |
| core | 8080 | `/core` | `/core/health-check` |
| registry monitor | 8081 | `/reg` | `/reg/health-check` |

## API

详见 `swagger/swagger-core-api.yaml`。

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/core/dbc/upload` | multipart：`brand` + `file`（一个 `.dbc` 或 `.txt`，≤20MB）；可选 query `overwriteManual`（默认 false）→ `DbcImportResponse` |
| GET | `/core/dbc/getRule/{uuid}` | 单条规则（uuid 为路径参数） |
| GET | `/dbc/getRules?brand=&msgName=&canId=&ruleName=&transmitterName=` | Criteria 查询，返回数组 |
| POST | `/core/dbc/add` | 手工新增一条规则（`DbcRuleRequest`） |
| PUT | `/core/dbc/update/{uuid}` | 手工修改（uuid 走路径；body 里的 uuid 若填须一致） |
| DELETE | `/core/dbc/delete/{uuid}` | 删除一条，返回 204 |
| DELETE | `/core/dbc/delete-batch` | 批量删除，body 为 uuid 数组，返回 204 |
| POST | `/core/dbc/extraFormula/add` | 新增额外公式（`ruleUuid`、`formula`、可选 `formulaType`/`counterBits`/`description`） |
| GET | `/core/dbc/getExtraFormulaByRuleUuid/{ruleUuid}` | 按规则查额外公式 |
| GET | `/core/dbc/extraFormula/get/{uuid}` | 按 uuid 查额外公式 |
| PUT | `/core/dbc/extraFormula/update/{uuid}` | 部分更新额外公式 |
| DELETE | `/core/dbc/extraFormula/delete/{uuid}` | 删除额外公式，返回 204 |
| GET | `/core/health-check` | 健康检查 |

```bash
# 单文件上传，带品牌
curl -s -F "brand=BYD" -F "file=@a.dbc" localhost:8080/core/dbc/upload
# {"brand":"BYD","fileName":"a.dbc","importUuid":"...","ruleCount":2,
#   "messageCount":2,"duplicate":false,"importedAt":"...",
#   "added":2,"updated":0,"deleted":0,"skippedManual":0,
#   "preservedManual":0,"overwrittenManual":0}

# 条件查询
curl -s "localhost:6080/dbc/getRules?brand=BYD&msgName=MsgA&canId=100"

# 手工新增
curl -s -X POST -H 'Content-Type: application/json' localhost:8080/core/dbc/add -d '{
  "brand":"BYD","msgName":"MsgA","transmitterName":"ECU","msgDlc":8,"canId":100,
  "ruleName":"SigX","startBit":0,"bitLength":8,"byteOrder":"INTEL","signed":false,
  "factor":1,"offsetValue":0,"ruleFormula":"1"}'

# 修改 / 删除 / 批量删除
curl -s -X PUT -H 'Content-Type: application/json' localhost:8080/core/dbc/update/<uuid> -d '{"brand":"BYD",...}'
curl -s -X DELETE "localhost:6080/dbc/delete/<uuid>"
curl -s -X DELETE -H 'Content-Type: application/json' localhost:6080/dbc/delete-batch -d '["<uuid1>","<uuid2>"]'
```

导入语义：`(BRAND, FILE_HASH)` 相同直接返回已有导入（`duplicate=true`，不重复解析）；
哈希不同则按业务键差异同步：报文按 `(BRAND, CAN_ID)` 定位，规则按 `(BRAND, CAN_ID, RULE_NAME)` 匹配，
已存在的导入规则原地更新（保留 id/uuid/created），新规则插入，新文件中消失的旧导入规则才删除；
手工规则（`IMPORT_UUID` 为空）默认保留并在冲突时跳过（`skippedManual`/`preservedManual`），
只有 `overwriteManual=true` 才会原地覆盖冲突的手工规则（`overwrittenManual`）。其他报文与其他品牌不受影响。
响应中的 `added/updated/deleted/skippedManual/preservedManual/overwrittenManual` 给出本次同步计数；
`duplicate=true` 时这些计数均为 0。手工新增/修改要求 `(BRAND, CAN_ID, RULE_NAME)` 唯一（同一 CAN ID 下规则名唯一；不同 CAN ID 可同名）。
上传时会解析 DBC 的 `VAL_` 值标签，写入 `CV_DBC_RULE.VAL_TXT`；规则接口中以 `valJson` 字段读写（JSON 数组）。

额外公式 `formulaType` 默认 `NORMAL`，公式必须包含变量 `x` 且只允许 `x`；
`COUNTER` 公式允许变量 `x`（DBC 规则计算值）、`c`（有符号跳变计数）、`span`（`2^bits * factor`，带符号），
至少包含一个。计数值基于解码后的无符号原始值按回绕方向更新（`half=2^(bits-1)`），由调用方按分析任务维护状态。
校验只做字符白名单和语法解析，不执行 eval。

## 表

| 表 | 说明 |
| --- | --- |
| `CV_DBC_IMPORT` | 导入元数据：品牌、文件名、SHA-256、规则数、导入时间（`UK: brand+hash`） |
| `CV_DBC_RULE` | 信号规则：品牌 + 报文名/发送节点/DLC/CAN ID + 起始位、位长、字节序、符号、因子、偏移、上下限、单位、接收节点、值标签、原始公式（`UK: brand+can+rule`） |
| `CV_EXTRA_FORMULA` | 额外公式（与规则一对一）：`formulaType`=`NORMAL`/`COUNTER`、可选 `counterBits`、`formula`、`description` |
| `SCHEMA_VERSIONS` | DDL 版本账本（由存储过程维护） |

`CV_ANALYSIS_RESULT` 首版不建，analysis 规则后续再补。上传文件不落库，CSV 解码
（≤20MB、≤100001 行）在后续版本实现。字段与设计说明见 `database-design.md`。

## 配置键

| 键 | 默认 | 说明 |
| --- | --- | --- |
| `server.port` | core 8080 / monitor 8081 | 端口 |
| `server.servlet.context-path` | `/core` `/reg` | 服务前缀 |
| `canvis.db.url` / `canvis.db.user` / `canvis.db.password` | localhost/canvis | 数据库 |
| `canvis.cluster.namespace` | `cv-loc` | 注册中心命名空间 |
| `canvis.cluster.rs-mode` | `none` | `none` 或 `simple` |
| `canvis.cluster.reg-server` | `localhost:5757` | 注册中心 |
| `spring.servlet.multipart.max-file-size` | `20MB` | 单个 DBC 上限 |
| `spring.servlet.multipart.max-request-size` | `200MB` | 多文件上传总上限 |

## 目录约定

- DDL：`canvis-service/canvis-service-persist/src/main/resources/mysql/canvis-tables/*.sql`，逐列
  `CALL ALTER_TABLE(...)`；版本号只能追加，禁止修改历史行。
- 存储过程：`.../mysql/stored-routines/`，`<sql delimiter="/" delimitertype="row">` 执行。
- 表脚本：`<sql delimiter=";" delimitertype="normal">` 执行（row 分隔会拼坏 CALL）。
- DAO：`IXxxDao extends JpaRepository + JpaSpecificationExecutor`，`XxxDaoImpl` 是
  `@Repository` 包装类，负责组合 Specification/分页，不实现接口。
- 说明文档：`docs/architecture.md`、`docs/database.md`、`terminal-instructions.md`。
