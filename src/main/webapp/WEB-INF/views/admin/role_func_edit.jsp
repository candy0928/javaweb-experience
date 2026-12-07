<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="workbenchTitle" value="配置身份权限" scope="request"/>
<c:set var="workbenchDescription" value="为身份勾选可执行的功能点。" scope="request"/>
<c:set var="workbenchActive" value="roleFunc" scope="request"/>
<c:set var="workbenchContent" value="/WEB-INF/views/admin/role_func_edit_content.jsp" scope="request"/>
<jsp:include page="/WEB-INF/views/common/layout-workbench.jsp"/>
