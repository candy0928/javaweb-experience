<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="workbenchTitle" value="知音 · 声音辨识" scope="request"/>
<c:set var="workbenchDescription" value="上传、试听并保存一次声音辨识" scope="request"/>
<c:set var="workbenchActive" value="audio" scope="request"/>
<c:set var="workbenchContent" value="/WEB-INF/views/audio/task_new_content.jsp" scope="request"/>
<jsp:include page="/WEB-INF/views/common/layout-workbench.jsp"/>
