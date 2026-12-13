<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%--/这个变量能存活多久 page还是request还是session还是application --%>
<c:set var="workbenchTitle" value="样本明细" scope="request"/>
<c:set var="workbenchDescription" value="与概览同筛选条件的样本清单" scope="request"/>
<c:set var="workbenchActive" value="overview" scope="request"/>
<c:set var="workbenchContent" value="/WEB-INF/views/admin/overview_sample_content.jsp" scope="request"/>
<link rel="stylesheet" href="${pageContext.request.contextPath}/static/css/overview.css?v=20261213b">
<jsp:include page="/WEB-INF/views/common/layout-workbench.jsp"/>
