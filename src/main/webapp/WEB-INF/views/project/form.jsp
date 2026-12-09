<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="workbenchTitle" value="${mode == 'edit' ? '编辑项目' : '新建项目'}" scope="request"/>
<c:set var="workbenchDescription" value="项目归属一个承担单位，由负责人牵头，下面挂本单位的作业区" scope="request"/>
<c:set var="workbenchActive" value="project" scope="request"/>
<c:set var="workbenchContent" value="/WEB-INF/views/project/form_content.jsp" scope="request"/>
<jsp:include page="/WEB-INF/views/common/layout-workbench.jsp"/>
<script src="${ctx}/static/js/project-form.js?v=20261209a" defer></script>
