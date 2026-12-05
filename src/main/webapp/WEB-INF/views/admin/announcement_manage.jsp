<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="workbenchTitle" value="公告" scope="request"/>
<c:set var="workbenchDescription" value="发布、撤回与删除全站公告" scope="request"/>
<c:set var="workbenchActive" value="announceMgr" scope="request"/>
<c:set var="workbenchContent" value="/WEB-INF/views/admin/announcement_manage_content.jsp" scope="request"/>
<jsp:include page="/WEB-INF/views/common/layout-workbench.jsp"/>
