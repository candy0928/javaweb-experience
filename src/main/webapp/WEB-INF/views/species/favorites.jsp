<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="publicTitle" value="我的收藏" scope="request"/>
<c:set var="publicActive" value="atlas" scope="request"/>
<c:set var="workbenchActive" value="favorites" scope="request"/>
<c:set var="publicContent" value="/WEB-INF/views/species/favorites_content.jsp" scope="request"/>
<jsp:include page="/WEB-INF/views/common/layout-public.jsp"/>
