<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<link rel="stylesheet" href="${ctx}/static/css/m7-glance.css?v=20261210h">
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
                   value="<c:out value='${org.orgName}'/>" placeholder="例：松山保护区管理处，不可重名">
        </label>

        <label class="sz-field-label">单位编号（可空）
            <input class="sz-field" id="orgCode" type="text" maxlength="50"
                   value="<c:out value='${org.orgCode}'/>" placeholder="例：ORG-SS-PA">
        </label>

        <label class="sz-field-label">联系方式（可空）
            <input class="sz-field" id="contact" type="text" maxlength="50"
                   value="<c:out value='${org.contact}'/>" placeholder="电话或邮箱">
        </label>

        <label class="sz-field-label sz-field-span">简介
            <textarea class="sz-field" id="intro" rows="4" maxlength="2000"
                      placeholder="例：承担保护区调查任务发布与数据采集"><c:out value="${org.intro}"/></textarea>
        </label>
    </div>


    <div class="sz-form-actions">
        <button type="button" class="sz-button sz-button-primary" id="btnSaveOrg">${mode == 'edit' ? '保存修改' : '创建单位'}</button>
        <%-- 右上角已有「返回列表」，这里的「取消」和它做的是同一件事，换成真正有用的「重置」 --%>
        <button type="button" class="sz-button" id="btnResetOrg">重置</button>
    </div>

    <div class="sz-state sz-state-error" id="orgFormError" role="alert" hidden></div>
</section>
