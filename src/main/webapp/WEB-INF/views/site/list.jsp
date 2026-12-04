<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="listBasePath" value="/admin/site/list" scope="request"/>
<c:set var="workbenchTitle" value="样点管理" scope="request"/>
<c:set var="workbenchDescription" value="维护作业区内的样点；坐标须落在区域内，删除前会检查观察记录" scope="request"/>
<c:set var="workbenchActive" value="site" scope="request"/>
<c:set var="workbenchContent" value="/WEB-INF/views/site/list_content.jsp" scope="request"/>
<jsp:include page="/WEB-INF/views/common/layout-workbench.jsp"/>
<script src="${ctx}/static/js/site-list.js" defer></script>
