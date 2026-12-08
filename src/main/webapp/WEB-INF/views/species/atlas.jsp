<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%-- 图鉴整页外壳：左树固定 + 右栏变换（成员4 交付；成员3 基座接管后可改用 publicAside 插槽） --%>
<link rel="stylesheet" href="${pageContext.request.contextPath}/static/css/species.css?v=20261208c">
<div class="sz-atlas" data-atlas-ui data-master-detail>
    <aside class="sz-atlas-aside" id="atlas-aside" aria-label="生物分类目录">
        <jsp:include page="/WEB-INF/views/species/tree_content.jsp"/>
    </aside>
    <section class="sz-atlas-main" id="atlas-main" aria-label="图鉴内容">
        <jsp:include page="${requestScope.atlasMainContent}"/>
    </section>
</div>
