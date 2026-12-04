<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="workbenchTitle" value="账号管理 · 角色授权" scope="request"/>
<c:set var="workbenchActive" value="users" scope="request"/>
<c:set var="workbenchContent" value="/WEB-INF/views/admin/user_role_content.jsp" scope="request"/>
<jsp:include page="/WEB-INF/views/common/layout-workbench.jsp"/>
