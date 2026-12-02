<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="workbenchTitle" value="声音辨识结果" scope="request"/>
<c:set var="workbenchDescription" value="查看本次任务与音频" scope="request"/>
<c:set var="workbenchActive" value="audio" scope="request"/>
<c:set var="workbenchContent" value="/WEB-INF/views/audio/task_result_content.jsp" scope="request"/>
<jsp:include page="/WEB-INF/views/common/layout-workbench.jsp"/>
