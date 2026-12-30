# 数据库迁移脚本

jar 启动时自动执行本目录下的 `V*.sql`，执行记录写在 `sys_schema_version`。
只需新增脚本、打包、重启，不需要再手工上服务器执行 SQL。

## 目录

| 目录 | 执行范围 | 执行次数 |
| --- | --- | --- |
| `master/` | 平台主库 `iot_system_db` | 每次发版一次 |
| `tenant/` | 每个组织库 `iot_system_db_<deptNo>` | 每个组织库各一次，各自记账 |

**顺序**：主库脚本先执行，组织库结构由主库克隆，因此组织库脚本里可以放心引用主库新加的表和列。

## 命名

```
V yyyyMMdd _ NN __ 小写下划线描述 .sql
V 20261230 _ 01 __ add_device_firmware .sql
```

- 版本号按字符串排序即时间序，同一目录内**不得重复**（启动时校验，重复直接报错）。
- 一个脚本只做一件事，便于失败定位与人工补跑。
- 已执行过的脚本**不要再改内容**：改动会被 checksum 校验拦下（`migration.strict=true`）。要修正就新增一个版本号。

## 幂等要求

同一份脚本要在三种库上都能跑：全新库、老库、组织库。所以增加类语句必须写成幂等。

**建表**

```sql
CREATE TABLE IF NOT EXISTS `xxx` ( ... ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='说明';
```

**加列 / 加索引**（MySQL 5.7 不支持 ADD COLUMN IF NOT EXISTS，用信息模式判断）

```sql
SET @c := (SELECT COUNT(*) FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'iot_device' AND COLUMN_NAME = 'firmware_version');
SET @s := IF(@c = 0,
  'ALTER TABLE `iot_device` ADD COLUMN `firmware_version` varchar(64) DEFAULT NULL COMMENT ''固件版本'' AFTER `device_name`',
  'SELECT 1');
PREPARE st FROM @s; EXECUTE st; DEALLOCATE PREPARE st;
```

**基础数据**（菜单、字典、参数）

```sql
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, ...) VALUES (165, '固件管理', ...)
ON DUPLICATE KEY UPDATE `menu_name` = VALUES(`menu_name`), `perms` = VALUES(`perms`);
```

库名一律用 `DATABASE()`，不要写死 `iot_system_db`，否则同一脚本在组织库上会写错库。

## 破坏性语句（删列 / 删表 / 改列类型）

版本表保证只执行一次，因此这类语句**不需要**写成动态 SQL，直接写 ALTER 即可，但必须在脚本首行声明：

```sql
-- @archive
ALTER TABLE `iot_device` DROP COLUMN `legacy_code`;
```

声明后执行器会先留底再执行：

| 语句 | 留底方式 |
| --- | --- |
| `DROP COLUMN`、`MODIFY`、`CHANGE` | 整表快照 `原表名_bak_<版本号>`，被删列的数据仍可取回 |
| `DROP TABLE` | 重命名为 `原表名_bak_<版本号>`，不真删 |

未声明 `-- @archive` 时执行器会拒绝执行并提示，避免误删。
表行数超过 `migration.archive-max-rows`（默认 20 万）时不自动归档，要求人工执行。

## 永久禁止自动执行

以下语句即使加了 `-- @archive` 也不会执行，只能人工处理：

- `TRUNCATE`、无 `WHERE` 的 `DELETE` / `UPDATE`（清空数据）
- `DROP DATABASE` / `DROP SCHEMA` / `DROP PARTITION`
- `GRANT` / `REVOKE` / `CREATE|ALTER|DROP USER`（改权限）
- `LOAD DATA`

`allow-data-wipe` 开关存在但**生产不应开启**。

## 上线流程

1. 在 `master/` 或 `tenant/` 新增 `V*.sql`；
2. 打包、替换 jar、重启；
3. 看日志 `[schema-migration]` 段：执行了几个版本、哪些被跳过、有无失败；
4. 查 `sys_schema_version` 确认记录（`scope` 区分 master / tenant）。

首次上线想先核对：把 `migration.dry-run` 设为 `true`，重启后日志会逐条打印将执行的语句与风险等级，确认无误再改回 `false`。

清空数据的变更、需要停机的大表改造，仍然建议在运维窗口手工执行，不放进自动链路。

## 跨版本兼容（MySQL 5.7 / 8.0）

脚本里**不写显式 COLLATE**，只声明 `CHARACTER SET` / `DEFAULT CHARSET`，排序规则交给服务器默认：

| 服务器 | utf8mb4 默认 | utf8 默认 |
| --- | --- | --- |
| 5.7 | `utf8mb4_general_ci` | `utf8_general_ci` |
| 8.0+ | `utf8mb4_0900_ai_ci` | `utf8mb3_general_ci` |

这样每台服务器建出的表都与它自己的既有表一致，不会出现跨表 join 的 `Illegal mix of collations`。

**禁止在脚本里出现**：

- `utf8mb4_0900_ai_ci` —— 5.7 不认，报 `Unknown collation`，启动会 fail-fast 中止；
- `utf8mb3` —— 5.7 不认（8.0.29 才引入这个别名），要写 `utf8`；
- `utf8mb4_0900_as_cs` 等同理。

## 老库结构对齐（`V20261230_02__align_columns.sql`）

`CREATE TABLE IF NOT EXISTS` 只能保证"表不存在时把表建对"；**表已存在但缺列时它整表跳过，永远不会补列**。这正是老库升级踩的坑：`sys_user` 缺 `dept_no`、`sys_dept` 缺 12 个租户列，数据脚本引用这些列直接报 `Unknown column`，`fail-fast` 中止启动。

`V20261230_02__align_columns.sql` 是为此生成的一次性收敛脚本，覆盖全部 43 张静态表、532 个列，逐列做存在性判断：

```sql
SET @ddl := (SELECT IF(COUNT(*)=0,
  'ALTER TABLE `sys_user` ADD COLUMN `dept_no` varchar(32) NULL COMMENT ''所属组织编号''',
  'SELECT 1') FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_user' AND COLUMN_NAME='dept_no');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;
```

写法约定，改动时不要破：

- **只 ADD COLUMN**，不删、不改类型、不删表，`SqlStatementGuard` 判为 AUTO 直接执行；
- **不用 `AFTER`**：老库缺中间列时 `AFTER` 会因前置列不存在而失败，列顺序不影响功能；
- 只写 `CHARACTER SET`，不写 `COLLATE`（见上一节 5.7 兼容）；
- 逐列独立判断，**幂等**，重复执行只走 `SELECT 1`；
- 532 列全部判断完实测 0.27 秒，不影响启动时间；
- 一个表有千万级数据时，**给大表加列会重建表并锁表**，需要放在运维窗口，先用 `dry-run` 看日志确认到底哪几张表会被 ALTER。

### 以后新增列怎么写

不要改这个脚本（`strict` 会因 checksum 变更拒绝启动），新建 `V<日期>_<序号>__add_xxx_columns.sql`，按上面的三段式模板写要加的那几列即可。`baseline_schema.sql` 也要同步补上列定义，保证全新环境一次建对。
