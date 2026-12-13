<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<section class="sz-api-form sz-species-form">
    <div class="sz-species-head">
        <div>
            <p class="sz-species-name"><c:out value="${species.nameCn}"/><c:if test="${not empty species.nameLatin}"><span><c:out value="${species.nameLatin}"/></span></c:if></p>
            <p class="sz-species-path">分类归属：<c:out value="${species.classPath}"/></p>
            <p class="sz-species-note">分类归属与审核状态不在本页修改，保存后前台图鉴立即生效。</p>
        </div>
        <div class="sz-species-actions">
            <a class="sz-button" href="${ctx}/species/${species.id}" target="_blank" rel="noopener">看前台效果</a>
            <a class="sz-button" href="${ctx}/admin/species/manage">返回列表</a>
        </div>
    </div>

    <c:if test="${not empty okMsg}"><p class="sz-alert sz-alert-success"><c:out value="${okMsg}"/></p></c:if>
    <c:if test="${not empty errMsg}"><p class="sz-alert sz-alert-danger"><c:out value="${errMsg}"/></p></c:if>

    <form class="sz-api-form-card" method="post" action="${ctx}/admin/species/save">
        <input type="hidden" name="id" value="${species.id}">

        <section class="sz-api-form-section">
            <h2>基本信息</h2>
            <div class="sz-api-form-grid">
                <label class="sz-api-field">
                    <span>中文名 <em>*</em></span>
                    <input type="text" name="nameCn" value="<c:out value='${species.nameCn}'/>" required maxlength="50">
                </label>
                <label class="sz-api-field">
                    <span>学名</span>
                    <input type="text" name="nameLatin" value="<c:out value='${species.nameLatin}'/>" maxlength="100" placeholder="例如 Ginkgo biloba">
                </label>
                <label class="sz-api-field">
                    <span>保护级别</span>
                    <select name="protectionLevel">
                        <option value="">无</option>
                        <c:forEach items="${protectionOptions}" var="option">
                            <option value="<c:out value='${option.key}'/>" <c:if test="${species.protectionLevel eq option.key}">selected</c:if>><c:out value="${option.value}"/></option>
                        </c:forEach>
                    </select>
                </label>
                <label class="sz-api-field">
                    <span>生境</span>
                    <input type="text" name="habitat" value="<c:out value='${species.habitat}'/>" maxlength="300" placeholder="例如 温带落叶阔叶林、城市绿化">
                </label>
            </div>
        </section>

        <section class="sz-api-form-section">
            <h2>物种描述</h2>
            <div class="sz-api-form-grid">
                <label class="sz-api-field is-full">
                    <span>形态特征</span>
                    <textarea name="morphology" rows="6" maxlength="2000" placeholder="叶、花、果实、种子等可辨识特征"><c:out value="${species.morphology}"/></textarea>
                </label>
                <label class="sz-api-field is-full">
                    <span>物种介绍</span>
                    <textarea name="intro" rows="6" maxlength="2000" placeholder="分布、习性、保护价值等"><c:out value="${species.intro}"/></textarea>
                </label>
            </div>
        </section>

        <section class="sz-api-form-section">
            <h2>补充信息</h2>
            <div class="sz-api-form-grid">
                <label class="sz-api-field is-full">
                    <span>资料来源</span>
                    <input type="text" name="source" value="<c:out value='${species.source}'/>" maxlength="300" placeholder="例如 《中国植物志》第七卷">
                </label>
            </div>
        </section>

        <div class="sz-api-form-actions">
            <button type="submit" class="sz-button sz-button-primary">保存修改</button>
            <a class="sz-button" href="${ctx}/admin/species/manage">取消</a>
        </div>
    </form>
</section>
