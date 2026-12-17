<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="workbenchTitle" value="野外任务 · 任务草稿" scope="request"/>
<c:set var="workbenchActive" value="field" scope="request"/>
<c:set var="workbenchHideHeadingContext" value="${true}" scope="request"/>
<!-- 给layout-workbench.jsp的workbenchContent进行赋值 -->
<c:set var="workbenchContent" value="/WEB-INF/views/field/edit_content.jsp" scope="request"/>
<jsp:include page="/WEB-INF/views/common/layout-workbench.jsp"/>
