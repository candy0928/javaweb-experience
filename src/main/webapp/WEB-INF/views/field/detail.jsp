<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="workbenchTitle" value="任务详情与分派" scope="request"/>
<c:set var="workbenchActive" value="field" scope="request"/>
<c:set var="workbenchHideHeadingContext" value="${true}" scope="request"/>
<c:set var="workbenchContent" value="/WEB-INF/views/field/detail_content.jsp" scope="request"/>
<jsp:include page="/WEB-INF/views/common/layout-workbench.jsp"/>
