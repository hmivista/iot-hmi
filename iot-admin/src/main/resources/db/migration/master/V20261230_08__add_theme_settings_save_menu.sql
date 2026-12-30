-- 补齐「主题设置」页面缺失的「保存」按钮权限（system:theme:edit）。
--
-- 背景：「主题设置」页面（perms=system:theme:list）的保存按钮调用的是
-- PUT /system/brand（原来是 system:brand:edit，属于「主体资料」页面）。
-- 于是只分配了「主题设置」页面的角色，点保存会直接报「当前操作没有权限」，
-- 而且角色分配树里根本找不到可以勾的「保存」按钮。
--
-- 处理：
--   1. 在「主题设置」页面下补一条按钮权限「保存」（perms=system:theme:edit）；
--      后端 BrandController.save 已放宽为 system:brand:edit 或 system:theme:edit 任一即可。
--   2. 已经拥有「主题设置」页面权限的角色，自动补上这条保存权限，
--      保证「分配了页面就能保存」；只想给查看权限的角色，后续在角色里取消勾选即可。
-- 幂等：按钮已存在则只做归位/补英文名；角色已授权的不再重复插入。
-- 只动菜单与角色-菜单关联，不涉及业务数据。

-- 1) 主题设置页面
SET @theme_menu_id := (
    SELECT `menu_id` FROM (
        SELECT `menu_id` FROM `sys_menu`
        WHERE `perms` = 'system:theme:list' AND `menu_type` = 'C'
        ORDER BY `menu_id` LIMIT 1
    ) t
);

-- 2) 已存在的保存按钮：归位到主题设置页面下、排序 1、补英文名
UPDATE `sys_menu`
SET `parent_id` = @theme_menu_id, `order_num` = 1, `menu_name_en` = 'Save'
WHERE `perms` = 'system:theme:edit' AND `menu_type` = 'F'
  AND @theme_menu_id IS NOT NULL
  AND (`parent_id` <> @theme_menu_id OR `order_num` <> 1 OR `menu_name_en` IS NULL OR `menu_name_en` = '');

-- 3) 没有就补一条
INSERT INTO `sys_menu` (`menu_name`, `menu_name_en`, `parent_id`, `order_num`, `path`, `component`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `remark`)
SELECT '保存', 'Save', @theme_menu_id, 1, '', NULL, 1, 0, 'F', '0', '0', 'system:theme:edit', '#', 'admin', NOW(), ''
WHERE @theme_menu_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM (SELECT * FROM `sys_menu` WHERE `perms` = 'system:theme:edit') t);

-- 4) 已拥有「主题设置」页面权限的角色，补上保存权限
SET @theme_save_id := (
    SELECT MIN(`menu_id`) FROM (
        SELECT `menu_id` FROM `sys_menu` WHERE `perms` = 'system:theme:edit'
    ) t
);

INSERT INTO `sys_role_menu` (`role_id`, `menu_id`)
SELECT DISTINCT rm.`role_id`, @theme_save_id
FROM `sys_role_menu` rm
WHERE rm.`menu_id` = @theme_menu_id
  AND @theme_save_id IS NOT NULL
  AND NOT EXISTS (
      SELECT 1 FROM (SELECT * FROM `sys_role_menu` WHERE `menu_id` = @theme_save_id) x
      WHERE x.`role_id` = rm.`role_id`
  );
