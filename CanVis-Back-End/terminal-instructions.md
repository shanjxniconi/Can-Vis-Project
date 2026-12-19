# CanVis 终端命令速查

本文档汇总构建、建库、启动与验证用到的全部命令。所有命令都在
`/Users/wilsonshan/CanVisProject/CanVis-Back-End` 下执行，除非特别注明。

- Java 17、Maven 3.8+、OrbStack（提供 `docker` / `docker compose`）
- 本机（或局域网内可达）的 MySQL 8，库 `canvis`、账号 `canvis/canvis`；应用镜像用内部
  `framework/jdk:17.0` / `utilities/nginx:1.14`，构建不依赖 Docker Hub
- 离线构建加 `-o`；要求本地仓库已缓存 Spring Boot 2.6.15 等依赖
- 仓库根 `.mvn/settings.xml` 是本项目的 Maven settings：不含任何 `repositories`、
  `pluginRepositories`、`profiles` 或 `servers`。`.mvn/maven.config` 通过 `-s`/`-gs`
  把它同时指定为用户 settings 和全局 settings，因此 `mvn clean install` 不会读取
  `~/.m2/settings.xml` 中的私有仓库/凭据，也不会访问 GStar 的 Nexus；有效仓库只有
  Maven Central（super POM 默认）和本地仓库。这是由仓库根 `.mvn` 自动生效的，从仓库
  根目录或 `canvis-service` 下执行都一样
- `.mvn/maven.config` 同时带 `-nsu`，不检查 SNAPSHOT 的远端元数据；本地仓库缺失的
  release 依赖会按 Maven Central 解析。离线构建仍可加 `-o`

## 1. 构建与测试（Maven）

```bash
# 全量构建 + 单元测试 + 安装到本地仓库（日常用这条）
mvn -o clean install

# 只编译 / 只测试
mvn -o -DskipTests install
mvn -o test

# 离线环境去掉 -o 即可联网解析依赖
mvn clean install
```

产物：

| 产物 | 路径 |
| --- | --- |
| core jar | `canvis-service/canvis-service-core/target/canvis-service-core.jar` |
| registry jar | `canvis-shared/canvis-shared-registry/canvis-registry-server/target/canvis-registry-server.jar` |
| monitor jar | `canvis-shared/canvis-shared-registry/canvis-registry-monitor/target/canvis-registry-monitor.jar` |

> compose 只负责把**已经构建好的 jar** 打进镜像，所以改代码后必须重新
> `mvn -o clean install -DskipTests`，再 `docker compose build`/`up --build`。

## 2. 建库 / 升级数据库（唯一入口）

DDL 由 Ant + MySQL 存储过程执行（`ddl-auto=none`，应用不自动建表）。
**重建数据库必须用下面这条命令**：

```bash
# 仓库根目录：模块路径写全
mvn clean install -P reset_canvis_db -pl canvis-service/canvis-service-persist
```

在 `canvis-service` 目录下也可以用短路径（同一模块）：

```bash
cd canvis-service
mvn clean install -P reset_canvis_db -pl canvis-service-persist
```

执行内容：drop/create `canvis` 库 → `canvis-library-persist` 安装 DDL 存储过程并建
`SCHEMA_VERSIONS` → 执行 `canvis_dbc_import.sql`、`canvis_dbc_rule.sql`。

日常追加版本（不删库）：

```bash
mvn clean install -P upgrade_canvis_db -pl canvis-service/canvis-service-persist
```

连接参数默认 `localhost:3306 / canvis / canvis`，可覆盖：

```bash
mvn clean install -P reset_canvis_db -pl canvis-service/canvis-service-persist \
  -Dcanvis.db.url='jdbc:mysql://localhost:3306/canvis?useSSL=false&serverTimezone=UTC' \
  -Dcanvis.db.admin.url='jdbc:mysql://localhost:3306/?useSSL=false&serverTimezone=UTC' \
  -Dcanvis.db.user=canvis -Dcanvis.db.password=canvis
```

`canvis.db.admin.url` 不带 schema，只用于 `DROP/CREATE DATABASE`。

## 3. Docker Compose

### 3.1 全栈（根目录，含 nginx 网关）

```bash
# 先构建所有应用镜像（core / registry / monitor / 网关）
docker compose build

# 启动全部服务，入口 http://localhost:6080
docker compose up canvis

# 或者一步到位：改代码后重建并启动
docker compose up --build canvis
```

`canvis` 是对标 GStar `esona` 的 nginx 网关，按 context-path 分发：

| 入口 | 目标 |
| --- | --- |
| `http://localhost:6080/core/...` | canvis-core-service:8080 |
| `http://localhost:6080/reg/...` | canvis-monitor-service:8081 |
| `http://localhost:6080/registry/...` | canvis-registry-service:8080（重写为 `/reg/`） |
| `http://localhost:6080/health-check` | core 健康检查 |
| `http://localhost:6080/` | 网关路由表 JSON |

### 3.2 只起 core（根目录）

```bash
docker compose build canvis-core-service
docker compose up canvis-core-service      # 自动带 registry；数据库用宿主机 MySQL
```

Postman 直接测 `http://localhost:8080/core/...`。

### 3.3 在 canvis-service 目录单独构建/启动 core

`canvis-service/docker-compose.yml` 用 `include` 复用根目录服务定义，项目名同为
`canvis`，因此与根目录共用同一套容器/网络/数据卷。

```bash
cd canvis-service
docker compose build canvis-core-service
docker compose up canvis-core-service
```

### 3.4 只起单个服务

```bash
docker compose up canvis-registry-service    # 5757 + 18082
docker compose up canvis-monitor-service     # 18083
```

### 3.5 常用运维

```bash
docker compose ps                            # 状态
docker compose logs -f canvis-core-service   # 日志
docker compose restart canvis-core-service   # 重启
docker compose down                          # 停止（保留数据卷）
docker compose down                          # 停止（本项目无数据卷，数据库在宿主机）
```

MySQL 不在 compose 里，与 GStar 一样由宿主机（或外部服务器）提供。建表、升级、重置
全部通过 Maven profile 完成，不需要“建表容器”：

```bash
# 重建（drop + create + 全部表/过程）
mvn clean install -P reset_canvis_db -pl canvis-service/canvis-service-persist

# 只升级（不删库）
mvn clean install -P upgrade_canvis_db -pl canvis-service/canvis-service-persist
```

core 容器默认连 `host.docker.internal:3306`；指向别的库时：

```bash
CANVIS_DB_URL='jdbc:mysql://db-host:3306/canvis?useSSL=false&serverTimezone=UTC' \
CANVIS_DB_USER=canvis CANVIS_DB_PASSWORD=canvis docker compose up canvis-core-service
```

### 3.6 镜像源（仅在覆盖为官方镜像时需要）

默认基础镜像是内部镜像，正常构建不访问 Docker Hub。若用 `CANVIS_BASE_IMAGE` /
`CANVIS_NGINX_IMAGE` 换成了 Docker Hub 上的镜像且拉取失败，再配置镜像源。

OrbStack：设置 → Docker → Registry mirrors，或在 `~/.orbstack/config/docker.json` 写：

```json
{
  "registry-mirrors": [
    "https://docker.m.daocloud.io",
    "https://docker.1ms.run"
  ]
}
```

然后 `orb restart docker`，用 `docker info | grep -A3 'Registry Mirrors'` 确认生效。
本机已配置这两个镜像源。

### 3.7 离线/私有镜像源

```bash
# 用本机已有的 JDK17、nginx 镜像作为基础镜像
CANVIS_BASE_IMAGE=framework/jdk:17.0 \
CANVIS_NGINX_IMAGE=utilities/nginx:1.14 \
docker compose build
```

## 4. 直接跑 jar（不用容器）

```bash
java -jar canvis-service/canvis-service-core/target/canvis-service-core.jar
# 连本地注册中心（registry 的 HTTP 端也占 8080，需给 core 换端口）
java -jar canvis-service/canvis-service-core/target/canvis-service-core.jar \
  --server.port=18080 \
  --canvis.cluster.rs-mode=simple --canvis.cluster.reg-server=localhost:5757
```

## 5. 验证

```bash
# core 健康检查
curl -s localhost:8080/core/health-check
# 网关（全栈启动时）
curl -s localhost:6080/health-check
curl -s localhost:6080/
curl -s localhost:6080/reg/api/v1/registry/status
curl -s localhost:6080/registry/health-check

# 上传 DBC（单个 .dbc 或 .txt + 品牌）
curl -s -F "brand=BYD" -F "file=@a.dbc" \
  localhost:8080/core/dbc/upload

# 条件查询
curl -s "localhost:6080/dbc/getRules?brand=BYD"

# 手工新增
curl -s -X POST -H 'Content-Type: application/json' localhost:8080/core/dbc/add -d '{
  "brand":"BYD","msgName":"MsgA","transmitterName":"ECU","msgDlc":8,"canId":100,
  "ruleName":"SigX","startBit":0,"bitLength":8,"byteOrder":"INTEL","signed":false,
  "factor":1,"offsetValue":0,"ruleFormula":"1"}'
```

## 6. 端口

| 服务 | 宿主端口 | 容器端口 | context-path |
| --- | --- | --- | --- |
| gateway `canvis` | 6080 | 6080 | — |
| core | 8080 | 8080 | `/core` |
| registry | 5757 / 18082 | 5757 / 8080 | — |
| registry monitor | 18083 | 8081 | `/reg` |
| MySQL（宿主机） | 3306 | — | 库 `canvis` |

## 7. 常见问题

| 现象 | 原因 / 处理 |
| --- | --- |
| `No database selected` | 连接串没带 schema，或误用 admin url 执行过程；reset 时 admin url 只用于 drop/create |
| `near 'create database ...'` | 一个 `<transaction>` 里放了多条 SQL；拆成多个 transaction |
| `near 'CALL ALTER_TABLE(...'` | 表脚本用了 `delimitertype="row"`，必须用 `normal` |
| `UNEXPECTED DATA TYPE` | 存储过程只认 `INTEGER`，不认 `INT` |
| `Failed to construct kafka...` 类错误 | 本项目已无 Kafka，检查是否引入了 GStar 的旧配置 |
| 分页结果没有 `data` | 用了旧的 `canvis-library-spring`；执行 `mvn -o clean install -pl canvis-service/canvis-service-core -am` 重建 |
| compose 报凭据错误 `Keychain Error (-67674)` | macOS Keychain 里 `docker-credential-osxkeychain` 不可用；移除 `~/.docker/config.json` 的 `credsStore`（已备份为 `.bak`），匿名拉取即可 |
| 构建报 `failed to resolve source metadata for docker.io/...: Bad Gateway` | 到 Docker Hub 的网络不通；给 OrbStack 配 registry mirror（见 §3.6），或 `CANVIS_BASE_IMAGE`/`CANVIS_NGINX_IMAGE` 指向本机镜像 |
| 启动后接口报 `Table 'canvis.cv_dbc_rule' doesn't exist`（1146） | Spring 默认把表名转小写，Linux MySQL 区分大小写；确认 `spring.jpa.hibernate.naming.physical-strategy=PhysicalNamingStrategyStandardImpl` 已生效并重建镜像 |
| 容器内 core 报 `Communications link failure` / `Connection refused` | 宿主机 MySQL 需监听 `0.0.0.0:3306` 且授权 `canvis` 用户远程登录；macOS 还需允许 OrbStack 访问本地网络，或用 `CANVIS_DB_URL` 指向局域网内可达的数据库 |
| 8080 被占用 | registry 的 HTTP 端也用 8080；本地同时起 registry 与 core 时给 core 加 `--server.port=18080`，compose 中端口已分离 |
| 上传 400 `invalid-request` | 缺 `brand`、非 `.dbc` 文件或字段类型不合法；看响应 `subject` |
| 上传 400 `upload-too-large` | 单文件超过 20MB |
