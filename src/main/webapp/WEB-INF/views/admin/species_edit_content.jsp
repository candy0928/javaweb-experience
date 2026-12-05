<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<section class="sz-list-page">
    <header class="sz-page-heading">
        <div>
            <p class="sz-eyebrow">管理 · 基础资料</p>
            <h1>编辑：<c:out value="${species.nameCn}"/></h1>
        </div>
        <div class="sz-row-actions">
            <a class="sz-button" href="${ctx}/species/${species.id}" target="_blank" rel="noopener">看前台效果</a>
            <a class="sz-button" href="${ctx}/admin/species/manage">返回列表</a>
        </div>
    </header>

    <c:if test="${not empty okMsg}"><p class="sz-alert sz-alert-success"><c:out value="${okMsg}"/></p></c:if>
    <c:if test="${not empty errMsg}"><p class="sz-alert sz-alert-danger"><c:out value="${errMsg}"/></p></c:if>

    <form class="sz-form sz-form-narrow" method="post" action="${ctx}/admin/species/save">
        <input type="hidden" name="id" value="${species.id}">
        <p class="sz-hint">分类归属（<c:out value="${species.classPath}"/>）与审核状态不在本页修改。</p>

        <label class="sz-field">
            <span>中文名 <em>*</em></span>
            <input type="text" name="nameCn" value="<c:out value='${species.nameCn}'/>" required maxlength="50">
        </label>
        <label class="sz-field">
            <span>学名</span>
            <input type="text" name="nameLatin" value="<c:out value='${species.nameLatin}'/>" maxlength="100">
        </label>
        <label class="sz-field">
            <span>保护级别</span>
            <select name="protectionLevel">
                <option value="">无</option>
                <c:forEach items="${protectionOptions}" var="option">
                    <option value="<c:out value='${option.key}'/>" <c:if test="${species.protectionLevel eq option.key}">selected</c:if>><c:out value="${option.value}"/></option>
                </c:forEach>
            </select>
        </label>
        <label class="sz-field">
            <span>生境</span>
            <input type="text" name="habitat" value="<c:out value='${species.habitat}'/>" maxlength="300"
                   placeholder="例如：温带落叶阔叶林、城市绿化">
        </label>
        <label class="sz-field">
            <span>形态特征</span>
            <textarea name="morphology" rows="4" maxlength="2000"><c:out value="${species.morphology}"/></textarea>
        </label>
        <label class="sz-field">
            <span>物种介绍</span>
            <textarea name="intro" rows="4" maxlength="2000"><c:out value="${species.intro}"/></textarea>
        </label>
        <label class="sz-field">
            <span>资料来源</span>
            <input type="text" name="source" value="<c:out value='${species.source}'/>" maxlength="300"
                   placeholder="例如：《中国植物志》">
        </label>
        <div class="sz-form-actions">
            <button type="submit" class="sz-button sz-button-primary">保存</button>
            <a class="sz-button" href="${ctx}/admin/species/manage">取消</a>
        </div>
    </form>
</section>
