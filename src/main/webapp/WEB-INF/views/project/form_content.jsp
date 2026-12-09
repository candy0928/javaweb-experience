<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<link rel="stylesheet" href="${ctx}/static/css/m7-glance.css?v=20261209e">
<%-- 本页专用小样式：作业区多选排成两列，不动成员3 的 base.css --%>
<style>
    .sz-checkbox-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
                        gap: 8px 16px; margin: 8px 0 4px; padding: 12px; background: #f3f7f5; border-radius: 8px; }
    .sz-checkbox { display: flex; align-items: center; gap: 6px; font-size: 14px; color: #102d27; }
    .sz-form-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(320px, 1fr)); gap: 12px 20px; }
    /* 简介这类长文本字段跨满整行，右边不留空白 */
    .sz-form-grid .sz-field-span { grid-column: 1 / -1; }
</style>
<section class="sz-panel sz-form-panel" id="project-form"
         data-mode="${mode}"
         data-project-id="${project.id}"
         data-leader-id="${project.leaderId}"
         data-save-url="${ctx}/api/project/save"
         data-update-url="${ctx}/api/project/update"
         data-leaders-url="${ctx}/api/project/leaders"
         data-areas-url="${ctx}/api/project/areas"
         data-back-url="${ctx}/admin/project/list">
    <header class="sz-panel-heading">
        <h2>${mode == 'edit' ? '编辑项目' : '新建项目'}</h2>
        <a class="sz-button" href="${ctx}/admin/project/list">返回列表</a>
    </header>

    <div class="sz-form-grid">
        <label class="sz-field-label">项目名称 <span class="sz-required">*</span>
            <input class="sz-field" id="projectName" type="text" maxlength="100"
                   value="<c:out value='${project.projectName}'/>" placeholder="例如：松山针叶林植物多样性调查">
        </label>

        <label class="sz-field-label">项目编号
            <input class="sz-field" id="projectCode" type="text" maxlength="32"
                   value="<c:out value='${project.projectCode}'/>" placeholder="留空自动生成 PRJ-2026-00N">
        </label>

        <label class="sz-field-label">承担单位 <span class="sz-required">*</span>
            <select class="sz-field" id="orgId">
                <option value="">请选择单位</option>
                <c:forEach items="${orgs}" var="o">
                    <%-- selected 用 EL 三元直接输出到属性位置：JSP 动作标签(c:if)放在 HTML 标签中间会被 Jasper 挪到内容里 --%>
                    <option value="${o.id}" ${(not empty project.orgId and o.id == project.orgId) ? 'selected' : ((empty project.orgId and not empty presetOrgId and o.id == presetOrgId) ? 'selected' : '')}><c:out value="${o.name}"/></option>
                </c:forEach>
            </select>
        </label>

        <label class="sz-field-label">项目负责人
            <select class="sz-field" id="leaderId">
                <option value="">暂不指定</option>
            </select>
            <span class="sz-count" id="leaderHint">负责人从该单位的在岗成员里选</span>
        </label>

        <label class="sz-field-label">开始日期
            <input class="sz-field" id="startDate" type="date"
                   value="<fmt:formatDate value='${project.startDate}' pattern='yyyy-MM-dd'/>">
        </label>

        <label class="sz-field-label">结束日期
            <input class="sz-field" id="endDate" type="date"
                   value="<fmt:formatDate value='${project.endDate}' pattern='yyyy-MM-dd'/>">
        </label>

        <label class="sz-field-label sz-field-span">项目简介
            <textarea class="sz-field" id="description" rows="4" maxlength="500"
                      placeholder="调查对象、方法、涉及区域，例如：针对松山区域针叶林群落的样方调查与物种编目"><c:out value="${project.description}"/></textarea>
        </label>
    </div>

    <div class="sz-field-label" style="margin-top:16px;">
        <div class="sz-heading-title">
            <span>本项目负责的作业区</span>
            <details class="sz-tip">
                <summary aria-label="作业区勾选规则">i</summary>
                <div class="sz-tip-body">
                    <p>只能勾选承担单位名下的「区域」，分区跟着父区域走，不单独挂项目。</p>
                    <p>保存时会校验：作业区必须属于所选承担单位；负责人必须是该单位在岗成员；结束日期不能早于开始日期。</p>
                    <p>停用项目时会检查下面是否还有野外任务，有任务不让停。</p>
                </div>
            </details>
        </div>
    </div>
    <div id="areaPicker" class="sz-area-picker">
        <p class="sz-count" id="areaHint">先选择承担单位</p>
    </div>

    <div class="sz-form-actions">
        <button type="button" class="sz-button sz-button-primary" id="btnSaveProject">${mode == 'edit' ? '保存修改' : '创建项目'}</button>
        <%-- 右上角已有「返回列表」，这里的「取消」重复，换成清空/恢复的「重置」 --%>
        <button type="button" class="sz-button" id="btnResetProject">重置</button>
    </div>

    <div class="sz-state sz-state-error" id="projectFormError" role="alert" hidden></div>

    <%-- 编辑时已绑定的区域 id，交给 JS 勾选（放在 data 里，避免 JSP 里写 JS 数组） --%>
    <c:if test="${not empty checkedAreaIds}">
        <div id="checkedAreas" hidden><c:forEach items="${checkedAreaIds}" var="aid" varStatus="st"><c:out value="${aid}"/><c:if test="${not st.last}">,</c:if></c:forEach></div>
    </c:if>
</section>
