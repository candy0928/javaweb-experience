<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="listBasePath" value="/community/post/list" scope="request"/>
<c:url var="newUrl" value="/community/post/new"/>
<c:set var="workbenchTitle" value="我的帖子" scope="request"/>
<c:set var="workbenchDescription" value="管理观察分享与发布状态" scope="request"/>
<c:set var="workbenchActive" value="community" scope="request"/>
<c:set var="workbenchContent" value="/WEB-INF/views/community/post_list_content.jsp" scope="request"/>
<jsp:include page="/WEB-INF/views/common/layout-workbench.jsp"/>
