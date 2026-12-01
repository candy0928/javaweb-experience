<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="atlasPreviewLabel" value="移动图鉴 · 示例" scope="request"/>
<c:set var="atlasBackPath" value="/frontend/preview/mobile" scope="request"/>
<c:set var="atlasBackLabel" value="返回移动首页" scope="request"/>
<div class="sz-mobile-atlas-toolbar"><button type="button" class="sz-button" data-drawer-open="taxonomy" aria-controls="mobile-drawer" aria-expanded="false">分类目录 <span aria-hidden="true">☷</span></button><span class="sz-count">植物 / 银杏</span></div>
<jsp:include page="/WEB-INF/views/frontend/atlas_content.jsp"/>
