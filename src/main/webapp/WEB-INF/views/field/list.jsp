<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="workbenchTitle" value="野外调查任务" scope="request"/>
<c:set var="workbenchActive" value="field" scope="request"/>
<c:set var="workbenchContent" value="/WEB-INF/views/field/list_content.jsp" scope="request"/>
<c:set var="m8CompactList" value="${true}" scope="request"/>
<jsp:include page="/WEB-INF/views/common/layout-workbench.jsp"/>
