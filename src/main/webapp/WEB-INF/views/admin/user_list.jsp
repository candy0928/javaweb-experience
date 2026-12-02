<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%-- L2调用入口：内容路径固定在服务端，不接受请求参数。 --%>
<c:set var="workbenchTitle" value="账号列表" scope="request"/>
<c:set var="workbenchDescription" value="查看平台账号与当前状态" scope="request"/>
<c:set var="workbenchActive" value="users" scope="request"/>
<c:set var="workbenchContent" value="/WEB-INF/views/admin/user_list_content.jsp" scope="request"/>
<jsp:include page="/WEB-INF/views/common/layout-workbench.jsp"/>
