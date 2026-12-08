<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="workbenchTitle" value="系统概览" scope="request"/>
<c:set var="workbenchDescription" value="全系统数据范围：物种、样本、观察、任务与待办" scope="request"/>
<c:set var="workbenchActive" value="overview" scope="request"/>
<c:set var="workbenchContent" value="/WEB-INF/views/admin/overview_content.jsp" scope="request"/>
<link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css">
<link rel="stylesheet" href="${pageContext.request.contextPath}/static/css/overview.css?v=20261208c">
<jsp:include page="/WEB-INF/views/common/layout-workbench.jsp"/>
