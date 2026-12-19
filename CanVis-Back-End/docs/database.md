# 数据库操作手册

## 1. 重建 / 升级

在仓库根目录执行：

```bash
# 重建：drop/create canvis + 安装过程 + 全量建表（开发环境）
mvn clean install -P reset_canvis_db -pl canvis-service/canvis-service-persist

# 只追加新版本（保留数据）
mvn clean install -P upgrade_canvis_db -pl canvis-service/canvis-service-persist
```

也可以 `cd canvis-service` 后用短路径 `-pl canvis-service-persist`。

存储过程与 `SCHEMA_VERSIONS` 的引导由 `canvis-library/canvis-library-persist` 负责，
`canvis-service-persist` 只保留 DBC 表脚本并在安装过程后执行它们。

连接参数（默认 `localhost:3306`、库 `canvis`、用户/密码 `canvis/canvis`）：

```bash
mvn clean install -P reset_canvis_db -pl canvis-service-persist \
  -Dcanvis.db.url='jdbc:mysql://db-host:3306/canvis?useSSL=false&serverTimezone=UTC&characterEncoding=utf8' \
  -Dcanvis.db.admin.url='jdbc:mysql://db-host:3306/?useSSL=false&serverTimezone=UTC' \
  -Dcanvis.db.user=canvis -Dcanvis.db.password=secret
```

`canvis.db.admin.url` 必须不带 schema；它只用于 `drop database` / `create database`。

## 2. 新增列（只追加版本）

1. 在 `canvis-service/canvis-service-persist/src/main/resources/mysql/canvis-tables/canvis_dbc_rule.sql`
   末尾追加，版本号 +1。以已经落地的 v2（多品牌）为例：

```sql
CALL ALTER_TABLE('CV_DBC_RULE','CV_DBC_RULE.BRAND',2,'ADD','BRAND','VARCHAR(64)','','NOT NULL');
CALL DROP_INDEX('CV_DBC_RULE','CV_DBC_RULE.UK_2',2);
CALL ALTER_CONSTRAINT('CV_DBC_RULE','CV_DBC_RULE.UK_3',2,'ADD',' ADD CONSTRAINT CV_DBC_RULE_UK_3 UNIQUE (BRAND, MSG_NAME, CAN_ID, RULE_NAME)');
CALL CREATE_INDEX('CV_DBC_RULE','CV_DBC_RULE.IDX_BRAND',2,' (BRAND, MSG_NAME, CAN_ID)');
```

   之后的 v4（唯一键调整）同理，只追加：

```sql
CALL DROP_INDEX('CV_DBC_RULE','CV_DBC_RULE.UK_3',4);
CALL ALTER_CONSTRAINT('CV_DBC_RULE','CV_DBC_RULE.UK_4',4,'ADD',' ADD CONSTRAINT CV_DBC_RULE_UK_4 UNIQUE (BRAND, CAN_ID, RULE_NAME)');
```

2. 执行 `mvn clean install -P upgrade_canvis_db -pl canvis-service/canvis-service-persist`。
3. 实体加字段（`@Column(name = "NEW_COL")`），重启 core。
4. **不要**修改 version=1 的历史行，也不要改已执行过的语句。

## 3. 验证

```sql
USE canvis;
SHOW TABLES;                       -- CV_DBC_IMPORT / CV_DBC_RULE / SCHEMA_VERSIONS
SELECT NAME, VERSION FROM SCHEMA_VERSIONS ORDER BY ID;
SELECT BRAND, MSG_NAME, CAN_ID, COUNT(*) FROM CV_DBC_RULE GROUP BY BRAND, MSG_NAME, CAN_ID;
SELECT BRAND, FILE_NAME, RULE_COUNT FROM CV_DBC_IMPORT ORDER BY IMPORTED_AT DESC;
```

## 4. 实体映射注意

- 所有表继承 `UUID / DELETED / CREATED / UPDATED` 四列，实体 `extends BaseEntity`。
- `ddl-auto=none`：Hibernate 只校验使用，不建表；列名与 SQL 必须一致。
- `OFFSET_VALUE` 对应字段 `offsetValue`；`OFFSET` 是保留字。
- `DECIMAL` 映射为 `DECIMAL(20,9)`（9 位小数，满足 `0.123456789` 这类 DBC 值），Java 侧用 `BigDecimal`。
- `CAN_ID` 存 29 位整数（扩展帧已 `& 0x1FFFFFFF`），Java 侧 `Integer`。
- 时间列按 UTC 存取（`spring.jpa.properties.hibernate.jdbc.time_zone=UTC`）。

## 5. 常见错误

| 现象 | 原因 | 处理 |
| --- | --- | --- |
| `No database selected` | 连接串没带 schema 却执行了过程 | 用带 schema 的 `canvis.db.url` |
| `You have an error ... near 'create database'` | 一个 `<transaction>` 里放了多条 SQL | 拆成多个 transaction |
| `near 'CALL ALTER_TABLE(...'` | 表脚本用了 `delimitertype="row"` | 改为 `delimitertype="normal"` |
| `UNEXPECTED DATA TYPE` | 类型写了 `INT` | 用 `INTEGER` |
| `FUNCTION ... log_bin_trust_function_creators` | binlog 开启 | 设 `log_bin_trust_function_creators=1` |
