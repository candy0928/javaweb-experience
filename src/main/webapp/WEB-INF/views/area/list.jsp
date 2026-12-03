<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="listBasePath" value="/area/list" scope="request"/>
<c:set var="workbenchTitle" value="作业区列表" scope="request"/>
<c:set var="workbenchDescription" value="查看调查区域与分区" scope="request"/>
<c:set var="workbenchActive" value="area" scope="request"/>
<c:set var="workbenchContent" value="/WEB-INF/views/area/list_content.jsp" scope="request"/>
<jsp:include page="/WEB-INF/views/common/layout-workbench.jsp"/>
<script src="${ctx}/static/js/area-list.js" defer></script>
