<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="workbenchTitle" value="我的工作台" scope="request"/>
<c:set var="workbenchDescription" value="个人信息与常用入口" scope="request"/>
<c:set var="workbenchActive" value="home" scope="request"/>
<c:set var="workbenchContent" value="/WEB-INF/views/frontend/home_content.jsp" scope="request"/>
<jsp:include page="/WEB-INF/views/common/layout-workbench.jsp"/>
