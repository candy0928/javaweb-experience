<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="workbenchTitle" value="智能问答 · 我的会话" scope="request"/>
<c:set var="workbenchActive" value="qa" scope="request"/>
<c:set var="workbenchContent" value="/WEB-INF/views/qa/session_list_content.jsp" scope="request"/>
<jsp:include page="/WEB-INF/views/common/layout-workbench.jsp"/>
