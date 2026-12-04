<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="publicTitle" value="${species.nameCn}" scope="request"/>
<c:set var="publicActive" value="atlas" scope="request"/>
<c:set var="publicAside" value="/WEB-INF/views/species/tree_content.jsp" scope="request"/>
<c:set var="publicContent" value="/WEB-INF/views/species/detail_content.jsp" scope="request"/>
<c:set var="atlasMainContent" value="/WEB-INF/views/species/detail_content.jsp" scope="request"/>
<jsp:include page="/WEB-INF/views/common/layout-public.jsp"/>
