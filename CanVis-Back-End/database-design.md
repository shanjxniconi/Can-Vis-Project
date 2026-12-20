# CanVis 数据库设计（多品牌 DBC 规则库）

## 1. 目标与流程

CanVis 第一版只做一件事：**把多品牌 DBC 文件变成可查询、可手工维护的结构化规则**，
为后续 CSV 解码提供依据。

1. 用户选择品牌（`brand`）并上传单个 DBC/文本文件（≤20MB）。
2. 对每个文件按 `(BRAND, SHA-256)` 判重：
   - 已存在 → 直接返回原导入记录，`duplicate=true`；
   - 不存在 → 解析 `BO_` / `SG_`，按业务键差异同步：报文 `(BRAND, CAN_ID)`、规则 `(BRAND, CAN_ID, RULE_NAME)`；已存在的导入规则原地更新（保留 id/uuid/created），新规则插入，新文件缺失的旧导入规则删除，手工规则默认保护。
3. 用户可以按品牌/报文/CAN ID/信号名做 Criteria 查询，也可以手工新增、修改、删除规则。
4. 上传的原始文件 **不落库**（只在内存中解析）。
5. `brand` 同时存在于导入表与规则表：导入表用于追溯，规则表用于查询与唯一约束（避免联表）。

后续版本：CSV 上传（≤20MB、≤100001 行）按已入库规则解码，解码结果不入库；
analysis 指标表 `CV_ANALYSIS_RESULT` 首版不建，规则确定后再补。

## 2. 表清单

| 表 | 职责 | 说明 |
| --- | --- | --- |
| `CV_DBC_IMPORT` | 导入元数据 | 品牌、文件名、哈希、规则数、导入时间；用于追溯与幂等 |
| `CV_DBC_RULE` | 信号规则 | 一行一个 `SG_`，报文头（`BO_`）与品牌冗余到每行 |
| `CV_EXTRA_FORMULA` | 额外公式 | 一条规则最多一条；NORMAL 普通公式 / COUNTER 计数公式 |
| `SCHEMA_VERSIONS` | DDL 版本账本 | 存储过程维护，业务代码只读 |

不建的表：`CV_FILE` / `CV_FILE_CHUNK`（不保存文件）、`CV_INGEST_JOB` /
`CV_ANALYSIS_JOB`（不包装 Job/Task）、`CV_IMPORT_RECORD`（解码结果不落库）、
`CV_ANALYSIS_RESULT`（首版不做 analysis）。

## 3. CV_DBC_IMPORT

| 列 | 类型 | 约束 | 说明 |
| --- | --- | --- | --- |
| `ID` | BIGINT | PK, AUTO_INCREMENT | 物理主键 |
| `UUID` | CHAR(64) | NOT NULL, UK | 对外批次 ID |
| `DELETED` | BOOLEAN | NOT NULL DEFAULT 0 | 逻辑删除 |
| `CREATED` / `UPDATED` | DATETIME | NOT NULL | 审计时间 |
| `BRAND` | VARCHAR(64) | NOT NULL | 品牌，如 `BYD`、`Geely` |
| `FILE_NAME` | VARCHAR(255) | NOT NULL | 原始文件名 |
| `FILE_HASH` | CHAR(64) | NOT NULL | SHA-256 |
| `RULE_COUNT` | INTEGER | NOT NULL DEFAULT 0 | 本次写入的规则数 |
| `IMPORTED_AT` | DATETIME | NOT NULL | 导入完成时间 |

约束与索引：`UK_1 (UUID)`、`UK_3 (BRAND, FILE_HASH)`、`IDX_BRAND (BRAND, IMPORTED_AT)`。

## 4. CV_DBC_RULE

| 列 | 类型 | 约束 | 说明 |
| --- | --- | --- | --- |
| `ID` | BIGINT | PK, AUTO_INCREMENT | 物理主键 |
| `UUID` | CHAR(64) | NOT NULL, UK | 规则 ID |
| `DELETED` / `CREATED` / `UPDATED` | — | NOT NULL | 通用审计列 |
| `BRAND` | VARCHAR(64) | NOT NULL | 品牌；多品牌规则靠它隔离 |
| `IMPORT_UUID` | CHAR(64) | NULL, IDX | 指回 `CV_DBC_IMPORT.UUID`；手工新增为 NULL |
| `MSG_NAME` | VARCHAR(128) | NOT NULL | `BO_` 报文名 |
| `TRANSMITTER_NAME` | VARCHAR(128) | NULL | `BO_` 发送节点 |
| `MSG_DLC` | INTEGER | NOT NULL | 报文长度（字节） |
| `CAN_ID` | INTEGER | NOT NULL | 29 位 CAN ID（扩展帧已掩码） |
| `RULE_NAME` | VARCHAR(128) | NOT NULL | `SG_` 信号名 |
| `START_BIT` | INTEGER | NOT NULL | 起始位 |
| `BIT_LENGTH` | INTEGER | NOT NULL | 位长 |
| `BYTE_ORDER` | VARCHAR(16) | NOT NULL | `MOTOROLA`（@0）/ `INTEL`（@1） |
| `SIGNED` | BOOLEAN | NOT NULL DEFAULT 0 | `-` 为有符号 |
| `FACTOR` | DECIMAL(20,9) | NOT NULL DEFAULT 1 | 物理值 = 原始值 × FACTOR + OFFSET；9 位小数（如 0.123456789） |
| `OFFSET_VALUE` | DECIMAL(20,9) | NOT NULL DEFAULT 0 | 偏移；`OFFSET` 是 MySQL 保留字，故加 `_VALUE` |
| `MIN_VALUE` / `MAX_VALUE` | DECIMAL(20,9) | NULL | DBC 中括号内的物理范围 |
| `RULE_UNIT` | VARCHAR(128) | NULL | 单位（DBC 中可能是说明文本） |
| `RECEIVERS` | VARCHAR(500) | NULL | 接收节点，逗号分隔 |
| `RULE_FORMULA` | VARCHAR(512) | NOT NULL | 冒号后的原始公式，保留可追溯性 |
| `VAL_TXT` | TEXT | NULL | DBC `VAL_` 值标签，JSON 数组 `[{"value":0,"text":"Off"}]`；无 `VAL_` 为 NULL |

约束与索引：

- `UK_1 (UUID)`
- `UK_4 (BRAND, CAN_ID, RULE_NAME)`：同一品牌下，同一 CAN ID 的规则名唯一。
  一个 CAN ID 可以有多条不同 `RULE_NAME` 的规则；不同 CAN ID 下允许出现同名规则。
  `MSG_NAME` 只作描述与按报文查询，不参与唯一性判断。
- `IDX_BRAND (BRAND, MSG_NAME, CAN_ID)`：按品牌 + 报文查询
- `IDX_MSG (MSG_NAME, CAN_ID)`：跨品牌按报文查询
- `IDX_IMPORT (IMPORT_UUID)`：按导入批次查询

## 5. CV_EXTRA_FORMULA（额外公式）

用于在 DBC 规则计算值 `x` 之上再做一层换算（例如把溢出的原始计数还原为连续值）。
每条 `CV_DBC_RULE` 最多对应一条额外公式（`RULE_UUID` 唯一）。

| 列 | 类型 | 约束 | 说明 |
| --- | --- | --- | --- |
| `ID` | BIGINT | PK AUTO_INCREMENT | |
| `UUID` | CHAR(64) | NOT NULL，UK_1 | 对外标识 |
| `DELETED` | BOOLEAN | NOT NULL DEFAULT 0 | 与 BaseEntity 一致，当前按物理删除 |
| `CREATED` / `UPDATED` | DATETIME(6) | NOT NULL | 审计时间 |
| `RULE_UUID` | CHAR(64) | NOT NULL，UK_2 | 关联 `CV_DBC_RULE.UUID`（软件关联，无物理外键） |
| `FORMULA_TYPE` | VARCHAR(16) | NOT NULL DEFAULT 'NORMAL' | `NORMAL` 或 `COUNTER`（v2 新增） |
| `COUNTER_BITS` | INTEGER | NULL | 计数位宽 1..64；NULL 时使用关联规则的 `BIT_LENGTH`（v2 新增） |
| `FORMULA` | VARCHAR(1024) | NOT NULL | 公式表达式 |
| `DESCRIPTION` | VARCHAR(500) | NULL | 说明 |

公式规则：

- `NORMAL`：必须包含变量 `x` 且只允许变量 `x`，例如 `x * 2`、`(x + 1) * 2`、`abs(x)`。
- `COUNTER`：允许变量 `x`（当前 DBC 计算值）、`c`（有符号跳变计数）、`span`（`2^bits * factor`，带符号），至少包含一个；
  例如只输出计数 `c`，或连续值 `x + c * span`。
- 校验只做字符白名单 + 递归下降语法/AST 校验，不使用 eval/SpEL；求值由 `FormulaEvaluator` 用 BigDecimal 完成。
- 计数检测使用解码后的**无符号原始值 raw**：首帧 `c=0`；`diff = raw - lastRaw`，
  `diff < -half` 时 `c += 1`（65535→0），`diff > half` 时 `c -= 1`（0→65535），`half = 2^(bits-1)`；
  `c` 用 `BigInteger`，无上限。计数状态按每次 CSV 分析任务/序列在内存中维护，任务开始重置，不做全局静态。
- 版本演进：v1 建表（3 个业务列），v2 增加 `FORMULA_TYPE` 与 `COUNTER_BITS`，旧数据默认 NORMAL。

## 6. 导入与手工维护语义

- **幂等**：`(BRAND, FILE_HASH)` 唯一；同品牌重复上传返回原 `importUuid`，`duplicate=true`。
- **多品牌**：同一个 DBC 可分别导入不同品牌；规则、判重、覆盖全部按 `BRAND` 隔离。
- **差异同步（不再删后重建）**：同品牌下按 `(CAN_ID)` 定位报文、按 `(CAN_ID, RULE_NAME)` 匹配规则；
  已存在的导入规则原地更新全部字段（保留 `id`/`uuid`/`created`，更新 `import_uuid`/`updated`），
  新规则插入，新文件中不存在的旧导入规则删除；未出现在新文件中的报文保留（增量导入语义）。
- **手工规则保护**：`IMPORT_UUID` 为空的规则视为手工规则。默认与导入规则同键冲突时跳过
  （`skippedManual`）、导入文件中不存在的旧手工规则保留（`preservedManual`）；
  请求参数 `overwriteManual=true` 时冲突的手工规则原地覆盖并计入 `overwrittenManual`（仍保留原 `id`/`uuid`/`created`）。
- **导入响应计数**：`DbcImportResponse` 返回 `added, updated, deleted, skippedManual, preservedManual, overwrittenManual`；
  `duplicate=true` 时全部为 0。
- **手工 CRUD**：新增/修改要求 `(BRAND, CAN_ID, RULE_NAME)` 不重复；
  删除支持单条与批量（按 UUID）。
- **VAL_ 值标签**：解析时按 `(CAN_ID, 信号名)` 关联 `VAL_`，导入后写入 `VAL_TXT`，
  并在规则的 `valJson` 字段中读写；`SG_MUL_VAL_` 暂不解析。
- **失败**：文件为空、非 `.dbc`/`.txt`、>20MB、`SG_` 出现在 `BO_` 之前、信号行格式错误，
  均返回 400，整批回滚。
- **CAN ID**：解析时 `id & 0x1FFFFFFF`，兼容带扩展帧标志位的 DBC。
- **额外公式**：`CV_EXTRA_FORMULA` 按 `RULE_UUID` 一对一；其公式安全校验与求值实现见第 5 节。

## 7. 建表机制（方案 A）

沿用 GStar 的“存储过程 + 版本账本 + Ant”，不引入 Flyway：

- 每个对象一条版本记录：`CREATE_TABLE` / `ALTER_TABLE` / `ALTER_CONSTRAINT` /
  `CREATE_INDEX` / `DROP_INDEX` 内部先查 `SCHEMA_VERSIONS(NAME, VERSION)`，已执行则跳过。
- 版本号只能追加，**禁止修改历史行**。多品牌是 v2：
  `ALTER_TABLE(..., 'ADD','BRAND',...)` + `DROP_INDEX(UK_2)` + `UK_3(BRAND, MSG_NAME, CAN_ID, RULE_NAME)`；
  唯一键调整是 v4：`DROP_INDEX(UK_3)` + `UK_4(BRAND, CAN_ID, RULE_NAME)`；
  v5 把 `RULE_UNIT` 扩到 `VARCHAR(128)` 并新增 `VAL_TXT TEXT`。
- 建表脚本写法固定：

```sql
CALL CREATE_TABLE('CV_DBC_RULE',1,'ID','LONG','','NOT NULL','PRIMARY KEY');
CALL ALTER_TABLE('CV_DBC_RULE','CV_DBC_RULE.UUID',1,'ADD','UUID','CHAR(64)','','NOT NULL');
CALL ALTER_CONSTRAINT('CV_DBC_RULE','CV_DBC_RULE.UK_1',1,'ADD',' ADD CONSTRAINT ... UNIQUE (UUID)');
CALL CREATE_INDEX('CV_DBC_RULE','CV_DBC_RULE.IDX_MSG',1,' (MSG_NAME, CAN_ID)');
```

- 执行入口只有一条命令（仓库根目录）：

```bash
mvn clean install -P reset_canvis_db -pl canvis-service/canvis-service-persist
```

  `reset_canvis_db` = drop/create database + 全量建表；`upgrade_canvis_db` = 只追加版本。
- 存储过程用 `<sql delimiter="/" delimitertype="row">` 执行；表脚本必须用
  `<sql delimiter=";" delimitertype="normal">`，否则多条 `CALL` 会被拼成一条。
- 连接串带 schema；drop/create database 单独用不带 schema 的 `canvis.db.admin.url`。

## 8. 已知约束

- MySQL 开启 binlog 时创建 FUNCTION 需要 `log_bin_trust_function_creators=1` 或 SUPER。
- 过程的数据类型只识别 `INTEGER`（写 `INT` 会报 `UNEXPECTED DATA TYPE`）；
  `TEXT` / `CLOB` / `DECIMAL` / `BOOLEAN` / `DATETIME` 均有映射。
- `OFFSET`、`RANGE` 是保留字，列名统一加后缀。
