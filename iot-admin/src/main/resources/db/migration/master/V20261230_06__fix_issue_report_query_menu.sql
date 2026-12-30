-- 修正「问题反馈」页面下按钮权限的归属。
--
-- 背景：早期建菜单时，「查询」按钮（perms 与页面同为 system:issueReport:list）
-- 在部分库里被挂在「专属能力」目录下，而不是「问题反馈」页面下；
-- 角色分配树里看起来就和页面同级，页面下只剩「处理」「删除」两个按钮。
--
-- 本脚本把这类按钮统一归位到「问题反馈」页面下，并排到「处理」「删除」之前。
-- 幂等：已正确归属的不再变更；页面下完全缺失时补一条；不删除任何记录。
-- 只动 menu_type='F'（按钮），不涉及任何业务数据。

SET @issue_menu_id := (
    SELECT `menu_id` FROM (
        SELECT `menu_id` FROM `sys_menu`
        WHERE `perms` = 'system:issueReport:list' AND `menu_type` = 'C'
        ORDER BY `menu_id` LIMIT 1
    ) t
);

UPDATE `sys_menu`
SET `parent_id` = @issue_menu_id, `order_num` = 1
WHERE `perms` = 'system:issueReport:list' AND `menu_type` = 'F'
  AND @issue_menu_id IS NOT NULL
  AND (`parent_id` <> @issue_menu_id OR `order_num` <> 1);

INSERT INTO `sys_menu` (`menu_name`, `parent_id`, `order_num`, `path`, `component`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `remark`)
SELECT '查询', @issue_menu_id, 1, '', NULL, 1, 0, 'F', '0', '0', 'system:issueReport:list', '#', 'admin', NOW(), ''
WHERE @issue_menu_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM (SELECT * FROM `sys_menu` WHERE `perms` = 'system:issueReport:list' AND `menu_type` = 'F') t);
