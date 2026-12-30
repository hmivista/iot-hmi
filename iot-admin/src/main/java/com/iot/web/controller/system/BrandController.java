package com.iot.web.controller.system;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.iot.common.annotation.Log;
import com.iot.common.core.controller.BaseController;
import com.iot.common.core.domain.AjaxResult;
import com.iot.common.enums.BusinessType;
import com.iot.common.utils.StringUtils;
import com.iot.system.domain.SysConfig;
import com.iot.system.service.ISysConfigService;

/**
 * 企业资料配置（控制台标识 + 主题方案）
 *
 * 数据落在当前数据源的 sys_config 里，一组织一库，天然按组织隔离：
 * 主库配置的是平台自身品牌，租户库配置的是该组织的品牌。
 *
 * @author iot
 */
@RestController
@RequestMapping("/system/brand")
public class BrandController extends BaseController
{
    /** 控制台名称（侧边栏 / 浏览器标题共用） */
    public static final String KEY_TITLE = "sys.brand.title";

    /** 控制台 logo 图片地址 */
    public static final String KEY_LOGO = "sys.brand.logo";

    /** 主题方案，取值见前端 theme/utils.js 的 THEME_SCHEMES */
    public static final String KEY_THEME = "sys.theme.scheme";

    /** 是否在侧边栏显示控制台 logo（true/false），替代旧的 sys.navbar.logo */
    public static final String KEY_SHOW_LOGO = "sys.brand.showLogo";

    @Autowired
    private ISysConfigService configService;

    /**
     * 读取当前组织的资料配置；未配置过的项返回空串，由前端回退到默认值
     */
    @GetMapping
    public AjaxResult getInfo()
    {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("title", readValue(KEY_TITLE));
        data.put("logo", readValue(KEY_LOGO));
        data.put("theme", readValue(KEY_THEME));
        // 默认显示 logo，未配置过时按 true 返回，前端拿到的永远是明确值
        String showLogo = readValue(KEY_SHOW_LOGO);
        data.put("showLogo", StringUtils.isEmpty(showLogo) ? Boolean.TRUE.toString() : showLogo);
        return success(data);
    }

    /**
     * 保存当前组织的资料配置，只更新传入的字段
     *
     * 主体资料页走 system:brand:edit；主题设置页只改主题，走 system:theme:edit，
     * 这样只分配了「主题设置」的角色也能保存主题（见前端 theme/index.vue）。
     */
    @PreAuthorize("@ss.hasAnyPermi('system:brand:edit,system:theme:edit')")
    @Log(title = "企业资料配置", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult save(@RequestBody Map<String, String> body)
    {
        if (body == null || body.isEmpty())
        {
            return AjaxResult.error("没有需要保存的配置项");
        }
        if (body.containsKey("title"))
        {
            saveValue(KEY_TITLE, "企业资料配置-控制台名称", body.get("title"));
        }
        if (body.containsKey("logo"))
        {
            saveValue(KEY_LOGO, "企业资料配置-控制台logo", body.get("logo"));
        }
        if (body.containsKey("theme"))
        {
            saveValue(KEY_THEME, "企业资料配置-主题方案", body.get("theme"));
        }
        if (body.containsKey("showLogo"))
        {
            // 统一成 true / false，避免前端传 1/0 之类造成判断分歧
            String showLogo = Boolean.parseBoolean(String.valueOf(body.get("showLogo"))) ? Boolean.TRUE.toString() : Boolean.FALSE.toString();
            saveValue(KEY_SHOW_LOGO, "企业资料配置-显示控制台logo", showLogo);
        }
        return success();
    }

    private String readValue(String key)
    {
        String value = configService.selectConfigByKey(key);
        return value == null ? StringUtils.EMPTY : value;
    }

    /**
     * 按 key 写入配置：存在则更新，不存在则新增
     */
    private void saveValue(String key, String name, String value)
    {
        String safeValue = value == null ? StringUtils.EMPTY : value;
        SysConfig query = new SysConfig();
        query.setConfigKey(key);
        List<SysConfig> exists = configService.selectConfigList(query);
        if (exists == null || exists.isEmpty())
        {
            SysConfig config = new SysConfig();
            config.setConfigKey(key);
            config.setConfigName(name);
            config.setConfigValue(safeValue);
            config.setConfigType("Y");
            configService.insertConfig(config);
            return;
        }
        SysConfig config = exists.get(0);
        config.setConfigValue(safeValue);
        configService.updateConfig(config);
    }
}
