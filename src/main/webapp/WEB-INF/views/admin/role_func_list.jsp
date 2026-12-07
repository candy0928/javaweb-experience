<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="workbenchTitle" value="身份与权限" scope="request"/>
<c:set var="workbenchDescription" value="RBAC 五表：人员—身份—权限分开管理。这里是「身份 ↔ 权限」。" scope="request"/>
<c:set var="workbenchActive" value="roleFunc" scope="request"/>
<c:set var="workbenchContent" value="/WEB-INF/views/admin/role_func_list_content.jsp" scope="request"/>
<jsp:include page="/WEB-INF/views/common/layout-workbench.jsp"/>
