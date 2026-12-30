package com.iot.web.service;

import com.iot.common.core.tenant.MainTenant;
import com.iot.common.exception.ServiceException;
import com.iot.common.utils.StringUtils;
import com.iot.tenant.datasource.TenantDataSourceRegistry;
import com.iot.tenant.datasource.TenantDeptResolver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 租户菜单池：平台默认菜单（主库 sys_menu）与组织自己启用的菜单（租户库 sys_menu）之间的对照与同步。
 *
 * 约定：租户库里"有这一行"就等于该组织启用了这个菜单；新增即从主库复制整行，去掉即删除租户库整行。
 * 这样登录时的菜单查询逻辑（读当前库 sys_menu + sys_role_menu）完全不用改。
 */
@Service
public class TenantMenuPoolService
{
    private static final Logger log = LoggerFactory.getLogger(TenantMenuPoolService.class);

    private static final String MENU_COLUMNS = "menu_id,menu_name,menu_name_en,parent_id,order_num,path,component,"
            + "query,route_name,is_frame,is_cache,menu_type,visible,status,perms,icon";
    private static final int COLUMN_COUNT = 16;
    /** 组织管理员角色，与租户建库时使用的角色 id 保持一致 */
    private static final long ORG_ADMIN_ROLE_ID = 100L;
    /** 「菜单管理」页面：组织自管菜单的唯一入口，任何一次保存都必须留着它 */
    private static final long MENU_ADMIN_PAGE_ID = 84L;
    /** 快照表是否已具备 parent_id 列（运行时只探测一次） */
    private static volatile boolean customParentReady = false;
    /** 快照表是否已具备 path 列（外链菜单允许组织单独改地址） */
    private static volatile boolean customPathReady = false;

    @Resource(name = "masterDataSource")
    private DataSource masterDataSource;

    @Resource
    private TenantDataSourceRegistry tenantDataSourceRegistry;

    @Resource
    private TenantDeptResolver tenantDeptResolver;

    /** 租户通用默认菜单池 + 当前组织已启用的 menuId 集合 */
    public Map<String, Object> overview(String deptNo)
    {
        String dbName = tenantDeptResolver.resolve(deptNo).getDbName();
        Set<Long> allowed = tenantDefaultIds();
        List<Map<String, Object>> pool = new ArrayList<>();
        for (Map<String, Object> row : loadPool())
        {
            if (allowed == null || allowed.contains((Long) row.get("menuId")))
            {
                pool.add(row);
            }
        }
        // 组织自建菜单（不在平台菜单池里，id 从 900000 起）：并进池子，前端按 custom 标记区分
        Map<Long, MenuRow> ownRows = loadOwnRows(deptNo);
        for (MenuRow row : ownRows.values())
        {
            pool.add(toPoolRow(row));
        }
        String mode = loadMode(deptNo);
        // 自定义快照：成员即自定义集合，字段是用户改过的名称/图标/状态
        Map<Long, Map<String, Object>> snapshot = loadCustomSnapshot(deptNo);
        List<Long> owned = new ArrayList<>();
        if ("custom".equals(mode) && !snapshot.isEmpty())
        {
            // 自定义模式：页面按快照还原（组织库此刻可能还是系统默认数据）
            owned.addAll(snapshot.keySet());
        }
        else
        {
            for (Long id : loadOwned(dbName))
            {
                if (allowed == null || allowed.contains(id))
                {
                    owned.add(id);
                }
            }
        }
        // 自建菜单天然属于该组织的自定义内容，两种模式下都要出现在右卡
        for (Long id : ownRows.keySet())
        {
            if (!owned.contains(id))
            {
                owned.add(id);
            }
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("dbName", dbName);
        result.put("pool", pool);
        result.put("owned", owned);
        // 系统默认模式给组织库当前值（= 平台值），自定义模式给快照值
        Map<Long, Map<String, Object>> customized = "custom".equals(mode) && !snapshot.isEmpty()
                ? snapshot : loadCustomized(dbName);
        result.put("customized", customized);
        result.put("defaultTotal", allowed == null ? pool.size() : allowed.size());
        result.put("mode", mode);
        Map<String, Object> custom = new LinkedHashMap<>();
        List<Long> customIds = new ArrayList<>(snapshot.keySet());
        Map<Long, Map<String, Object>> customItems = new LinkedHashMap<>(snapshot);
        for (MenuRow row : ownRows.values())
        {
            if (!customIds.contains(row.menuId))
            {
                customIds.add(row.menuId);
            }
            if (!customItems.containsKey(row.menuId))
            {
                customItems.put(row.menuId, ownDisplay(row));
            }
        }
        custom.put("ids", customIds);
        custom.put("items", customItems);
        result.put("custom", custom);
        // 自定义模式：右卡顺序和层级都以用户自己改过的为准（平台值只是初始值）
        if ("custom".equals(mode))
        {
            for (Map<String, Object> row : pool)
            {
                Object rawId = row.get("menuId");
                if (rawId == null)
                {
                    continue;
                }
                Map<String, Object> saved = snapshot.get(((Number) rawId).longValue());
                if (saved == null)
                {
                    continue;
                }
                if (saved.get("orderNum") != null)
                {
                    row.put("orderNum", saved.get("orderNum"));
                }
                if (saved.get("parentId") != null)
                {
                    // 用户把这条挪到别的目录下
                    row.put("parentId", saved.get("parentId"));
                }
            }
            // 挪了父级的话，新父级也得在集合里，不然树里挂不上去
            Map<Long, Long> parentOf = new HashMap<>(pool.size() + 8);
            for (Map<String, Object> row : pool)
            {
                Object rawId = row.get("menuId");
                if (rawId != null)
                {
                    Object rawParent = row.get("parentId");
                    parentOf.put(((Number) rawId).longValue(),
                            rawParent == null ? 0L : ((Number) rawParent).longValue());
                }
            }
            Set<Long> grown = new LinkedHashSet<>(owned);
            for (Long id : new ArrayList<>(grown))
            {
                Long parent = parentOf.get(id);
                int guard = 0;
                while (parent != null && parent != 0L && grown.add(parent) && guard++ < 64)
                {
                    parent = parentOf.get(parent);
                }
            }
            owned.clear();
            owned.addAll(grown);
            result.put("owned", owned);
        }
        return result;
    }

    /** 平台侧「配置租户菜单」：全量平台菜单 + 当前租户通用默认菜单的 menuId */
    public Map<String, Object> tenantDefaultOverview()
    {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("pool", loadPool());
        result.put("defaultIds", tenantDefaultIds());
        return result;
    }

    /** 平台侧保存租户通用默认菜单：整表替换，选中项自动补父级 */
    public Map<String, Object> syncTenantDefault(List<Long> menuIds)
    {
        Map<Long, MenuRow> pool = loadPoolRows();
        Set<Long> desired = new LinkedHashSet<>(menuIds == null ? new ArrayList<>() : menuIds);
        for (Long id : new ArrayList<>(desired))
        {
            MenuRow row = pool.get(id);
            while (row != null && row.parentId != null && row.parentId != 0L)
            {
                desired.add(row.parentId);
                row = pool.get(row.parentId);
            }
        }
        // 只补父级，不替用户自动补子页面：否则右卡里刚移除的子菜单会被原样加回来
        Set<Long> before = new LinkedHashSet<>();
        try (Connection connection = masterDataSource.getConnection())
        {
            connection.setAutoCommit(false);
            try (PreparedStatement read = connection.prepareStatement("select menu_id from sys_tenant_menu");
                    ResultSet rs = read.executeQuery())
            {
                while (rs.next())
                {
                    before.add(rs.getLong(1));
                }
            }
            try (PreparedStatement clear = connection.prepareStatement("delete from sys_tenant_menu"))
            {
                clear.executeUpdate();
                try (PreparedStatement ps = connection.prepareStatement(
                        "insert into sys_tenant_menu(menu_id, create_time) values(?, now())"))
                {
                    for (Long id : desired)
                    {
                        if (!pool.containsKey(id))
                        {
                            continue;
                        }
                        ps.setLong(1, id);
                        ps.addBatch();
                    }
                    ps.executeBatch();
                }
                connection.commit();
            }
            catch (Exception e)
            {
                connection.rollback();
                throw e;
            }
        }
        catch (ServiceException e)
        {
            throw e;
        }
        catch (Exception e)
        {
            throw new ServiceException("保存租户默认菜单失败：" + e.getMessage());
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("defaultIds", tenantDefaultIds());
        // 从平台默认菜单里移除的项，对正在使用「自定义菜单」的组织同步失效：
        // 否则它们仍按自己的快照显示，平台取消的菜单会一直留在租户系统里。
        Set<Long> removed = new LinkedHashSet<>(before);
        removed.removeAll(desired);
        if (!removed.isEmpty())
        {
            cascadeRemoveToCustomTenants(removed);
        }
        // 与移除对称：平台新增进默认集的菜单，增量合并到 custom 模式组织的方案里，
        // 但不覆盖组织已有的改名/层级/排序，也不会把组织自己删掉的其它菜单带回来。
        Set<Long> added = new LinkedHashSet<>(desired);
        added.removeAll(before);
        if (!added.isEmpty())
        {
            cascadeAddToCustomTenants(added);
        }
        // 使用「系统默认菜单」的组织立即按最新默认集重建，不再等下次登录
        refreshDefaultTenants();
        return result;
    }

    /** 已开通、且正在使用系统默认菜单的组织：没有模式记录或 mode=default */
    private List<String[]> loadDefaultTenantOrgs()
    {
        Set<String> customDepts = new HashSet<>(loadCustomTenantDepts());
        List<String[]> orgs = new ArrayList<>();
        String sql = "select dept_no, db_name from sys_dept "
                + "where db_name is not null and db_name <> '' and dept_no is not null "
                + "and dept_no <> '' and del_flag = '0' and status = '0'";
        try (Connection connection = masterDataSource.getConnection();
                PreparedStatement ps = connection.prepareStatement(sql);
                ResultSet rs = ps.executeQuery())
        {
            while (rs.next())
            {
                String deptNo = rs.getString(1);
                if (StringUtils.isNotEmpty(deptNo) && !customDepts.contains(deptNo)
                        && !MainTenant.isMain(deptNo))
                {
                    // 主租户的库就是主库，菜单由平台菜单池直接维护，不进入"按默认集重建"的名单
                    orgs.add(new String[] { deptNo, rs.getString(2) });
                }
            }
        }
        catch (SQLException e)
        {
            log.warn("读取系统默认菜单组织失败：{}", e.getMessage());
        }
        return orgs;
    }

    /** 已开通的全部租户组织（含自定义菜单模式），平台默认菜单的路由地址要同步到这些库 */
    private List<String[]> loadAllTenantOrgs()
    {
        List<String[]> orgs = new ArrayList<>();
        String sql = "select dept_no, db_name from sys_dept "
                + "where db_name is not null and db_name <> '' and dept_no is not null "
                + "and dept_no <> '' and del_flag = '0' and status = '0'";
        try (Connection connection = masterDataSource.getConnection();
                PreparedStatement ps = connection.prepareStatement(sql);
                ResultSet rs = ps.executeQuery())
        {
            while (rs.next())
            {
                String deptNo = rs.getString(1);
                if (StringUtils.isNotEmpty(deptNo))
                {
                    orgs.add(new String[] { deptNo, rs.getString(2) });
                }
            }
        }
        catch (SQLException e)
        {
            log.warn("读取全部租户组织失败：{}", e.getMessage());
        }
        return orgs;
    }

    /** 平台菜单内容变化后，供控制器触发默认模式组织库刷新 */
    public void refreshDefaultTenantMenus()
    {
        refreshDefaultTenants();
    }

    /**
     * 平台只改了某条菜单的展示字段时，只刷新默认模式组织库里的这一行。
     * 组织已经保存过自定义方案（快照）的，名称/图标不覆盖；路由地址由主系统统一同步。
     */
    public void refreshDefaultMenuDisplay(Long menuId, String menuName, String menuNameEn, String icon,
            Long parentId, Integer orderNum, String path)
    {
        if (menuId == null)
        {
            return;
        }
        for (String[] org : loadDefaultTenantOrgs())
        {
            String deptNo = org[0];
            try
            {
                // mode 已是 custom 的由 loadDefaultTenantOrgs 排除；这里再挡住
                // “没有 mode 记录但已经存过自定义方案”的组织，避免平台改名串过去。
                if ("custom".equals(loadMode(deptNo)) || !loadCustomSnapshot(deptNo).isEmpty())
                {
                    continue;
                }
                String dbName = org[1];
                try (Connection connection = tenantDataSourceRegistry.get(dbName).getConnection();
                        PreparedStatement ps = connection.prepareStatement(
                                "update sys_menu set menu_name=?, menu_name_en=?, icon=?, parent_id=?, order_num=?, "
                                        + "path=coalesce(?, path) where menu_id=?"))
                {
                    ps.setString(1, menuName);
                    ps.setString(2, menuNameEn);
                    ps.setString(3, icon);
                    ps.setLong(4, parentId == null ? 0L : parentId);
                    ps.setInt(5, orderNum == null ? 0 : orderNum);
                    ps.setString(6, path);
                    ps.setLong(7, menuId);
                    ps.executeUpdate();
                }
            }
            catch (Exception e)
            {
                log.warn("刷新组织菜单展示字段失败：deptNo={}, menuId={}", deptNo, menuId, e);
            }
        }
    }

    /**
     * 平台修改「系统默认菜单」的路由地址后，同步到所有租户库（含自定义模式）。
     * 只按平台 menuId 更新，租户自己新建的菜单不在平台池里，因此不会被改到。
     */
    public void refreshTenantMenuPath(Long menuId, String path)
    {
        if (menuId == null || StringUtils.isEmpty(path))
        {
            return;
        }
        // 只同步平台菜单，租户自建菜单（900000 起）没有平台池记录，直接跳过
        if (!loadPoolRows().containsKey(menuId))
        {
            return;
        }
        ensureCustomPathColumn();
        // 自定义快照里也要更新，否则菜单页右卡还会显示旧地址
        try (Connection connection = masterDataSource.getConnection();
                PreparedStatement ps = connection.prepareStatement(
                        "update sys_tenant_menu_custom set path=? where menu_id=?"))
        {
            ps.setString(1, path);
            ps.setLong(2, menuId);
            ps.executeUpdate();
        }
        catch (SQLException e)
        {
            log.warn("更新租户菜单快照路由地址失败：menuId={}", menuId, e);
        }
        for (String[] org : loadAllTenantOrgs())
        {
            String dbName = org[1];
            try (Connection connection = tenantDataSourceRegistry.get(dbName).getConnection();
                    PreparedStatement ps = connection.prepareStatement(
                            "update sys_menu set path=? where menu_id=?"))
            {
                ps.setString(1, path);
                ps.setLong(2, menuId);
                ps.executeUpdate();
            }
            catch (Exception e)
            {
                log.warn("同步组织菜单路由地址失败：deptNo={}, menuId={}", org[0], menuId, e);
            }
        }
    }

    /** 默认模式组织按最新默认集重建组织库；单个失败不影响平台保存 */
    private void refreshDefaultTenants()
    {
        for (String[] org : loadDefaultTenantOrgs())
        {
            try
            {
                sync(org[0], null, "default");
            }
            catch (Exception e)
            {
                log.warn("刷新组织默认菜单失败：deptNo={}", org[0], e);
            }
        }
    }

    /** 读取正在使用自定义菜单的组织编号 */
    private List<String> loadCustomTenantDepts()
    {        List<String> deptNos = new ArrayList<>();
        try (Connection connection = masterDataSource.getConnection();
                PreparedStatement ps = connection.prepareStatement(
                        "select dept_no from sys_tenant_menu_mode where menu_mode = 'custom'");
                ResultSet rs = ps.executeQuery())
        {
            while (rs.next())
            {
                String deptNo = rs.getString(1);
                if (StringUtils.isNotEmpty(deptNo))
                {
                    deptNos.add(deptNo);
                }
            }
        }
        catch (SQLException e)
        {
            // 模式表还没建时没有自定义租户，跳过即可
            log.warn("读取自定义菜单组织失败：{}", e.getMessage());
        }
        return deptNos;
    }

    /** 平台默认菜单新增后，增量合并到所有 custom 模式组织 */
    private void cascadeAddToCustomTenants(Set<Long> added)
    {
        List<String> deptNos = loadCustomTenantDepts();
        if (deptNos.isEmpty())
        {
            return;
        }
        Map<Long, MenuRow> pool = loadPoolRows();
        for (String deptNo : deptNos)
        {
            try
            {
                String dbName = tenantDeptResolver.resolve(deptNo).getDbName();
                if (StringUtils.isEmpty(dbName))
                {
                    continue;
                }
                addToTenantCustom(deptNo, dbName, added, pool);
            }
            catch (Exception e)
            {
                // 单个组织失败不影响平台保存；登录 applySavedMode 会按快照纠正
                log.warn("合并平台新增菜单到组织自定义菜单失败：deptNo={}", deptNo, e);
            }
        }
    }

    /**
     * 增量合并：只加"组织方案里还没有"的菜单，顺带补上缺失的父级；
     * 已存在的菜单一律保留组织自己的名称/图标/状态/上级/排序。
     */
    private void addToTenantCustom(String deptNo, String dbName, Set<Long> added,
            Map<Long, MenuRow> pool)
    {
        Map<Long, Map<String, Object>> snapshot = loadCustomSnapshot(deptNo);
        if (snapshot.isEmpty())
        {
            // custom 模式但还没生成过方案：本质仍跟随默认集，不在这是凭空造半套方案
            return;
        }
        Set<Long> live = new LinkedHashSet<>(loadOwned(dbName));
        Map<Long, Long> parents = effectiveParents(pool, new HashMap<Long, MenuRow>(), snapshot);

        Set<Long> targets = new LinkedHashSet<>();
        for (Long id : added)
        {
            MenuRow row = pool.get(id);
            if (row == null)
            {
                continue;
            }
            if (snapshot.containsKey(id) && live.contains(id))
            {
                continue;
            }
            targets.add(id);
            // 补父级：父级已在组织方案里就停，否则把平台目录一起带上，避免孤儿行
            Long parent = parents.get(id);
            int guard = 0;
            while (parent != null && parent != 0L && guard++ < 64)
            {
                if (snapshot.containsKey(parent) && live.contains(parent))
                {
                    break;
                }
                if (!pool.containsKey(parent))
                {
                    break;
                }
                targets.add(parent);
                parent = parents.get(parent);
            }
        }
        if (targets.isEmpty())
        {
            return;
        }

        // 先父后子；同级按平台顺序，保证插入后目录能正常展开
        List<Long> ordered = new ArrayList<>(targets);
        ordered.sort((left, right) -> {
            int depthLeft = menuDepth(left, parents);
            int depthRight = menuDepth(right, parents);
            if (depthLeft != depthRight)
            {
                return depthLeft - depthRight;
            }
            MenuRow rowLeft = pool.get(left);
            MenuRow rowRight = pool.get(right);
            int orderLeft = rowLeft == null ? 0 : rowLeft.orderNum;
            int orderRight = rowRight == null ? 0 : rowRight.orderNum;
            if (orderLeft != orderRight)
            {
                return orderLeft - orderRight;
            }
            return left.compareTo(right);
        });

        // 新加的同级菜单排到现有项末尾，避免和组织的自定义排序撞号
        Map<Long, Integer> nextOrder = new HashMap<>();
        for (Map.Entry<Long, Map<String, Object>> entry : snapshot.entrySet())
        {
            Long parent = parents.get(entry.getKey());
            Object order = entry.getValue().get("orderNum");
            int value = order == null ? 0 : ((Number) order).intValue();
            Integer current = nextOrder.get(parent);
            if (current == null || value > current)
            {
                nextOrder.put(parent, value);
            }
        }

        Map<Long, Map<String, Object>> snapshotRows = new LinkedHashMap<>();
        List<MenuRow> liveRows = new ArrayList<>();
        for (Long id : ordered)
        {
            MenuRow source = pool.get(id);
            if (source == null)
            {
                continue;
            }
            Long parent = parents.get(id);
            int order;
            if (snapshot.containsKey(id))
            {
                Object value = snapshot.get(id).get("orderNum");
                order = value == null ? 0 : ((Number) value).intValue();
            }
            else
            {
                Integer max = nextOrder.get(parent);
                order = max == null ? 0 : max + 1;
                nextOrder.put(parent, order);

                Map<String, Object> value = new HashMap<>(8);
                value.put("menuName", source.menuName);
                value.put("menuNameEn", source.menuNameEn);
                value.put("icon", source.icon);
                value.put("status", source.status);
                value.put("visible", source.visible);
                value.put("orderNum", order);
                value.put("parentId", parent == null ? 0L : parent);
                snapshotRows.put(id, value);
            }
            if (!live.contains(id))
            {
                liveRows.add(copyMenuRow(source, parent, order));
            }
        }

        // 先落方案（真相源），再落组织库；组织库失败时下次登录会按方案补齐
        if (!snapshotRows.isEmpty())
        {
            upsertCustomSnapshot(deptNo, snapshotRows);
        }
        if (!liveRows.isEmpty())
        {
            try (Connection connection = tenantDataSourceRegistry.get(dbName).getConnection())
            {
                connection.setAutoCommit(false);
                try
                {
                    insertMenus(connection, liveRows);
                    connection.commit();
                }
                catch (Exception e)
                {
                    connection.rollback();
                    throw e;
                }
            }
            catch (ServiceException e)
            {
                throw e;
            }
            catch (Exception e)
            {
                throw new ServiceException("合并平台新增菜单失败：" + e.getMessage());
            }
        }
        log.info("平台新增菜单已合并到组织自定义方案：deptNo={} added={} snapshotInsert={} liveInsert={}",
                deptNo, ordered.size(), snapshotRows.size(), liveRows.size());
    }

    private MenuRow copyMenuRow(MenuRow source, Long parentId, int orderNum)
    {
        MenuRow row = new MenuRow();
        row.menuId = source.menuId;
        row.menuName = source.menuName;
        row.menuNameEn = source.menuNameEn;
        row.parentId = parentId == null ? 0L : parentId;
        row.orderNum = orderNum;
        row.path = source.path;
        row.component = source.component;
        row.query = source.query;
        row.routeName = source.routeName;
        row.isFrame = source.isFrame;
        row.isCache = source.isCache;
        row.menuType = source.menuType;
        row.visible = source.visible;
        row.status = source.status;
        row.perms = source.perms;
        row.icon = source.icon;
        return row;
    }

    private int menuDepth(Long menuId, Map<Long, Long> parents)
    {
        int depth = 0;
        Long current = menuId;
        int guard = 0;
        while (current != null && current != 0L && guard++ < 64)
        {
            Long parent = parents.get(current);
            if (parent == null || parent == 0L)
            {
                break;
            }
            depth++;
            current = parent;
        }
        return depth;
    }

    /** 增量写方案快照（只 upsert，不整表替换） */
    private void upsertCustomSnapshot(String deptNo, Map<Long, Map<String, Object>> rows)
    {
        String sql = "insert into sys_tenant_menu_custom(dept_no,menu_id,menu_name,menu_name_en,icon,status,visible,order_num,parent_id,path,update_time) "
                + "values(?,?,?,?,?,?,?,?,?,?,now()) on duplicate key update menu_name=values(menu_name), "
                + "menu_name_en=values(menu_name_en), icon=values(icon), status=values(status), "
                + "visible=values(visible), order_num=values(order_num), parent_id=values(parent_id), "
                + "path=coalesce(values(path), path), update_time=now()";
        ensureCustomPathColumn();
        try (Connection connection = masterDataSource.getConnection();
                PreparedStatement ps = connection.prepareStatement(sql))
        {
            for (Map.Entry<Long, Map<String, Object>> entry : rows.entrySet())
            {
                Map<String, Object> value = entry.getValue();
                ps.setString(1, deptNo);
                ps.setLong(2, entry.getKey());
                ps.setString(3, asString(value.get("menuName")));
                ps.setString(4, asString(value.get("menuNameEn")));
                ps.setString(5, asString(value.get("icon")));
                ps.setString(6, asString(value.get("status")));
                ps.setString(7, asString(value.get("visible")));
                ps.setInt(8, value.get("orderNum") == null ? 0 : ((Number) value.get("orderNum")).intValue());
                Object parent = value.get("parentId");
                if (parent == null)
                {
                    ps.setNull(9, Types.BIGINT);
                }
                else
                {
                    ps.setLong(9, ((Number) parent).longValue());
                }
                ps.setString(10, asString(value.get("path")));
                ps.addBatch();
            }
            ps.executeBatch();
        }
        catch (SQLException e)
        {
            throw new ServiceException("写组织自定义菜单快照失败：" + e.getMessage());
        }
    }

    /** 平台默认菜单移除后，级联清理所有 custom 模式组织的快照与组织库行 */
    private void cascadeRemoveToCustomTenants(Set<Long> removed)
    {
        List<String> deptNos = new ArrayList<>();
        try (Connection connection = masterDataSource.getConnection();
                PreparedStatement ps = connection.prepareStatement(
                        "select dept_no from sys_tenant_menu_mode where menu_mode = 'custom'");
                ResultSet rs = ps.executeQuery())
        {
            while (rs.next())
            {
                String deptNo = rs.getString(1);
                if (StringUtils.isNotEmpty(deptNo))
                {
                    deptNos.add(deptNo);
                }
            }
        }
        catch (SQLException e)
        {
            // 模式表还没建时没有自定义租户，跳过即可
            log.warn("读取自定义菜单组织失败，跳过级联移除：{}", e.getMessage());
            return;
        }
        Map<Long, MenuRow> pool = loadPoolRows();
        for (String deptNo : deptNos)
        {
            try
            {
                String dbName = tenantDeptResolver.resolve(deptNo).getDbName();
                if (StringUtils.isEmpty(dbName))
                {
                    continue;
                }
                removeFromTenantCustom(deptNo, dbName, removed, pool);
            }
            catch (Exception e)
            {
                // 单个组织库不可用不能影响平台保存默认菜单，下次登录 applySavedMode 还会按快照纠正
                log.warn("级联移除组织自定义菜单失败：deptNo={}", deptNo, e);
            }
        }
    }

    /** 一个组织：快照先删（保证下次登录不会再还原），再删组织库行 + 角色关联 */
    private void removeFromTenantCustom(String deptNo, String dbName, Set<Long> removed,
            Map<Long, MenuRow> pool)
    {
        Map<Long, Map<String, Object>> snapshot = loadCustomSnapshot(deptNo);
        Set<Long> doomed = new LinkedHashSet<>(removed);
        Set<Long> snapshotIds = new LinkedHashSet<>();
        try (Connection connection = tenantDataSourceRegistry.get(dbName).getConnection())
        {
            Map<Long, Long> parents = new HashMap<>(snapshot.size() * 2);
            try (PreparedStatement ps = connection.prepareStatement("select menu_id,parent_id from sys_menu");
                    ResultSet rs = ps.executeQuery())
            {
                while (rs.next())
                {
                    parents.put(rs.getLong(1), rs.getLong(2));
                }
            }
            // 平台层级兜底（组织库可能还没物化某些行）
            for (MenuRow row : pool.values())
            {
                if (row.parentId != null)
                {
                    parents.putIfAbsent(row.menuId, row.parentId);
                }
            }
            // 快照里用户改过的层级优先
            for (Map.Entry<Long, Map<String, Object>> entry : snapshot.entrySet())
            {
                Object parent = entry.getValue().get("parentId");
                if (parent != null)
                {
                    parents.put(entry.getKey(), ((Number) parent).longValue());
                }
            }
            // 父级被移除时，子菜单一并移除，避免出现挂不上目录的孤儿行
            boolean changed = true;
            while (changed)
            {
                changed = false;
                for (Map.Entry<Long, Long> entry : parents.entrySet())
                {
                    Long parent = entry.getValue();
                    if (parent != null && parent != 0L && doomed.contains(parent)
                            && doomed.add(entry.getKey()))
                    {
                        changed = true;
                    }
                }
            }
            for (Long id : doomed)
            {
                if (snapshot.containsKey(id))
                {
                    snapshotIds.add(id);
                }
            }

            // 先落快照，再删组织库：组织库失败时，下次登录 applySavedMode 会按新快照把残留行删掉
            if (!snapshotIds.isEmpty())
            {
                deleteCustomSnapshotRows(deptNo, snapshotIds);
            }
            connection.setAutoCommit(false);
            try
            {
                deleteMenus(connection, doomed);
                connection.commit();
            }
            catch (Exception e)
            {
                connection.rollback();
                throw e;
            }
        }
        catch (Exception e)
        {
            throw new ServiceException("按平台默认菜单移除组织菜单失败：" + e.getMessage());
        }
    }

    private void deleteCustomSnapshotRows(String deptNo, Set<Long> menuIds)
    {
        String placeholders = String.join(",", menuIds.stream().map(id -> "?").toArray(String[]::new));
        try (Connection connection = masterDataSource.getConnection();
                PreparedStatement ps = connection.prepareStatement(
                        "delete from sys_tenant_menu_custom where dept_no = ? and menu_id in ("
                                + placeholders + ")"))
        {
            ps.setString(1, deptNo);
            int i = 2;
            for (Long id : menuIds)
            {
                ps.setLong(i++, id);
            }
            ps.executeUpdate();
        }
        catch (SQLException e)
        {
            throw new ServiceException("清理组织自定义菜单快照失败：" + e.getMessage());
        }
    }

    /**
     * 平台侧调整租户通用默认菜单的顺序：只交换/重排选中的那几条，未勾选的同层菜单保持原相对位置。
     * 默认菜单的顺序本来就取自平台菜单，所以这里写的就是平台 sys_menu.order_num，
     * 已开通的组织在下次登录（applySavedMode）时会带上新顺序。
     */
    public int reorderDefaultMenus(List<Long> menuIds)
    {
        if (menuIds == null || menuIds.isEmpty())
        {
            return 0;
        }
        // 去重并按前端传来的顺序保留
        Set<Long> submitted = new LinkedHashSet<>();
        for (Long menuId : menuIds)
        {
            if (menuId != null)
            {
                submitted.add(menuId);
            }
        }
        if (submitted.isEmpty())
        {
            return 0;
        }
        int count = 0;
        try (Connection connection = masterDataSource.getConnection())
        {
            connection.setAutoCommit(false);
            try
            {
                Long first = submitted.iterator().next();
                Long parentId = loadMenuParent(connection, first);
                if (parentId == null)
                {
                    connection.rollback();
                    return 0;
                }
                // 同层全部菜单（含未勾选的），按现有顺序排
                List<Long> siblings = new ArrayList<>();
                try (PreparedStatement ps = connection.prepareStatement(
                        "select menu_id from sys_menu where parent_id = ? order by order_num, menu_id"))
                {
                    ps.setLong(1, parentId == null ? 0L : parentId);
                    try (ResultSet rs = ps.executeQuery())
                    {
                        while (rs.next())
                        {
                            siblings.add(rs.getLong(1));
                        }
                    }
                }
                if (!siblings.containsAll(submitted))
                {
                    // 传了跨层级的 id：退回成只按提交顺序重写这几条
                    count = rewriteOrder(connection, new ArrayList<>(submitted));
                    connection.commit();
                    refreshDefaultTenants();
                    return count;
                }
                // 选中项占住自己原来的位置，只是把 id 按新顺序填进这些位置
                List<Long> finalOrder = new ArrayList<>(siblings);
                List<Long> slots = new ArrayList<>();
                for (Long id : siblings)
                {
                    if (submitted.contains(id))
                    {
                        slots.add(id);
                    }
                }
                List<Long> ordered = new ArrayList<>(submitted);
                for (int i = 0; i < slots.size() && i < ordered.size(); i++)
                {
                    finalOrder.set(siblings.indexOf(slots.get(i)), ordered.get(i));
                }
                count = rewriteOrder(connection, finalOrder);
                connection.commit();
            }
            catch (Exception e)
            {
                connection.rollback();
                throw e;
            }
        }
        catch (ServiceException e)
        {
            throw e;
        }
        catch (Exception e)
        {
            throw new ServiceException("保存租户默认菜单排序失败：" + e.getMessage());
        }
        // 默认模式组织立即带上新顺序，不用等下次登录
        refreshDefaultTenants();
        return count;
    }

    private Long loadMenuParent(Connection connection, Long menuId) throws SQLException
    {
        try (PreparedStatement ps = connection.prepareStatement("select parent_id from sys_menu where menu_id = ?"))
        {
            ps.setLong(1, menuId);
            try (ResultSet rs = ps.executeQuery())
            {
                if (rs.next())
                {
                    long parent = rs.getLong(1);
                    return rs.wasNull() ? 0L : parent;
                }
            }
        }
        return null;
    }

    private int rewriteOrder(Connection connection, List<Long> orderedIds) throws SQLException
    {
        try (PreparedStatement ps = connection.prepareStatement(
                "update sys_menu set order_num = ? where menu_id = ?"))
        {
            int index = 1;
            for (Long menuId : orderedIds)
            {
                if (menuId == null)
                {
                    continue;
                }
                ps.setInt(1, index * 10);
                ps.setLong(2, menuId);
                ps.addBatch();
                index++;
            }
            return ps.executeBatch().length;
        }
    }

    /** 平台删除菜单后，清掉租户默认菜单配置里的残留行。 */
    public void pruneDefaultMenu(Long menuId)
    {
        if (menuId == null)
        {
            return;
        }
        int rows = 0;
        try (Connection connection = masterDataSource.getConnection();
                PreparedStatement ps = connection.prepareStatement("delete from sys_tenant_menu where menu_id = ?"))
        {
            ps.setLong(1, menuId);
            rows = ps.executeUpdate();
        }
        catch (SQLException e)
        {
            log.warn("清理租户默认菜单配置失败：menuId={}", menuId, e);
        }
        if (rows > 0)
        {
            // 平台彻底删掉一条菜单，与"从默认集移除"一样同步到使用中的组织
            Set<Long> removed = new LinkedHashSet<>();
            removed.add(menuId);
            cascadeRemoveToCustomTenants(removed);
            refreshDefaultTenants();
        }
    }

    /**
     * 租户通用默认菜单的 menuId 集合；表不存在时返回 null，表示"不做限制"。
     */
    public Set<Long> tenantDefaultIds()
    {
        Set<Long> ids = new LinkedHashSet<>();
        try (Connection connection = masterDataSource.getConnection();
                // 平台删菜单时配置表可能残留，join sys_menu 过滤掉已不存在的 id
                PreparedStatement ps = connection.prepareStatement(
                        "select t.menu_id from sys_tenant_menu t inner join sys_menu m on m.menu_id = t.menu_id");
                ResultSet rs = ps.executeQuery())
        {
            while (rs.next())
            {
                ids.add(rs.getLong(1));
            }
        }
        catch (SQLException e)
        {
            // 还没建表就按"不限制"处理，等迁移脚本执行后再生效
            return null;
        }
        return ids;
    }

    /**
     * 判断目标库是不是主库。
     *
     * <p>主租户（{@link MainTenant#DEPT_NO}）不建独立租户库，业务数据直接落在主库，
     * 因此「组织库」与「主库」在这里会解析成同一个库名。凡是会改动组织库菜单的逻辑，
     * 都必须先用它挡掉主库，否则平台菜单会被当成"不在白名单里的多余项"删掉。</p>
     */
    private boolean isMasterDb(String dbName)
    {
        if (StringUtils.isEmpty(dbName))
        {
            return false;
        }
        String masterDbName = tenantDataSourceRegistry.getMasterDbName();
        return StringUtils.isNotEmpty(masterDbName) && masterDbName.equalsIgnoreCase(dbName);
    }

    /** 主租户跳过同步时返回的结构，与正常同步保持一致，前端无需区分分支 */
    private Map<String, Object> skippedSync(String dbName)
    {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("added", 0);
        result.put("removed", 0);
        result.put("reset", 0);
        result.put("owned", loadOwned(dbName));
        result.put("skipped", Boolean.TRUE);
        result.put("planned", new ArrayList<Long>());
        return result;
    }

    /**
     * 保存组织的菜单：
     * mode=default 用主系统配置的租户默认菜单全量覆盖，并把名称/图标/状态刷回平台值；
     * mode=custom  按提交的集合增删，名称等展示字段以「自定义快照 + 组织库」为准，并把这次结果写成新快照。
     */
    public Map<String, Object> sync(String deptNo, List<Long> menuIds, String mode)
    {
        String dbName = tenantDeptResolver.resolve(deptNo).getDbName();
        if (isMasterDb(dbName))
        {
            // 主租户的菜单就是平台菜单本身，唯一事实来源是主库 sys_menu + 默认菜单集，
            // 不能按组织维度收敛，否则没进默认集的平台菜单会在登录/保存菜单池时被物理删除。
            log.warn("主租户菜单由平台菜单池维护，已跳过组织级同步：deptNo={}, mode={}", deptNo, mode);
            return skippedSync(dbName);
        }
        // plan：系统默认菜单正在生效时，只更新"自定义方案"（快照），不动组织库、不改生效模式
        boolean planOnly = "plan".equals(mode);
        boolean asDefault = !planOnly && !"custom".equals(mode);
        Map<Long, MenuRow> pool = loadPoolRows();
        // 组织自建菜单：不在平台池里，但同样是该组织可用的菜单
        Map<Long, MenuRow> ownRows = loadOwnRows(deptNo);
        Set<Long> allowed = tenantDefaultIds();
        Set<Long> desired = new LinkedHashSet<>();
        // 每条菜单的有效父级：用户在自定义里挪过层级的，以快照为准
        Map<Long, Map<String, Object>> snapshot = asDefault ? null : loadCustomSnapshot(deptNo);
        Map<Long, Long> parents = effectiveParents(pool, ownRows, snapshot);
        if (asDefault)
        {
            // 系统默认菜单 = 主系统配置好的那套，前端传的集合不参与。
            // 平台删过菜单时配置里可能残留失效 id，这里跳过而不是抛错，
            // 否则租户一旦切回默认菜单就整单失败。
            Set<Long> base = allowed == null ? new LinkedHashSet<>(pool.keySet()) : new LinkedHashSet<>(allowed);
            desired = new LinkedHashSet<>();
            for (Long id : base)
            {
                if (pool.containsKey(id))
                {
                    desired.add(id);
                }
                else
                {
                    log.warn("租户默认菜单配置里存在已删除的菜单，已忽略：menuId={}", id);
                }
            }
        }
        else
        {
            desired = new LinkedHashSet<>(menuIds == null ? new ArrayList<Long>() : menuIds);
            if (allowed != null)
            {
                // 平台池之外还允许「组织自建菜单」，其余失效 id 直接丢弃（不再整单报错）
                Iterator<Long> it = desired.iterator();
                while (it.hasNext())
                {
                    Long id = it.next();
                    if (!allowed.contains(id) && !ownRows.containsKey(id))
                    {
                        log.warn("保存自定义菜单时存在已失效的菜单，已忽略：menuId={}", id);
                        it.remove();
                    }
                }
            }
            // 「菜单管理」是本页面的入口：清空 / 取消勾选都不能把它带出去，
            // 否则组织保存后就再也进不来这个页面了，只能让平台去改库
            if (pool.containsKey(MENU_ADMIN_PAGE_ID) || ownRows.containsKey(MENU_ADMIN_PAGE_ID))
            {
                desired.add(MENU_ADMIN_PAGE_ID);
                // 按钮权限（F）也得留着：只剩一个空页面、没有 system:menu:edit，
                // 组织保存一次之后就再也调不动菜单接口了（403）
                for (MenuRow row : pool.values())
                {
                    if (row.parentId != null && row.parentId == MENU_ADMIN_PAGE_ID && "F".equals(row.menuType))
                    {
                        desired.add(row.menuId);
                    }
                }
            }
            // 选中的菜单必须带上父级，否则租户库里会出现找不到父节点的孤儿行
            for (Long id : new ArrayList<>(desired))
            {
                Long parent = parents.get(id);
                int guard = 0;
                while (parent != null && parent != 0L && guard++ < 64)
                {
                    desired.add(parent);
                    parent = parents.get(parent);
                }
            }
        }

        Set<Long> current = new LinkedHashSet<>(loadOwned(dbName));

        if (!asDefault && !planOnly)
        {
            // 新加进来的目录/页面要把按钮级子项一并带上；只对"这次新加"的菜单回溯
            // plan 模式不动组织库，"新加"没有参照，按用户勾选的集合原样保存即可
            boolean grow = true;
            while (grow)
            {
                grow = false;
                for (MenuRow row : pool.values())
                {
                    if (row.parentId != null && desired.contains(row.parentId)
                            && !current.contains(row.menuId) && desired.add(row.menuId))
                    {
                        grow = true;
                    }
                }
            }
        }

        List<MenuRow> toAdd = new ArrayList<>();
        for (Long id : desired)
        {
            if (!current.contains(id))
            {
                MenuRow row = pool.containsKey(id) ? pool.get(id) : ownRows.get(id);
                if (row == null)
                {
                    throw new ServiceException("菜单不存在或已被删除：" + id);
                }
                Long effectiveParent = parents.get(id);
                if (effectiveParent != null)
                {
                    // 用户改过层级的，插入时就按新父级写，别先按平台层级落库再改
                    row.parentId = effectiveParent;
                }
                toAdd.add(row);
            }
        }
        // 删除时要连同子级一起删，避免子菜单指向已删除的父节点
        Set<Long> toRemove = new LinkedHashSet<>();
        for (Long id : current)
        {
            if (!desired.contains(id))
            {
                toRemove.add(id);
            }
        }
        Set<Long> expand = new LinkedHashSet<>(toRemove);
        boolean changed = true;
        while (changed)
        {
            changed = false;
            for (MenuRow row : pool.values())
            {
                if (row.parentId != null && expand.contains(row.parentId) && expand.add(row.menuId))
                {
                    changed = true;
                }
            }
        }
        expand.removeAll(desired);

        // 每条菜单最终要写进组织库的展示字段
        Map<Long, Map<String, Object>> orgNow = loadCustomized(dbName);
        Map<Long, Map<String, Object>> finals = new LinkedHashMap<>();
        for (Long id : desired)
        {
            MenuRow row = pool.containsKey(id) ? pool.get(id) : ownRows.get(id);
            if (row == null)
            {
                // 平台已经删掉这条菜单，但租户还留着：用快照/组织库的现值兜底，别悄悄从集合里消失
                Map<String, Object> keep = snapshot != null ? snapshot.get(id) : null;
                if (keep == null)
                {
                    keep = orgNow.get(id);
                }
                if (keep != null)
                {
                    Map<String, Object> value = new HashMap<>(keep);
                    value.putIfAbsent("orderNum", 0);
                    finals.put(id, value);
                }
                continue;
            }
            Map<String, Object> value = new HashMap<>(8);
            value.put("menuName", row.menuName);
            value.put("menuNameEn", row.menuNameEn);
            value.put("icon", row.icon);
            value.put("status", row.status);
            value.put("visible", row.visible);
            value.put("orderNum", row.orderNum);
            value.put("path", row.path);
            if (parents.get(id) != null)
            {
                value.put("parentId", parents.get(id));
            }
            if (!asDefault)
            {
                // 自定义：组织库现有值打底，快照里的用户改动覆盖
                if (orgNow.containsKey(id))
                {
                    value.putAll(orgNow.get(id));
                }
                if (snapshot != null && snapshot.containsKey(id))
                {
                    value.putAll(snapshot.get(id));
                }
                // 平台系统默认菜单的地址由主系统统一控制，快照/组织库里的旧地址不能盖回去；
                // 租户自建菜单不在平台池里，仍保留自己的地址
                if (pool.containsKey(id))
                {
                    value.put("path", row.path);
                }
            }
            finals.put(id, value);
        }

        int updated = 0;
        if (!planOnly)
        {
            try (Connection connection = tenantDataSourceRegistry.get(dbName).getConnection())
            {
                connection.setAutoCommit(false);
                try
                {
                    insertMenus(connection, toAdd);
                    deleteMenus(connection, expand);
                    updated = updateDisplayFields(connection, finals);
                    connection.commit();
                }
                catch (Exception e)
                {
                    connection.rollback();
                    throw e;
                }
            }
            catch (ServiceException e)
            {
                throw e;
            }
            catch (Exception e)
            {
                throw new ServiceException("同步租户菜单失败：" + e.getMessage());
            }
        }

        if (!asDefault)
        {
            // 自定义保存 / 系统默认下的"方案保存"：把最终结果整份写成快照，
            // 切到系统默认再切回来就能原样还原
            replaceCustomSnapshot(deptNo, finals);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("added", planOnly ? 0 : toAdd.size());
        result.put("removed", planOnly ? 0 : expand.size());
        result.put("reset", updated);
        result.put("owned", loadOwned(dbName));
        if (planOnly)
        {
            result.put("planned", new ArrayList<>(desired));
        }
        return result;
    }


    // ==================== 组织自建菜单（租户在「自定义菜单」里自己添加的项） ====================

    /** 自建菜单 id 段：平台菜单当前 <1000，留出安全间隔，靠段位区分"平台池"与"组织自建" */
    private static final long OWN_MENU_ID_BASE = 900000L;

    private static final String OWN_COLUMNS = "menu_id,parent_id,menu_name,menu_name_en,menu_type,path,component,"
            + "query,route_name,is_frame,is_cache,order_num,visible,status,perms,icon";

    /** 自建菜单定义表（主库，按组织维度）：登录用的组织库 sys_menu 行由这里物化过去 */
    private void ensureOwnTable()
    {
        String ddl = "create table if not exists sys_tenant_menu_own("
                + "dept_no varchar(64) not null,"
                + "menu_id bigint not null,"
                + "parent_id bigint default 0,"
                + "menu_name varchar(50) default '',"
                + "menu_name_en varchar(50) default '',"
                + "menu_type char(1) default 'C',"
                + "path varchar(200) default '',"
                + "component varchar(255) default '',"
                + "query varchar(255) default '',"
                + "route_name varchar(50) default '',"
                + "is_frame char(1) default '1',"
                + "is_cache char(1) default '0',"
                + "order_num int default 0,"
                + "visible char(1) default '0',"
                + "status char(1) default '0',"
                + "perms varchar(100) default '',"
                + "icon varchar(100) default '',"
                + "create_by varchar(64) default '',"
                + "create_time datetime,"
                + "update_time datetime,"
                + "primary key(dept_no,menu_id)) engine=InnoDB default charset=utf8mb4";
        try (Connection connection = masterDataSource.getConnection();
                Statement statement = connection.createStatement())
        {
            statement.execute(ddl);
        }
        catch (SQLException e)
        {
            log.warn("初始化自建菜单表失败：{}", e.getMessage());
        }
    }

    /** 某组织的自建菜单定义（menuId → 行） */
    public Map<Long, MenuRow> loadOwnRows(String deptNo)
    {
        ensureOwnTable();
        Map<Long, MenuRow> map = new LinkedHashMap<>();
        String sql = "select " + OWN_COLUMNS + " from sys_tenant_menu_own where dept_no = ? order by parent_id, order_num";
        try (Connection connection = masterDataSource.getConnection();
                PreparedStatement ps = connection.prepareStatement(sql))
        {
            ps.setString(1, deptNo);
            try (ResultSet rs = ps.executeQuery())
            {
                while (rs.next())
                {
                    MenuRow row = read(rs);
                    map.put(row.menuId, row);
                }
            }
        }
        catch (SQLException e)
        {
            throw new ServiceException("读取自建菜单失败：" + e.getMessage());
        }
        return map;
    }

    /** 新增自建菜单：写定义表并立刻物化到组织库，刷新页面即可在菜单里看到 */
    public Map<String, Object> createOwnMenu(String deptNo, Map<String, Object> body)
    {
        String dbName = tenantDeptResolver.resolve(deptNo).getDbName();
        ensureOwnTable();
        MenuRow row = fromBody(body);
        row.menuId = nextOwnMenuId();
        if (StringUtils.isEmpty(row.path))
        {
            row.path = "tenantGroup" + row.menuId;
        }
        checkParent(deptNo, row.parentId, null);
        if (row.orderNum <= 0)
        {
            // 没填排序就排到同级最后，别一新增就插到侧栏最前面
            row.orderNum = nextOrderNum(deptNo, row.parentId);
        }
        // 自建菜单只存在于「自定义菜单」：当前还是系统默认模式就先切过来，否则用户加了却看不到
        boolean modeChanged = !"custom".equals(loadMode(deptNo));
        if (modeChanged)
        {
            saveMode(deptNo, "custom");
        }
        saveOwnRow(deptNo, row, false);
        materializeOwn(dbName, row);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("menuId", row.menuId);
        result.put("path", row.path);
        result.put("modeChanged", modeChanged);
        return result;
    }

    /** 修改自建菜单（只有本组织自己添加的菜单能改） */
    public Map<String, Object> updateOwnMenu(String deptNo, Map<String, Object> body)
    {
        String dbName = tenantDeptResolver.resolve(deptNo).getDbName();
        Object rawId = body.get("menuId");
        if (rawId == null)
        {
            throw new ServiceException("缺少菜单ID");
        }
        Long menuId = Long.valueOf(String.valueOf(rawId));
        Map<Long, MenuRow> ownRows = loadOwnRows(deptNo);
        if (!ownRows.containsKey(menuId))
        {
            throw new ServiceException("只能修改本组织自行添加的菜单");
        }
        MenuRow row = fromBody(body);
        row.menuId = menuId;
        if (StringUtils.isEmpty(row.path))
        {
            // 菜单组没填路径时沿用原值，别把已有分组的路由改掉
            row.path = ownRows.get(menuId).path;
        }
        if (StringUtils.isEmpty(row.path))
        {
            row.path = "tenantGroup" + menuId;
        }
        checkParent(deptNo, row.parentId, menuId);
        saveOwnRow(deptNo, row, true);
        materializeOwn(dbName, row);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("menuId", menuId);
        return result;
    }

    /** 删除自建菜单：连同它下面的自建子级一起删，组织库与自定义快照同步清掉 */
    public Map<String, Object> deleteOwnMenu(String deptNo, Long menuId)
    {
        String dbName = tenantDeptResolver.resolve(deptNo).getDbName();
        ensureOwnTable();
        Map<Long, MenuRow> ownRows = loadOwnRows(deptNo);
        if (!ownRows.containsKey(menuId))
        {
            throw new ServiceException("只能删除本组织自行添加的菜单");
        }
        Set<Long> removed = new LinkedHashSet<>();
        removed.add(menuId);
        boolean grow = true;
        while (grow)
        {
            grow = false;
            for (MenuRow row : ownRows.values())
            {
                if (row.parentId != null && removed.contains(row.parentId) && removed.add(row.menuId))
                {
                    grow = true;
                }
            }
        }
        String placeholders = String.join(",", removed.stream().map(id -> "?").toArray(String[]::new));
        try (Connection connection = masterDataSource.getConnection())
        {
            connection.setAutoCommit(false);
            try
            {
                try (PreparedStatement ps = connection.prepareStatement(
                        "delete from sys_tenant_menu_own where dept_no = ? and menu_id in (" + placeholders + ")"))
                {
                    int i = 1;
                    ps.setString(i++, deptNo);
                    for (Long id : removed)
                    {
                        ps.setLong(i++, id);
                    }
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = connection.prepareStatement(
                        "delete from sys_tenant_menu_custom where dept_no = ? and menu_id in (" + placeholders + ")"))
                {
                    int i = 1;
                    ps.setString(i++, deptNo);
                    for (Long id : removed)
                    {
                        ps.setLong(i++, id);
                    }
                    ps.executeUpdate();
                }
                connection.commit();
            }
            catch (Exception e)
            {
                connection.rollback();
                throw e;
            }
        }
        catch (ServiceException e)
        {
            throw e;
        }
        catch (Exception e)
        {
            throw new ServiceException("删除自建菜单失败：" + e.getMessage());
        }
        try (Connection connection = tenantDataSourceRegistry.get(dbName).getConnection())
        {
            connection.setAutoCommit(false);
            try
            {
                deleteMenus(connection, removed);
                connection.commit();
            }
            catch (Exception e)
            {
                connection.rollback();
                throw e;
            }
        }
        catch (ServiceException e)
        {
            throw e;
        }
        catch (Exception e)
        {
            throw new ServiceException("删除自建菜单失败：" + e.getMessage());
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("removed", new ArrayList<>(removed));
        return result;
    }

    /**
     * 调整同一组菜单的先后顺序：按传入 id 顺序重写 order_num（10、20、30…）。
     * 同时写三处——组织库（当前生效）、自定义快照（切模式/重登录还原）、自建定义（物化源），
     * 保证刷新、切换菜单来源之后顺序都不丢。
     */
    public int reorderMenus(String deptNo, List<Long> menuIds)
    {
        if (menuIds == null || menuIds.isEmpty())
        {
            return 0;
        }
        String dbName = tenantDeptResolver.resolve(deptNo).getDbName();
        int count = 0;
        try (Connection connection = tenantDataSourceRegistry.get(dbName).getConnection())
        {
            connection.setAutoCommit(false);
            try (PreparedStatement ps = connection.prepareStatement(
                    "update sys_menu set order_num = ? where menu_id = ?"))
            {
                int index = 1;
                for (Long menuId : menuIds)
                {
                    if (menuId == null)
                    {
                        continue;
                    }
                    ps.setInt(1, index * 10);
                    ps.setLong(2, menuId);
                    ps.addBatch();
                    index++;
                }
                count = ps.executeBatch().length;
                connection.commit();
            }
            catch (Exception e)
            {
                connection.rollback();
                throw e;
            }
        }
        catch (ServiceException e)
        {
            throw e;
        }
        catch (Exception e)
        {
            throw new ServiceException("保存菜单排序失败：" + e.getMessage());
        }
        try (Connection connection = masterDataSource.getConnection())
        {
            for (String sql : new String[] {
                    "update sys_tenant_menu_custom set order_num = ?, update_time = now() where dept_no = ? and menu_id = ?",
                    "update sys_tenant_menu_own set order_num = ? where dept_no = ? and menu_id = ?" })
            {
                try (PreparedStatement ps = connection.prepareStatement(sql))
                {
                    int index = 1;
                    for (Long menuId : menuIds)
                    {
                        if (menuId == null)
                        {
                            continue;
                        }
                        ps.setInt(1, index * 10);
                        ps.setString(2, deptNo);
                        ps.setLong(3, menuId);
                        ps.addBatch();
                        index++;
                    }
                    ps.executeBatch();
                }
                catch (SQLException e)
                {
                    // 自建表在用户还没加过自建菜单时可能不存在，排序照样继续
                    log.warn("reorder tenant menu rows skipped: deptNo={} sql={} err={}", deptNo, sql, e.getMessage());
                }
            }
        }
        catch (SQLException e)
        {
            throw new ServiceException("保存菜单排序失败：" + e.getMessage());
        }
        return count;
    }

    private MenuRow fromBody(Map<String, Object> body)
    {
        MenuRow row = new MenuRow();
        row.menuName = trim(body.get("menuName"));
        row.menuNameEn = trim(body.get("menuNameEn"));
        if (StringUtils.isEmpty(row.menuName))
        {
            throw new ServiceException("菜单名称不能为空");
        }
        if (row.menuName.length() > 50 || row.menuNameEn.length() > 50)
        {
            throw new ServiceException("菜单名称不能超过50个字符");
        }
        String type = trim(body.get("type"));
        String path = trim(body.get("path"));
        row.parentId = body.get("parentId") == null ? 0L : Long.valueOf(String.valueOf(body.get("parentId")));
        row.orderNum = body.get("orderNum") == null ? 0 : Integer.parseInt(String.valueOf(body.get("orderNum")));
        row.icon = trim(body.get("icon"));
        row.visible = "0";
        row.status = "0";
        row.isCache = "0";
        row.query = "";
        row.routeName = "";
        row.perms = "";
        row.component = "";
        if ("group".equals(type))
        {
            // 菜单组：只是分组容器，没有自己的页面
            row.menuType = "M";
            row.isFrame = "1";
            row.path = path;
        }
        else if ("embed".equals(type))
        {
            // 内嵌页面：非外链 + http 路径 → 后端自动套 InnerLink，组织库用 iframe 打开
            row.menuType = "C";
            row.isFrame = "0";
            row.path = path;
        }
        else
        {
            // 外部链接：新窗口跳出系统打开
            row.menuType = "C";
            row.isFrame = "1";
            row.path = path;
        }
        if (!"group".equals(type))
        {
            if (StringUtils.isEmpty(path))
            {
                throw new ServiceException("路径配置不能为空");
            }
            if (!path.startsWith("http://") && !path.startsWith("https://"))
            {
                throw new ServiceException("路径配置需以 http:// 或 https:// 开头");
            }
        }
        return row;
    }

    private void checkParent(String deptNo, Long parentId, Long selfId)
    {
        if (parentId == null || parentId == 0L)
        {
            return;
        }
        Map<Long, MenuRow> ownRows = loadOwnRows(deptNo);
        Map<Long, MenuRow> pool = loadPoolRows();
        MenuRow parent = pool.containsKey(parentId) ? pool.get(parentId) : ownRows.get(parentId);
        if (parent == null)
        {
            throw new ServiceException("上级菜单不存在或已被删除");
        }
        if (!"M".equals(parent.menuType))
        {
            throw new ServiceException("上级菜单只能选目录或菜单组");
        }
        if (selfId == null)
        {
            return;
        }
        if (selfId.equals(parentId))
        {
            throw new ServiceException("上级菜单不能是自己");
        }
        MenuRow cursor = parent;
        while (cursor != null && cursor.parentId != null && cursor.parentId != 0L)
        {
            if (selfId.equals(cursor.parentId))
            {
                throw new ServiceException("上级菜单不能是自己的下级");
            }
            cursor = pool.containsKey(cursor.parentId) ? pool.get(cursor.parentId) : ownRows.get(cursor.parentId);
        }
    }

    private void saveOwnRow(String deptNo, MenuRow row, boolean update)
    {
        String sql = update
                ? "update sys_tenant_menu_own set parent_id=?,menu_name=?,menu_name_en=?,menu_type=?,path=?,component=?,"
                        + "query=?,route_name=?,is_frame=?,is_cache=?,order_num=?,visible=?,status=?,perms=?,icon=?,"
                        + "update_time=now() where dept_no=? and menu_id=?"
                : "insert into sys_tenant_menu_own(dept_no,menu_id,parent_id,menu_name,menu_name_en,menu_type,path,"
                        + "component,query,route_name,is_frame,is_cache,order_num,visible,status,perms,icon,"
                        + "create_time,update_time) values(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,now(),now())";
        try (Connection connection = masterDataSource.getConnection();
                PreparedStatement ps = connection.prepareStatement(sql))
        {
            int i = 1;
            if (!update)
            {
                ps.setString(i++, deptNo);
                ps.setLong(i++, row.menuId);
            }
            ps.setLong(i++, row.parentId == null ? 0L : row.parentId);
            ps.setString(i++, row.menuName);
            ps.setString(i++, row.menuNameEn);
            ps.setString(i++, row.menuType);
            ps.setString(i++, row.path);
            ps.setString(i++, row.component);
            ps.setString(i++, row.query);
            ps.setString(i++, row.routeName);
            ps.setString(i++, row.isFrame);
            ps.setString(i++, row.isCache);
            ps.setInt(i++, row.orderNum);
            ps.setString(i++, row.visible);
            ps.setString(i++, row.status);
            ps.setString(i++, row.perms);
            ps.setString(i++, row.icon);
            if (update)
            {
                ps.setString(i++, deptNo);
                ps.setLong(i, row.menuId);
            }
            ps.executeUpdate();
        }
        catch (SQLException e)
        {
            throw new ServiceException("保存自建菜单失败：" + e.getMessage());
        }
    }

    /** 把自建菜单写进组织库 sys_menu，并授权给组织管理员角色 */
    private void materializeOwn(String dbName, MenuRow row)
    {
        String sql = "insert into sys_menu(" + MENU_COLUMNS + ") values("
                + "?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?) on duplicate key update "
                + "parent_id=values(parent_id),menu_name=values(menu_name),menu_name_en=values(menu_name_en),"
                + "order_num=values(order_num),path=values(path),component=values(component),query=values(query),"
                + "route_name=values(route_name),is_frame=values(is_frame),is_cache=values(is_cache),"
                + "menu_type=values(menu_type),visible=values(visible),status=values(status),"
                + "perms=values(perms),icon=values(icon)";
        try (Connection connection = tenantDataSourceRegistry.get(dbName).getConnection())
        {
            connection.setAutoCommit(false);
            try
            {
                try (PreparedStatement ps = connection.prepareStatement(sql))
                {
                    int i = 1;
                    ps.setLong(i++, row.menuId);
                    ps.setString(i++, row.menuName);
                    ps.setString(i++, row.menuNameEn);
                    ps.setLong(i++, row.parentId == null ? 0L : row.parentId);
                    ps.setInt(i++, row.orderNum);
                    ps.setString(i++, row.path);
                    ps.setString(i++, row.component);
                    ps.setString(i++, row.query);
                    ps.setString(i++, row.routeName);
                    ps.setString(i++, row.isFrame);
                    ps.setString(i++, row.isCache);
                    ps.setString(i++, row.menuType);
                    ps.setString(i++, row.visible);
                    ps.setString(i++, row.status);
                    ps.setString(i++, row.perms);
                    ps.setString(i++, row.icon);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = connection.prepareStatement(
                        "insert ignore into sys_role_menu(role_id,menu_id) values(?,?)"))
                {
                    ps.setLong(1, ORG_ADMIN_ROLE_ID);
                    ps.setLong(2, row.menuId);
                    ps.executeUpdate();
                }
                connection.commit();
            }
            catch (Exception e)
            {
                connection.rollback();
                throw e;
            }
        }
        catch (Exception e)
        {
            throw new ServiceException("写入组织菜单失败：" + e.getMessage());
        }
    }

    /**
     * 只把展示字段（名称/英文名/图标）落到组织库，组织库里还没有这条就跳过（等「保存」时再整条物化）。
     * 顺带补一次管理员角色关联，防止菜单在库里但角色看不到。
     */
    private void applyDisplayToTenant(String dbName, Long menuId, String menuName, String menuNameEn, String icon,
            String path)
    {
        try (Connection connection = tenantDataSourceRegistry.get(dbName).getConnection())
        {
            connection.setAutoCommit(false);
            try
            {
                try (PreparedStatement ps = connection.prepareStatement(
                        "update sys_menu set menu_name=?, menu_name_en=?, icon=?, path=coalesce(?, path) where menu_id=?"))
                {
                    ps.setString(1, menuName);
                    ps.setString(2, menuNameEn);
                    ps.setString(3, icon);
                    ps.setString(4, path);
                    ps.setLong(5, menuId);
                    if (ps.executeUpdate() == 0)
                    {
                        // 勾选了但还没保存过：组织库里没有这行，快照已经写下，保存时会物化
                        connection.rollback();
                        return;
                    }
                }
                try (PreparedStatement ps = connection.prepareStatement(
                        "insert ignore into sys_role_menu(role_id,menu_id) values(?,?)"))
                {
                    ps.setLong(1, ORG_ADMIN_ROLE_ID);
                    ps.setLong(2, menuId);
                    ps.executeUpdate();
                }
                connection.commit();
            }
            catch (Exception e)
            {
                connection.rollback();
                throw e;
            }
        }
        catch (Exception e)
        {
            throw new ServiceException("同步组织菜单展示字段失败：" + e.getMessage());
        }
    }

    /** 同级下一个排序号：平台池与自建菜单一起算 */
    private int nextOrderNum(String deptNo, Long parentId)
    {
        long pid = parentId == null ? 0L : parentId;
        int max = 0;
        try (Connection connection = masterDataSource.getConnection();
                PreparedStatement ps = connection.prepareStatement(
                        "select coalesce(max(order_num),0) from sys_menu where parent_id = ?"))
        {
            ps.setLong(1, pid);
            try (ResultSet rs = ps.executeQuery())
            {
                if (rs.next())
                {
                    max = rs.getInt(1);
                }
            }
        }
        catch (SQLException e)
        {
            log.warn("读取同级排序失败：{}", e.getMessage());
        }
        for (MenuRow row : loadOwnRows(deptNo).values())
        {
            if (row.parentId != null && row.parentId == pid && row.orderNum > max)
            {
                max = row.orderNum;
            }
        }
        return max + 1;
    }

    private long nextOwnMenuId()
    {
        long max = 0L;
        try (Connection connection = masterDataSource.getConnection();
                PreparedStatement ps = connection.prepareStatement("select coalesce(max(menu_id),0) from sys_tenant_menu_own");
                ResultSet rs = ps.executeQuery())
        {
            if (rs.next())
            {
                max = rs.getLong(1);
            }
        }
        catch (SQLException e)
        {
            throw new ServiceException("分配菜单ID失败：" + e.getMessage());
        }
        return Math.max(OWN_MENU_ID_BASE, max + 1);
    }

    /** 自建菜单行 → 前端池子行（custom=true 让页面知道这是组织自己的项） */
    private Map<String, Object> toPoolRow(MenuRow row)
    {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("menuId", row.menuId);
        map.put("menuName", row.menuName);
        map.put("menuNameEn", row.menuNameEn);
        map.put("parentId", row.parentId);
        map.put("orderNum", row.orderNum);
        map.put("menuType", row.menuType);
        map.put("visible", row.visible);
        map.put("status", row.status);
        map.put("icon", row.icon);
        map.put("path", row.path);
        map.put("isFrame", row.isFrame);
        map.put("custom", true);
        return map;
    }

    private Map<String, Object> ownDisplay(MenuRow row)
    {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("menuName", row.menuName);
        map.put("menuNameEn", row.menuNameEn);
        map.put("icon", row.icon);
        map.put("status", row.status);
        map.put("visible", row.visible);
        map.put("orderNum", row.orderNum);
        return map;
    }

    private String trim(Object value)
    {
        return value == null ? "" : String.valueOf(value).trim();
    }

    /** 保存单条菜单的自定义展示值（名称/英文名/图标/上级菜单），弹窗内即时生效 */
    public Map<String, Object> saveCustomName(String deptNo, Long menuId, String menuName, String menuNameEn,
            String icon, Object parentIdRaw, String path)
    {
        Map<Long, Map<String, Object>> snapshot = loadCustomSnapshot(deptNo);
        Map<String, Object> value = snapshot.get(menuId);
        if (value == null)
        {
            MenuRow row = loadPoolRows().get(menuId);
            if (row == null)
            {
                throw new ServiceException("菜单不存在或已被删除：" + menuId);
            }
            value = new HashMap<>(8);
            value.put("menuName", row.menuName);
            value.put("menuNameEn", row.menuNameEn);
            value.put("icon", row.icon);
            value.put("status", row.status);
            value.put("visible", row.visible);
            value.put("orderNum", row.orderNum);
            value.put("path", row.path);
        }
        Map<String, Object> next = new HashMap<>(value);
        next.put("menuName", menuName);
        next.put("menuNameEn", menuNameEn);
        if (icon != null)
        {
            next.put("icon", icon);
        }
        // 外链菜单的地址只在显式传入时改；不传就沿用平台/组织原值
        if (path != null)
        {
            next.put("path", path.trim());
        }
        // 上级菜单：只有显式传了才动，0 表示挪到顶级
        Long newParent = null;
        boolean parentChanged = false;
        if (parentIdRaw != null && !"".equals(String.valueOf(parentIdRaw)))
        {
            newParent = Long.valueOf(String.valueOf(parentIdRaw));
            checkTenantParent(deptNo, menuId, newParent);
            Long oldParent = next.get("parentId") == null ? null : ((Number) next.get("parentId")).longValue();
            parentChanged = oldParent == null || !oldParent.equals(newParent);
            next.put("parentId", newParent);
            if (parentChanged)
            {
                // 换到新目录后落到同级末尾，别和原有项挤在同一个排序号上
                next.put("orderNum", nextOrderNum(deptNo, newParent));
            }
        }
        String sql = "insert into sys_tenant_menu_custom(dept_no,menu_id,menu_name,menu_name_en,icon,status,visible,order_num,parent_id,path,update_time) "
                + "values(?,?,?,?,?,?,?,?,?,?,now()) on duplicate key update menu_name=values(menu_name), "
                + "menu_name_en=values(menu_name_en), icon=values(icon), status=values(status), "
                + "visible=values(visible), order_num=values(order_num), "
                + "parent_id=coalesce(values(parent_id), parent_id), "
                + "path=coalesce(values(path), path), update_time=now()";
        ensureCustomPathColumn();
        try (Connection connection = masterDataSource.getConnection();
                PreparedStatement ps = connection.prepareStatement(sql))
        {
            ps.setString(1, deptNo);
            ps.setLong(2, menuId);
            ps.setString(3, asString(next.get("menuName")));
            ps.setString(4, asString(next.get("menuNameEn")));
            ps.setString(5, asString(next.get("icon")));
            ps.setString(6, asString(next.get("status")));
            ps.setString(7, asString(next.get("visible")));
            ps.setInt(8, next.get("orderNum") == null ? 0 : ((Number) next.get("orderNum")).intValue());
            if (next.get("parentId") == null)
            {
                ps.setNull(9, Types.BIGINT);
            }
            else
            {
                ps.setLong(9, ((Number) next.get("parentId")).longValue());
            }
            ps.setString(10, asString(next.get("path")));
            ps.executeUpdate();
        }
        catch (SQLException e)
        {
            throw new ServiceException("保存自定义菜单失败：" + e.getMessage());
        }
        // 弹窗里改名/英文名/图标/上级属于"即时生效"：组织库立刻改一份，侧栏和路由马上跟着变；
        // 同时把模式钉在自定义上，否则刷新后名字会被平台默认值刷回去
        if (!"custom".equals(loadMode(deptNo)))
        {
            saveMode(deptNo, "custom");
        }
        applyDisplayToTenant(tenantDeptResolver.resolve(deptNo).getDbName(), menuId,
                asString(next.get("menuName")), asString(next.get("menuNameEn")), asString(next.get("icon")),
                asString(next.get("path")));
        if (parentChanged)
        {
            String dbName = tenantDeptResolver.resolve(deptNo).getDbName();
            // 新父级可能还没进该组织的库（这次是把它挪进来的），先把父级补上，不然树上挂不住
            MenuRow parentRow = loadPoolRows().get(newParent);
            if (parentRow != null)
            {
                materializeOwn(dbName, parentRow);
            }
            applyParentToTenant(dbName, menuId, newParent,
                    next.get("orderNum") == null ? 0 : ((Number) next.get("orderNum")).intValue());
        }
        return next;
    }

    /** 上级菜单校验：必须是目录，且不能选自己或自己的后代（否则侧栏成环） */
    private void checkTenantParent(String deptNo, Long menuId, Long parentId)
    {
        if (parentId == null || parentId == 0L)
        {
            return;
        }
        if (parentId.equals(menuId))
        {
            throw new ServiceException("上级菜单不能是自己");
        }
        Map<Long, MenuRow> ownRows = loadOwnRows(deptNo);
        Map<Long, MenuRow> pool = loadPoolRows();
        Map<Long, Map<String, Object>> snapshot = loadCustomSnapshot(deptNo);
        Map<Long, Long> parents = effectiveParents(pool, ownRows, snapshot);
        Long cursor = parentId;
        int guard = 0;
        while (cursor != null && cursor != 0L && guard++ < 64)
        {
            if (cursor.equals(menuId))
            {
                throw new ServiceException("上级菜单不能是自己的下级");
            }
            cursor = parents.get(cursor);
        }
        MenuRow parent = pool.containsKey(parentId) ? pool.get(parentId) : ownRows.get(parentId);
        if (parent == null)
        {
            throw new ServiceException("上级菜单不存在或已被删除");
        }
        if (!"M".equals(parent.menuType))
        {
            throw new ServiceException("上级菜单只能选目录或菜单组");
        }
    }

    /**
     * 平台侧直接改平台菜单的名称/英文名/图标/上级（「配置租户菜单」弹窗没带组织编号时走这里）。
     * 只动这四项，状态、可见性、路由等其它字段保持原值。
     */
    public Map<String, Object> updatePlatformMenuName(Long menuId, String menuName, String menuNameEn, String icon,
            Object parentIdRaw)
    {
        Map<String, Object> result = new LinkedHashMap<>();
        try (Connection connection = masterDataSource.getConnection())
        {
            connection.setAutoCommit(false);
            try
            {
                String oldName;
                String oldNameEn;
                String oldIcon;
                String status;
                String visible;
                long oldParent;
                int orderNum;
                try (PreparedStatement ps = connection.prepareStatement(
                        "select menu_name,menu_name_en,icon,status,visible,parent_id,order_num from sys_menu where menu_id = ?"))
                {
                    ps.setLong(1, menuId);
                    try (ResultSet rs = ps.executeQuery())
                    {
                        if (!rs.next())
                        {
                            throw new ServiceException("菜单不存在或已被删除：" + menuId);
                        }
                        oldName = rs.getString("menu_name");
                        oldNameEn = rs.getString("menu_name_en");
                        oldIcon = rs.getString("icon");
                        status = rs.getString("status");
                        visible = rs.getString("visible");
                        oldParent = rs.getLong("parent_id");
                        orderNum = rs.getInt("order_num");
                    }
                }
                Long newParent = null;
                int newOrder = orderNum;
                if (parentIdRaw != null && !"".equals(String.valueOf(parentIdRaw)))
                {
                    newParent = Long.valueOf(String.valueOf(parentIdRaw));
                    if (newParent.equals(menuId))
                    {
                        throw new ServiceException("上级菜单不能是自己");
                    }
                    if (newParent != 0L)
                    {
                        if (loadMenuParent(connection, newParent) == null)
                        {
                            throw new ServiceException("上级菜单不存在或已被删除");
                        }
                        // 顺着新上级往上走，别把菜单挂到自己的子孙下面
                        Long cursor = newParent;
                        int guard = 0;
                        while (cursor != null && cursor != 0L && guard++ < 64)
                        {
                            if (cursor.equals(menuId))
                            {
                                throw new ServiceException("上级菜单不能是自己的下级");
                            }
                            cursor = loadMenuParent(connection, cursor);
                        }
                        String parentType = loadMenuType(connection, newParent);
                        if (!"M".equals(parentType))
                        {
                            throw new ServiceException("上级菜单只能选目录或菜单组");
                        }
                    }
                    if (oldParent != newParent.longValue())
                    {
                        newOrder = nextPlatformOrderNum(connection, newParent);
                    }
                }
                Long parentToWrite = newParent == null ? oldParent : newParent;
                try (PreparedStatement ps = connection.prepareStatement(
                        "update sys_menu set menu_name=?, menu_name_en=?, icon=?, parent_id=?, order_num=? where menu_id=?"))
                {
                    ps.setString(1, StringUtils.isEmpty(menuName) ? oldName : menuName);
                    ps.setString(2, menuNameEn == null ? oldNameEn : menuNameEn);
                    ps.setString(3, icon == null ? oldIcon : icon);
                    ps.setLong(4, parentToWrite);
                    ps.setInt(5, newOrder);
                    ps.setLong(6, menuId);
                    ps.executeUpdate();
                }
                connection.commit();
                result.put("menuName", StringUtils.isEmpty(menuName) ? oldName : menuName);
                result.put("menuNameEn", menuNameEn == null ? oldNameEn : menuNameEn);
                result.put("icon", icon == null ? oldIcon : icon);
                result.put("status", status);
                result.put("visible", visible);
                result.put("orderNum", newOrder);
                result.put("parentId", parentToWrite);
            }
            catch (Exception e)
            {
                connection.rollback();
                throw e;
            }
        }
        catch (ServiceException e)
        {
            throw e;
        }
        catch (Exception e)
        {
            throw new ServiceException("保存菜单失败：" + e.getMessage());
        }
        // 平台改的是主库 sys_menu，租户侧栏读的是组织库 sys_menu；
        // 只刷新默认模式组织的这一行；已保存自定义方案的组织不覆盖。
        Object parentValue = result.get("parentId");
        Long parentId = parentValue == null ? null : ((Number) parentValue).longValue();
        Object orderValue = result.get("orderNum");
        Integer orderNum = orderValue == null ? null : ((Number) orderValue).intValue();
        refreshDefaultMenuDisplay(menuId, (String) result.get("menuName"), (String) result.get("menuNameEn"),
                (String) result.get("icon"), parentId, orderNum, (String) result.get("path"));
        return result;
    }

    private String loadMenuType(Connection connection, Long menuId) throws SQLException
    {
        try (PreparedStatement ps = connection.prepareStatement("select menu_type from sys_menu where menu_id = ?"))
        {
            ps.setLong(1, menuId);
            try (ResultSet rs = ps.executeQuery())
            {
                return rs.next() ? rs.getString(1) : null;
            }
        }
    }

    private int nextPlatformOrderNum(Connection connection, Long parentId) throws SQLException
    {
        try (PreparedStatement ps = connection.prepareStatement(
                "select coalesce(max(order_num), 0) + 10 from sys_menu where parent_id = ?"))
        {
            ps.setLong(1, parentId == null ? 0L : parentId);
            try (ResultSet rs = ps.executeQuery())
            {
                return rs.next() ? rs.getInt(1) : 10;
            }
        }
    }

    /** 每条菜单的有效父级（自定义快照改过的以快照为准） */
    private Map<Long, Long> effectiveParents(Map<Long, MenuRow> pool, Map<Long, MenuRow> ownRows,
            Map<Long, Map<String, Object>> snapshot)
    {
        Map<Long, Long> parents = new HashMap<>(pool.size() + ownRows.size());
        for (MenuRow row : pool.values())
        {
            parents.put(row.menuId, row.parentId == null ? 0L : row.parentId);
        }
        for (MenuRow row : ownRows.values())
        {
            parents.put(row.menuId, row.parentId == null ? 0L : row.parentId);
        }
        if (snapshot != null)
        {
            for (Map.Entry<Long, Map<String, Object>> entry : snapshot.entrySet())
            {
                Object parent = entry.getValue().get("parentId");
                if (parent != null)
                {
                    parents.put(entry.getKey(), ((Number) parent).longValue());
                }
            }
        }
        return parents;
    }

    /** 只把上级菜单落到组织库（父级换了页面才能挪位置），顺带补管理员角色关联 */
    private void applyParentToTenant(String dbName, Long menuId, Long parentId, int orderNum)
    {
        try (Connection connection = tenantDataSourceRegistry.get(dbName).getConnection())
        {
            connection.setAutoCommit(false);
            try
            {
                try (PreparedStatement ps = connection.prepareStatement(
                        "update sys_menu set parent_id=?, order_num=? where menu_id=?"))
                {
                    ps.setLong(1, parentId == null ? 0L : parentId);
                    ps.setInt(2, orderNum);
                    ps.setLong(3, menuId);
                    if (ps.executeUpdate() == 0)
                    {
                        connection.rollback();
                        return;
                    }
                }
                try (PreparedStatement ps = connection.prepareStatement(
                        "insert ignore into sys_role_menu(role_id,menu_id) values(?,?)"))
                {
                    ps.setLong(1, ORG_ADMIN_ROLE_ID);
                    ps.setLong(2, menuId);
                    ps.executeUpdate();
                }
                connection.commit();
            }
            catch (Exception e)
            {
                connection.rollback();
                throw e;
            }
        }
        catch (Exception e)
        {
            throw new ServiceException("同步组织菜单上级失败：" + e.getMessage());
        }
    }

    private String asString(Object value)
    {
        return value == null ? null : String.valueOf(value);
    }

    /** 用最终结果整份替换该组织的自定义快照 */
    private void replaceCustomSnapshot(String deptNo, Map<Long, Map<String, Object>> finals)
    {
        ensureCustomPathColumn();
        try (Connection connection = masterDataSource.getConnection())
        {
            connection.setAutoCommit(false);
            try
            {
                try (PreparedStatement clear = connection.prepareStatement(
                        "delete from sys_tenant_menu_custom where dept_no = ?"))
                {
                    clear.setString(1, deptNo);
                    clear.executeUpdate();
                }
                String sql = "insert into sys_tenant_menu_custom(dept_no,menu_id,menu_name,menu_name_en,icon,status,visible,order_num,parent_id,path,update_time) "
                        + "values(?,?,?,?,?,?,?,?,?,?,now())";
                try (PreparedStatement ps = connection.prepareStatement(sql))
                {
                    for (Map.Entry<Long, Map<String, Object>> entry : finals.entrySet())
                    {
                        Map<String, Object> value = entry.getValue();
                        ps.setString(1, deptNo);
                        ps.setLong(2, entry.getKey());
                        ps.setString(3, asString(value.get("menuName")));
                        ps.setString(4, asString(value.get("menuNameEn")));
                        ps.setString(5, asString(value.get("icon")));
                        ps.setString(6, asString(value.get("status")));
                        ps.setString(7, asString(value.get("visible")));
                        ps.setInt(8, value.get("orderNum") == null ? 0 : ((Number) value.get("orderNum")).intValue());
                        Object parent = value.get("parentId");
                        if (parent == null)
                        {
                            ps.setNull(9, Types.BIGINT);
                        }
                        else
                        {
                            ps.setLong(9, ((Number) parent).longValue());
                        }
                        ps.setString(10, asString(value.get("path")));
                        ps.addBatch();
                    }
                    ps.executeBatch();
                }
                connection.commit();
            }
            catch (Exception e)
            {
                connection.rollback();
                throw e;
            }
        }
        catch (SQLException e)
        {
            throw new ServiceException("保存自定义菜单快照失败：" + e.getMessage());
        }
    }

    /** 把展示字段写成给定值，返回更新行数 */
    private int updateDisplayFields(Connection connection, Map<Long, Map<String, Object>> finals) throws SQLException
    {
        String sql = "update sys_menu set menu_name=?, menu_name_en=?, icon=?, status=?, visible=?, order_num=?, "
                + "parent_id=coalesce(?, parent_id), path=coalesce(?, path) where menu_id=?";
        int count = 0;
        try (PreparedStatement ps = connection.prepareStatement(sql))
        {
            for (Map.Entry<Long, Map<String, Object>> entry : finals.entrySet())
            {
                Map<String, Object> value = entry.getValue();
                ps.setString(1, asString(value.get("menuName")));
                ps.setString(2, asString(value.get("menuNameEn")));
                ps.setString(3, asString(value.get("icon")));
                ps.setString(4, asString(value.get("status")));
                ps.setString(5, asString(value.get("visible")));
                ps.setInt(6, value.get("orderNum") == null ? 0 : ((Number) value.get("orderNum")).intValue());
                Object parent = value.get("parentId");
                if (parent == null)
                {
                    ps.setNull(7, Types.BIGINT);
                }
                else
                {
                    ps.setLong(7, ((Number) parent).longValue());
                }
                ps.setString(8, asString(value.get("path")));
                ps.setLong(9, entry.getKey());
                ps.addBatch();
            }
            int[] rs = ps.executeBatch();
            count = rs.length;
        }
        return count;
    }

    private void insertMenus(Connection connection, List<MenuRow> rows) throws SQLException
    {
        if (rows.isEmpty())
        {
            return;
        }
        String sql = "insert ignore into sys_menu(" + MENU_COLUMNS + ") values("
                + "?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)";
        try (PreparedStatement ps = connection.prepareStatement(sql))
        {
            for (MenuRow row : rows)
            {
                int i = 1;
                ps.setLong(i++, row.menuId);
                ps.setString(i++, row.menuName);
                ps.setString(i++, row.menuNameEn);
                ps.setLong(i++, row.parentId == null ? 0L : row.parentId);
                ps.setInt(i++, row.orderNum);
                ps.setString(i++, row.path);
                ps.setString(i++, row.component);
                ps.setString(i++, row.query);
                ps.setString(i++, row.routeName);
                ps.setString(i++, row.isFrame);
                ps.setString(i++, row.isCache);
                ps.setString(i++, row.menuType);
                ps.setString(i++, row.visible);
                ps.setString(i++, row.status);
                ps.setString(i++, row.perms);
                ps.setString(i++, row.icon);
                ps.addBatch();
            }
            ps.executeBatch();
        }
        // 菜单进了组织，先授权给组织管理员角色（与建库时的授权口径一致），其他角色在角色管理里自行分配
        try (PreparedStatement ps = connection.prepareStatement(
                "insert ignore into sys_role_menu(role_id,menu_id) values(?,?)"))
        {
            for (MenuRow row : rows)
            {
                ps.setLong(1, ORG_ADMIN_ROLE_ID);
                ps.setLong(2, row.menuId);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private void deleteMenus(Connection connection, Set<Long> menuIds) throws SQLException
    {
        if (menuIds.isEmpty())
        {
            return;
        }
        String placeholders = String.join(",", menuIds.stream().map(id -> "?").toArray(String[]::new));
        try (PreparedStatement ps = connection.prepareStatement(
                "delete from sys_role_menu where menu_id in (" + placeholders + ")"))
        {
            int i = 1;
            for (Long id : menuIds)
            {
                ps.setLong(i++, id);
            }
            ps.executeUpdate();
        }
        try (PreparedStatement ps = connection.prepareStatement(
                "delete from sys_menu where menu_id in (" + placeholders + ")"))
        {
            int i = 1;
            for (Long id : menuIds)
            {
                ps.setLong(i++, id);
            }
            ps.executeUpdate();
        }
    }

    private List<Map<String, Object>> loadPool()
    {
        List<Map<String, Object>> list = new ArrayList<>();
        String sql = "select menu_id,menu_name,menu_name_en,parent_id,order_num,menu_type,visible,status,icon,path "
                + "from sys_menu order by parent_id, order_num";
        try (Connection connection = masterDataSource.getConnection();
                PreparedStatement ps = connection.prepareStatement(sql);
                ResultSet rs = ps.executeQuery())
        {
            while (rs.next())
            {
                Map<String, Object> row = new HashMap<>(12);
                row.put("menuId", rs.getLong("menu_id"));
                row.put("menuName", rs.getString("menu_name"));
                row.put("menuNameEn", rs.getString("menu_name_en"));
                row.put("parentId", rs.getLong("parent_id"));
                row.put("orderNum", rs.getInt("order_num"));
                row.put("menuType", rs.getString("menu_type"));
                row.put("visible", rs.getString("visible"));
                row.put("status", rs.getString("status"));
                row.put("icon", rs.getString("icon"));
                row.put("path", rs.getString("path"));
                list.add(row);
            }
        }
        catch (SQLException e)
        {
            throw new ServiceException("读取平台菜单池失败：" + e.getMessage());
        }
        return list;
    }

    private Map<Long, MenuRow> loadPoolRows()
    {
        Map<Long, MenuRow> map = new LinkedHashMap<>();
        String sql = "select " + MENU_COLUMNS + " from sys_menu";
        try (Connection connection = masterDataSource.getConnection();
                PreparedStatement ps = connection.prepareStatement(sql);
                ResultSet rs = ps.executeQuery())
        {
            while (rs.next())
            {
                MenuRow row = read(rs);
                map.put(row.menuId, row);
            }
        }
        catch (SQLException e)
        {
            throw new ServiceException("读取平台菜单池失败：" + e.getMessage());
        }
        return map;
    }

    /** 组织菜单来源：没有记录就按「系统默认菜单」处理 */
    private String loadMode(String deptNo)
    {
        String sql = "select menu_mode from sys_tenant_menu_mode where dept_no = ?";
        try (Connection connection = masterDataSource.getConnection();
                PreparedStatement ps = connection.prepareStatement(sql))
        {
            ps.setString(1, deptNo);
            try (ResultSet rs = ps.executeQuery())
            {
                if (rs.next())
                {
                    return rs.getString(1);
                }
            }
        }
        catch (SQLException e)
        {
            // 还没执行迁移脚本时按默认处理，不阻塞菜单页
            return "default";
        }
        return "default";
    }

    /**
     * 登录后把「保存过的模式」重新套用到组织库：
     * custom 用自定义快照还原（集合 + 名称/状态），default 回到主系统下发的默认菜单。
     * 这样退出再登录、或者某次保存中断造成的库与模式不一致，都会被纠正回来，不会看起来像"被初始化"。
     */
    public void applySavedMode(String deptNo)
    {
        if (deptNo == null || deptNo.isEmpty())
        {
            return;
        }
        if (MainTenant.isMain(deptNo))
        {
            // 主租户的菜单 = 平台菜单，登录时不做任何收敛，避免把新增菜单按默认集删掉
            return;
        }
        try
        {
            String mode = loadMode(deptNo);
            Map<Long, Map<String, Object>> snapshot = loadCustomSnapshot(deptNo);
            if (!"custom".equals(mode))
            {
                sync(deptNo, null, "default");
                return;
            }
            // 自建菜单也要一起还原，否则登录时会被当成"不在集合里"而从组织库删掉
            Set<Long> ids = new LinkedHashSet<>(snapshot.keySet());
            ids.addAll(loadOwnRows(deptNo).keySet());
            if (ids.isEmpty())
            {
                // 还没保存过自定义菜单，别动组织库
                return;
            }
            sync(deptNo, new ArrayList<>(ids), "custom");
        }
        catch (Exception e)
        {
            log.warn("apply tenant menu mode failed: deptNo={}", deptNo, e);
        }
    }

    /**
     * 平台新增菜单后，把它和它的父级链登记进「租户默认菜单集」并立即下发。
     *
     * <p>平台菜单有两条独立的数据：主库 {@code sys_menu}（菜单本身）和
     * {@code sys_tenant_menu}（下发给组织的白名单）。只在 {@code sys_menu} 里新增、
     * 不进白名单，任何一次按默认集收敛都会把它当作多余项删掉，所以平台侧的
     * 新增入口必须同步登记白名单。</p>
     *
     * <p>只对平台菜单（id 段在菜单池里）生效；组织自建菜单（900000+）不参与默认集。</p>
     *
     * @param menuId 新增菜单的主键，未回填时直接返回
     */
    public void registerPlatformMenu(Long menuId)
    {
        if (menuId == null)
        {
            return;
        }
        Map<Long, MenuRow> pool = loadPoolRows();
        MenuRow row = pool.get(menuId);
        if (row == null)
        {
            return;
        }
        // 菜单的父级目录也必须在默认集里，否则组织同步时会因为缺父节点变成孤儿行
        Set<Long> chain = new LinkedHashSet<>();
        int guard = 0;
        while (row != null && guard++ < 64)
        {
            chain.add(row.menuId);
            row = row.parentId == null ? null : pool.get(row.parentId);
        }
        String sql = "insert into sys_tenant_menu(menu_id, create_time) values(?, now()) "
                + "on duplicate key update menu_id = values(menu_id)";
        try (Connection connection = masterDataSource.getConnection();
                PreparedStatement ps = connection.prepareStatement(sql))
        {
            for (Long id : chain)
            {
                ps.setLong(1, id);
                ps.addBatch();
            }
            ps.executeBatch();
        }
        catch (SQLException e)
        {
            // 登记失败不影响菜单本身已建好；下次保存默认菜单集时会重新对齐
            log.warn("登记平台默认菜单失败：menuId={}", menuId, e);
            return;
        }
        // 自定义模式组织增量补进方案；默认模式组织立即按最新默认集重建
        cascadeAddToCustomTenants(chain);
        refreshDefaultTenants();
        log.info("platform menu registered to tenant default set: menuId={}, chain={}", menuId, chain);
    }

    /** 保存组织菜单来源：default=系统默认菜单 custom=自定义菜单 */
    public String saveMode(String deptNo, String mode)
    {
        if (!"default".equals(mode) && !"custom".equals(mode))
        {
            throw new ServiceException("非法的菜单模式：" + mode);
        }
        String sql = "insert into sys_tenant_menu_mode(dept_no, menu_mode) values(?,?) "
                + "on duplicate key update menu_mode = values(menu_mode)";
        try (Connection connection = masterDataSource.getConnection();
                PreparedStatement ps = connection.prepareStatement(sql))
        {
            ps.setString(1, deptNo);
            ps.setString(2, mode);
            ps.executeUpdate();
        }
        catch (SQLException e)
        {
            throw new ServiceException("保存菜单模式失败：" + e.getMessage());
        }
        return mode;
    }

    /** 组织库里已启用菜单的展示字段（名称/英文名/图标/状态/可见性）：组织自己改过的以租户库为准 */
    private Map<Long, Map<String, Object>> loadCustomized(String dbName)
    {
        Map<Long, Map<String, Object>> map = new HashMap<>();
        String sql = "select menu_id,menu_name,menu_name_en,icon,status,visible,path from sys_menu";
        try (Connection connection = tenantDataSourceRegistry.get(dbName).getConnection();
                PreparedStatement ps = connection.prepareStatement(sql);
                ResultSet rs = ps.executeQuery())
        {
            while (rs.next())
            {
                Map<String, Object> row = new HashMap<>(8);
                row.put("menuName", rs.getString("menu_name"));
                row.put("menuNameEn", rs.getString("menu_name_en"));
                row.put("icon", rs.getString("icon"));
                row.put("status", rs.getString("status"));
                row.put("visible", rs.getString("visible"));
                row.put("path", rs.getString("path"));
                map.put(rs.getLong("menu_id"), row);
            }
        }
        catch (SQLException e)
        {
            throw new ServiceException("读取组织菜单失败：" + e.getMessage());
        }
        return map;
    }

    /** 组织自定义菜单快照：menuId -> 展示字段；没有记录就返回空表 */
    private Map<Long, Map<String, Object>> loadCustomSnapshot(String deptNo)
    {
        Map<Long, Map<String, Object>> map = new LinkedHashMap<>();
        ensureCustomParentColumn();
        ensureCustomPathColumn();
        String sql = "select menu_id,menu_name,menu_name_en,icon,status,visible,order_num,parent_id,path "
                + "from sys_tenant_menu_custom where dept_no = ?";
        try (Connection connection = masterDataSource.getConnection();
                PreparedStatement ps = connection.prepareStatement(sql))
        {
            ps.setString(1, deptNo);
            try (ResultSet rs = ps.executeQuery())
            {
                while (rs.next())
                {
                    Map<String, Object> row = new HashMap<>(16);
                    row.put("menuId", rs.getLong("menu_id"));
                    row.put("menuName", rs.getString("menu_name"));
                    row.put("menuNameEn", rs.getString("menu_name_en"));
                    row.put("icon", rs.getString("icon"));
                    row.put("status", rs.getString("status"));
                    row.put("visible", rs.getString("visible"));
                    row.put("orderNum", rs.getInt("order_num"));
                    String path = rs.getString("path");
                    if (path != null)
                    {
                        row.put("path", path);
                    }
                    long parentId = rs.getLong("parent_id");
                    if (!rs.wasNull())
                    {
                        // 只有用户真的挪过父级才有值，没值就沿用平台层级
                        row.put("parentId", parentId);
                    }
                    map.put(rs.getLong("menu_id"), row);
                }
            }
        }
        catch (SQLException e)
        {
            // 快照表还没建时按"没有自定义"处理，不阻塞菜单页
            return new LinkedHashMap<>();
        }
        return map;
    }

    /** 快照表的 parent_id 列：老库运行时补上，不用先跑迁移脚本 */
    private void ensureCustomParentColumn()
    {
        if (customParentReady)
        {
            return;
        }
        synchronized (TenantMenuPoolService.class)
        {
            if (customParentReady)
            {
                return;
            }
            try (Connection connection = masterDataSource.getConnection();
                    Statement st = connection.createStatement())
            {
                boolean exists = false;
                try (ResultSet rs = st.executeQuery("select count(*) from information_schema.columns "
                        + "where table_schema = database() and table_name = 'sys_tenant_menu_custom' "
                        + "and column_name = 'parent_id'"))
                {
                    exists = rs.next() && rs.getInt(1) > 0;
                }
                if (!exists)
                {
                    st.executeUpdate("alter table sys_tenant_menu_custom add column parent_id bigint default null "
                            + "comment '自定义上级菜单ID（空=沿用平台层级）'");
                    log.info("sys_tenant_menu_custom.parent_id 已补齐");
                }
                customParentReady = true;
            }
            catch (SQLException e)
            {
                log.warn("补齐 sys_tenant_menu_custom.parent_id 失败：{}", e.getMessage());
            }
        }
    }

    /** 快照表的 path 列：老库运行时补上，供外链菜单保存组织自己的地址 */
    private void ensureCustomPathColumn()
    {
        if (customPathReady)
        {
            return;
        }
        synchronized (TenantMenuPoolService.class)
        {
            if (customPathReady)
            {
                return;
            }
            try (Connection connection = masterDataSource.getConnection();
                    Statement st = connection.createStatement())
            {
                boolean exists = false;
                try (ResultSet rs = st.executeQuery("select count(*) from information_schema.columns "
                        + "where table_schema = database() and table_name = 'sys_tenant_menu_custom' "
                        + "and column_name = 'path'"))
                {
                    exists = rs.next() && rs.getInt(1) > 0;
                }
                if (!exists)
                {
                    st.executeUpdate("alter table sys_tenant_menu_custom add column path varchar(255) default null "
                            + "comment '自定义路由地址（外链菜单用，空=沿用平台地址）'");
                    log.info("sys_tenant_menu_custom.path 已补齐");
                }
                customPathReady = true;
            }
            catch (SQLException e)
            {
                log.warn("补齐 sys_tenant_menu_custom.path 失败：{}", e.getMessage());
            }
        }
    }

    private List<Long> loadOwned(String dbName)
    {
        List<Long> ids = new ArrayList<>();
        String sql = "select menu_id from sys_menu";
        try (Connection connection = tenantDataSourceRegistry.get(dbName).getConnection();
                PreparedStatement ps = connection.prepareStatement(sql);
                ResultSet rs = ps.executeQuery())
        {
            while (rs.next())
            {
                ids.add(rs.getLong(1));
            }
        }
        catch (SQLException e)
        {
            throw new ServiceException("读取组织菜单失败：" + e.getMessage());
        }
        return ids;
    }

    private MenuRow read(ResultSet rs) throws SQLException
    {
        MenuRow row = new MenuRow();
        row.menuId = rs.getLong("menu_id");
        row.menuName = rs.getString("menu_name");
        row.menuNameEn = rs.getString("menu_name_en");
        row.parentId = rs.getLong("parent_id");
        row.orderNum = rs.getInt("order_num");
        row.path = rs.getString("path");
        row.component = rs.getString("component");
        row.query = rs.getString("query");
        row.routeName = rs.getString("route_name");
        row.isFrame = rs.getString("is_frame");
        row.isCache = rs.getString("is_cache");
        row.menuType = rs.getString("menu_type");
        row.visible = rs.getString("visible");
        row.status = rs.getString("status");
        row.perms = rs.getString("perms");
        row.icon = rs.getString("icon");
        return row;
    }

    private static class MenuRow
    {
        private Long menuId;
        private String menuName;
        private String menuNameEn;
        private Long parentId;
        private int orderNum;
        private String path;
        private String component;
        private String query;
        private String routeName;
        private String isFrame;
        private String isCache;
        private String menuType;
        private String visible;
        private String status;
        private String perms;
        private String icon;
    }
}
