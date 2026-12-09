<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="workbenchTitle" value="我的文件" scope="request"/>
<c:set var="workbenchDescription" value="" scope="request"/>
<c:set var="workbenchActive" value="identify" scope="request"/>
<c:set var="workbenchContent" value="/WEB-INF/views/identify/file_list_content.jsp" scope="request"/>
<c:set var="shellPublic" value="${true}" scope="request"/>
<c:set var="m2NavActive" value="files" scope="request"/>
<c:set var="audioSection" value="files" scope="request"/>
<jsp:include page="/WEB-INF/views/audio/_list-context.jsp"/>
<c:if test="${audioMode}"><c:set var="workbenchContent" value="/WEB-INF/views/audio/file_list_content.jsp" scope="request"/></c:if>
<jsp:include page="/WEB-INF/views/common/layout-workbench.jsp"/>
