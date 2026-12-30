package com.iot.data.domain;

import java.util.ArrayList;
import java.util.List;

/**
 * 设备变量概览分页结果。
 *
 * @author iot
 */
public class DeviceVariableOverviewPage
{
    private List<DeviceVariableOverviewRow> rows = new ArrayList<>();

    private long total;

    private int pageNum;

    private int pageSize;

    public List<DeviceVariableOverviewRow> getRows()
    {
        return rows;
    }

    public void setRows(List<DeviceVariableOverviewRow> rows)
    {
        this.rows = rows;
    }

    public long getTotal()
    {
        return total;
    }

    public void setTotal(long total)
    {
        this.total = total;
    }

    public int getPageNum()
    {
        return pageNum;
    }

    public void setPageNum(int pageNum)
    {
        this.pageNum = pageNum;
    }

    public int getPageSize()
    {
        return pageSize;
    }

    public void setPageSize(int pageSize)
    {
        this.pageSize = pageSize;
    }
}
