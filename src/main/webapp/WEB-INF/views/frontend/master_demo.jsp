<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="publicTitle" value="${demoMode == 'atlas' ? '物种图鉴·交互演示' : '自然社区·交互演示'}" scope="request"/>
<c:set var="publicHomePath" value="/frontend/preview/public" scope="request"/>
<c:set var="publicAside" value="/WEB-INF/views/frontend/master_aside_demo.jsp" scope="request"/>
<c:set var="publicContent" value="${empty demoItem ? '/WEB-INF/views/frontend/master_list_demo.jsp' : '/WEB-INF/views/frontend/master_detail_demo.jsp'}" scope="request"/>
<jsp:include page="/WEB-INF/views/common/layout-public.jsp"/>
