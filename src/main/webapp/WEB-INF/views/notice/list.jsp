<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="workbenchTitle" value="站内通知" scope="request"/>
<c:set var="workbenchDescription" value="任务分派、补充要求、答复与审核结果" scope="request"/>
<c:set var="workbenchActive" value="notice" scope="request"/>
<c:set var="workbenchContent" value="/WEB-INF/views/notice/list_content.jsp" scope="request"/>
<jsp:include page="/WEB-INF/views/common/layout-workbench.jsp"/>
