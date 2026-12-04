<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="workbenchTitle" value="个人中心" scope="request"/>
<c:set var="workbenchDescription" value="查看账号信息、修改登录密码" scope="request"/>
<c:set var="workbenchActive" value="profile" scope="request"/>
<c:set var="workbenchContent" value="/WEB-INF/views/profile/index_content.jsp" scope="request"/>
<jsp:include page="/WEB-INF/views/common/layout-workbench.jsp"/>
