package com.iot.common.core.domain.model;

/**
 * 用户注册对象
 * 
 * @author ruoyi
 */
public class RegisterBody extends LoginBody
{
    /**
     * 用户昵称
     */
    private String nickName;

    /**
     * 单位名称（兼容旧前端，companyName 优先）
     */
    private String deptName;

    private String companyName;
    private String phone;
    private String email;
    private String regionCode;
    private String contactName;
    private String confirmPassword;

    public String getCompanyName()
    {
        return companyName == null || companyName.trim().isEmpty() ? deptName : companyName;
    }

    public void setCompanyName(String companyName) { this.companyName = companyName; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getRegionCode() { return regionCode; }
    public void setRegionCode(String regionCode) { this.regionCode = regionCode; }
    public String getContactName()
    {
        return contactName == null || contactName.trim().isEmpty() ? nickName : contactName;
    }

    public void setContactName(String contactName) { this.contactName = contactName; }
    public String getConfirmPassword() { return confirmPassword; }
    public void setConfirmPassword(String confirmPassword) { this.confirmPassword = confirmPassword; }

    public String getNickName()
    {
        return nickName;
    }

    public void setNickName(String nickName)
    {
        this.nickName = nickName;
    }

    public String getDeptName()
    {
        return deptName;
    }

    public void setDeptName(String deptName)
    {
        this.deptName = deptName;
    }
}
