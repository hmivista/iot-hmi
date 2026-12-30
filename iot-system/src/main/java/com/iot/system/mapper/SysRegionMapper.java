package com.iot.system.mapper;

import com.iot.system.domain.SysRegion;

import java.util.List;

/** 行政区划只读查询。 */
public interface SysRegionMapper
{
    SysRegion selectByCode(String regionCode);

    List<SysRegion> selectProvinces();
}
