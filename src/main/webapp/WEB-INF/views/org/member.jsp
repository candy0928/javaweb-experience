<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="workbenchTitle" value="单位成员 · ${org.orgName}" scope="request"/>
<c:set var="workbenchDescription" value="维护本单位的成员与职务；成员关系只离岗不删除" scope="request"/>
<c:set var="workbenchActive" value="org" scope="request"/>
<c:set var="workbenchContent" value="/WEB-INF/views/org/member_content.jsp" scope="request"/>
<jsp:include page="/WEB-INF/views/common/layout-workbench.jsp"/>
<script src="${ctx}/static/js/org-member.js" defer></script>
