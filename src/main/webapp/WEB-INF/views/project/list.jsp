<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="listBasePath" value="/admin/project/list" scope="request"/>
<c:set var="workbenchTitle" value="项目管理" scope="request"/>
<c:set var="workbenchDescription" value="按调查项目组织作业任务：项目归属承担单位，下面挂作业区，由负责人牵头" scope="request"/>
<c:set var="workbenchActive" value="project" scope="request"/>
<c:set var="workbenchContent" value="/WEB-INF/views/project/list_content.jsp" scope="request"/>
<jsp:include page="/WEB-INF/views/common/layout-workbench.jsp"/>
<script src="${ctx}/static/js/project-list.js" defer></script>
