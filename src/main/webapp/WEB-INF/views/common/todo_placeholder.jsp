<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="workbenchTitle" value="${todoTitle}" scope="request"/>
<c:set var="workbenchDescription" value="功能开发中" scope="request"/>
<c:set var="workbenchContent" value="/WEB-INF/views/common/todo_placeholder_content.jsp" scope="request"/>
<jsp:include page="/WEB-INF/views/common/layout-workbench.jsp"/>
