<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="publicTitle" value="找回密码" scope="request"/>
<c:set var="publicActive" value="" scope="request"/>
<c:set var="publicContent" value="/WEB-INF/views/auth/forgot_content.jsp" scope="request"/>
<jsp:include page="/WEB-INF/views/common/layout-public.jsp"/>
