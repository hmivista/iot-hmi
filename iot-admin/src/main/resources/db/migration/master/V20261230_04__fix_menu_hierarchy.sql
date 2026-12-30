-- 「菜单管理」归位到「专属能力」下。
--
-- 老库里这条菜单挂在「系统管理」下；平台基础数据走主键 upsert
-- （ON DUPLICATE KEY UPDATE menu_id = menu_id），只补缺失行、不覆盖已有行的 parent_id，
-- 所以老库的位置一直纠正不过来。这里按「名称 + 权限标识」精确定位后强制归位。
--
-- 幂等：已经在正确位置时 where 条件不成立，影响 0 行。
-- 若目标库里没有「专属能力」这个父菜单（@ent 为 null），整条不生效，不会误伤。

SET @ent := (SELECT MIN(menu_id) FROM `sys_menu`
             WHERE menu_name = '专属能力' AND parent_id = 0 AND menu_type = 'M');

UPDATE `sys_menu`
SET parent_id = @ent, order_num = 1
WHERE menu_name = '菜单管理' AND perms = 'system:menu:list' AND menu_type = 'C'
  AND @ent IS NOT NULL
  AND (parent_id <> @ent OR order_num <> 1);
