package com.bjfu.senzhi.entity.identify;
import java.util.Date;
/** 文件与业务对象的逻辑关联；业务对象授权由调用方所属模块承担。 */
public class FileRelation {
    public Long id, fileId, bizId, createBy, updateBy;
    public String bizType;
    public Integer deleted;
    public Date createTime, updateTime;
}
