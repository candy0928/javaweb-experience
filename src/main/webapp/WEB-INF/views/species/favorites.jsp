<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%-- 我的收藏：工作台页面，始终走管理台壳层（只保留左侧栏） --%>
<c:set var="forceConsole" value="${true}" scope="request"/>
<c:set var="workbenchActive" value="favorites" scope="request"/>
<c:set var="workbenchTitle" value="我的收藏" scope="request"/>
<c:set var="workbenchDescription" value="" scope="request"/>
<c:set var="workbenchContent" value="/WEB-INF/views/species/favorites_content.jsp" scope="request"/>
<jsp:include page="/WEB-INF/views/common/layout-workbench.jsp"/>
