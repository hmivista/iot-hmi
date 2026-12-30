-- 历史结构对齐：把目标库已存在的表补齐到本代码要求的列（只 ADD COLUMN，不删不改）
-- 幂等：逐列查 information_schema，缺才加；列已存在则执行 SELECT 1
-- 不用 AFTER，列顺序不保证与开发库一致；字符集只声明 CHARACTER SET，排序规则随目标库默认

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `ds_file` ADD COLUMN `id` varchar(255) NOT NULL COMMENT ''ID''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='ds_file' AND COLUMN_NAME='id');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `ds_file` ADD COLUMN `file_name` varchar(255) NULL COMMENT ''文件名称''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='ds_file' AND COLUMN_NAME='file_name');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `ds_file` ADD COLUMN `file_size` double NULL COMMENT ''文件大小''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='ds_file' AND COLUMN_NAME='file_size');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `ds_file` ADD COLUMN `file_suffix` varchar(255) NULL COMMENT ''文件后缀''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='ds_file' AND COLUMN_NAME='file_suffix');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `ds_file` ADD COLUMN `create_time` datetime NULL COMMENT ''创建时间''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='ds_file' AND COLUMN_NAME='create_time');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `ds_file` ADD COLUMN `md5` varchar(255) NULL COMMENT ''md5''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='ds_file' AND COLUMN_NAME='md5');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `ds_file` ADD COLUMN `virtual_key` varchar(255) NULL COMMENT ''虚拟Key''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='ds_file' AND COLUMN_NAME='virtual_key');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `ds_file` ADD COLUMN `relative_path` varchar(255) NULL COMMENT ''相对路径''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='ds_file' AND COLUMN_NAME='relative_path');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `ds_file` ADD COLUMN `absolute_path` varchar(255) NULL COMMENT ''绝对路径''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='ds_file' AND COLUMN_NAME='absolute_path');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `ds_project` ADD COLUMN `id` bigint NOT NULL COMMENT ''主键ID''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='ds_project' AND COLUMN_NAME='id');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `ds_project` ADD COLUMN `project_name` varchar(32) NULL COMMENT ''项目名称''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='ds_project' AND COLUMN_NAME='project_name');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `ds_project` ADD COLUMN `index_image` varchar(255) NULL COMMENT ''项目预览图片地址''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='ds_project' AND COLUMN_NAME='index_image');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `ds_project` ADD COLUMN `create_user_id` bigint NULL COMMENT ''创建者''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='ds_project' AND COLUMN_NAME='create_user_id');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `ds_project` ADD COLUMN `create_time` datetime NULL COMMENT ''创建时间''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='ds_project' AND COLUMN_NAME='create_time');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `ds_project` ADD COLUMN `remarks` varchar(255) NULL COMMENT ''备注''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='ds_project' AND COLUMN_NAME='remarks');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `ds_project` ADD COLUMN `is_delete` char(1) NOT NULL DEFAULT ''0'' COMMENT ''删除标志（0代表存在 2代表删除）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='ds_project' AND COLUMN_NAME='is_delete');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `ds_project` ADD COLUMN `state` char(1) NOT NULL DEFAULT ''1'' COMMENT ''状态(0正常 1停用)''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='ds_project' AND COLUMN_NAME='state');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `ds_project_data` ADD COLUMN `id` bigint NOT NULL COMMENT ''主键ID''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='ds_project_data' AND COLUMN_NAME='id');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `ds_project_data` ADD COLUMN `project_id` bigint NOT NULL COMMENT ''项目ID''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='ds_project_data' AND COLUMN_NAME='project_id');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `ds_project_data` ADD COLUMN `content` mediumblob NULL COMMENT ''内容''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='ds_project_data' AND COLUMN_NAME='content');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `ds_project_data` ADD COLUMN `create_user_id` bigint NULL COMMENT ''创建者''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='ds_project_data' AND COLUMN_NAME='create_user_id');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `ds_project_data` ADD COLUMN `create_time` datetime NULL COMMENT ''创建时间''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='ds_project_data' AND COLUMN_NAME='create_time');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `gen_table` ADD COLUMN `table_id` bigint NOT NULL COMMENT ''编号''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='gen_table' AND COLUMN_NAME='table_id');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `gen_table` ADD COLUMN `table_name` varchar(200) NULL DEFAULT '''' COMMENT ''表名称''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='gen_table' AND COLUMN_NAME='table_name');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `gen_table` ADD COLUMN `table_comment` varchar(500) NULL DEFAULT '''' COMMENT ''表描述''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='gen_table' AND COLUMN_NAME='table_comment');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `gen_table` ADD COLUMN `sub_table_name` varchar(64) NULL COMMENT ''关联子表的表名''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='gen_table' AND COLUMN_NAME='sub_table_name');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `gen_table` ADD COLUMN `sub_table_fk_name` varchar(64) NULL COMMENT ''子表关联的外键名''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='gen_table' AND COLUMN_NAME='sub_table_fk_name');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `gen_table` ADD COLUMN `class_name` varchar(100) NULL DEFAULT '''' COMMENT ''实体类名称''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='gen_table' AND COLUMN_NAME='class_name');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `gen_table` ADD COLUMN `tpl_category` varchar(200) NULL DEFAULT ''crud'' COMMENT ''使用的模板（crud单表操作 tree树表操作）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='gen_table' AND COLUMN_NAME='tpl_category');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `gen_table` ADD COLUMN `tpl_web_type` varchar(30) NULL DEFAULT '''' COMMENT ''前端模板类型（element-ui模版 element-plus模版）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='gen_table' AND COLUMN_NAME='tpl_web_type');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `gen_table` ADD COLUMN `package_name` varchar(100) NULL COMMENT ''生成包路径''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='gen_table' AND COLUMN_NAME='package_name');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `gen_table` ADD COLUMN `module_name` varchar(30) NULL COMMENT ''生成模块名''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='gen_table' AND COLUMN_NAME='module_name');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `gen_table` ADD COLUMN `business_name` varchar(30) NULL COMMENT ''生成业务名''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='gen_table' AND COLUMN_NAME='business_name');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `gen_table` ADD COLUMN `function_name` varchar(50) NULL COMMENT ''生成功能名''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='gen_table' AND COLUMN_NAME='function_name');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `gen_table` ADD COLUMN `function_author` varchar(50) NULL COMMENT ''生成功能作者''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='gen_table' AND COLUMN_NAME='function_author');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `gen_table` ADD COLUMN `gen_type` char(1) NULL DEFAULT ''0'' COMMENT ''生成代码方式（0zip压缩包 1自定义路径）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='gen_table' AND COLUMN_NAME='gen_type');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `gen_table` ADD COLUMN `gen_path` varchar(200) NULL DEFAULT ''/'' COMMENT ''生成路径（不填默认项目路径）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='gen_table' AND COLUMN_NAME='gen_path');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `gen_table` ADD COLUMN `options` varchar(1000) NULL COMMENT ''其它生成选项''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='gen_table' AND COLUMN_NAME='options');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `gen_table` ADD COLUMN `create_by` varchar(64) NULL DEFAULT '''' COMMENT ''创建者''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='gen_table' AND COLUMN_NAME='create_by');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `gen_table` ADD COLUMN `create_time` datetime NULL COMMENT ''创建时间''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='gen_table' AND COLUMN_NAME='create_time');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `gen_table` ADD COLUMN `update_by` varchar(64) NULL DEFAULT '''' COMMENT ''更新者''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='gen_table' AND COLUMN_NAME='update_by');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `gen_table` ADD COLUMN `update_time` datetime NULL COMMENT ''更新时间''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='gen_table' AND COLUMN_NAME='update_time');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `gen_table` ADD COLUMN `remark` varchar(500) NULL COMMENT ''备注''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='gen_table' AND COLUMN_NAME='remark');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `gen_table_column` ADD COLUMN `column_id` bigint NOT NULL COMMENT ''编号''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='gen_table_column' AND COLUMN_NAME='column_id');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `gen_table_column` ADD COLUMN `table_id` bigint NULL COMMENT ''归属表编号''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='gen_table_column' AND COLUMN_NAME='table_id');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `gen_table_column` ADD COLUMN `column_name` varchar(200) NULL COMMENT ''列名称''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='gen_table_column' AND COLUMN_NAME='column_name');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `gen_table_column` ADD COLUMN `column_comment` varchar(500) NULL COMMENT ''列描述''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='gen_table_column' AND COLUMN_NAME='column_comment');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `gen_table_column` ADD COLUMN `column_type` varchar(100) NULL COMMENT ''列类型''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='gen_table_column' AND COLUMN_NAME='column_type');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `gen_table_column` ADD COLUMN `java_type` varchar(500) NULL COMMENT ''JAVA类型''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='gen_table_column' AND COLUMN_NAME='java_type');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `gen_table_column` ADD COLUMN `java_field` varchar(200) NULL COMMENT ''JAVA字段名''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='gen_table_column' AND COLUMN_NAME='java_field');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `gen_table_column` ADD COLUMN `is_pk` char(1) NULL COMMENT ''是否主键（1是）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='gen_table_column' AND COLUMN_NAME='is_pk');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `gen_table_column` ADD COLUMN `is_increment` char(1) NULL COMMENT ''是否自增（1是）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='gen_table_column' AND COLUMN_NAME='is_increment');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `gen_table_column` ADD COLUMN `is_required` char(1) NULL COMMENT ''是否必填（1是）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='gen_table_column' AND COLUMN_NAME='is_required');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `gen_table_column` ADD COLUMN `is_insert` char(1) NULL COMMENT ''是否为插入字段（1是）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='gen_table_column' AND COLUMN_NAME='is_insert');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `gen_table_column` ADD COLUMN `is_edit` char(1) NULL COMMENT ''是否编辑字段（1是）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='gen_table_column' AND COLUMN_NAME='is_edit');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `gen_table_column` ADD COLUMN `is_list` char(1) NULL COMMENT ''是否列表字段（1是）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='gen_table_column' AND COLUMN_NAME='is_list');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `gen_table_column` ADD COLUMN `is_query` char(1) NULL COMMENT ''是否查询字段（1是）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='gen_table_column' AND COLUMN_NAME='is_query');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `gen_table_column` ADD COLUMN `query_type` varchar(200) NULL DEFAULT ''EQ'' COMMENT ''查询方式（等于、不等于、大于、小于、范围）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='gen_table_column' AND COLUMN_NAME='query_type');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `gen_table_column` ADD COLUMN `html_type` varchar(200) NULL COMMENT ''显示类型（文本框、文本域、下拉框、复选框、单选框、日期控件）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='gen_table_column' AND COLUMN_NAME='html_type');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `gen_table_column` ADD COLUMN `dict_type` varchar(200) NULL DEFAULT '''' COMMENT ''字典类型''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='gen_table_column' AND COLUMN_NAME='dict_type');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `gen_table_column` ADD COLUMN `sort` int NULL COMMENT ''排序''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='gen_table_column' AND COLUMN_NAME='sort');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `gen_table_column` ADD COLUMN `create_by` varchar(64) NULL DEFAULT '''' COMMENT ''创建者''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='gen_table_column' AND COLUMN_NAME='create_by');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `gen_table_column` ADD COLUMN `create_time` datetime NULL COMMENT ''创建时间''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='gen_table_column' AND COLUMN_NAME='create_time');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `gen_table_column` ADD COLUMN `update_by` varchar(64) NULL DEFAULT '''' COMMENT ''更新者''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='gen_table_column' AND COLUMN_NAME='update_by');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `gen_table_column` ADD COLUMN `update_time` datetime NULL COMMENT ''更新时间''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='gen_table_column' AND COLUMN_NAME='update_time');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_alarm_event` ADD COLUMN `id` bigint NOT NULL COMMENT ''事件ID''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_alarm_event' AND COLUMN_NAME='id');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_alarm_event` ADD COLUMN `rule_id` bigint NOT NULL COMMENT ''规则ID''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_alarm_event' AND COLUMN_NAME='rule_id');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_alarm_event` ADD COLUMN `rule_name` varchar(100) NULL COMMENT ''规则名称''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_alarm_event' AND COLUMN_NAME='rule_name');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_alarm_event` ADD COLUMN `dept_id` bigint NULL COMMENT ''组织ID''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_alarm_event' AND COLUMN_NAME='dept_id');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_alarm_event` ADD COLUMN `device_id` bigint NULL COMMENT ''设备ID''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_alarm_event' AND COLUMN_NAME='device_id');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_alarm_event` ADD COLUMN `device_no` varchar(64) NOT NULL COMMENT ''设备编号''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_alarm_event' AND COLUMN_NAME='device_no');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_alarm_event` ADD COLUMN `device_name` varchar(100) NULL COMMENT ''设备名称''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_alarm_event' AND COLUMN_NAME='device_name');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_alarm_event` ADD COLUMN `event_type` tinyint NOT NULL COMMENT ''事件类型: 1-报警, 2-恢复''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_alarm_event' AND COLUMN_NAME='event_type');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_alarm_event` ADD COLUMN `alarm_level` tinyint NOT NULL DEFAULT ''0'' COMMENT ''报警等级: 0-普通, 1-重要, 2-严重''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_alarm_event' AND COLUMN_NAME='alarm_level');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_alarm_event` ADD COLUMN `content` varchar(500) NULL COMMENT ''推送内容''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_alarm_event' AND COLUMN_NAME='content');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_alarm_event` ADD COLUMN `alarm_value` varchar(500) NULL COMMENT ''报警值快照''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_alarm_event' AND COLUMN_NAME='alarm_value');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_alarm_event` ADD COLUMN `event_time` datetime(3) NOT NULL COMMENT ''事件时间''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_alarm_event' AND COLUMN_NAME='event_time');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_alarm_event` ADD COLUMN `create_time` datetime(3) NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT ''创建时间''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_alarm_event' AND COLUMN_NAME='create_time');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_alarm_rule` ADD COLUMN `id` bigint NOT NULL COMMENT ''规则ID''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_alarm_rule' AND COLUMN_NAME='id');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_alarm_rule` ADD COLUMN `name` varchar(100) NOT NULL COMMENT ''规则名称''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_alarm_rule' AND COLUMN_NAME='name');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_alarm_rule` ADD COLUMN `dept_id` bigint NOT NULL COMMENT ''组织ID''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_alarm_rule' AND COLUMN_NAME='dept_id');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_alarm_rule` ADD COLUMN `dept_name` varchar(100) NULL COMMENT ''组织名称''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_alarm_rule' AND COLUMN_NAME='dept_name');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_alarm_rule` ADD COLUMN `type` tinyint NOT NULL DEFAULT ''0'' COMMENT ''规则类型''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_alarm_rule' AND COLUMN_NAME='type');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_alarm_rule` ADD COLUMN `device_no` varchar(64) NOT NULL COMMENT ''设备编号''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_alarm_rule' AND COLUMN_NAME='device_no');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_alarm_rule` ADD COLUMN `combination_type` tinyint NOT NULL DEFAULT ''0'' COMMENT ''条件组合类型''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_alarm_rule' AND COLUMN_NAME='combination_type');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_alarm_rule` ADD COLUMN `alarm_rule_conditions` json NULL COMMENT ''报警规则条件JSON数组''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_alarm_rule' AND COLUMN_NAME='alarm_rule_conditions');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_alarm_rule` ADD COLUMN `alarm_status` tinyint NOT NULL DEFAULT ''1'' COMMENT ''报警状态: 0-关闭, 1-开启''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_alarm_rule' AND COLUMN_NAME='alarm_status');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_alarm_rule` ADD COLUMN `alarm_level` tinyint NOT NULL DEFAULT ''0'' COMMENT ''报警等级''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_alarm_rule' AND COLUMN_NAME='alarm_level');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_alarm_rule` ADD COLUMN `trigger_action_status` tinyint NOT NULL DEFAULT ''0'' COMMENT ''触发联动状态''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_alarm_rule' AND COLUMN_NAME='trigger_action_status');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_alarm_rule` ADD COLUMN `trigger_actions` json NULL COMMENT ''触发联动JSON数组''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_alarm_rule' AND COLUMN_NAME='trigger_actions');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_alarm_rule` ADD COLUMN `recovery_action_status` tinyint NOT NULL DEFAULT ''0'' COMMENT ''恢复动作状态''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_alarm_rule' AND COLUMN_NAME='recovery_action_status');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_alarm_rule` ADD COLUMN `recovery_actions` json NULL COMMENT ''恢复动作JSON数组''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_alarm_rule' AND COLUMN_NAME='recovery_actions');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_alarm_rule` ADD COLUMN `rule_status` tinyint NOT NULL DEFAULT ''1'' COMMENT ''规则状态: 0-禁用, 1-启用''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_alarm_rule' AND COLUMN_NAME='rule_status');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_alarm_rule` ADD COLUMN `alarm_push_content` varchar(500) NULL COMMENT ''报警推送内容''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_alarm_rule' AND COLUMN_NAME='alarm_push_content');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_alarm_rule` ADD COLUMN `recovery_push_content` varchar(500) NULL COMMENT ''恢复推送内容''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_alarm_rule' AND COLUMN_NAME='recovery_push_content');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_alarm_rule` ADD COLUMN `effective_weekdays` json NULL COMMENT ''生效星期 JSON 数组 1-7''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_alarm_rule' AND COLUMN_NAME='effective_weekdays');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_alarm_rule` ADD COLUMN `time_mode` tinyint NOT NULL DEFAULT ''0'' COMMENT ''时间模式: 0-全天, 1-指定时间''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_alarm_rule' AND COLUMN_NAME='time_mode');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_alarm_rule` ADD COLUMN `time_ranges` json NULL COMMENT ''指定时间段 JSON 数组''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_alarm_rule' AND COLUMN_NAME='time_ranges');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_alarm_rule` ADD COLUMN `create_by` bigint NULL COMMENT ''创建人''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_alarm_rule' AND COLUMN_NAME='create_by');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_alarm_rule` ADD COLUMN `create_time` datetime(3) NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT ''创建时间''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_alarm_rule' AND COLUMN_NAME='create_time');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_alarm_rule` ADD COLUMN `update_by` bigint NULL COMMENT ''更新人''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_alarm_rule' AND COLUMN_NAME='update_by');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_alarm_rule` ADD COLUMN `update_time` datetime(3) NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT ''更新时间''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_alarm_rule' AND COLUMN_NAME='update_time');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_component_info` ADD COLUMN `id` bigint NOT NULL','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_component_info' AND COLUMN_NAME='id');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_component_info` ADD COLUMN `name` varchar(50) NULL COMMENT ''名称''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_component_info' AND COLUMN_NAME='name');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_component_info` ADD COLUMN `dis_img` varchar(50) NULL COMMENT ''图片路径''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_component_info' AND COLUMN_NAME='dis_img');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_component_info` ADD COLUMN `moudle_type` int NULL COMMENT ''类型''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_component_info' AND COLUMN_NAME='moudle_type');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_component_info` ADD COLUMN `user_id` int NULL COMMENT ''用户id''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_component_info' AND COLUMN_NAME='user_id');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_component_info` ADD COLUMN `order_num` int NULL DEFAULT ''0'' COMMENT ''显示顺序''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_component_info' AND COLUMN_NAME='order_num');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_component_info` ADD COLUMN `del_flag` char(1) NOT NULL DEFAULT ''0'' COMMENT ''删除标志（0代表存在 1代表删除）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_component_info' AND COLUMN_NAME='del_flag');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_component_info` ADD COLUMN `svg_code` longtext NULL COMMENT ''SVG代码内容''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_component_info' AND COLUMN_NAME='svg_code');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_component_menu` ADD COLUMN `id` bigint NOT NULL COMMENT ''主键''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_component_menu' AND COLUMN_NAME='id');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_component_menu` ADD COLUMN `name` varchar(50) NOT NULL COMMENT ''组件名称''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_component_menu' AND COLUMN_NAME='name');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_component_menu` ADD COLUMN `seq` int NULL DEFAULT ''0'' COMMENT ''排序''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_component_menu' AND COLUMN_NAME='seq');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_component_menu` ADD COLUMN `del_flag` char(1) NOT NULL DEFAULT ''0'' COMMENT ''是否删除 0:未删除，1:删除''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_component_menu' AND COLUMN_NAME='del_flag');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_device` ADD COLUMN `device_id` bigint NOT NULL COMMENT ''设备ID''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_device' AND COLUMN_NAME='device_id');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_device` ADD COLUMN `dept_no` varchar(32) NULL COMMENT ''所属组织编号''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_device' AND COLUMN_NAME='dept_no');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_device` ADD COLUMN `device_no` varchar(64) NOT NULL COMMENT ''设备编号''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_device' AND COLUMN_NAME='device_no');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_device` ADD COLUMN `device_name` varchar(100) NOT NULL COMMENT ''设备名称''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_device' AND COLUMN_NAME='device_name');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_device` ADD COLUMN `var_tpl_id` bigint NULL COMMENT ''变量模板ID''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_device' AND COLUMN_NAME='var_tpl_id');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_device` ADD COLUMN `dept_id` bigint NULL COMMENT ''组织ID''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_device' AND COLUMN_NAME='dept_id');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_device` ADD COLUMN `longitude` decimal(10,6) NULL COMMENT ''经度''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_device' AND COLUMN_NAME='longitude');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_device` ADD COLUMN `latitude` decimal(10,6) NULL COMMENT ''纬度''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_device' AND COLUMN_NAME='latitude');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_device` ADD COLUMN `address_detail` varchar(255) NULL COMMENT ''地址详情''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_device' AND COLUMN_NAME='address_detail');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_device` ADD COLUMN `image_path` varchar(255) NULL COMMENT ''设备图片路径''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_device' AND COLUMN_NAME='image_path');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_device` ADD COLUMN `sort` bigint NULL DEFAULT ''0'' COMMENT ''排序''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_device' AND COLUMN_NAME='sort');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_device` ADD COLUMN `online_status` char(1) NULL DEFAULT ''0'' COMMENT ''在线状态（0离线 1在线）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_device' AND COLUMN_NAME='online_status');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_device` ADD COLUMN `last_online_time` datetime NULL COMMENT ''最近上线时间''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_device' AND COLUMN_NAME='last_online_time');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_device` ADD COLUMN `last_offline_time` datetime NULL COMMENT ''最近离线时间''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_device' AND COLUMN_NAME='last_offline_time');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_device` ADD COLUMN `last_active_time` datetime NULL COMMENT ''最后活跃时间：最近一次收到该设备任意上行报文（数据/状态/心跳）的时刻''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_device' AND COLUMN_NAME='last_active_time');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_device` ADD COLUMN `disable` char(1) NULL DEFAULT ''0'' COMMENT ''是否禁用（0启用 1禁用）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_device' AND COLUMN_NAME='disable');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_device` ADD COLUMN `del_flag` char(1) NULL DEFAULT ''0'' COMMENT ''删除标志（0存在 2删除）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_device' AND COLUMN_NAME='del_flag');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_device` ADD COLUMN `create_by` varchar(64) NULL DEFAULT '''' COMMENT ''创建者''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_device' AND COLUMN_NAME='create_by');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_device` ADD COLUMN `create_time` datetime NULL COMMENT ''创建时间''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_device' AND COLUMN_NAME='create_time');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_device` ADD COLUMN `update_by` varchar(64) NULL DEFAULT '''' COMMENT ''更新者''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_device' AND COLUMN_NAME='update_by');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_device` ADD COLUMN `update_time` datetime NULL COMMENT ''更新时间''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_device' AND COLUMN_NAME='update_time');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_device` ADD COLUMN `remark` varchar(500) NULL COMMENT ''备注''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_device' AND COLUMN_NAME='remark');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_device_presence_log` ADD COLUMN `log_id` bigint NOT NULL COMMENT ''Primary key''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_device_presence_log' AND COLUMN_NAME='log_id');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_device_presence_log` ADD COLUMN `device_id` bigint NOT NULL COMMENT ''Device ID''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_device_presence_log' AND COLUMN_NAME='device_id');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_device_presence_log` ADD COLUMN `device_no` varchar(64) NOT NULL COMMENT ''Device number snapshot''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_device_presence_log' AND COLUMN_NAME='device_no');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_device_presence_log` ADD COLUMN `device_name` varchar(100) NULL COMMENT ''Device name snapshot''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_device_presence_log' AND COLUMN_NAME='device_name');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_device_presence_log` ADD COLUMN `event_type` varchar(16) NOT NULL COMMENT ''Event type: online / offline''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_device_presence_log' AND COLUMN_NAME='event_type');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_device_presence_log` ADD COLUMN `online_status` char(1) NOT NULL COMMENT ''Online status: 0 offline, 1 online''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_device_presence_log' AND COLUMN_NAME='online_status');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_device_presence_log` ADD COLUMN `event_time` datetime NOT NULL COMMENT ''Event time''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_device_presence_log' AND COLUMN_NAME='event_time');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_device_presence_log` ADD COLUMN `reason` varchar(255) NULL COMMENT ''Optional reason from uplink payload''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_device_presence_log' AND COLUMN_NAME='reason');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_device_presence_log` ADD COLUMN `create_time` datetime NULL COMMENT ''Record create time''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_device_presence_log' AND COLUMN_NAME='create_time');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_device_realtime` ADD COLUMN `realtime_id` bigint NOT NULL COMMENT ''主键''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_device_realtime' AND COLUMN_NAME='realtime_id');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_device_realtime` ADD COLUMN `device_id` bigint NOT NULL COMMENT ''设备ID''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_device_realtime' AND COLUMN_NAME='device_id');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_device_realtime` ADD COLUMN `data_identifier` varchar(100) NOT NULL COMMENT ''变量标识符''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_device_realtime' AND COLUMN_NAME='data_identifier');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_device_realtime` ADD COLUMN `var_name` varchar(100) NULL COMMENT ''变量名称快照''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_device_realtime' AND COLUMN_NAME='var_name');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_device_realtime` ADD COLUMN `current_value` varchar(500) NULL COMMENT ''当前值''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_device_realtime' AND COLUMN_NAME='current_value');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_device_realtime` ADD COLUMN `quality` char(1) NULL DEFAULT ''0'' COMMENT ''数据质量（0正常 1异常）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_device_realtime' AND COLUMN_NAME='quality');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_device_realtime` ADD COLUMN `update_time` datetime NULL COMMENT ''数据更新时间''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_device_realtime' AND COLUMN_NAME='update_time');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_device_realtime` ADD COLUMN `create_time` datetime NULL COMMENT ''首次写入时间''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_device_realtime' AND COLUMN_NAME='create_time');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_mqtt_config` ADD COLUMN `id` bigint NOT NULL COMMENT ''主键''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_mqtt_config' AND COLUMN_NAME='id');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_mqtt_config` ADD COLUMN `connection_mode` varchar(16) NOT NULL DEFAULT ''internal'' COMMENT ''连接模式：internal/emqx''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_mqtt_config' AND COLUMN_NAME='connection_mode');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_mqtt_config` ADD COLUMN `broker_port` int NOT NULL DEFAULT ''18883'' COMMENT ''MQTT TCP 端口''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_mqtt_config' AND COLUMN_NAME='broker_port');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_mqtt_config` ADD COLUMN `web_socket_port` int NOT NULL DEFAULT ''8083'' COMMENT ''WebSocket 端口''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_mqtt_config' AND COLUMN_NAME='web_socket_port');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_mqtt_config` ADD COLUMN `web_socket_enabled` tinyint NOT NULL DEFAULT ''1'' COMMENT ''是否启用 WebSocket''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_mqtt_config' AND COLUMN_NAME='web_socket_enabled');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_mqtt_config` ADD COLUMN `auth_enabled` tinyint NOT NULL DEFAULT ''1'' COMMENT ''是否启用认证''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_mqtt_config' AND COLUMN_NAME='auth_enabled');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_mqtt_config` ADD COLUMN `keep_alive` int NOT NULL DEFAULT ''60'' COMMENT ''心跳间隔(秒)''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_mqtt_config' AND COLUMN_NAME='keep_alive');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_mqtt_config` ADD COLUMN `session_expiry` int NOT NULL DEFAULT ''3600'' COMMENT ''会话过期(秒)''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_mqtt_config' AND COLUMN_NAME='session_expiry');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_mqtt_config` ADD COLUMN `max_message_size` int NOT NULL DEFAULT ''8388608'' COMMENT ''最大报文(字节)''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_mqtt_config' AND COLUMN_NAME='max_message_size');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_mqtt_config` ADD COLUMN `users_json` text NULL COMMENT ''MQTT 用户 JSON''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_mqtt_config' AND COLUMN_NAME='users_json');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_mqtt_config` ADD COLUMN `emqx_url` varchar(255) NULL COMMENT ''EMQX 地址''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_mqtt_config' AND COLUMN_NAME='emqx_url');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_mqtt_config` ADD COLUMN `emqx_client_id` varchar(64) NULL COMMENT ''EMQX 客户端ID''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_mqtt_config' AND COLUMN_NAME='emqx_client_id');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_mqtt_config` ADD COLUMN `emqx_username` varchar(64) NULL COMMENT ''EMQX 账号''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_mqtt_config' AND COLUMN_NAME='emqx_username');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_mqtt_config` ADD COLUMN `emqx_password` varchar(128) NULL COMMENT ''EMQX 密码''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_mqtt_config' AND COLUMN_NAME='emqx_password');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_mqtt_config` ADD COLUMN `update_by` varchar(64) NULL COMMENT ''更新人''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_mqtt_config' AND COLUMN_NAME='update_by');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_mqtt_config` ADD COLUMN `update_time` datetime NULL COMMENT ''更新时间''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_mqtt_config' AND COLUMN_NAME='update_time');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_mqtt_config` ADD COLUMN `enabled` tinyint NOT NULL DEFAULT ''1'' COMMENT ''全局开关''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_mqtt_config' AND COLUMN_NAME='enabled');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_var_template` ADD COLUMN `var_tpl_id` bigint NOT NULL COMMENT ''变量模板ID''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_var_template' AND COLUMN_NAME='var_tpl_id');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_var_template` ADD COLUMN `var_tpl_no` varchar(64) NOT NULL COMMENT ''变量模板编号''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_var_template' AND COLUMN_NAME='var_tpl_no');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_var_template` ADD COLUMN `var_tpl_name` varchar(100) NOT NULL COMMENT ''变量模板名称''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_var_template' AND COLUMN_NAME='var_tpl_name');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_var_template` ADD COLUMN `dept_id` bigint NULL COMMENT ''组织ID''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_var_template' AND COLUMN_NAME='dept_id');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_var_template` ADD COLUMN `sort` bigint NULL DEFAULT ''0'' COMMENT ''排序''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_var_template' AND COLUMN_NAME='sort');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_var_template` ADD COLUMN `group_enabled` char(1) NOT NULL DEFAULT ''0'' COMMENT ''是否开启变量分组（0否 1是）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_var_template' AND COLUMN_NAME='group_enabled');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_var_template` ADD COLUMN `del_flag` char(1) NULL DEFAULT ''0'' COMMENT ''删除标志（0存在 2删除）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_var_template' AND COLUMN_NAME='del_flag');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_var_template` ADD COLUMN `create_by` varchar(64) NULL DEFAULT '''' COMMENT ''创建者''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_var_template' AND COLUMN_NAME='create_by');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_var_template` ADD COLUMN `create_time` datetime NULL COMMENT ''创建时间''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_var_template' AND COLUMN_NAME='create_time');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_var_template` ADD COLUMN `update_by` varchar(64) NULL DEFAULT '''' COMMENT ''更新者''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_var_template' AND COLUMN_NAME='update_by');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_var_template` ADD COLUMN `update_time` datetime NULL COMMENT ''更新时间''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_var_template' AND COLUMN_NAME='update_time');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_var_template` ADD COLUMN `remark` varchar(500) NULL COMMENT ''备注''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_var_template' AND COLUMN_NAME='remark');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_var_tpl_group` ADD COLUMN `var_group_id` bigint NOT NULL COMMENT ''分组ID''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_var_tpl_group' AND COLUMN_NAME='var_group_id');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_var_tpl_group` ADD COLUMN `var_tpl_id` bigint NOT NULL COMMENT ''变量模板ID''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_var_tpl_group' AND COLUMN_NAME='var_tpl_id');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_var_tpl_group` ADD COLUMN `group_name` varchar(100) NOT NULL COMMENT ''分组名称''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_var_tpl_group' AND COLUMN_NAME='group_name');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_var_tpl_group` ADD COLUMN `sort` bigint NULL DEFAULT ''0'' COMMENT ''排序''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_var_tpl_group' AND COLUMN_NAME='sort');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_var_tpl_group` ADD COLUMN `del_flag` char(1) NULL DEFAULT ''0'' COMMENT ''删除标志（0存在 2删除）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_var_tpl_group' AND COLUMN_NAME='del_flag');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_var_tpl_group` ADD COLUMN `create_by` varchar(64) NULL DEFAULT '''' COMMENT ''创建者''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_var_tpl_group' AND COLUMN_NAME='create_by');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_var_tpl_group` ADD COLUMN `create_time` datetime NULL COMMENT ''创建时间''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_var_tpl_group' AND COLUMN_NAME='create_time');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_var_tpl_group` ADD COLUMN `update_by` varchar(64) NULL DEFAULT '''' COMMENT ''更新者''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_var_tpl_group' AND COLUMN_NAME='update_by');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_var_tpl_group` ADD COLUMN `update_time` datetime NULL COMMENT ''更新时间''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_var_tpl_group' AND COLUMN_NAME='update_time');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_var_tpl_group` ADD COLUMN `remark` varchar(500) NULL COMMENT ''备注''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_var_tpl_group' AND COLUMN_NAME='remark');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_var_tpl_item` ADD COLUMN `var_item_id` bigint NOT NULL COMMENT ''模板变量项ID''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_var_tpl_item' AND COLUMN_NAME='var_item_id');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_var_tpl_item` ADD COLUMN `var_tpl_id` bigint NOT NULL COMMENT ''变量模板ID''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_var_tpl_item' AND COLUMN_NAME='var_tpl_id');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_var_tpl_item` ADD COLUMN `var_group_id` bigint NULL COMMENT ''所属分组ID''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_var_tpl_item' AND COLUMN_NAME='var_group_id');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_var_tpl_item` ADD COLUMN `var_name` varchar(100) NOT NULL COMMENT ''变量名称''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_var_tpl_item' AND COLUMN_NAME='var_name');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_var_tpl_item` ADD COLUMN `data_identifier` varchar(100) NOT NULL COMMENT ''变量标识符（MQTT JSON点位名称）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_var_tpl_item' AND COLUMN_NAME='data_identifier');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_var_tpl_item` ADD COLUMN `var_unit` varchar(32) NULL COMMENT ''变量单位''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_var_tpl_item' AND COLUMN_NAME='var_unit');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_var_tpl_item` ADD COLUMN `var_type` varchar(16) NOT NULL DEFAULT ''DIRECT'' COMMENT ''变量类型（DIRECT直采 CALC运算 INPUT录入）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_var_tpl_item' AND COLUMN_NAME='var_type');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_var_tpl_item` ADD COLUMN `data_format` varchar(32) NULL DEFAULT ''UINT16'' COMMENT ''数据格式（BOOL INT16 UINT16 INT32 UINT32 FLOAT DOUBLE STRING）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_var_tpl_item' AND COLUMN_NAME='data_format');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_var_tpl_item` ADD COLUMN `data_type` varchar(16) NOT NULL DEFAULT ''NUMBER'' COMMENT ''DIRECT data type: NUMBER/TEXT/SWITCH/ENUM''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_var_tpl_item' AND COLUMN_NAME='data_type');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_var_tpl_item` ADD COLUMN `number_format` varchar(16) NULL DEFAULT ''INTEGER'' COMMENT ''数字格式（INTEGER整数 DECIMAL小数）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_var_tpl_item' AND COLUMN_NAME='number_format');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_var_tpl_item` ADD COLUMN `thousands_sep` char(1) NULL DEFAULT ''0'' COMMENT ''千分位（0否 1是）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_var_tpl_item' AND COLUMN_NAME='thousands_sep');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_var_tpl_item` ADD COLUMN `switch_value_mode` varchar(16) NULL COMMENT ''Switch raw value mode: BOOLEAN/NUMBER/ON_OFF''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_var_tpl_item' AND COLUMN_NAME='switch_value_mode');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_var_tpl_item` ADD COLUMN `switch_on_label` varchar(64) NULL COMMENT ''Switch enabled label''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_var_tpl_item' AND COLUMN_NAME='switch_on_label');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_var_tpl_item` ADD COLUMN `switch_off_label` varchar(64) NULL COMMENT ''Switch disabled label''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_var_tpl_item' AND COLUMN_NAME='switch_off_label');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_var_tpl_item` ADD COLUMN `enum_options` text NULL COMMENT ''Enum options JSON array''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_var_tpl_item' AND COLUMN_NAME='enum_options');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_var_tpl_item` ADD COLUMN `storage_mode` varchar(16) NOT NULL DEFAULT ''CHANGE'' COMMENT ''History mode: ALL/CHANGE/INTERVAL''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_var_tpl_item' AND COLUMN_NAME='storage_mode');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_var_tpl_item` ADD COLUMN `storage_change` char(1) NULL DEFAULT ''0'' COMMENT ''变化存储（0否 1是）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_var_tpl_item' AND COLUMN_NAME='storage_change');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_var_tpl_item` ADD COLUMN `storage_timed` char(1) NULL DEFAULT ''0'' COMMENT ''定时存储（0否 1是）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_var_tpl_item' AND COLUMN_NAME='storage_timed');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_var_tpl_item` ADD COLUMN `storage_interval` int NULL COMMENT ''定时存储间隔（分钟）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_var_tpl_item' AND COLUMN_NAME='storage_interval');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_var_tpl_item` ADD COLUMN `storage_interval_seconds` int NULL COMMENT ''History interval in seconds''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_var_tpl_item' AND COLUMN_NAME='storage_interval_seconds');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_var_tpl_item` ADD COLUMN `storage_all` char(1) NULL DEFAULT ''0'' COMMENT ''全部存储（0否 1是）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_var_tpl_item' AND COLUMN_NAME='storage_all');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_var_tpl_item` ADD COLUMN `rw_mode` varchar(8) NULL DEFAULT ''RO'' COMMENT ''读写方式（RW读写 RO只读 WO只写）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_var_tpl_item' AND COLUMN_NAME='rw_mode');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_var_tpl_item` ADD COLUMN `point_address` varchar(255) NULL COMMENT ''点位地址/JSON路径''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_var_tpl_item' AND COLUMN_NAME='point_address');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_var_tpl_item` ADD COLUMN `byte_order` varchar(16) NULL DEFAULT ''ABCD'' COMMENT ''字节序（ABCD BADC CDAB DCBA）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_var_tpl_item' AND COLUMN_NAME='byte_order');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_var_tpl_item` ADD COLUMN `bit_index` int NULL COMMENT ''位索引，布尔位使用''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_var_tpl_item' AND COLUMN_NAME='bit_index');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_var_tpl_item` ADD COLUMN `slave_id` int NULL COMMENT ''Modbus从站ID''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_var_tpl_item' AND COLUMN_NAME='slave_id');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_var_tpl_item` ADD COLUMN `function_code` varchar(16) NULL COMMENT ''Modbus功能码''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_var_tpl_item' AND COLUMN_NAME='function_code');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_var_tpl_item` ADD COLUMN `register_count` int NULL DEFAULT ''1'' COMMENT ''寄存器数量''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_var_tpl_item' AND COLUMN_NAME='register_count');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_var_tpl_item` ADD COLUMN `scale` decimal(18,6) NULL DEFAULT ''1.000000'' COMMENT ''缩放倍率''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_var_tpl_item' AND COLUMN_NAME='scale');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_var_tpl_item` ADD COLUMN `offset` decimal(18,6) NULL DEFAULT ''0.000000'' COMMENT ''偏移量''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_var_tpl_item' AND COLUMN_NAME='offset');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_var_tpl_item` ADD COLUMN `calc_expression` varchar(500) NULL COMMENT ''运算表达式（运算变量）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_var_tpl_item' AND COLUMN_NAME='calc_expression');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_var_tpl_item` ADD COLUMN `calc_storage_mode` varchar(16) NULL COMMENT ''CALC history mode: ALL/CHANGE''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_var_tpl_item' AND COLUMN_NAME='calc_storage_mode');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_var_tpl_item` ADD COLUMN `input_data_type` varchar(16) NULL COMMENT ''INPUT data type: NUMBER/TEXT''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_var_tpl_item' AND COLUMN_NAME='input_data_type');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_var_tpl_item` ADD COLUMN `default_value` varchar(500) NULL COMMENT ''INPUT default value''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_var_tpl_item' AND COLUMN_NAME='default_value');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_var_tpl_item` ADD COLUMN `sort` bigint NULL DEFAULT ''0'' COMMENT ''排序''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_var_tpl_item' AND COLUMN_NAME='sort');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_var_tpl_item` ADD COLUMN `disable` char(1) NULL DEFAULT ''0'' COMMENT ''是否禁用（0启用 1禁用）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_var_tpl_item' AND COLUMN_NAME='disable');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_var_tpl_item` ADD COLUMN `del_flag` char(1) NULL DEFAULT ''0'' COMMENT ''删除标志（0存在 2删除）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_var_tpl_item' AND COLUMN_NAME='del_flag');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_var_tpl_item` ADD COLUMN `create_by` varchar(64) NULL DEFAULT '''' COMMENT ''创建者''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_var_tpl_item' AND COLUMN_NAME='create_by');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_var_tpl_item` ADD COLUMN `create_time` datetime NULL COMMENT ''创建时间''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_var_tpl_item' AND COLUMN_NAME='create_time');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_var_tpl_item` ADD COLUMN `update_by` varchar(64) NULL DEFAULT '''' COMMENT ''更新者''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_var_tpl_item' AND COLUMN_NAME='update_by');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_var_tpl_item` ADD COLUMN `update_time` datetime NULL COMMENT ''更新时间''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_var_tpl_item' AND COLUMN_NAME='update_time');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `iot_var_tpl_item` ADD COLUMN `remark` varchar(500) NULL COMMENT ''备注''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='iot_var_tpl_item' AND COLUMN_NAME='remark');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_config` ADD COLUMN `config_id` int NOT NULL COMMENT ''参数主键''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_config' AND COLUMN_NAME='config_id');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_config` ADD COLUMN `config_name` varchar(100) NULL DEFAULT '''' COMMENT ''参数名称''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_config' AND COLUMN_NAME='config_name');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_config` ADD COLUMN `config_key` varchar(100) NULL DEFAULT '''' COMMENT ''参数键名''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_config' AND COLUMN_NAME='config_key');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_config` ADD COLUMN `config_value` varchar(500) NULL DEFAULT '''' COMMENT ''参数键值''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_config' AND COLUMN_NAME='config_value');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_config` ADD COLUMN `config_type` char(1) NULL DEFAULT ''N'' COMMENT ''系统内置（Y是 N否）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_config' AND COLUMN_NAME='config_type');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_config` ADD COLUMN `create_by` varchar(64) NULL DEFAULT '''' COMMENT ''创建者''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_config' AND COLUMN_NAME='create_by');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_config` ADD COLUMN `create_time` datetime NULL COMMENT ''创建时间''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_config' AND COLUMN_NAME='create_time');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_config` ADD COLUMN `update_by` varchar(64) NULL DEFAULT '''' COMMENT ''更新者''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_config' AND COLUMN_NAME='update_by');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_config` ADD COLUMN `update_time` datetime NULL COMMENT ''更新时间''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_config' AND COLUMN_NAME='update_time');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_config` ADD COLUMN `remark` varchar(500) NULL COMMENT ''备注''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_config' AND COLUMN_NAME='remark');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_dept` ADD COLUMN `dept_id` bigint NOT NULL COMMENT ''部门id''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_dept' AND COLUMN_NAME='dept_id');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_dept` ADD COLUMN `parent_id` bigint NULL DEFAULT ''0'' COMMENT ''父部门id''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_dept' AND COLUMN_NAME='parent_id');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_dept` ADD COLUMN `ancestors` varchar(50) NULL DEFAULT '''' COMMENT ''祖级列表''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_dept' AND COLUMN_NAME='ancestors');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_dept` ADD COLUMN `dept_name` varchar(100) NOT NULL COMMENT ''部门名称''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_dept' AND COLUMN_NAME='dept_name');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_dept` ADD COLUMN `order_num` int NULL DEFAULT ''0'' COMMENT ''显示顺序''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_dept' AND COLUMN_NAME='order_num');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_dept` ADD COLUMN `leader` varchar(20) NULL COMMENT ''负责人''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_dept' AND COLUMN_NAME='leader');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_dept` ADD COLUMN `phone` varchar(11) NULL COMMENT ''联系电话''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_dept' AND COLUMN_NAME='phone');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_dept` ADD COLUMN `email` varchar(50) NULL COMMENT ''邮箱''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_dept' AND COLUMN_NAME='email');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_dept` ADD COLUMN `status` char(1) NULL DEFAULT ''0'' COMMENT ''部门状态（0正常 1停用）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_dept' AND COLUMN_NAME='status');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_dept` ADD COLUMN `del_flag` char(1) NULL DEFAULT ''0'' COMMENT ''删除标志（0代表存在 2代表删除）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_dept' AND COLUMN_NAME='del_flag');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_dept` ADD COLUMN `create_by` varchar(64) NULL DEFAULT '''' COMMENT ''创建者''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_dept' AND COLUMN_NAME='create_by');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_dept` ADD COLUMN `create_time` datetime NULL COMMENT ''创建时间''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_dept' AND COLUMN_NAME='create_time');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_dept` ADD COLUMN `update_by` varchar(64) NULL DEFAULT '''' COMMENT ''更新者''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_dept' AND COLUMN_NAME='update_by');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_dept` ADD COLUMN `update_time` datetime NULL COMMENT ''更新时间''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_dept' AND COLUMN_NAME='update_time');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_dept` ADD COLUMN `tenant_flag` char(1) NULL DEFAULT ''0'' COMMENT ''是否租户根节点''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_dept' AND COLUMN_NAME='tenant_flag');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_dept` ADD COLUMN `dept_no` varchar(32) NULL COMMENT ''组织编号''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_dept' AND COLUMN_NAME='dept_no');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_dept` ADD COLUMN `region_code` varchar(10) NULL COMMENT ''省级行政区划''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_dept' AND COLUMN_NAME='region_code');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_dept` ADD COLUMN `region_name` varchar(50) NULL COMMENT ''省份名称''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_dept' AND COLUMN_NAME='region_name');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_dept` ADD COLUMN `address` varchar(255) NULL COMMENT ''详细地址''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_dept' AND COLUMN_NAME='address');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_dept` ADD COLUMN `contact_phone` varchar(20) NULL COMMENT ''联系电话''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_dept' AND COLUMN_NAME='contact_phone');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_dept` ADD COLUMN `db_name` varchar(64) NULL COMMENT ''租户数据库''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_dept' AND COLUMN_NAME='db_name');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_dept` ADD COLUMN `db_num` int NULL COMMENT ''数据库序号''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_dept' AND COLUMN_NAME='db_num');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_dept` ADD COLUMN `db_status` char(1) NULL DEFAULT ''0'' COMMENT ''0初始化中 1正常 2失败 3停用 4注销''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_dept' AND COLUMN_NAME='db_status');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_dept` ADD COLUMN `init_error` varchar(500) NULL COMMENT ''初始化失败原因''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_dept' AND COLUMN_NAME='init_error');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_dept` ADD COLUMN `member_count` int NULL DEFAULT ''1'' COMMENT ''成员数''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_dept' AND COLUMN_NAME='member_count');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_dept` ADD COLUMN `expire_time` datetime NULL COMMENT ''到期时间''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_dept' AND COLUMN_NAME='expire_time');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_dict_data` ADD COLUMN `dict_code` bigint NOT NULL COMMENT ''字典编码''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_dict_data' AND COLUMN_NAME='dict_code');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_dict_data` ADD COLUMN `dict_sort` int NULL DEFAULT ''0'' COMMENT ''字典排序''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_dict_data' AND COLUMN_NAME='dict_sort');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_dict_data` ADD COLUMN `dict_label` varchar(100) NULL DEFAULT '''' COMMENT ''字典标签''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_dict_data' AND COLUMN_NAME='dict_label');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_dict_data` ADD COLUMN `dict_value` varchar(100) NULL DEFAULT '''' COMMENT ''字典键值''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_dict_data' AND COLUMN_NAME='dict_value');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_dict_data` ADD COLUMN `dict_type` varchar(100) NULL DEFAULT '''' COMMENT ''字典类型''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_dict_data' AND COLUMN_NAME='dict_type');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_dict_data` ADD COLUMN `css_class` varchar(100) NULL COMMENT ''样式属性（其他样式扩展）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_dict_data' AND COLUMN_NAME='css_class');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_dict_data` ADD COLUMN `list_class` varchar(100) NULL COMMENT ''表格回显样式''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_dict_data' AND COLUMN_NAME='list_class');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_dict_data` ADD COLUMN `is_default` char(1) NULL DEFAULT ''N'' COMMENT ''是否默认（Y是 N否）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_dict_data' AND COLUMN_NAME='is_default');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_dict_data` ADD COLUMN `status` char(1) NULL DEFAULT ''0'' COMMENT ''状态（0正常 1停用）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_dict_data' AND COLUMN_NAME='status');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_dict_data` ADD COLUMN `create_by` varchar(64) NULL DEFAULT '''' COMMENT ''创建者''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_dict_data' AND COLUMN_NAME='create_by');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_dict_data` ADD COLUMN `create_time` datetime NULL COMMENT ''创建时间''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_dict_data' AND COLUMN_NAME='create_time');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_dict_data` ADD COLUMN `update_by` varchar(64) NULL DEFAULT '''' COMMENT ''更新者''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_dict_data' AND COLUMN_NAME='update_by');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_dict_data` ADD COLUMN `update_time` datetime NULL COMMENT ''更新时间''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_dict_data' AND COLUMN_NAME='update_time');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_dict_data` ADD COLUMN `remark` varchar(500) NULL COMMENT ''备注''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_dict_data' AND COLUMN_NAME='remark');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_dict_type` ADD COLUMN `dict_id` bigint NOT NULL COMMENT ''字典主键''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_dict_type' AND COLUMN_NAME='dict_id');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_dict_type` ADD COLUMN `dict_name` varchar(100) NULL DEFAULT '''' COMMENT ''字典名称''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_dict_type' AND COLUMN_NAME='dict_name');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_dict_type` ADD COLUMN `dict_type` varchar(100) NULL DEFAULT '''' COMMENT ''字典类型''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_dict_type' AND COLUMN_NAME='dict_type');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_dict_type` ADD COLUMN `status` char(1) NULL DEFAULT ''0'' COMMENT ''状态（0正常 1停用）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_dict_type' AND COLUMN_NAME='status');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_dict_type` ADD COLUMN `create_by` varchar(64) NULL DEFAULT '''' COMMENT ''创建者''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_dict_type' AND COLUMN_NAME='create_by');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_dict_type` ADD COLUMN `create_time` datetime NULL COMMENT ''创建时间''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_dict_type' AND COLUMN_NAME='create_time');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_dict_type` ADD COLUMN `update_by` varchar(64) NULL DEFAULT '''' COMMENT ''更新者''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_dict_type' AND COLUMN_NAME='update_by');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_dict_type` ADD COLUMN `update_time` datetime NULL COMMENT ''更新时间''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_dict_type' AND COLUMN_NAME='update_time');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_dict_type` ADD COLUMN `remark` varchar(500) NULL COMMENT ''备注''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_dict_type' AND COLUMN_NAME='remark');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_issue_report` ADD COLUMN `id` bigint NOT NULL COMMENT ''主键''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_issue_report' AND COLUMN_NAME='id');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_issue_report` ADD COLUMN `report_type` varchar(32) NOT NULL DEFAULT ''bug'' COMMENT ''问题类型''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_issue_report' AND COLUMN_NAME='report_type');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_issue_report` ADD COLUMN `description` text NOT NULL COMMENT ''问题描述''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_issue_report' AND COLUMN_NAME='description');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_issue_report` ADD COLUMN `contact` varchar(100) NULL COMMENT ''联系方式''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_issue_report' AND COLUMN_NAME='contact');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_issue_report` ADD COLUMN `attachments` varchar(2000) NULL COMMENT ''附件地址''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_issue_report' AND COLUMN_NAME='attachments');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_issue_report` ADD COLUMN `page_name` varchar(100) NULL COMMENT ''页面名称''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_issue_report' AND COLUMN_NAME='page_name');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_issue_report` ADD COLUMN `page_id` bigint NULL COMMENT ''页面ID''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_issue_report' AND COLUMN_NAME='page_id');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_issue_report` ADD COLUMN `client_version` varchar(64) NULL COMMENT ''客户端版本号''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_issue_report' AND COLUMN_NAME='client_version');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_issue_report` ADD COLUMN `user_agent` varchar(500) NULL COMMENT ''浏览器标识''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_issue_report' AND COLUMN_NAME='user_agent');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_issue_report` ADD COLUMN `screen` varchar(32) NULL COMMENT ''分辨率''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_issue_report' AND COLUMN_NAME='screen');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_issue_report` ADD COLUMN `lang` varchar(16) NULL COMMENT ''界面语言''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_issue_report' AND COLUMN_NAME='lang');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_issue_report` ADD COLUMN `status` char(1) NOT NULL DEFAULT ''0'' COMMENT ''处理状态''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_issue_report' AND COLUMN_NAME='status');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_issue_report` ADD COLUMN `handle_remark` varchar(500) NULL COMMENT ''处理备注''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_issue_report' AND COLUMN_NAME='handle_remark');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_issue_report` ADD COLUMN `create_by` varchar(64) NULL COMMENT ''提交人''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_issue_report' AND COLUMN_NAME='create_by');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_issue_report` ADD COLUMN `create_time` datetime NULL COMMENT ''提交时间''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_issue_report' AND COLUMN_NAME='create_time');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_issue_report` ADD COLUMN `update_by` varchar(64) NULL COMMENT ''更新人''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_issue_report' AND COLUMN_NAME='update_by');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_issue_report` ADD COLUMN `update_time` datetime NULL COMMENT ''更新时间''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_issue_report' AND COLUMN_NAME='update_time');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_issue_report` ADD COLUMN `remark` varchar(500) NULL COMMENT ''备注''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_issue_report' AND COLUMN_NAME='remark');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_job` ADD COLUMN `job_id` bigint NOT NULL COMMENT ''任务ID''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_job' AND COLUMN_NAME='job_id');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_job` ADD COLUMN `job_name` varchar(64) NOT NULL DEFAULT '''' COMMENT ''任务名称''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_job' AND COLUMN_NAME='job_name');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_job` ADD COLUMN `job_group` varchar(64) NOT NULL DEFAULT ''DEFAULT'' COMMENT ''任务组名''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_job' AND COLUMN_NAME='job_group');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_job` ADD COLUMN `invoke_target` varchar(500) NOT NULL COMMENT ''调用目标字符串''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_job' AND COLUMN_NAME='invoke_target');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_job` ADD COLUMN `cron_expression` varchar(255) NULL DEFAULT '''' COMMENT ''cron执行表达式''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_job' AND COLUMN_NAME='cron_expression');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_job` ADD COLUMN `misfire_policy` varchar(20) NULL DEFAULT ''3'' COMMENT ''计划执行错误策略（1立即执行 2执行一次 3放弃执行）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_job' AND COLUMN_NAME='misfire_policy');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_job` ADD COLUMN `concurrent` char(1) NULL DEFAULT ''1'' COMMENT ''是否并发执行（0允许 1禁止）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_job' AND COLUMN_NAME='concurrent');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_job` ADD COLUMN `status` char(1) NULL DEFAULT ''0'' COMMENT ''状态（0正常 1暂停）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_job' AND COLUMN_NAME='status');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_job` ADD COLUMN `create_by` varchar(64) NULL DEFAULT '''' COMMENT ''创建者''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_job' AND COLUMN_NAME='create_by');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_job` ADD COLUMN `create_time` datetime NULL COMMENT ''创建时间''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_job' AND COLUMN_NAME='create_time');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_job` ADD COLUMN `update_by` varchar(64) NULL DEFAULT '''' COMMENT ''更新者''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_job' AND COLUMN_NAME='update_by');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_job` ADD COLUMN `update_time` datetime NULL COMMENT ''更新时间''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_job' AND COLUMN_NAME='update_time');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_job` ADD COLUMN `remark` varchar(500) NULL DEFAULT '''' COMMENT ''备注信息''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_job' AND COLUMN_NAME='remark');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_job_log` ADD COLUMN `job_log_id` bigint NOT NULL COMMENT ''任务日志ID''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_job_log' AND COLUMN_NAME='job_log_id');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_job_log` ADD COLUMN `job_name` varchar(64) NOT NULL COMMENT ''任务名称''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_job_log' AND COLUMN_NAME='job_name');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_job_log` ADD COLUMN `job_group` varchar(64) NOT NULL COMMENT ''任务组名''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_job_log' AND COLUMN_NAME='job_group');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_job_log` ADD COLUMN `invoke_target` varchar(500) NOT NULL COMMENT ''调用目标字符串''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_job_log' AND COLUMN_NAME='invoke_target');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_job_log` ADD COLUMN `job_message` varchar(500) NULL COMMENT ''日志信息''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_job_log' AND COLUMN_NAME='job_message');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_job_log` ADD COLUMN `status` char(1) NULL DEFAULT ''0'' COMMENT ''执行状态（0正常 1失败）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_job_log' AND COLUMN_NAME='status');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_job_log` ADD COLUMN `exception_info` varchar(2000) NULL DEFAULT '''' COMMENT ''异常信息''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_job_log' AND COLUMN_NAME='exception_info');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_job_log` ADD COLUMN `create_time` datetime NULL COMMENT ''创建时间''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_job_log' AND COLUMN_NAME='create_time');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_logininfor` ADD COLUMN `info_id` bigint NOT NULL COMMENT ''访问ID''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_logininfor' AND COLUMN_NAME='info_id');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_logininfor` ADD COLUMN `user_name` varchar(50) NULL DEFAULT '''' COMMENT ''用户账号''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_logininfor' AND COLUMN_NAME='user_name');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_logininfor` ADD COLUMN `ipaddr` varchar(128) NULL DEFAULT '''' COMMENT ''登录IP地址''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_logininfor' AND COLUMN_NAME='ipaddr');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_logininfor` ADD COLUMN `login_location` varchar(255) NULL DEFAULT '''' COMMENT ''登录地点''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_logininfor' AND COLUMN_NAME='login_location');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_logininfor` ADD COLUMN `browser` varchar(50) NULL DEFAULT '''' COMMENT ''浏览器类型''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_logininfor' AND COLUMN_NAME='browser');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_logininfor` ADD COLUMN `os` varchar(50) NULL DEFAULT '''' COMMENT ''操作系统''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_logininfor' AND COLUMN_NAME='os');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_logininfor` ADD COLUMN `status` char(1) NULL DEFAULT ''0'' COMMENT ''登录状态（0成功 1失败）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_logininfor' AND COLUMN_NAME='status');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_logininfor` ADD COLUMN `msg` varchar(255) NULL DEFAULT '''' COMMENT ''提示消息''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_logininfor' AND COLUMN_NAME='msg');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_logininfor` ADD COLUMN `login_time` datetime NULL COMMENT ''访问时间''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_logininfor' AND COLUMN_NAME='login_time');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_menu` ADD COLUMN `menu_id` bigint NOT NULL COMMENT ''菜单ID''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_menu' AND COLUMN_NAME='menu_id');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_menu` ADD COLUMN `menu_name` varchar(50) NOT NULL COMMENT ''菜单名称''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_menu' AND COLUMN_NAME='menu_name');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_menu` ADD COLUMN `menu_name_en` varchar(50) NULL COMMENT ''菜单名称(英文)''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_menu' AND COLUMN_NAME='menu_name_en');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_menu` ADD COLUMN `parent_id` bigint NULL DEFAULT ''0'' COMMENT ''父菜单ID''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_menu' AND COLUMN_NAME='parent_id');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_menu` ADD COLUMN `order_num` int NULL DEFAULT ''0'' COMMENT ''显示顺序''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_menu' AND COLUMN_NAME='order_num');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_menu` ADD COLUMN `path` varchar(200) NULL DEFAULT '''' COMMENT ''路由地址''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_menu' AND COLUMN_NAME='path');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_menu` ADD COLUMN `component` varchar(255) NULL COMMENT ''组件路径''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_menu' AND COLUMN_NAME='component');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_menu` ADD COLUMN `query` varchar(255) NULL COMMENT ''路由参数''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_menu' AND COLUMN_NAME='query');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_menu` ADD COLUMN `route_name` varchar(50) NULL DEFAULT '''' COMMENT ''路由名称''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_menu' AND COLUMN_NAME='route_name');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_menu` ADD COLUMN `is_frame` int NULL DEFAULT ''1'' COMMENT ''是否为外链（0是 1否）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_menu' AND COLUMN_NAME='is_frame');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_menu` ADD COLUMN `is_cache` int NULL DEFAULT ''0'' COMMENT ''是否缓存（0缓存 1不缓存）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_menu' AND COLUMN_NAME='is_cache');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_menu` ADD COLUMN `menu_type` char(1) NULL DEFAULT '''' COMMENT ''菜单类型（M目录 C菜单 F按钮）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_menu' AND COLUMN_NAME='menu_type');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_menu` ADD COLUMN `visible` char(1) NULL DEFAULT ''0'' COMMENT ''菜单状态（0显示 1隐藏）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_menu' AND COLUMN_NAME='visible');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_menu` ADD COLUMN `status` char(1) NULL DEFAULT ''0'' COMMENT ''菜单状态（0正常 1停用）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_menu' AND COLUMN_NAME='status');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_menu` ADD COLUMN `perms` varchar(100) NULL COMMENT ''权限标识''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_menu' AND COLUMN_NAME='perms');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_menu` ADD COLUMN `icon` varchar(100) NULL DEFAULT ''#'' COMMENT ''菜单图标''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_menu' AND COLUMN_NAME='icon');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_menu` ADD COLUMN `create_by` varchar(64) NULL DEFAULT '''' COMMENT ''创建者''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_menu' AND COLUMN_NAME='create_by');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_menu` ADD COLUMN `create_time` datetime NULL COMMENT ''创建时间''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_menu' AND COLUMN_NAME='create_time');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_menu` ADD COLUMN `update_by` varchar(64) NULL DEFAULT '''' COMMENT ''更新者''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_menu' AND COLUMN_NAME='update_by');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_menu` ADD COLUMN `update_time` datetime NULL COMMENT ''更新时间''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_menu' AND COLUMN_NAME='update_time');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_menu` ADD COLUMN `remark` varchar(500) NULL DEFAULT '''' COMMENT ''备注''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_menu' AND COLUMN_NAME='remark');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_notice` ADD COLUMN `notice_id` int NOT NULL COMMENT ''公告ID''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_notice' AND COLUMN_NAME='notice_id');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_notice` ADD COLUMN `notice_title` varchar(50) NOT NULL COMMENT ''公告标题''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_notice' AND COLUMN_NAME='notice_title');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_notice` ADD COLUMN `notice_type` char(1) NOT NULL COMMENT ''公告类型（1通知 2公告）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_notice' AND COLUMN_NAME='notice_type');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_notice` ADD COLUMN `notice_content` longblob NULL COMMENT ''公告内容''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_notice' AND COLUMN_NAME='notice_content');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_notice` ADD COLUMN `status` char(1) NULL DEFAULT ''0'' COMMENT ''公告状态（0正常 1关闭）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_notice' AND COLUMN_NAME='status');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_notice` ADD COLUMN `create_by` varchar(64) NULL DEFAULT '''' COMMENT ''创建者''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_notice' AND COLUMN_NAME='create_by');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_notice` ADD COLUMN `create_time` datetime NULL COMMENT ''创建时间''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_notice' AND COLUMN_NAME='create_time');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_notice` ADD COLUMN `update_by` varchar(64) NULL DEFAULT '''' COMMENT ''更新者''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_notice' AND COLUMN_NAME='update_by');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_notice` ADD COLUMN `update_time` datetime NULL COMMENT ''更新时间''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_notice' AND COLUMN_NAME='update_time');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_notice` ADD COLUMN `remark` varchar(255) NULL COMMENT ''备注''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_notice' AND COLUMN_NAME='remark');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_oper_log` ADD COLUMN `oper_id` bigint NOT NULL COMMENT ''日志主键''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_oper_log' AND COLUMN_NAME='oper_id');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_oper_log` ADD COLUMN `title` varchar(50) NULL DEFAULT '''' COMMENT ''模块标题''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_oper_log' AND COLUMN_NAME='title');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_oper_log` ADD COLUMN `business_type` int NULL DEFAULT ''0'' COMMENT ''业务类型（0其它 1新增 2修改 3删除）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_oper_log' AND COLUMN_NAME='business_type');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_oper_log` ADD COLUMN `method` varchar(200) NULL DEFAULT '''' COMMENT ''方法名称''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_oper_log' AND COLUMN_NAME='method');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_oper_log` ADD COLUMN `request_method` varchar(10) NULL DEFAULT '''' COMMENT ''请求方式''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_oper_log' AND COLUMN_NAME='request_method');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_oper_log` ADD COLUMN `operator_type` int NULL DEFAULT ''0'' COMMENT ''操作类别（0其它 1后台用户 2手机端用户）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_oper_log' AND COLUMN_NAME='operator_type');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_oper_log` ADD COLUMN `oper_name` varchar(50) NULL DEFAULT '''' COMMENT ''操作人员''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_oper_log' AND COLUMN_NAME='oper_name');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_oper_log` ADD COLUMN `dept_name` varchar(50) NULL DEFAULT '''' COMMENT ''部门名称''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_oper_log' AND COLUMN_NAME='dept_name');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_oper_log` ADD COLUMN `oper_url` varchar(255) NULL DEFAULT '''' COMMENT ''请求URL''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_oper_log' AND COLUMN_NAME='oper_url');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_oper_log` ADD COLUMN `oper_ip` varchar(128) NULL DEFAULT '''' COMMENT ''主机地址''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_oper_log' AND COLUMN_NAME='oper_ip');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_oper_log` ADD COLUMN `oper_location` varchar(255) NULL DEFAULT '''' COMMENT ''操作地点''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_oper_log' AND COLUMN_NAME='oper_location');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_oper_log` ADD COLUMN `oper_param` varchar(2000) NULL DEFAULT '''' COMMENT ''请求参数''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_oper_log' AND COLUMN_NAME='oper_param');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_oper_log` ADD COLUMN `json_result` varchar(2000) NULL DEFAULT '''' COMMENT ''返回参数''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_oper_log' AND COLUMN_NAME='json_result');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_oper_log` ADD COLUMN `status` int NULL DEFAULT ''0'' COMMENT ''操作状态（0正常 1异常）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_oper_log' AND COLUMN_NAME='status');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_oper_log` ADD COLUMN `error_msg` varchar(2000) NULL DEFAULT '''' COMMENT ''错误消息''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_oper_log' AND COLUMN_NAME='error_msg');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_oper_log` ADD COLUMN `oper_time` datetime NULL COMMENT ''操作时间''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_oper_log' AND COLUMN_NAME='oper_time');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_oper_log` ADD COLUMN `cost_time` bigint NULL DEFAULT ''0'' COMMENT ''消耗时间''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_oper_log' AND COLUMN_NAME='cost_time');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_post` ADD COLUMN `post_id` bigint NOT NULL COMMENT ''岗位ID''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_post' AND COLUMN_NAME='post_id');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_post` ADD COLUMN `post_code` varchar(64) NOT NULL COMMENT ''岗位编码''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_post' AND COLUMN_NAME='post_code');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_post` ADD COLUMN `post_name` varchar(50) NOT NULL COMMENT ''岗位名称''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_post' AND COLUMN_NAME='post_name');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_post` ADD COLUMN `post_sort` int NOT NULL COMMENT ''显示顺序''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_post' AND COLUMN_NAME='post_sort');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_post` ADD COLUMN `status` char(1) NOT NULL COMMENT ''状态（0正常 1停用）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_post' AND COLUMN_NAME='status');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_post` ADD COLUMN `create_by` varchar(64) NULL DEFAULT '''' COMMENT ''创建者''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_post' AND COLUMN_NAME='create_by');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_post` ADD COLUMN `create_time` datetime NULL COMMENT ''创建时间''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_post' AND COLUMN_NAME='create_time');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_post` ADD COLUMN `update_by` varchar(64) NULL DEFAULT '''' COMMENT ''更新者''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_post' AND COLUMN_NAME='update_by');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_post` ADD COLUMN `update_time` datetime NULL COMMENT ''更新时间''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_post' AND COLUMN_NAME='update_time');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_post` ADD COLUMN `remark` varchar(500) NULL COMMENT ''备注''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_post' AND COLUMN_NAME='remark');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_region` ADD COLUMN `region_code` varchar(10) NOT NULL','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_region' AND COLUMN_NAME='region_code');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_region` ADD COLUMN `region_name` varchar(50) NOT NULL','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_region' AND COLUMN_NAME='region_name');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_region` ADD COLUMN `parent_code` varchar(10) NULL','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_region' AND COLUMN_NAME='parent_code');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_region` ADD COLUMN `region_level` int NOT NULL DEFAULT ''1''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_region' AND COLUMN_NAME='region_level');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_region` ADD COLUMN `order_num` int NOT NULL DEFAULT ''0''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_region' AND COLUMN_NAME='order_num');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_region` ADD COLUMN `status` char(1) NULL DEFAULT ''0''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_region' AND COLUMN_NAME='status');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_role` ADD COLUMN `role_id` bigint NOT NULL COMMENT ''角色ID''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_role' AND COLUMN_NAME='role_id');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_role` ADD COLUMN `role_name` varchar(30) NOT NULL COMMENT ''角色名称''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_role' AND COLUMN_NAME='role_name');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_role` ADD COLUMN `role_key` varchar(100) NOT NULL COMMENT ''角色权限字符串''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_role' AND COLUMN_NAME='role_key');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_role` ADD COLUMN `role_sort` int NOT NULL COMMENT ''显示顺序''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_role' AND COLUMN_NAME='role_sort');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_role` ADD COLUMN `data_scope` char(1) NULL DEFAULT ''1'' COMMENT ''数据范围（1：全部数据权限 2：自定数据权限 3：本部门数据权限 4：本部门及以下数据权限）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_role' AND COLUMN_NAME='data_scope');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_role` ADD COLUMN `menu_check_strictly` tinyint(1) NULL DEFAULT ''1'' COMMENT ''菜单树选择项是否关联显示''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_role' AND COLUMN_NAME='menu_check_strictly');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_role` ADD COLUMN `dept_check_strictly` tinyint(1) NULL DEFAULT ''1'' COMMENT ''部门树选择项是否关联显示''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_role' AND COLUMN_NAME='dept_check_strictly');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_role` ADD COLUMN `status` char(1) NOT NULL COMMENT ''角色状态（0正常 1停用）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_role' AND COLUMN_NAME='status');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_role` ADD COLUMN `del_flag` char(1) NULL DEFAULT ''0'' COMMENT ''删除标志（0代表存在 2代表删除）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_role' AND COLUMN_NAME='del_flag');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_role` ADD COLUMN `create_by` varchar(64) NULL DEFAULT '''' COMMENT ''创建者''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_role' AND COLUMN_NAME='create_by');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_role` ADD COLUMN `create_time` datetime NULL COMMENT ''创建时间''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_role' AND COLUMN_NAME='create_time');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_role` ADD COLUMN `update_by` varchar(64) NULL DEFAULT '''' COMMENT ''更新者''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_role' AND COLUMN_NAME='update_by');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_role` ADD COLUMN `update_time` datetime NULL COMMENT ''更新时间''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_role' AND COLUMN_NAME='update_time');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_role` ADD COLUMN `remark` varchar(500) NULL COMMENT ''备注''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_role' AND COLUMN_NAME='remark');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_role_dept` ADD COLUMN `role_id` bigint NOT NULL COMMENT ''角色ID''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_role_dept' AND COLUMN_NAME='role_id');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_role_dept` ADD COLUMN `dept_id` bigint NOT NULL COMMENT ''部门ID''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_role_dept' AND COLUMN_NAME='dept_id');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_role_menu` ADD COLUMN `role_id` bigint NOT NULL COMMENT ''角色ID''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_role_menu' AND COLUMN_NAME='role_id');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_role_menu` ADD COLUMN `menu_id` bigint NOT NULL COMMENT ''菜单ID''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_role_menu' AND COLUMN_NAME='menu_id');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_tenant_menu` ADD COLUMN `menu_id` bigint NOT NULL COMMENT ''菜单ID''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_tenant_menu' AND COLUMN_NAME='menu_id');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_tenant_menu` ADD COLUMN `create_time` datetime NULL COMMENT ''创建时间''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_tenant_menu' AND COLUMN_NAME='create_time');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_tenant_menu_custom` ADD COLUMN `dept_no` varchar(64) NOT NULL COMMENT ''组织编号''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_tenant_menu_custom' AND COLUMN_NAME='dept_no');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_tenant_menu_custom` ADD COLUMN `menu_id` bigint NOT NULL COMMENT ''菜单ID''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_tenant_menu_custom' AND COLUMN_NAME='menu_id');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_tenant_menu_custom` ADD COLUMN `menu_name` varchar(100) NOT NULL COMMENT ''菜单名称（自定义）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_tenant_menu_custom' AND COLUMN_NAME='menu_name');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_tenant_menu_custom` ADD COLUMN `menu_name_en` varchar(200) NULL COMMENT ''英文名称''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_tenant_menu_custom' AND COLUMN_NAME='menu_name_en');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_tenant_menu_custom` ADD COLUMN `icon` varchar(100) NULL DEFAULT ''#'' COMMENT ''图标''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_tenant_menu_custom' AND COLUMN_NAME='icon');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_tenant_menu_custom` ADD COLUMN `status` char(1) NULL DEFAULT ''0'' COMMENT ''状态 0正常 1停用''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_tenant_menu_custom' AND COLUMN_NAME='status');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_tenant_menu_custom` ADD COLUMN `visible` char(1) NULL DEFAULT ''0'' COMMENT ''显示状态''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_tenant_menu_custom' AND COLUMN_NAME='visible');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_tenant_menu_custom` ADD COLUMN `order_num` int NULL DEFAULT ''0'' COMMENT ''排序''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_tenant_menu_custom' AND COLUMN_NAME='order_num');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_tenant_menu_custom` ADD COLUMN `update_time` datetime NULL','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_tenant_menu_custom' AND COLUMN_NAME='update_time');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_tenant_menu_custom` ADD COLUMN `parent_id` bigint NULL COMMENT ''自定义上级菜单ID（空=沿用平台层级）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_tenant_menu_custom' AND COLUMN_NAME='parent_id');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_tenant_menu_custom` ADD COLUMN `path` varchar(255) NULL COMMENT ''自定义路由地址（外链菜单用，空=沿用平台地址）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_tenant_menu_custom' AND COLUMN_NAME='path');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_tenant_menu_mode` ADD COLUMN `dept_no` varchar(64) NOT NULL COMMENT ''组织编号''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_tenant_menu_mode' AND COLUMN_NAME='dept_no');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_tenant_menu_mode` ADD COLUMN `menu_mode` varchar(16) NOT NULL DEFAULT ''default'' COMMENT ''default=系统默认菜单 custom=自定义菜单''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_tenant_menu_mode' AND COLUMN_NAME='menu_mode');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_tenant_menu_mode` ADD COLUMN `update_time` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT ''更新时间''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_tenant_menu_mode' AND COLUMN_NAME='update_time');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_tenant_menu_own` ADD COLUMN `dept_no` varchar(64) NOT NULL','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_tenant_menu_own' AND COLUMN_NAME='dept_no');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_tenant_menu_own` ADD COLUMN `menu_id` bigint NOT NULL','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_tenant_menu_own' AND COLUMN_NAME='menu_id');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_tenant_menu_own` ADD COLUMN `parent_id` bigint NULL DEFAULT ''0''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_tenant_menu_own' AND COLUMN_NAME='parent_id');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_tenant_menu_own` ADD COLUMN `menu_name` varchar(50) NULL DEFAULT ''''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_tenant_menu_own' AND COLUMN_NAME='menu_name');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_tenant_menu_own` ADD COLUMN `menu_name_en` varchar(50) NULL DEFAULT ''''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_tenant_menu_own' AND COLUMN_NAME='menu_name_en');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_tenant_menu_own` ADD COLUMN `menu_type` char(1) NULL DEFAULT ''C''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_tenant_menu_own' AND COLUMN_NAME='menu_type');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_tenant_menu_own` ADD COLUMN `path` varchar(200) NULL DEFAULT ''''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_tenant_menu_own' AND COLUMN_NAME='path');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_tenant_menu_own` ADD COLUMN `component` varchar(255) NULL DEFAULT ''''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_tenant_menu_own' AND COLUMN_NAME='component');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_tenant_menu_own` ADD COLUMN `query` varchar(255) NULL DEFAULT ''''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_tenant_menu_own' AND COLUMN_NAME='query');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_tenant_menu_own` ADD COLUMN `route_name` varchar(50) NULL DEFAULT ''''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_tenant_menu_own' AND COLUMN_NAME='route_name');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_tenant_menu_own` ADD COLUMN `is_frame` char(1) NULL DEFAULT ''1''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_tenant_menu_own' AND COLUMN_NAME='is_frame');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_tenant_menu_own` ADD COLUMN `is_cache` char(1) NULL DEFAULT ''0''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_tenant_menu_own' AND COLUMN_NAME='is_cache');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_tenant_menu_own` ADD COLUMN `order_num` int NULL DEFAULT ''0''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_tenant_menu_own' AND COLUMN_NAME='order_num');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_tenant_menu_own` ADD COLUMN `visible` char(1) NULL DEFAULT ''0''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_tenant_menu_own' AND COLUMN_NAME='visible');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_tenant_menu_own` ADD COLUMN `status` char(1) NULL DEFAULT ''0''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_tenant_menu_own' AND COLUMN_NAME='status');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_tenant_menu_own` ADD COLUMN `perms` varchar(100) NULL DEFAULT ''''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_tenant_menu_own' AND COLUMN_NAME='perms');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_tenant_menu_own` ADD COLUMN `icon` varchar(100) NULL DEFAULT ''''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_tenant_menu_own' AND COLUMN_NAME='icon');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_tenant_menu_own` ADD COLUMN `create_by` varchar(64) NULL DEFAULT ''''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_tenant_menu_own' AND COLUMN_NAME='create_by');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_tenant_menu_own` ADD COLUMN `create_time` datetime NULL','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_tenant_menu_own' AND COLUMN_NAME='create_time');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_tenant_menu_own` ADD COLUMN `update_time` datetime NULL','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_tenant_menu_own' AND COLUMN_NAME='update_time');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_tenant_sequence` ADD COLUMN `sequence_name` varchar(32) NOT NULL','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_tenant_sequence' AND COLUMN_NAME='sequence_name');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_tenant_sequence` ADD COLUMN `next_value` bigint NOT NULL','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_tenant_sequence' AND COLUMN_NAME='next_value');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_tenant_sync_task` ADD COLUMN `task_id` bigint NOT NULL','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_tenant_sync_task' AND COLUMN_NAME='task_id');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_tenant_sync_task` ADD COLUMN `dept_no` varchar(32) NOT NULL','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_tenant_sync_task' AND COLUMN_NAME='dept_no');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_tenant_sync_task` ADD COLUMN `task_type` varchar(50) NOT NULL','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_tenant_sync_task' AND COLUMN_NAME='task_type');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_tenant_sync_task` ADD COLUMN `payload` json NULL','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_tenant_sync_task' AND COLUMN_NAME='payload');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_tenant_sync_task` ADD COLUMN `status` char(1) NULL DEFAULT ''0'' COMMENT ''0待处理 1处理中 2成功 3失败''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_tenant_sync_task' AND COLUMN_NAME='status');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_tenant_sync_task` ADD COLUMN `retry_count` int NULL DEFAULT ''0''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_tenant_sync_task' AND COLUMN_NAME='retry_count');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_tenant_sync_task` ADD COLUMN `next_retry_time` datetime NULL','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_tenant_sync_task' AND COLUMN_NAME='next_retry_time');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_tenant_sync_task` ADD COLUMN `error_msg` varchar(500) NULL','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_tenant_sync_task' AND COLUMN_NAME='error_msg');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_tenant_sync_task` ADD COLUMN `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_tenant_sync_task' AND COLUMN_NAME='create_time');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_tenant_sync_task` ADD COLUMN `update_time` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_tenant_sync_task' AND COLUMN_NAME='update_time');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_user` ADD COLUMN `user_id` bigint NOT NULL COMMENT ''用户ID''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_user' AND COLUMN_NAME='user_id');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_user` ADD COLUMN `dept_id` bigint NULL COMMENT ''部门ID''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_user' AND COLUMN_NAME='dept_id');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_user` ADD COLUMN `user_name` varchar(30) NOT NULL COMMENT ''用户账号''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_user' AND COLUMN_NAME='user_name');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_user` ADD COLUMN `nick_name` varchar(30) NOT NULL COMMENT ''用户昵称''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_user' AND COLUMN_NAME='nick_name');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_user` ADD COLUMN `user_type` varchar(2) NULL DEFAULT ''00'' COMMENT ''用户类型（00系统用户）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_user' AND COLUMN_NAME='user_type');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_user` ADD COLUMN `email` varchar(50) NULL DEFAULT '''' COMMENT ''用户邮箱''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_user' AND COLUMN_NAME='email');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_user` ADD COLUMN `phonenumber` varchar(11) NULL DEFAULT '''' COMMENT ''手机号码''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_user' AND COLUMN_NAME='phonenumber');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_user` ADD COLUMN `sex` char(1) NULL DEFAULT ''0'' COMMENT ''用户性别（0男 1女 2未知）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_user' AND COLUMN_NAME='sex');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_user` ADD COLUMN `avatar` varchar(100) NULL DEFAULT '''' COMMENT ''头像地址''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_user' AND COLUMN_NAME='avatar');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_user` ADD COLUMN `password` varchar(100) NULL DEFAULT '''' COMMENT ''密码''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_user' AND COLUMN_NAME='password');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_user` ADD COLUMN `status` char(1) NULL DEFAULT ''0'' COMMENT ''账号状态（0正常 1停用）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_user' AND COLUMN_NAME='status');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_user` ADD COLUMN `del_flag` char(1) NULL DEFAULT ''0'' COMMENT ''删除标志（0代表存在 2代表删除）''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_user' AND COLUMN_NAME='del_flag');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_user` ADD COLUMN `login_ip` varchar(128) NULL DEFAULT '''' COMMENT ''最后登录IP''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_user' AND COLUMN_NAME='login_ip');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_user` ADD COLUMN `login_date` datetime NULL COMMENT ''最后登录时间''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_user' AND COLUMN_NAME='login_date');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_user` ADD COLUMN `pwd_update_date` datetime NULL COMMENT ''密码最后更新时间''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_user' AND COLUMN_NAME='pwd_update_date');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_user` ADD COLUMN `create_by` varchar(64) NULL DEFAULT '''' COMMENT ''创建者''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_user' AND COLUMN_NAME='create_by');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_user` ADD COLUMN `create_time` datetime NULL COMMENT ''创建时间''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_user' AND COLUMN_NAME='create_time');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_user` ADD COLUMN `update_by` varchar(64) NULL DEFAULT '''' COMMENT ''更新者''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_user' AND COLUMN_NAME='update_by');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_user` ADD COLUMN `update_time` datetime NULL COMMENT ''更新时间''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_user' AND COLUMN_NAME='update_time');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_user` ADD COLUMN `remark` varchar(500) NULL COMMENT ''备注''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_user' AND COLUMN_NAME='remark');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_user` ADD COLUMN `db_num` int NULL COMMENT ''数据库编号''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_user' AND COLUMN_NAME='db_num');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_user` ADD COLUMN `dept_no` varchar(32) NULL COMMENT ''所属组织编号''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_user' AND COLUMN_NAME='dept_no');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_user` ADD COLUMN `db_name` varchar(64) NULL COMMENT ''租户数据库''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_user' AND COLUMN_NAME='db_name');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_user` ADD COLUMN `is_owner` char(1) NULL DEFAULT ''0'' COMMENT ''是否组织创建者''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_user' AND COLUMN_NAME='is_owner');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_user_post` ADD COLUMN `user_id` bigint NOT NULL COMMENT ''用户ID''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_user_post' AND COLUMN_NAME='user_id');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_user_post` ADD COLUMN `post_id` bigint NOT NULL COMMENT ''岗位ID''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_user_post' AND COLUMN_NAME='post_id');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_user_role` ADD COLUMN `user_id` bigint NOT NULL COMMENT ''用户ID''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_user_role' AND COLUMN_NAME='user_id');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;

SET @ddl := (SELECT IF(COUNT(*)=0,'ALTER TABLE `sys_user_role` ADD COLUMN `role_id` bigint NOT NULL COMMENT ''角色ID''','SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_user_role' AND COLUMN_NAME='role_id');
PREPARE st FROM @ddl; EXECUTE st; DEALLOCATE PREPARE st;
