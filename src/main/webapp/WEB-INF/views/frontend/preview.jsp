<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%-- 游客预览页外壳：复用公开布局（无工作台侧栏），内容由预览内容页提供 --%>
<c:set var="publicPageClass" value="sz-public-preview" scope="request"/>
<c:set var="publicHomePath" value="/" scope="request"/>
<c:set var="publicContent" value="/WEB-INF/views/frontend/preview_content.jsp" scope="request"/>
<jsp:include page="/WEB-INF/views/common/layout-public.jsp"/>
