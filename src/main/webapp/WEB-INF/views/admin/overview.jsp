<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="workbenchTitle" value="系统概览" scope="request"/>
<c:set var="workbenchDescription" value="生物多样性监测与管理 · 全局数据总览" scope="request"/>
<c:set var="workbenchActive" value="overview" scope="request"/>
<c:set var="workbenchContent" value="/WEB-INF/views/admin/overview_content.jsp" scope="request"/>
<link rel="stylesheet" href="${pageContext.request.contextPath}/static/vendor/leaflet/leaflet.css">
<link rel="stylesheet" href="${pageContext.request.contextPath}/static/css/overview.css?v=20261220a">
<jsp:include page="/WEB-INF/views/common/layout-workbench.jsp"/>
