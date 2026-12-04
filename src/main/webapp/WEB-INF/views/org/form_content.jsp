<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<section class="sz-panel sz-form-panel" id="org-form"
         data-mode="${mode}"
         data-org-id="${org.id}"
         data-save-url="${ctx}/api/org/save"
         data-update-url="${ctx}/api/org/update"
         data-back-url="${ctx}/admin/org/list">
    <header class="sz-panel-heading">
        <h2>${mode == 'edit' ? '编辑单位资料' : '新建单位'}</h2>
        <a class="sz-button" href="${ctx}/admin/org/list">返回列表</a>
    </header>

    <div class="sz-form-grid">
        <label class="sz-field-label">单位名称 <span class="sz-required">*</span>
            <input class="sz-field" id="orgName" type="text" maxlength="100"
                   value="<c:out value='${org.orgName}'/>" placeholder="例如：松山国家级自然保护区管理处">
        </label>

        <label class="sz-field-label">单位编号
            <input class="sz-field" id="orgCode" type="text" maxlength="50"
                   value="<c:out value='${org.orgCode}'/>" placeholder="例如：ORG-SS-PA（可留空）">
        </label>

        <label class="sz-field-label">联系方式
            <input class="sz-field" id="contact" type="text" maxlength="50"
                   value="<c:out value='${org.contact}'/>" placeholder="电话 / 邮箱，可留空">
        </label>

        <label class="sz-field-label">简介
            <textarea class="sz-field" id="intro" rows="4" maxlength="2000"
                      placeholder="这个单位负责什么，例如：保护区管理单位，负责任务发布与数据采集"><c:out value="${org.intro}"/></textarea>
        </label>
    </div>

    <p class="sz-list-hint">
        单位名称全库唯一，重名会被服务端拒绝；状态（启用 / 停用）在列表页操作，
        不在这张表单里改——启停会检查本单位下是否还有启用中的作业区。
    </p>

    <div class="sz-form-actions">
        <button type="button" class="sz-button sz-button-primary" id="btnSaveOrg">${mode == 'edit' ? '保存修改' : '创建单位'}</button>
        <a class="sz-button" href="${ctx}/admin/org/list">取消</a>
    </div>

    <div class="sz-state sz-state-error" id="orgFormError" role="alert" hidden></div>
</section>
