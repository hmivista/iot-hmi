-- 收敛「变量模板」页面下的「复制」按钮：去重、补英文名、排序归位。
--
-- 背景：「变量模板」（perms=iot:vartpl:list）页面下只应有一条「复制」按钮
-- （perms=iot:vartpl:copy）。部分环境因历史手工新增/重复入库，菜单管理树的
-- 同一个父级下会出现两条同名「复制」；且这条按钮缺少英文名（menu_name_en 为空），
-- 英文界面下只显示中文、与同层其它按钮（Query/Add/Edit/Delete/Config）不一致。
--
-- 处理：
--   1. 同一 perms 只保留 menu_id 最小的一条，其余连同其角色授权一并删除；
--   2. 保留项归位到「变量模板」页面下、排序 6、英文名补 Copy；
--   3. 一条都没有时补一条。
-- 幂等：没有重复时不删除任何记录；重复执行结果一致。
-- 只动 menu_type='F'（按钮），不涉及任何业务数据。

SET @var_tpl_menu_id := (
    SELECT `menu_id` FROM (
        SELECT `menu_id` FROM `sys_menu`
        WHERE `perms` = 'iot:vartpl:list' AND `menu_type` = 'C'
        ORDER BY `menu_id` LIMIT 1
    ) t
);

SET @copy_keep_id := (
    SELECT MIN(`menu_id`) FROM (
        SELECT `menu_id` FROM `sys_menu` WHERE `perms` = 'iot:vartpl:copy'
    ) t
);

-- 1) 重复项的授权引用先清掉，避免角色权限树里留下指向已删菜单的脏数据
DELETE FROM `sys_role_menu`
WHERE `menu_id` IN (
    SELECT `menu_id` FROM (
        SELECT `menu_id` FROM `sys_menu`
        WHERE `perms` = 'iot:vartpl:copy' AND `menu_id` <> @copy_keep_id
    ) t
);

-- 2) 重复项本身删除（@copy_keep_id 为空时 <> NULL 不成立，不会误删）
DELETE FROM `sys_menu`
WHERE `perms` = 'iot:vartpl:copy' AND `menu_id` <> @copy_keep_id;

-- 3) 保留项归位：父级=变量模板、排序 6、补英文名
UPDATE `sys_menu`
SET `parent_id` = @var_tpl_menu_id, `order_num` = 6, `menu_name_en` = 'Copy'
WHERE `menu_id` = @copy_keep_id
  AND @var_tpl_menu_id IS NOT NULL
  AND (`parent_id` <> @var_tpl_menu_id OR `order_num` <> 6 OR `menu_name_en` IS NULL OR `menu_name_en` = '');

-- 4) 完全没有时补一条
INSERT INTO `sys_menu` (`menu_name`, `menu_name_en`, `parent_id`, `order_num`, `path`, `component`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `remark`)
SELECT '复制', 'Copy', @var_tpl_menu_id, 6, '', NULL, 1, 0, 'F', '0', '0', 'iot:vartpl:copy', '#', 'admin', NOW(), ''
WHERE @var_tpl_menu_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM (SELECT * FROM `sys_menu` WHERE `perms` = 'iot:vartpl:copy') t);
