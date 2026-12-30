-- 组织库：给已拥有「主题设置」页面权限的角色补上「保存」权限（system:theme:edit）。
--
-- 背景：平台主库的 V20261230_08 已在「主题设置」下补了「保存」按钮
-- （perms=system:theme:edit），菜单会随组织库下发同步过来；
-- 但组织的角色授权（sys_role_menu）属于组织自己的数据，下发不会带过来，
-- 于是组织下"分配了主题设置页面"的角色点保存仍然报「当前操作没有权限」。
--
-- 本脚本在组织库执行：凡是已经勾了「主题设置」页面的角色，自动补上它的「保存」按钮授权。
-- 幂等：已授权的不再重复插入；只读角色后续可在角色管理里取消勾选。
-- 只动 sys_role_menu，不涉及业务数据。

SET @theme_menu_id := (
    SELECT `menu_id` FROM (
        SELECT `menu_id` FROM `sys_menu`
        WHERE `perms` = 'system:theme:list' AND `menu_type` = 'C'
        ORDER BY `menu_id` LIMIT 1
    ) t
);

SET @theme_save_id := (
    SELECT MIN(`menu_id`) FROM (
        SELECT `menu_id` FROM `sys_menu`
        WHERE `perms` = 'system:theme:edit' AND `menu_type` = 'F'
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
