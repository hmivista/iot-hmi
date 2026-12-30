-- 「专属能力」整组归位。
--
-- 老库里这组菜单分散挂在「系统管理」「系统设置」等父级下；平台基础数据走主键 upsert
-- 只补缺失行、不覆盖已有行的 parent_id，位置纠正不过来。
-- 这里按 perms（权限标识，最稳定的业务主键）逐条精确定位，统一归到「专属能力」，顺序与开发库一致：
--   0 主体资料 / 1 菜单管理 / 2 主题设置 / 3 问题反馈
--
-- 幂等：已在正确位置时 where 条件不成立，影响 0 行。
-- 目标库没有「专属能力」父菜单时（@ent 为 null），整组不生效，不会误伤。

SET @ent := (SELECT MIN(menu_id) FROM `sys_menu`
             WHERE menu_name = '专属能力' AND parent_id = 0 AND menu_type = 'M');

UPDATE `sys_menu` SET parent_id = @ent, order_num = 0
WHERE perms = 'system:brand:edit' AND menu_type = 'C'
  AND @ent IS NOT NULL AND (parent_id <> @ent OR order_num <> 0);

UPDATE `sys_menu` SET parent_id = @ent, order_num = 1
WHERE perms = 'system:menu:list' AND menu_type = 'C'
  AND @ent IS NOT NULL AND (parent_id <> @ent OR order_num <> 1);

UPDATE `sys_menu` SET parent_id = @ent, order_num = 2
WHERE perms = 'system:theme:list' AND menu_type = 'C'
  AND @ent IS NOT NULL AND (parent_id <> @ent OR order_num <> 2);

UPDATE `sys_menu` SET parent_id = @ent, order_num = 3
WHERE perms = 'system:issueReport:list' AND menu_type = 'C'
  AND @ent IS NOT NULL AND (parent_id <> @ent OR order_num <> 3);
