<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%-- 前台公告页外壳（公开布局，无工作台侧栏） --%>
<c:set var="publicTitle" value="公告" scope="request"/>
<c:set var="publicActive" value="notice" scope="request"/>
<c:set var="publicPageClass" value="sz-public-preview" scope="request"/>
<c:set var="publicContent" value="/WEB-INF/views/frontend/announcements_content.jsp" scope="request"/>
<jsp:include page="/WEB-INF/views/common/layout-public.jsp"/>
