<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="listBasePath" value="/admin/org/list" scope="request"/>
<c:set var="workbenchTitle" value="单位管理" scope="request"/>
<c:set var="workbenchDescription" value="维护调查单位，查看各单位的成员与作业区数量" scope="request"/>
<c:set var="workbenchActive" value="org" scope="request"/>
<c:set var="workbenchContent" value="/WEB-INF/views/org/list_content.jsp" scope="request"/>
<jsp:include page="/WEB-INF/views/common/layout-workbench.jsp"/>
<script src="${ctx}/static/js/org-list.js" defer></script>
