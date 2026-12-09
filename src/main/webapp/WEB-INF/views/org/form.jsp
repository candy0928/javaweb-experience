<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="workbenchTitle" value="${mode == 'edit' ? '编辑单位' : '新建单位'}" scope="request"/>
<c:set var="workbenchDescription" value="单位是全库唯一的组织单元，下面挂成员、项目与作业区" scope="request"/>
<c:set var="workbenchActive" value="org" scope="request"/>
<c:set var="workbenchContent" value="/WEB-INF/views/org/form_content.jsp" scope="request"/>
<jsp:include page="/WEB-INF/views/common/layout-workbench.jsp"/>
<script src="${ctx}/static/js/org-form.js?v=20261209a" defer></script>
