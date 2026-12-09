<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="workbenchTitle" value="识别历史" scope="request"/>
<c:set var="workbenchDescription" value="查看本人图片与声音任务，管理尚无结果的记录。" scope="request"/>
<c:set var="workbenchActive" value="identify" scope="request"/>
<c:set var="workbenchContent" value="/WEB-INF/views/identify/task_list_content.jsp" scope="request"/>
<c:set var="audioSection" value="history" scope="request"/>
<jsp:include page="/WEB-INF/views/audio/_list-context.jsp"/>
<jsp:include page="/WEB-INF/views/common/layout-workbench.jsp"/>
